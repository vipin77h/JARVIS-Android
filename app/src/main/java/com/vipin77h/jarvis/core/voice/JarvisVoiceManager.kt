package com.vipin77h.jarvis.core.voice

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.ToneGenerator
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.vipin77h.jarvis.core.automation.AndroidAutomationEngine
import com.vipin77h.jarvis.core.command.LanguageHint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID

enum class AssistantVoiceStatus {
    IDLE,
    WAKE_STANDBY,
    LISTENING,
    THINKING,
    SEARCHING,
    EXECUTING,
    SPEAKING,
    INTERRUPTED,
    ERROR
}

data class VoiceOptionInfo(
    val name: String,
    val localeTag: String,
    val label: String,
    val isNetworkRequired: Boolean
)

/**
 * Coordinates Android SpeechRecognizer STT, TextToSpeech playback, AudioFocus,
 * adjustable speech speed/pitch/voice, echo-guard turn-taking, barge-in interruption,
 * inactivity timeout, and bounded retry recovery.
 */
class JarvisVoiceManager(
    private val context: Context,
    private val automationEngine: AndroidAutomationEngine? = null
) {

    private val mainHandler = Handler(Looper.getMainLooper())

    private val _status = MutableStateFlow(AssistantVoiceStatus.IDLE)
    val status: StateFlow<AssistantVoiceStatus> = _status.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _amplitudeLevel = MutableStateFlow(0f)
    val amplitudeLevel: StateFlow<Float> = _amplitudeLevel.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    private val _lastActivationLatencyMs = MutableStateFlow<Long?>(null)
    val lastActivationLatencyMs: StateFlow<Long?> = _lastActivationLatencyMs.asStateFlow()

    private val _availableVoices = MutableStateFlow<List<VoiceOptionInfo>>(emptyList())
    val availableVoices: StateFlow<List<VoiceOptionInfo>> = _availableVoices.asStateFlow()

    private var tts: TextToSpeech? = null
    private var isTtsReady = false
    private var speechRecognizer: SpeechRecognizer? = null
    private var listenStartAt: Long = 0L

    private var onFinalResultCallback: ((String) -> Unit)? = null
    private var onListeningTimeoutOrFailureCallback: ((String) -> Unit)? = null
    private var onInactivityTimeoutCallback: (() -> Unit)? = null
    private var pendingPostSpeechCallback: (() -> Unit)? = null
    private var activeLanguageTag: String = "en-IN"
    private var speechRate: Float = 1.05f
    private var speechPitch: Float = 1.0f
    private var preferredVoiceName: String = ""
    private var soundFeedbackEnabled: Boolean = true
    private var inactivityTimeoutMs: Long = 20_000L

    private var continuousRetryEnabled: Boolean = false
    private var consecutiveSilentRetries: Int = 0
    private var hasHeardSpeechThisTurn: Boolean = false
    private var pendingEchoGuardRunnable: Runnable? = null
    private var pendingInactivityRunnable: Runnable? = null

    val isSpeechRecognitionAvailable: Boolean
        get() = SpeechRecognizer.isRecognitionAvailable(context)

    val hasRecordAudioPermission: Boolean
        get() = context.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    fun initializeTts(languageTag: String = "en-IN") {
        if (tts != null) {
            applyTtsLanguage(languageTag)
            return
        }
        tts = TextToSpeech(context.applicationContext) { initStatus ->
            if (initStatus == TextToSpeech.SUCCESS) {
                isTtsReady = true
                refreshAvailableVoices()
                applyTtsSettingsInternal(languageTag)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        runOnMain {
                            _status.value = AssistantVoiceStatus.SPEAKING
                        }
                    }

                    override fun onDone(utteranceId: String?) {
                        runOnMain {
                            automationEngine?.abandonVoiceAudioFocus()
                            val postSpeech = pendingPostSpeechCallback
                            pendingPostSpeechCallback = null
                            if (postSpeech != null) {
                                // 240ms acoustic echo guard so SpeechRecognizer never captures TTS speaker tail
                                cancelEchoGuard()
                                val r = Runnable {
                                    postSpeech.invoke()
                                }
                                pendingEchoGuardRunnable = r
                                mainHandler.postDelayed(r, ECHO_GUARD_MS)
                            } else if (_status.value == AssistantVoiceStatus.SPEAKING) {
                                _status.value = AssistantVoiceStatus.IDLE
                            }
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        runOnMain {
                            automationEngine?.abandonVoiceAudioFocus()
                            val postSpeech = pendingPostSpeechCallback
                            pendingPostSpeechCallback = null
                            if (postSpeech != null) {
                                postSpeech.invoke()
                            } else if (_status.value == AssistantVoiceStatus.SPEAKING) {
                                _status.value = AssistantVoiceStatus.IDLE
                            }
                        }
                    }
                })
            }
        }
    }

    fun updateVoiceConfig(
        languageTag: String,
        speechRate: Float,
        speechPitch: Float,
        preferredVoiceName: String,
        soundFeedbackEnabled: Boolean,
        inactivityTimeoutSec: Int
    ) {
        this.activeLanguageTag = languageTag
        this.speechRate = speechRate.coerceIn(0.75f, 1.45f)
        this.speechPitch = speechPitch.coerceIn(0.80f, 1.25f)
        this.preferredVoiceName = preferredVoiceName
        this.soundFeedbackEnabled = soundFeedbackEnabled
        this.inactivityTimeoutMs = inactivityTimeoutSec.coerceIn(10, 45) * 1000L
        if (isTtsReady) {
            runOnMain {
                applyTtsSettingsInternal(languageTag)
            }
        }
    }

    fun applyTtsLanguage(languageTag: String) {
        activeLanguageTag = languageTag
        if (isTtsReady) {
            applyTtsSettingsInternal(languageTag)
        }
    }

    private fun applyTtsSettingsInternal(languageTag: String) {
        val engine = tts ?: return
        engine.setSpeechRate(speechRate)
        engine.setPitch(speechPitch)

        val voices = runCatching { engine.voices.orEmpty() }.getOrDefault(emptySet())
        val selectedVoice: Voice? = if (preferredVoiceName.isNotBlank()) {
            voices.firstOrNull { it.name == preferredVoiceName }
        } else {
            null
        }

        if (selectedVoice != null && selectedVoice.locale.toLanguageTag().startsWith(languageTag.substringBefore('-'), ignoreCase = true)) {
            engine.voice = selectedVoice
        } else {
            val locale = Locale.forLanguageTag(languageTag)
            val result = engine.setLanguage(locale)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                engine.setLanguage(Locale.forLanguageTag("en-IN"))
            }
        }
    }

    private fun refreshAvailableVoices() {
        val engine = tts ?: return
        val list = runCatching {
            engine.voices.orEmpty()
                .filter { v ->
                    val lang = v.locale.language.lowercase()
                    lang == "en" || lang == "hi"
                }
                .sortedWith(
                    compareBy<Voice> { it.locale.language != "en" && it.locale.language != "hi" }
                        .thenBy { it.locale.country != "IN" }
                        .thenBy { it.isNetworkConnectionRequired }
                        .thenBy { it.name }
                )
                .take(12)
                .map { v ->
                    val localeLabel = v.locale.toLanguageTag()
                    val modeTag = if (v.isNetworkConnectionRequired) "Online" else "Offline"
                    val shortName = v.name.substringAfterLast('-').uppercase().take(8)
                    VoiceOptionInfo(
                        name = v.name,
                        localeTag = localeLabel,
                        label = "$localeLabel · $shortName ($modeTag)",
                        isNetworkRequired = v.isNetworkConnectionRequired
                    )
                }
        }.getOrDefault(emptyList())
        _availableVoices.value = list
    }

    fun speak(
        text: String,
        languageTag: String = activeLanguageTag,
        onDone: (() -> Unit)? = null
    ) {
        val clean = sanitizeTextForTts(text)
        if (clean.isBlank()) {
            onDone?.invoke()
            return
        }
        runOnMain {
            cancelEchoGuard()
            cancelInactivityWatchdog()
            // Ensure microphone recognizer is stopped before speaking (echo/feedback guard)
            runCatching { speechRecognizer?.stopListening() }
            _amplitudeLevel.value = 0f

            if (!isTtsReady) {
                initializeTts(languageTag)
                _status.value = AssistantVoiceStatus.IDLE
                onDone?.invoke()
                return@runOnMain
            }

            pendingPostSpeechCallback = onDone
            applyTtsSettingsInternal(languageTag)
            automationEngine?.acquireVoiceAudioFocus {
                stopSpeaking()
            }
            _status.value = AssistantVoiceStatus.SPEAKING
            tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
        }
    }

    fun stopSpeaking() {
        runOnMain {
            cancelEchoGuard()
            pendingPostSpeechCallback = null
            tts?.stop()
            automationEngine?.abandonVoiceAudioFocus()
            if (_status.value == AssistantVoiceStatus.SPEAKING) {
                _status.value = AssistantVoiceStatus.IDLE
            }
        }
    }

    fun setThinking() {
        runOnMain {
            cancelEchoGuard()
            cancelInactivityWatchdog()
            _status.value = AssistantVoiceStatus.THINKING
        }
    }

    fun setSearching() {
        runOnMain {
            cancelEchoGuard()
            cancelInactivityWatchdog()
            _status.value = AssistantVoiceStatus.SEARCHING
        }
    }

    fun setExecuting() {
        runOnMain {
            cancelEchoGuard()
            cancelInactivityWatchdog()
            _status.value = AssistantVoiceStatus.EXECUTING
        }
    }

    fun markInterrupted() {
        runOnMain {
            cancelEchoGuard()
            cancelInactivityWatchdog()
            pendingPostSpeechCallback = null
            tts?.stop()
            automationEngine?.abandonVoiceAudioFocus()
            _status.value = AssistantVoiceStatus.INTERRUPTED
            playFeedbackTone(ToneGenerator.TONE_PROP_NACK, 65)
        }
    }

    fun setIdle(wakeStandby: Boolean = false) {
        runOnMain {
            cancelEchoGuard()
            cancelInactivityWatchdog()
            _status.value = if (wakeStandby) AssistantVoiceStatus.WAKE_STANDBY else AssistantVoiceStatus.IDLE
            _amplitudeLevel.value = 0f
        }
    }

    fun startListening(
        languageTag: String = activeLanguageTag,
        continuousMode: Boolean = false,
        onInactivityTimeout: (() -> Unit)? = null,
        onErrorExhausted: ((String) -> Unit)? = null,
        onResult: (String) -> Unit
    ) {
        runOnMain {
            cancelEchoGuard()
            cancelInactivityWatchdog()
            activeLanguageTag = languageTag
            continuousRetryEnabled = continuousMode
            if (!continuousMode) {
                consecutiveSilentRetries = 0
            }
            hasHeardSpeechThisTurn = false
            onFinalResultCallback = onResult
            onListeningTimeoutOrFailureCallback = onErrorExhausted
            onInactivityTimeoutCallback = onInactivityTimeout
            _lastError.value = null

            if (!hasRecordAudioPermission) {
                _lastError.value = "Microphone permission is required for voice commands."
                _status.value = AssistantVoiceStatus.ERROR
                onErrorExhausted?.invoke(_lastError.value!!)
                return@runOnMain
            }
            if (!isSpeechRecognitionAvailable) {
                _lastError.value = "On-device speech recognition service is unavailable on this device."
                _status.value = AssistantVoiceStatus.ERROR
                onErrorExhausted?.invoke(_lastError.value!!)
                return@runOnMain
            }

            // Barge-in safety: stop TTS & release wake-word mic before engaging SpeechRecognizer
            pendingPostSpeechCallback = null
            tts?.stop()
            JarvisWakeWordService.pauseForActiveConversation(context)
            automationEngine?.acquireVoiceAudioFocus {
                stopListening()
            }
            playFeedbackTone(ToneGenerator.TONE_PROP_BEEP, 75)
            if (continuousMode) {
                scheduleInactivityWatchdog()
            }
            startRecognizerInternal(languageTag)
        }
    }

    private fun startRecognizerInternal(languageTag: String) {
        listenStartAt = System.currentTimeMillis()
        _partialTranscript.value = ""

        if (speechRecognizer == null) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context.applicationContext)
        }
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                _status.value = AssistantVoiceStatus.LISTENING
                _lastActivationLatencyMs.value = System.currentTimeMillis() - listenStartAt
            }

            override fun onBeginningOfSpeech() {
                hasHeardSpeechThisTurn = true
                cancelInactivityWatchdog()
                _status.value = AssistantVoiceStatus.LISTENING
                consecutiveSilentRetries = 0
            }

            override fun onRmsChanged(rmsdB: Float) {
                val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                _amplitudeLevel.value = normalized
            }

            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                _amplitudeLevel.value = 0f
                _status.value = AssistantVoiceStatus.THINKING
            }

            override fun onError(error: Int) {
                _amplitudeLevel.value = 0f
                val isRecoverableSilence = error == SpeechRecognizer.ERROR_NO_MATCH ||
                    error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
                val isBusyOrAudio = error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY ||
                    error == SpeechRecognizer.ERROR_AUDIO

                if (continuousRetryEnabled && (isRecoverableSilence || isBusyOrAudio) && consecutiveSilentRetries < MAX_SILENT_RETRIES) {
                    consecutiveSilentRetries++
                    if (isBusyOrAudio) {
                        recreateSpeechRecognizer()
                    }
                    mainHandler.postDelayed({
                        if (continuousRetryEnabled && _status.value != AssistantVoiceStatus.SPEAKING) {
                            startRecognizerInternal(activeLanguageTag)
                        }
                    }, 300L)
                    return
                }

                cancelInactivityWatchdog()
                automationEngine?.abandonVoiceAudioFocus()
                val mapped = mapSpeechError(error)
                _lastError.value = mapped
                _status.value = if (isRecoverableSilence) AssistantVoiceStatus.IDLE else AssistantVoiceStatus.ERROR
                if (isRecoverableSilence && continuousRetryEnabled) {
                    continuousRetryEnabled = false
                    onInactivityTimeoutCallback?.invoke()
                } else {
                    onListeningTimeoutOrFailureCallback?.invoke(mapped)
                }
            }

            override fun onResults(results: Bundle?) {
                _amplitudeLevel.value = 0f
                cancelInactivityWatchdog()
                consecutiveSilentRetries = 0
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val transcript = matches?.firstOrNull().orEmpty().trim()
                if (transcript.isNotEmpty()) {
                    _partialTranscript.value = transcript
                    onFinalResultCallback?.invoke(transcript)
                } else {
                    _status.value = AssistantVoiceStatus.IDLE
                    _lastError.value = "Could not catch any speech. Please try again."
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val partial = matches?.firstOrNull().orEmpty()
                if (partial.isNotBlank()) {
                    hasHeardSpeechThisTurn = true
                    cancelInactivityWatchdog()
                    _partialTranscript.value = partial
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1300L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 950L)
        }

        runCatching {
            _status.value = AssistantVoiceStatus.LISTENING
            speechRecognizer?.startListening(intent)
        }.onFailure { err ->
            cancelInactivityWatchdog()
            _status.value = AssistantVoiceStatus.ERROR
            _lastError.value = err.localizedMessage ?: "Failed to start speech recognizer."
            onListeningTimeoutOrFailureCallback?.invoke(_lastError.value!!)
        }
    }

    fun stopListening(preserveContinuousMode: Boolean = false) {
        runOnMain {
            cancelEchoGuard()
            cancelInactivityWatchdog()
            if (!preserveContinuousMode) {
                continuousRetryEnabled = false
                pendingPostSpeechCallback = null
            }
            runCatching { speechRecognizer?.stopListening() }
            runCatching { speechRecognizer?.cancel() }
            automationEngine?.abandonVoiceAudioFocus()
            _amplitudeLevel.value = 0f
            if (_status.value == AssistantVoiceStatus.LISTENING) {
                _status.value = AssistantVoiceStatus.IDLE
            }
        }
    }

    fun interruptAndListen(
        languageTag: String = activeLanguageTag,
        continuousMode: Boolean = true,
        onInactivityTimeout: (() -> Unit)? = null,
        onErrorExhausted: ((String) -> Unit)? = null,
        onResult: (String) -> Unit
    ) {
        markInterrupted()
        startListening(
            languageTag = languageTag,
            continuousMode = continuousMode,
            onInactivityTimeout = onInactivityTimeout,
            onErrorExhausted = onErrorExhausted,
            onResult = onResult
        )
    }

    /**
     * Records ~1.8 seconds of PCM audio to build an optional owner "Hey JARVIS" acoustic template.
     */
    suspend fun captureWakeWordCalibrationSample(): Result<String> = withContext(Dispatchers.IO) {
        if (!hasRecordAudioPermission) {
            return@withContext Result.failure(IllegalStateException("Microphone permission required to calibrate \"Hey JARVIS\"."))
        }
        stopListening()
        stopSpeaking()
        JarvisWakeWordService.pauseForActiveConversation(context)

        val sampleRate = HeyJarvisWakeWordDetector.SAMPLE_RATE_HZ
        val durationSamples = (sampleRate * 1.8f).toInt()
        val minBuf = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuf <= 0) {
            return@withContext Result.failure(IllegalStateException("Microphone hardware is unavailable right now."))
        }

        var record: AudioRecord? = null
        try {
            record = AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                maxOf(minBuf * 2, durationSamples * 2)
            )
            if (record.state != AudioRecord.STATE_INITIALIZED) {
                return@withContext Result.failure(IllegalStateException("AudioRecord busy; try again in a moment."))
            }
            val pcm = ShortArray(durationSamples)
            record.startRecording()
            var totalRead = 0
            while (totalRead < durationSamples) {
                val n = record.read(pcm, totalRead, minOf(320, durationSamples - totalRead))
                if (n <= 0) break
                totalRead += n
            }
            val encoded = HeyJarvisWakeWordDetector.extractCalibrationTemplate(pcm, totalRead, sampleRate)
            if (encoded.isNullOrBlank()) {
                Result.failure(IllegalStateException("No clear speech detected. Speak \"Hey JARVIS\" clearly closer to the mic."))
            } else {
                Result.success(encoded)
            }
        } catch (t: Throwable) {
            Result.failure(IllegalStateException(t.localizedMessage ?: "Failed to record calibration sample."))
        } finally {
            runCatching { record?.stop() }
            runCatching { record?.release() }
        }
    }

    private fun scheduleInactivityWatchdog() {
        cancelInactivityWatchdog()
        val watchdog = Runnable {
            if (continuousRetryEnabled && !hasHeardSpeechThisTurn && _status.value == AssistantVoiceStatus.LISTENING) {
                continuousRetryEnabled = false
                runCatching { speechRecognizer?.cancel() }
                automationEngine?.abandonVoiceAudioFocus()
                _amplitudeLevel.value = 0f
                _status.value = AssistantVoiceStatus.IDLE
                playFeedbackTone(ToneGenerator.TONE_PROP_ACK, 60)
                onInactivityTimeoutCallback?.invoke()
            }
        }
        pendingInactivityRunnable = watchdog
        mainHandler.postDelayed(watchdog, inactivityTimeoutMs)
    }

    private fun cancelInactivityWatchdog() {
        pendingInactivityRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingInactivityRunnable = null
    }

    private fun playFeedbackTone(toneType: Int, durationMs: Int) {
        if (!soundFeedbackEnabled) return
        runCatching {
            val generator = ToneGenerator(AudioManager.STREAM_MUSIC, 34)
            generator.startTone(toneType, durationMs)
            mainHandler.postDelayed({ runCatching { generator.release() } }, durationMs.toLong() + 80L)
        }
    }

    private fun recreateSpeechRecognizer() {
        runCatching { speechRecognizer?.destroy() }
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context.applicationContext)
    }

    private fun cancelEchoGuard() {
        pendingEchoGuardRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingEchoGuardRunnable = null
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    fun release() {
        runOnMain {
            cancelEchoGuard()
            cancelInactivityWatchdog()
            continuousRetryEnabled = false
            pendingPostSpeechCallback = null
            runCatching { speechRecognizer?.destroy() }
            speechRecognizer = null
            tts?.shutdown()
            tts = null
            isTtsReady = false
            automationEngine?.abandonVoiceAudioFocus()
        }
    }

    private fun sanitizeTextForTts(raw: String): String =
        raw.replace("**", "")
            .replace("__", "")
            .replace("`", "")
            .replace("#", "")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun mapSpeechError(code: Int): String = when (code) {
        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error. Check if another app is holding the microphone."
        SpeechRecognizer.ERROR_CLIENT -> "Speech client cancelled."
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission not granted."
        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
            "Speech service network unavailable; try offline voice pack or text input."
        SpeechRecognizer.ERROR_NO_MATCH -> "No speech recognized. Speak clearly or type below."
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech recognizer is busy. Wait a moment."
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected before timeout."
        else -> "Speech recognition error ($code)."
    }

    companion object {
        private const val ECHO_GUARD_MS = 240L
        private const val MAX_SILENT_RETRIES = 2

        /**
         * Determines the best TTS locale tag for a spoken reply without breaking Hinglish pronunciation.
         * Devanagari text always uses hi-IN; Latin Hinglish/Indian English uses en-IN when auto-detect is ON.
         */
        fun resolveReplyLanguageTag(
            replyText: String,
            detectedHint: LanguageHint,
            preferredLanguageTag: String,
            autoDetectLanguage: Boolean
        ): String {
            if (!autoDetectLanguage) return preferredLanguageTag
            val hasDevanagari = replyText.any { it in '\u0900'..'\u097F' }
            return when {
                hasDevanagari -> "hi-IN"
                detectedHint == LanguageHint.HINDI -> "hi-IN"
                else -> "en-IN"
            }
        }
    }
}
