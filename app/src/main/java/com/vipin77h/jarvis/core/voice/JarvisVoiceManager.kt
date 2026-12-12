package com.vipin77h.jarvis.core.voice

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

enum class AssistantVoiceStatus {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING
}

class JarvisVoiceManager(private val context: Context) {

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

    private var tts: TextToSpeech? = null
    private var isTtsReady = false
    private var speechRecognizer: SpeechRecognizer? = null
    private var listenStartAt: Long = 0L
    private var onFinalResultCallback: ((String) -> Unit)? = null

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
                applyTtsLanguage(languageTag)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _status.value = AssistantVoiceStatus.SPEAKING
                    }

                    override fun onDone(utteranceId: String?) {
                        if (_status.value == AssistantVoiceStatus.SPEAKING) {
                            _status.value = AssistantVoiceStatus.IDLE
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        if (_status.value == AssistantVoiceStatus.SPEAKING) {
                            _status.value = AssistantVoiceStatus.IDLE
                        }
                    }
                })
            }
        }
    }

    fun applyTtsLanguage(languageTag: String) {
        val locale = Locale.forLanguageTag(languageTag)
        val result = tts?.setLanguage(locale)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts?.setLanguage(Locale("en", "IN"))
        }
    }

    fun speak(text: String, languageTag: String = "en-IN") {
        if (text.isBlank()) return
        if (!isTtsReady) {
            initializeTts(languageTag)
            return
        }
        applyTtsLanguage(languageTag)
        _status.value = AssistantVoiceStatus.SPEAKING
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
    }

    fun stopSpeaking() {
        tts?.stop()
        if (_status.value == AssistantVoiceStatus.SPEAKING) {
            _status.value = AssistantVoiceStatus.IDLE
        }
    }

    fun setThinking() {
        _status.value = AssistantVoiceStatus.THINKING
    }

    fun setIdle() {
        _status.value = AssistantVoiceStatus.IDLE
        _amplitudeLevel.value = 0f
    }

    fun startListening(
        languageTag: String = "en-IN",
        onResult: (String) -> Unit
    ) {
        _lastError.value = null
        if (!hasRecordAudioPermission) {
            _lastError.value = "Microphone permission is required for voice commands."
            _status.value = AssistantVoiceStatus.IDLE
            return
        }
        if (!isSpeechRecognitionAvailable) {
            _lastError.value = "On-device speech recognition service is unavailable on this device."
            _status.value = AssistantVoiceStatus.IDLE
            return
        }

        stopSpeaking()
        onFinalResultCallback = onResult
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
                _status.value = AssistantVoiceStatus.LISTENING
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
                _status.value = AssistantVoiceStatus.IDLE
                _lastError.value = mapSpeechError(error)
            }

            override fun onResults(results: Bundle?) {
                _amplitudeLevel.value = 0f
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
                    _partialTranscript.value = partial
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }

        runCatching {
            _status.value = AssistantVoiceStatus.LISTENING
            speechRecognizer?.startListening(intent)
        }.onFailure { err ->
            _status.value = AssistantVoiceStatus.IDLE
            _lastError.value = err.localizedMessage ?: "Failed to start speech recognizer."
        }
    }

    fun stopListening() {
        runCatching { speechRecognizer?.stopListening() }
        _amplitudeLevel.value = 0f
        if (_status.value == AssistantVoiceStatus.LISTENING) {
            _status.value = AssistantVoiceStatus.IDLE
        }
    }

    fun release() {
        runCatching { speechRecognizer?.destroy() }
        speechRecognizer = null
        tts?.shutdown()
        tts = null
        isTtsReady = false
    }

    private fun mapSpeechError(code: Int): String = when (code) {
        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error."
        SpeechRecognizer.ERROR_CLIENT -> "Speech client cancelled."
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission not granted."
        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
            "Speech service network unavailable; try offline voice pack or text input."
        SpeechRecognizer.ERROR_NO_MATCH -> "No speech recognized. Please speak clearly or type your command."
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech recognizer is busy. Wait a moment."
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected before timeout."
        else -> "Speech recognition error ($code)."
    }
}
