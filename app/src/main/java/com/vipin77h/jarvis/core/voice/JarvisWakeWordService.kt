package com.vipin77h.jarvis.core.voice

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.vipin77h.jarvis.JarvisApplication
import com.vipin77h.jarvis.MainActivity
import com.vipin77h.jarvis.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.sqrt

enum class WakeServiceStatus {
    STOPPED,
    STANDBY_LISTENING,
    PAUSED_FOR_CONVERSATION,
    PAUSED_BY_USER,
    PERMISSION_MISSING,
    AUDIO_ERROR
}

data class WakeWordEvent(
    val timestampMs: Long = System.currentTimeMillis(),
    val confidence: Float,
    val matchedTemplate: Boolean
)

/**
 * Foreground microphone service for offline "Hey JARVIS" wake-word standby.
 *
 * Audio hardware safety contract:
 * - Never runs SpeechRecognizer continuously in the background.
 * - Uses 16kHz PCM AudioRecord ONLY while status is STANDBY_LISTENING.
 * - Immediately releases AudioRecord BEFORE notifying MainActivity/VoiceManager so SpeechRecognizer
 *   never collides with AudioRecord on single-mic Android devices.
 */
class JarvisWakeWordService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var captureJob: Job? = null
    private var settingsJob: Job? = null
    private val detector = HeyJarvisWakeWordDetector()
    @Volatile
    private var pausedByUser: Boolean = false
    @Volatile
    private var pausedForConversation: Boolean = false

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
        val app = application as? JarvisApplication
        if (app != null) {
            settingsJob = serviceScope.launch {
                app.container.preferences.settingsFlow.collect { s ->
                    detector.updateConfig(s.wakeWordSensitivity, s.wakeWordTemplateJson)
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopWakeServiceGracefully()
                return START_NOT_STICKY
            }
            ACTION_PAUSE_USER -> {
                pausedByUser = true
                stopAudioCapture()
                _serviceStatus.value = WakeServiceStatus.PAUSED_BY_USER
                updateNotification("Wake-word paused", "Tap Resume to re-enable \"Hey JARVIS\" detection.")
                return START_STICKY
            }
            ACTION_RESUME_USER -> {
                pausedByUser = false
                pausedForConversation = false
                startForegroundWithStatus("Listening for \"Hey JARVIS\"", "Offline wake-word active · Low-power PCM DSP")
                startAudioCaptureIfAllowed()
                return START_STICKY
            }
            ACTION_PAUSE_FOR_CONVERSATION -> {
                pausedForConversation = true
                stopAudioCapture()
                _serviceStatus.value = WakeServiceStatus.PAUSED_FOR_CONVERSATION
                updateNotification("Conversation active", "Mic handed over to JARVIS conversation mode.")
                return START_STICKY
            }
            ACTION_RESUME_AFTER_CONVERSATION -> {
                pausedForConversation = false
                if (!pausedByUser) {
                    startForegroundWithStatus("Listening for \"Hey JARVIS\"", "Offline wake-word active · Low-power PCM DSP")
                    startAudioCaptureIfAllowed()
                }
                return START_STICKY
            }
            else -> {
                pausedByUser = false
                pausedForConversation = false
                startForegroundWithStatus("Listening for \"Hey JARVIS\"", "Offline wake-word active · Low-power PCM DSP")
                startAudioCaptureIfAllowed()
                return START_STICKY
            }
        }
    }

    private fun startForegroundWithStatus(title: String, body: String) {
        val notification = buildNotification(title, body)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun startAudioCaptureIfAllowed() {
        if (pausedByUser || pausedForConversation) return
        val granted = checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            _serviceStatus.value = WakeServiceStatus.PERMISSION_MISSING
            updateNotification("Microphone permission required", "Grant microphone permission inside JARVIS to detect \"Hey JARVIS\".")
            return
        }
        if (captureJob?.isActive == true) return

        captureJob = serviceScope.launch {
            val sampleRate = HeyJarvisWakeWordDetector.SAMPLE_RATE_HZ
            val frameSize = HeyJarvisWakeWordDetector.FRAME_SIZE
            val minBuf = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBuf <= 0) {
                _serviceStatus.value = WakeServiceStatus.AUDIO_ERROR
                updateNotification("Microphone unavailable", "Audio hardware could not initialize wake-word capture.")
                return@launch
            }

            var audioRecord: AudioRecord? = null
            var detectedResult: WakeWordDetectionResult? = null
            try {
                audioRecord = AudioRecord(
                    MediaRecorder.AudioSource.VOICE_RECOGNITION,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    maxOf(minBuf * 2, frameSize * 8)
                )
                if (audioRecord.state != AudioRecord.STATE_INITIALIZED) {
                    _serviceStatus.value = WakeServiceStatus.AUDIO_ERROR
                    updateNotification("Microphone busy", "AudioRecord busy. Retrying on Resume.")
                    return@launch
                }

                detector.reset()
                audioRecord.startRecording()
                _serviceStatus.value = WakeServiceStatus.STANDBY_LISTENING
                val buffer = ShortArray(frameSize)

                while (isActive && !pausedByUser && !pausedForConversation) {
                    val read = audioRecord.read(buffer, 0, frameSize)
                    if (read <= 0) {
                        if (read == AudioRecord.ERROR_INVALID_OPERATION || read == AudioRecord.ERROR_DEAD_OBJECT) {
                            _serviceStatus.value = WakeServiceStatus.AUDIO_ERROR
                            break
                        }
                        delay(20L)
                        continue
                    }

                    // Update lightweight UI amplitude meter
                    var sq = 0.0
                    for (i in 0 until read) {
                        val s = buffer[i] / 32768.0
                        sq += s * s
                    }
                    _standbyAmplitude.value = (sqrt(sq / read).toFloat() * 4.5f).coerceIn(0f, 1f)

                    val detection = detector.processFrame(buffer, read, System.currentTimeMillis())
                    if (detection != null) {
                        Log.i(TAG, "Wake word detected! conf=${detection.confidence} template=${detection.matchedPersonalizedTemplate}")
                        detectedResult = detection
                        // Release AudioRecord BEFORE handing off to SpeechRecognizer / TTS!
                        pausedForConversation = true
                        _serviceStatus.value = WakeServiceStatus.PAUSED_FOR_CONVERSATION
                        updateNotification("Hey JARVIS detected", "Waking assistant conversation...")
                        break
                    }
                }
            } catch (sec: SecurityException) {
                Log.e(TAG, "Missing RECORD_AUDIO permission", sec)
                _serviceStatus.value = WakeServiceStatus.PERMISSION_MISSING
            } catch (t: Throwable) {
                Log.e(TAG, "Wake-word audio capture error", t)
                _serviceStatus.value = WakeServiceStatus.AUDIO_ERROR
            } finally {
                _standbyAmplitude.value = 0f
                runCatching {
                    if (audioRecord?.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                        audioRecord.stop()
                    }
                }
                runCatching { audioRecord?.release() }
            }

            if (pausedForConversation && !pausedByUser) {
                _wakeEvents.emit(
                    WakeWordEvent(
                        confidence = detectedResult?.confidence ?: 0.9f,
                        matchedTemplate = detectedResult?.matchedPersonalizedTemplate ?: false
                    )
                )
                launchWakeUi()
            }
        }
    }

    private fun launchWakeUi() {
        val wakeIntent = Intent(this, MainActivity::class.java).apply {
            action = ACTION_WAKE_CONVERSATION
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        runCatching {
            startActivity(wakeIntent)
        }.onFailure { err ->
            Log.w(TAG, "Direct background activity launch restricted by Android; posting wake tap notification", err)
            val pending = PendingIntent.getActivity(
                this,
                WAKE_TAP_REQ_CODE,
                wakeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val wakeNotif = NotificationCompat.Builder(this, CHANNEL_WAKE_SERVICE)
                .setSmallIcon(R.mipmap.ic_launcher_round)
                .setContentTitle("Hey JARVIS detected")
                .setContentText("Tap to open live voice conversation.")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pending)
                .build()
            val mgr = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            mgr.notify(WAKE_PROMPT_NOTIFICATION_ID, wakeNotif)
        }
    }

    private fun stopAudioCapture() {
        captureJob?.cancel()
        captureJob = null
        _standbyAmplitude.value = 0f
    }

    private fun stopWakeServiceGracefully() {
        pausedByUser = true
        stopAudioCapture()
        _serviceStatus.value = WakeServiceStatus.STOPPED
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun ensureChannel() {
        val mgr = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_WAKE_SERVICE,
            "JARVIS Wake-Word Service",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Persistent status and pause/stop controls when offline \"Hey JARVIS\" wake-word standby is enabled."
            setShowBadge(false)
        }
        mgr.createNotificationChannel(channel)
    }

    private fun updateNotification(title: String, body: String) {
        val mgr = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        mgr.notify(NOTIFICATION_ID, buildNotification(title, body))
    }

    private fun buildNotification(title: String, body: String): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            100,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val toggleActionIntent = PendingIntent.getService(
            this,
            if (pausedByUser) 101 else 102,
            Intent(this, JarvisWakeWordService::class.java).apply {
                action = if (pausedByUser) ACTION_RESUME_USER else ACTION_PAUSE_USER
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getService(
            this,
            103,
            Intent(this, JarvisWakeWordService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_WAKE_SERVICE)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(title)
            .setContentText(body)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openAppIntent)
            .addAction(
                0,
                if (pausedByUser) "Resume" else "Pause",
                toggleActionIntent
            )
            .addAction(0, "Stop", stopIntent)
            .build()
    }

    override fun onDestroy() {
        stopAudioCapture()
        settingsJob?.cancel()
        serviceScope.cancel()
        if (_serviceStatus.value != WakeServiceStatus.PERMISSION_MISSING) {
            _serviceStatus.value = WakeServiceStatus.STOPPED
        }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val TAG = "JarvisWakeWordService"
        private const val CHANNEL_WAKE_SERVICE = "jarvis_wake_service"
        private const val NOTIFICATION_ID = 4107
        private const val WAKE_PROMPT_NOTIFICATION_ID = 4108
        private const val WAKE_TAP_REQ_CODE = 4109

        const val ACTION_START = "com.vipin77h.jarvis.WAKE_START"
        const val ACTION_STOP = "com.vipin77h.jarvis.WAKE_STOP"
        const val ACTION_PAUSE_USER = "com.vipin77h.jarvis.WAKE_PAUSE_USER"
        const val ACTION_RESUME_USER = "com.vipin77h.jarvis.WAKE_RESUME_USER"
        const val ACTION_PAUSE_FOR_CONVERSATION = "com.vipin77h.jarvis.WAKE_PAUSE_CONVO"
        const val ACTION_RESUME_AFTER_CONVERSATION = "com.vipin77h.jarvis.WAKE_RESUME_CONVO"
        const val ACTION_WAKE_CONVERSATION = "com.vipin77h.jarvis.ACTION_WAKE_CONVERSATION"

        private val _serviceStatus = MutableStateFlow(WakeServiceStatus.STOPPED)
        val serviceStatus: StateFlow<WakeServiceStatus> = _serviceStatus.asStateFlow()

        private val _standbyAmplitude = MutableStateFlow(0f)
        val standbyAmplitude: StateFlow<Float> = _standbyAmplitude.asStateFlow()

        private val _wakeEvents = MutableSharedFlow<WakeWordEvent>(extraBufferCapacity = 4)
        val wakeEvents: SharedFlow<WakeWordEvent> = _wakeEvents.asSharedFlow()

        fun start(context: Context) {
            val intent = Intent(context, JarvisWakeWordService::class.java).apply { action = ACTION_START }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, JarvisWakeWordService::class.java).apply { action = ACTION_STOP }
            context.startService(intent)
        }

        fun pauseForActiveConversation(context: Context) {
            if (_serviceStatus.value == WakeServiceStatus.STOPPED) return
            val intent = Intent(context, JarvisWakeWordService::class.java).apply { action = ACTION_PAUSE_FOR_CONVERSATION }
            context.startService(intent)
        }

        fun resumeAfterConversation(context: Context) {
            if (_serviceStatus.value == WakeServiceStatus.STOPPED) return
            val intent = Intent(context, JarvisWakeWordService::class.java).apply { action = ACTION_RESUME_AFTER_CONVERSATION }
            ContextCompat.startForegroundService(context, intent)
        }
    }
}
