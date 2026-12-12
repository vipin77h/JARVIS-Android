package com.vipin77h.jarvis

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.vipin77h.jarvis.core.data.BackupManager
import com.vipin77h.jarvis.core.data.JarvisRepository
import com.vipin77h.jarvis.core.database.JarvisDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class JarvisDatabaseAndUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `room persistence and backup roundtrip preserve user records`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, JarvisDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        val repo = JarvisRepository(db)
        repo.ensureDefaultsSeeded()
        repo.saveNote("Soil Lab", "pH meter calibration steps", "ACADEMIC")
        repo.saveTask("Revise Agronomy", priority = "HIGH")
        repo.saveReminder("Submit CCSHAU form", System.currentTimeMillis() + 3600_000L)

        val backup = BackupManager(repo)
        val json = backup.exportToJson()
        repo.clearAllUserData()
        assertEquals(0, repo.activeNotes.first().size)

        val restoreResult = backup.importFromJson(json)
        assertTrue(restoreResult.isSuccess)
        assertEquals(1, repo.activeNotes.first().size)
        assertEquals(1, repo.tasks.first().size)
        assertEquals(1, repo.reminders.first().size)
        db.close()
    }

    @Test
    fun `dashboard renders and navigation switches across tabs cleanly`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("jarvis_orb_button").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_assistant").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("assistant_screen").assertIsDisplayed()

        composeRule.onNodeWithTag("assistant_command_input").performTextInput("What time is it?")
        composeRule.onNodeWithTag("assistant_send_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_notifications").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("notifications_screen").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_opportunities").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("opportunities_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("exam_radar_search_input").assertIsDisplayed()
        composeRule.onNodeWithTag("radar_tab_portals").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("radar_tab_all-india_exams").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_memory").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("memory_screen").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("switch_auto_detect_language").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_screen").performScrollToNode(hasTestTag("test_voice_button"))
        composeRule.onNodeWithTag("test_voice_button").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_screen").performScrollToNode(hasTestTag("switch_wake_word"))
        composeRule.onNodeWithTag("switch_wake_word").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_screen").performScrollToNode(hasTestTag("switch_cloud_ai_consent"))
        composeRule.onNodeWithTag("switch_cloud_ai_consent").assertIsDisplayed()

        // Verify Mode B Live Conversation HUD renders cleanly
        composeRule.onNodeWithTag("nav_assistant").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mode_live_chip").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("live_conversation_hud").assertIsDisplayed()
        composeRule.onNodeWithTag("live_conversation_list").performScrollToNode(hasTestTag("live_start_call_button"))
        composeRule.onNodeWithTag("live_start_call_button").assertIsDisplayed()
    }

    @Test
    fun `live conversation sessions save, search, delete, and filter OTP secrets`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, JarvisDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        val repo = JarvisRepository(db)
        repo.saveLiveTurn(
            conversationId = "session-1",
            conversationTitle = "Agronomy Revision",
            userMessage = "What is conservation agriculture?",
            aiResponse = "Minimum soil disturbance, crop residue cover, and crop rotation.",
            language = "ENGLISH",
            providerLabel = "gemini-4-hydrogen"
        )
        // Sensitive OTP message must never be saved
        val skippedId = repo.saveLiveTurn(
            conversationId = "session-1",
            conversationTitle = "Agronomy Revision",
            userMessage = "My bank OTP is 482910",
            aiResponse = "Noted",
            language = "ENGLISH",
            providerLabel = "LOCAL"
        )
        assertEquals(null, skippedId)

        val turns = repo.getLiveTurnsSnapshot("session-1")
        assertEquals(1, turns.size)

        val search = repo.searchLiveConversationHistory("conservation")
        assertEquals(1, search.size)

        repo.deleteConversationSession("session-1")
        assertEquals(0, repo.conversationSessions.first().size)
        db.close()
    }
}
