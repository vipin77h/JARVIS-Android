package com.vipin77h.jarvis.core.ai

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import com.vipin77h.jarvis.core.command.OptionalCloudAiEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

class FirebaseGeminiConversationProvider(
    private val context: Context
) : ConversationAiProvider, OptionalCloudAiEngine {

    override val providerName: String = "GEMINI_FIREBASE_AI"

    override val isAvailableOnBuild: Boolean
        get() = runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)

    override val isConfigured: Boolean
        get() = isAvailableOnBuild

    override val statusLabel: String
        get() = if (isAvailableOnBuild) {
            "Firebase AI Logic Ready (gemini-4-hydrogen + gemini-3.5-flash-lite failover)"
        } else {
            "Firebase Config Missing (Offline Command Engine Active)"
        }

    private fun buildModel(
        modelName: String,
        level: ThinkingLevel,
        systemPromptText: String
    ): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                temperature = 0.7f
                maxOutputTokens = 1024
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content { text(systemPromptText) }
        )

    private val defaultPrimaryModel: GenerativeModel by lazy {
        buildModel(
            modelName = PRIMARY_MODEL,
            level = ThinkingLevel.LOW,
            systemPromptText = DEFAULT_SYSTEM_PROMPT
        )
    }

    private val defaultFallbackModel: GenerativeModel by lazy {
        buildModel(
            modelName = FALLBACK_MODEL,
            level = ThinkingLevel.MINIMAL,
            systemPromptText = DEFAULT_SYSTEM_PROMPT
        )
    }

    override suspend fun assist(prompt: String): Result<String> {
        if (!isNetworkConnected()) {
            return Result.failure(IllegalStateException("Device is offline. Cloud Gemini requires internet."))
        }
        return try {
            val reply = runWithFallback(defaultPrimaryModel, defaultFallbackModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    chunk.text?.let { buffer.append(it) }
                }
                buffer.toString().trim()
            }
            if (reply.isBlank()) {
                Result.failure(IllegalStateException("Gemini returned an empty response."))
            } else {
                Result.success(reply)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Cloud AI assist failed", e)
            Result.failure(IllegalStateException(mapFriendlyError(e)))
        }
    }

    override fun streamConversationReply(
        systemPrompt: String,
        history: List<ConversationTurnMessage>,
        userMessage: String
    ): Flow<ConversationStreamEvent> = flow {
        if (!isAvailableOnBuild) {
            emit(
                ConversationStreamEvent.Error(
                    userMessage = "Firebase AI Logic is not configured in this build. Device commands and local tools remain active offline.",
                    providerLabel = "OFFLINE_UNAVAILABLE"
                )
            )
            return@flow
        }
        if (!isNetworkConnected()) {
            emit(
                ConversationStreamEvent.Error(
                    userMessage = "You appear to be offline. Live Cloud Gemini needs an internet connection, though offline device commands still work.",
                    providerLabel = "OFFLINE"
                )
            )
            return@flow
        }

        val chatHistory: List<Content> = history.map { turn ->
            val role = if (turn.role.equals("model", ignoreCase = true) || turn.role.equals("jarvis", ignoreCase = true)) {
                "model"
            } else {
                "user"
            }
            content(role) { text(turn.text) }
        }

        val primary = if (systemPrompt == DEFAULT_SYSTEM_PROMPT) {
            defaultPrimaryModel
        } else {
            buildModel(PRIMARY_MODEL, ThinkingLevel.LOW, systemPrompt)
        }
        val fallback = if (systemPrompt == DEFAULT_SYSTEM_PROMPT) {
            defaultFallbackModel
        } else {
            buildModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, systemPrompt)
        }

        try {
            var usedModel = PRIMARY_MODEL
            val fullText = try {
                withTimeout(PRIMARY_TIMEOUT_MS) {
                    streamChatAttempt(primary, chatHistory, userMessage) { accumulated ->
                        emit(ConversationStreamEvent.Delta(accumulated))
                    }
                }
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                Log.w(TAG, "Primary Gemini model timed out; failing over to $FALLBACK_MODEL", e)
                usedModel = FALLBACK_MODEL
                withTimeout(FALLBACK_TIMEOUT_MS) {
                    streamChatAttempt(fallback, chatHistory, userMessage) { accumulated ->
                        emit(ConversationStreamEvent.Delta(accumulated))
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!isTransientAiFailure(e)) {
                    throw e
                }
                Log.w(TAG, "Primary Gemini model hit transient failure; failing over to $FALLBACK_MODEL", e)
                usedModel = FALLBACK_MODEL
                withTimeout(FALLBACK_TIMEOUT_MS) {
                    streamChatAttempt(fallback, chatHistory, userMessage) { accumulated ->
                        emit(ConversationStreamEvent.Delta(accumulated))
                    }
                }
            }

            if (fullText.isBlank()) {
                emit(
                    ConversationStreamEvent.Error(
                        userMessage = "Gemini returned an empty response. Please repeat your question.",
                        providerLabel = usedModel
                    )
                )
            } else {
                emit(ConversationStreamEvent.Completed(fullText = fullText, providerLabel = usedModel))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Conversation generation timed out across both primary and fallback models", e)
            emit(
                ConversationStreamEvent.Error(
                    userMessage = "Cloud AI timed out while waiting for a response. Check your connection and try again.",
                    providerLabel = "TIMEOUT"
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Conversation generation failed", e)
            emit(
                ConversationStreamEvent.Error(
                    userMessage = mapFriendlyError(e),
                    providerLabel = "ERROR"
                )
            )
        }
    }

    private suspend fun streamChatAttempt(
        model: GenerativeModel,
        history: List<Content>,
        userMessage: String,
        onAccumulated: suspend (String) -> Unit
    ): String {
        val chat = model.startChat(history = history)
        val buffer = StringBuilder()
        chat.sendMessageStream(userMessage).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                buffer.append(delta)
                onAccumulated(buffer.toString())
            }
        }
        return buffer.toString().trim()
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private fun mapFriendlyError(e: Exception): String {
        val raw = e.localizedMessage.orEmpty()
        val lower = raw.lowercase()
        return when {
            "app check" in lower || "403" in lower ->
                "App Check verification failed (HTTP 403). Ensure debug token or Play/reCAPTCHA attestation is valid."
            "quota" in lower || "429" in lower || e is QuotaExceededException ->
                "Free-tier Gemini quota temporarily reached (429). Please wait a moment or use offline device commands."
            "network" in lower || "unable to resolve" in lower || "timeout" in lower ->
                "Network error reaching Gemini. Check your mobile data or Wi-Fi connection."
            else -> raw.ifBlank { "Unable to complete Cloud AI request right now." }
        }
    }

    private fun isNetworkConnected(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    companion object {
        private const val TAG = "JarvisGeminiProvider"
        const val PRIMARY_MODEL = "gemini-4-hydrogen"
        const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L
        private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
            "unavailable",
            "overloaded",
            "high demand",
            "resource exhausted",
            "resource_exhausted",
            "quota",
            "rate limit",
            "too many requests",
            "deadline exceeded"
        )

        const val DEFAULT_SYSTEM_PROMPT =
            "You are JARVIS, a natural, calm, voice-first personal AI assistant for Vipin (a B.Sc. Hons. Agriculture student at CCSHAU Kaul, Haryana). " +
                "Keep spoken answers concise, clear, conversational, and easy to listen to aloud (avoid heavy markdown formatting or bullet walls unless asked). " +
                "Respond naturally in the user's language (English, Hindi, or Hinglish), remember conversation context, handle topic changes smoothly, ask helpful brief follow-up questions when natural, and stay honest if you do not know something."
    }
}
