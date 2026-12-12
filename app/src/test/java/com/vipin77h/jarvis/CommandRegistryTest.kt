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
}
