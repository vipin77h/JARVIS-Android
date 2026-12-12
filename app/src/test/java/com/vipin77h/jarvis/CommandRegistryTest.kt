package com.vipin77h.jarvis

import com.vipin77h.jarvis.core.command.CommandRegistry
import com.vipin77h.jarvis.core.command.JarvisIntentType
import com.vipin77h.jarvis.core.command.LanguageHint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CommandRegistryTest {

    private val registry = CommandRegistry()

    @Test
    fun `recognizes Hinglish app launch command`() {
        val match = registry.recognize("Jarvis, WhatsApp kholo")
        assertEquals(JarvisIntentType.OPEN_APP, match.intent)
        assertEquals(LanguageHint.HINGLISH, match.languageHint)
        assertTrue(match.parameters["appName"].orEmpty().contains("WhatsApp", ignoreCase = true))
        assertTrue(match.confidence >= 0.85f)
    }

    @Test
    fun `recognizes Chrome open karo command`() {
        val match = registry.recognize("Jarvis, Chrome open karo")
        assertEquals(JarvisIntentType.OPEN_APP, match.intent)
        assertEquals("Chrome", match.parameters["appName"])
    }

    @Test
    fun `recognizes Hinglish exam reminder command`() {
        val match = registry.recognize("Jarvis, kal mujhe exam ki yaad dilana")
        assertEquals(JarvisIntentType.CREATE_REMINDER, match.intent)
        assertTrue(match.parameters["title"].orEmpty().contains("exam", ignoreCase = true))
        assertNotNull(match.parameters["triggerAt"]?.toLongOrNull())
    }

    @Test
    fun `recognizes CCSHAU academic updates command`() {
        val match = registry.recognize("Jarvis, CCSHAU ki latest updates batao")
        assertEquals(JarvisIntentType.CCSHAU_UPDATES, match.intent)
    }

    @Test
    fun `recognizes multi-step internship planner command`() {
        val match = registry.recognize("Find an agriculture internship and remind me before the deadline")
        assertEquals(JarvisIntentType.OPPORTUNITY_PLANNER, match.intent)
    }

    @Test
    fun `recognizes WhatsApp draft preparation safely`() {
        val match = registry.recognize("Send Papa a message that I will reach home tomorrow")
        assertEquals(JarvisIntentType.PREPARE_WHATSAPP, match.intent)
        assertEquals("Papa", match.parameters["recipient"])
        assertTrue(match.parameters["body"].orEmpty().contains("reach home tomorrow"))
    }

    @Test
    fun `recognizes note saving command`() {
        val match = registry.recognize("Remember my practical examination next week")
        assertEquals(JarvisIntentType.SAVE_NOTE, match.intent)
        assertTrue(match.parameters["content"].orEmpty().contains("practical examination"))
    }

    @Test
    fun `asks clarification when app name is missing`() {
        val match = registry.recognize("Jarvis open karo")
        assertEquals(JarvisIntentType.AMBIGUOUS_CLARIFICATION, match.intent)
        assertNotNull(match.clarificationQuestion)
    }

    @Test
    fun `parses alarm time properly`() {
        val match = registry.recognize("Set alarm for 6:30 am")
        assertEquals(JarvisIntentType.SET_ALARM, match.intent)
        assertEquals("6", match.parameters["hour"])
        assertEquals("30", match.parameters["minute"])
    }

    @Test
    fun `recognizes all-india agriculture exam queries`() {
        val nabard = registry.recognize("Check NABARD and IBPS AFO eligibility")
        assertEquals(JarvisIntentType.CCSHAU_UPDATES, nabard.intent)
        val ado = registry.recognize("Show All-India B.Sc. Agriculture ADO exams")
        assertEquals(JarvisIntentType.CCSHAU_UPDATES, ado.intent)
    }

    @Test
    fun `parses evening study reminder cleanly`() {
        val match = registry.recognize("Remind me to study at 7 PM")
        assertEquals(JarvisIntentType.CREATE_REMINDER, match.intent)
        assertTrue(match.parameters["title"].orEmpty().contains("study", ignoreCase = true))
        val triggerAt = match.parameters["triggerAt"]!!.toLong()
        val cal = java.util.Calendar.getInstance().apply { timeInMillis = triggerAt }
        assertEquals(19, cal.get(java.util.Calendar.HOUR_OF_DAY))
        assertEquals(0, cal.get(java.util.Calendar.MINUTE))
    }

    @Test
    fun `recognizes multi-step open Chrome and search command`() {
        val match = registry.recognize("Open Chrome and search for today's agriculture job opportunities")
        assertEquals(JarvisIntentType.COMPOUND_MULTI_STEP, match.intent)
        assertEquals(1, match.subSteps.size)
        val step = match.subSteps.first()
        assertEquals(JarvisIntentType.WEB_SEARCH, step.intent)
        assertEquals("true", step.parameters["preferChrome"])
        assertTrue(step.parameters["query"].orEmpty().contains("agriculture job opportunities"))
    }

    @Test
    fun `recognizes today tasks and college notes queries`() {
        val todo = registry.recognize("What do I have to do today?")
        assertEquals(JarvisIntentType.LIST_PENDING_TASKS, todo.intent)

        val notes = registry.recognize("Open my college notes")
        assertEquals(JarvisIntentType.SEARCH_MEMORY, notes.intent)
        assertTrue(notes.parameters["query"].orEmpty().contains("college", ignoreCase = true))
    }

    @Test
    fun `recognizes navigation, show alarms, and unsupported hardware toggles honestly`() {
        val nav = registry.recognize("Navigate to CCSHAU Hisar")
        assertEquals(JarvisIntentType.LAUNCH_NAVIGATION, nav.intent)
        assertEquals("CCSHAU Hisar", nav.parameters["destination"])

        val alarms = registry.recognize("Show my alarms")
        assertEquals(JarvisIntentType.SHOW_ALARMS, alarms.intent)

        val unsupported = registry.recognize("Turn off Wi-Fi")
        assertEquals(JarvisIntentType.UNSUPPORTED_ACTION, unsupported.intent)
        assertEquals("WIFI", unsupported.parameters["suggestedSettings"])
    }
}
