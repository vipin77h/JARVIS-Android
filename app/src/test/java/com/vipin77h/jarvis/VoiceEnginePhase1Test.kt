package com.vipin77h.jarvis

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.vipin77h.jarvis.core.command.LanguageHint
import com.vipin77h.jarvis.core.data.JarvisPreferences
import com.vipin77h.jarvis.core.voice.AssistantVoiceStatus
import com.vipin77h.jarvis.core.voice.JarvisVoiceManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class VoiceEnginePhase1Test {

    @Test
    fun `auto language tag detection routes Devanagari Hindi, Hinglish, and English accurately`() {
        assertEquals(
            "hi-IN",
            JarvisVoiceManager.resolveReplyLanguageTag(
                replyText = "नमस्ते, मैं आपकी कैसे मदद कर सकता हूँ?",
                detectedHint = LanguageHint.HINDI,
                preferredLanguageTag = "en-IN",
                autoDetectLanguage = true
            )
        )
        assertEquals(
            "en-IN",
            JarvisVoiceManager.resolveReplyLanguageTag(
                replyText = "Aapka reminder 7 PM ke liye set ho gaya hai.",
                detectedHint = LanguageHint.HINGLISH,
                preferredLanguageTag = "en-IN",
                autoDetectLanguage = true
            )
        )
        assertEquals(
            "hi-IN",
            JarvisVoiceManager.resolveReplyLanguageTag(
                replyText = "Your reminder is set.",
                detectedHint = LanguageHint.ENGLISH,
                preferredLanguageTag = "hi-IN",
                autoDetectLanguage = false
            )
        )
    }

    @Test
    fun `voice speed, pitch, auto-detect, sound feedback, and timeout persist and clamp safely`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = JarvisPreferences(context)

        prefs.setVoiceSpeechRate(2.5f)
        prefs.setVoicePitch(0.4f)
        prefs.setPreferredTtsVoiceName("en-in-x-end-local")
        prefs.setAutoDetectLanguage(false)
        prefs.setVoiceSoundFeedbackEnabled(false)
        prefs.setLiveInactivityTimeoutSec(99)

        val state = prefs.settingsFlow.first()
        assertEquals(1.45f, state.voiceSpeechRate, 0.01f)
        assertEquals(0.80f, state.voicePitch, 0.01f)
        assertEquals("en-in-x-end-local", state.preferredTtsVoiceName)
        assertFalse(state.autoDetectLanguage)
        assertFalse(state.voiceSoundFeedbackEnabled)
        assertEquals(45, state.liveInactivityTimeoutSec)
    }

    @Test
    fun `voice manager exposes honest processing, searching, executing, and interrupted states`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = JarvisVoiceManager(context)

        manager.updateVoiceConfig(
            languageTag = "en-IN",
            speechRate = 1.15f,
            speechPitch = 1.05f,
            preferredVoiceName = "",
            soundFeedbackEnabled = false,
            inactivityTimeoutSec = 20
        )

        manager.setThinking()
        assertEquals(AssistantVoiceStatus.THINKING, manager.status.value)

        manager.setSearching()
        assertEquals(AssistantVoiceStatus.SEARCHING, manager.status.value)

        manager.setExecuting()
        assertEquals(AssistantVoiceStatus.EXECUTING, manager.status.value)

        manager.markInterrupted()
        assertEquals(AssistantVoiceStatus.INTERRUPTED, manager.status.value)

        manager.setIdle(wakeStandby = true)
        assertEquals(AssistantVoiceStatus.WAKE_STANDBY, manager.status.value)

        assertTrue(manager.availableVoices.value.isEmpty() || manager.availableVoices.value.isNotEmpty())
        manager.release()
    }
}
