package com.vipin77h.jarvis

import com.vipin77h.jarvis.core.ai.ConversationAiProvider
import com.vipin77h.jarvis.core.ai.ConversationEngine
import com.vipin77h.jarvis.core.ai.ConversationStreamEvent
import com.vipin77h.jarvis.core.ai.ConversationTurnMessage
import com.vipin77h.jarvis.core.ai.LiveTurnProgress
import com.vipin77h.jarvis.core.command.CommandExecutionResult
import com.vipin77h.jarvis.core.command.CommandRegistry
import com.vipin77h.jarvis.core.command.JarvisIntentType
import com.vipin77h.jarvis.core.command.LanguageHint
import com.vipin77h.jarvis.core.database.entity.LiveConversationTurnEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConversationEngineTest {

    private class FakeConversationAiProvider(
        private val shouldFailWith: String? = null
    ) : ConversationAiProvider {
        override val providerName: String = "FAKE_GEMINI"
        override val isAvailableOnBuild: Boolean = true
        var lastSystemPrompt: String = ""
        var lastHistory: List<ConversationTurnMessage> = emptyList()
        var callCount: Int = 0

        override fun streamConversationReply(
            systemPrompt: String,
            history: List<ConversationTurnMessage>,
            userMessage: String
        ): Flow<ConversationStreamEvent> = flow {
            callCount++
            lastSystemPrompt = systemPrompt
            lastHistory = history
            if (shouldFailWith != null) {
                emit(ConversationStreamEvent.Error(shouldFailWith, "ERROR"))
                return@flow
            }
            emit(ConversationStreamEvent.Delta("Sure, "))
            val contextHint = history.lastOrNull()?.text ?: "no prior turn"
            emit(
                ConversationStreamEvent.Completed(
                    fullText = "Sure, answering \"$userMessage\" with context ($contextHint).",
                    providerLabel = "gemini-4-hydrogen"
                )
            )
        }
    }

    @Test
    fun `blocks cloud call until user grants explicit consent`() = runBlocking {
        val provider = FakeConversationAiProvider()
        val engine = ConversationEngine(CommandRegistry(), provider)

        val events = engine.processLiveTurn(
            userInput = "Tell me how to improve wheat yield in Haryana",
            recentTurns = emptyList(),
            ownerName = "Vipin",
            preferredVoiceLanguage = "en-IN",
            cloudAiConsentGranted = false,
            executeDeviceCommand = { _, _ -> error("Should not run tool") }
        ).toList()

        val finished = events.last() as LiveTurnProgress.Finished
        assertEquals(0, provider.callCount)
        assertTrue(finished.result.requiresCloudConsent)
        assertFalse(finished.result.isError)
    }

    @Test
    fun `preserves multi-turn conversation history across follow-ups and topic changes`() = runBlocking {
        val provider = FakeConversationAiProvider()
        val engine = ConversationEngine(CommandRegistry(), provider)
        val priorTurns = listOf(
            LiveConversationTurnEntity(
                conversationId = "s1",
                conversationTitle = "Agronomy",
                userMessage = "What is zero tillage in wheat?",
                aiResponse = "Zero tillage sows wheat directly into rice residue without ploughing.",
                language = "ENGLISH"
            )
        )

        val events = engine.processLiveTurn(
            userInput = "And how does it affect soil moisture?",
            recentTurns = priorTurns,
            ownerName = "Vipin",
            preferredVoiceLanguage = "en-IN",
            cloudAiConsentGranted = true,
            executeDeviceCommand = { _, _ -> error("Should not run tool") }
        ).toList()

        assertTrue(events.any { it is LiveTurnProgress.StreamingText })
        val finished = events.last() as LiveTurnProgress.Finished
        assertEquals(1, provider.callCount)
        assertEquals(2, provider.lastHistory.size)
        assertEquals("user", provider.lastHistory[0].role)
        assertEquals("model", provider.lastHistory[1].role)
        assertTrue(finished.result.replyText.contains("Zero tillage"))
        assertEquals("gemini-4-hydrogen", finished.result.providerLabel)
    }

    @Test
    fun `executes local device tool mid-conversation without calling cloud AI`() = runBlocking {
        val provider = FakeConversationAiProvider()
        val engine = ConversationEngine(CommandRegistry(), provider)
        var toolExecuted: JarvisIntentType? = null

        val events = engine.processLiveTurn(
            userInput = "Remind me to study at 7 PM",
            recentTurns = emptyList(),
            ownerName = "Vipin",
            preferredVoiceLanguage = "en-IN",
            cloudAiConsentGranted = true,
            executeDeviceCommand = { match, _ ->
                toolExecuted = match.intent
                CommandExecutionResult(
                    replyText = "Reminder set for 07:00 PM: study.",
                    intent = match.intent,
                    confidence = match.confidence,
                    languageHint = LanguageHint.ENGLISH
                )
            }
        ).toList()

        val finished = events.last() as LiveTurnProgress.Finished
        assertEquals(0, provider.callCount)
        assertEquals(JarvisIntentType.CREATE_REMINDER, toolExecuted)
        assertEquals(JarvisIntentType.CREATE_REMINDER, finished.result.executedToolIntent)
        assertTrue(finished.result.replyText.contains("07:00 PM"))
    }

    @Test
    fun `routes explanatory exam question to Gemini while keeping direct notice check local`() = runBlocking {
        val provider = FakeConversationAiProvider()
        val engine = ConversationEngine(CommandRegistry(), provider)

        val events = engine.processLiveTurn(
            userInput = "Explain NABARD Grade A exam strategy for B.Sc. Agriculture",
            recentTurns = emptyList(),
            ownerName = "Vipin",
            preferredVoiceLanguage = "en-IN",
            cloudAiConsentGranted = true,
            executeDeviceCommand = { _, _ -> error("Should route explanatory question to AI") }
        ).toList()

        val finished = events.last() as LiveTurnProgress.Finished
        assertEquals(1, provider.callCount)
        assertFalse(finished.result.isError)
    }

    @Test
    fun `surfaces real cloud error transparently instead of faking a response`() = runBlocking {
        val provider = FakeConversationAiProvider(shouldFailWith = "Free-tier Gemini quota temporarily reached (429).")
        val engine = ConversationEngine(CommandRegistry(), provider)

        val events = engine.processLiveTurn(
            userInput = "Hello JARVIS, how are you?",
            recentTurns = emptyList(),
            ownerName = "Vipin",
            preferredVoiceLanguage = "en-IN",
            cloudAiConsentGranted = true,
            executeDeviceCommand = { _, _ -> error("Should not run tool") }
        ).toList()

        val finished = events.last() as LiveTurnProgress.Finished
        assertTrue(finished.result.isError)
        assertTrue(finished.result.replyText.contains("429"))
    }
}
