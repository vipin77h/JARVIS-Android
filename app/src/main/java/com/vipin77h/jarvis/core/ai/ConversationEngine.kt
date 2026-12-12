package com.vipin77h.jarvis.core.ai

import com.vipin77h.jarvis.core.command.CommandExecutionResult
import com.vipin77h.jarvis.core.command.CommandMatch
import com.vipin77h.jarvis.core.command.CommandRegistry
import com.vipin77h.jarvis.core.command.JarvisIntentType
import com.vipin77h.jarvis.core.command.LanguageHint
import com.vipin77h.jarvis.core.database.entity.LiveConversationTurnEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

sealed interface LiveTurnProgress {
    data class StreamingText(val text: String) : LiveTurnProgress
    data class Finished(val result: ConversationTurnResult) : LiveTurnProgress
}

data class ConversationTurnResult(
    val userMessage: String,
    val replyText: String,
    val languageHint: LanguageHint,
    val providerLabel: String,
    val executedToolIntent: JarvisIntentType? = null,
    val isError: Boolean = false,
    val requiresCloudConsent: Boolean = false
)

/**
 * Coordinates natural multi-turn Live Conversation Mode:
 * 1. Routes explicit device actions/tools (reminders, app launches, notes, web search, navigation, exam radar) locally.
 * 2. Routes conversational queries, follow-ups, explanations, and topic shifts through Gemini with session context
 *    (only when explicit user Cloud AI consent is granted).
 * 3. Never fabricates mock AI responses when offline or unconsented.
 */
