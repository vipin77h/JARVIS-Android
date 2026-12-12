package com.vipin77h.jarvis.core.ai

import kotlinx.coroutines.flow.Flow

data class ConversationTurnMessage(
    val role: String, // "user" or "model"
    val text: String
)

sealed interface ConversationStreamEvent {
    data class Delta(val accumulatedText: String) : ConversationStreamEvent
    data class Completed(val fullText: String, val providerLabel: String) : ConversationStreamEvent
    data class Error(val userMessage: String, val providerLabel: String) : ConversationStreamEvent
}

interface ConversationAiProvider {
    val providerName: String
    val isAvailableOnBuild: Boolean

    fun streamConversationReply(
        systemPrompt: String,
        history: List<ConversationTurnMessage>,
        userMessage: String
    ): Flow<ConversationStreamEvent>
}