class ConversationEngine(
    private val commandRegistry: CommandRegistry,
    private val aiProvider: ConversationAiProvider
) {

    fun processLiveTurn(
        userInput: String,
        recentTurns: List<LiveConversationTurnEntity>,
        ownerName: String,
        preferredVoiceLanguage: String,
        cloudAiConsentGranted: Boolean,
        executeDeviceCommand: suspend (CommandMatch, String) -> CommandExecutionResult
    ): Flow<LiveTurnProgress> = flow {
        val cleanInput = userInput.trim()
        val langHint = commandRegistry.detectLanguageHint(cleanInput)
        if (cleanInput.isBlank()) {
            emit(
                LiveTurnProgress.Finished(
                    ConversationTurnResult(
                        userMessage = cleanInput,
                        replyText = "I didn't catch that. Please say that again.",
                        languageHint = langHint,
                        providerLabel = "LOCAL_VOICE",
                        isError = false
                    )
                )
            )
            return@flow
        }

        // Check if user requested a concrete Android / local memory tool action mid-conversation
        val commandMatch = commandRegistry.recognize(cleanInput)
        val shouldExecuteLocally = shouldRouteToLocalTool(commandMatch, cleanInput)

        if (shouldExecuteLocally) {
            val execResult = executeDeviceCommand(commandMatch, cleanInput)
            emit(
                LiveTurnProgress.Finished(
                    ConversationTurnResult(
                        userMessage = cleanInput,
                        replyText = execResult.replyText,
                        languageHint = execResult.languageHint,
                        providerLabel = "LOCAL_TOOL:${execResult.intent.name}",
                        executedToolIntent = execResult.intent,
                        isError = false
                    )
                )
            )
            return@flow
        }

        if (!cloudAiConsentGranted) {
            val consentMsg = if (langHint == LanguageHint.HINGLISH || langHint == LanguageHint.HINDI) {
                "Cloud Gemini AI abhi paused hai. Natural conversation ke liye Cloud AI consent switch ON karein, ya mujhe offline device commands dein jaise reminder lagana, Chrome search, ya app kholna."
            } else {
                "Cloud Gemini AI is currently off. Enable Cloud AI consent above for natural open-ended conversation, or ask me offline device actions like reminders, notes, navigation, or web search."
            }
            emit(
                LiveTurnProgress.Finished(
                    ConversationTurnResult(
                        userMessage = cleanInput,
                        replyText = consentMsg,
                        languageHint = langHint,
                        providerLabel = "CONSENT_REQUIRED",
                        isError = false,
                        requiresCloudConsent = true
                    )
                )
            )
            return@flow
        }

        val historyMessages = buildHistoryWindow(recentTurns)
        val systemPrompt = buildSystemPrompt(ownerName, preferredVoiceLanguage, langHint)

        var completedText: String? = null
        var completedProvider = aiProvider.providerName
        var errorMessage: String? = null

        aiProvider.streamConversationReply(
            systemPrompt = systemPrompt,
            history = historyMessages,
            userMessage = cleanInput
        ).collect { event ->
            when (event) {
                is ConversationStreamEvent.Delta -> {
                    emit(LiveTurnProgress.StreamingText(event.accumulatedText))
                }
                is ConversationStreamEvent.Completed -> {
                    completedText = event.fullText
                    completedProvider = event.providerLabel
                }
                is ConversationStreamEvent.Error -> {
                    errorMessage = event.userMessage
                    completedProvider = event.providerLabel
                }
            }
        }

        val err = errorMessage
        if (err != null) {
            emit(
                LiveTurnProgress.Finished(
                    ConversationTurnResult(
                        userMessage = cleanInput,
                        replyText = err,
                        languageHint = langHint,
                        providerLabel = completedProvider,
                        isError = true
                    )
                )
            )
        } else {
            emit(
                LiveTurnProgress.Finished(
                    ConversationTurnResult(
                        userMessage = cleanInput,
                        replyText = completedText.orEmpty().ifBlank { "I didn't receive a response. Please try again." },
                        languageHint = langHint,
                        providerLabel = completedProvider,
                        isError = completedText.isNullOrBlank()
                    )
                )
            )
        }
    }

    private fun shouldRouteToLocalTool(match: CommandMatch, rawInput: String): Boolean {
        if (match.intent == JarvisIntentType.UNKNOWN || match.intent == JarvisIntentType.AMBIGUOUS_CLARIFICATION) {
            return false
        }
        val lower = rawInput.lowercase()
        // If user is asking an explanatory question about an exam ("explain NABARD Grade A syllabus" or "how to prepare for IBPS AFO"),
        // let Gemini answer conversationally instead of dumping raw local database lines!
        val isExplanatoryQuestion = match.intent == JarvisIntentType.CCSHAU_UPDATES &&
            listOf("explain", "syllabus", "strategy", "how to", "tips", "kya hota", "kaise", "prepare", "tell me about", "what is")
                .any { it in lower }
        if (isExplanatoryQuestion) return false

        return match.confidence >= 0.85f
    }

    private fun buildHistoryWindow(recentTurns: List<LiveConversationTurnEntity>): List<ConversationTurnMessage> {
        val window = recentTurns.takeLast(MAX_CONTEXT_TURNS)
        val result = mutableListOf<ConversationTurnMessage>()
        window.forEach { turn ->
            if (turn.userMessage.isNotBlank()) {
                result.add(ConversationTurnMessage(role = "user", text = turn.userMessage))
            }
            if (turn.aiResponse.isNotBlank()) {
                result.add(ConversationTurnMessage(role = "model", text = turn.aiResponse))
            }
        }
        return result
    }

    private fun buildSystemPrompt(
        ownerName: String,
        preferredVoiceLanguage: String,
        latestLang: LanguageHint
    ): String {
        val langInstruction = when {
            latestLang == LanguageHint.HINDI || preferredVoiceLanguage == "hi-IN" ->
                "Reply in warm, natural Hindi or easy Hinglish suitable for voice playback."
            latestLang == LanguageHint.HINGLISH ->
                "Reply naturally in Hinglish or clear Indian English matching the user's tone."
            else ->
                "Reply in clear, concise, natural Indian English suitable for spoken TTS."
        }
        return "You are JARVIS, a personal voice AI companion for $ownerName (a B.Sc. Hons. Agriculture student at CCSHAU Kaul, Haryana). " +
            "$langInstruction " +
            "Maintain context across turns, handle topic switches smoothly, keep answers spoken-friendly (usually 2 to 4 crisp sentences unless detailed steps are requested), and avoid markdown symbols like asterisks or hash headings that sound awkward when read aloud by Android TextToSpeech."
    }

    companion object {
        private const val MAX_CONTEXT_TURNS = 10
    }
}
