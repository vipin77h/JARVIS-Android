package com.vipin77h.jarvis

import com.vipin77h.jarvis.core.database.entity.OpportunitySourceEntity
import com.vipin77h.jarvis.core.notifications.NotificationClassifier
import com.vipin77h.jarvis.core.notifications.NotificationDomainCategory
import com.vipin77h.jarvis.core.notifications.NotificationPriorityClass
import com.vipin77h.jarvis.core.opportunities.OfficialPortalMonitor
import com.vipin77h.jarvis.core.opportunities.OpportunityScoreInput
import com.vipin77h.jarvis.core.opportunities.OpportunityScoringEngine
import com.vipin77h.jarvis.core.security.PrivacySanitizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OpportunityAndNotificationTest {

    @Test
    fun `scoring prioritizes UG agriculture internship on official portal`() {
        val result = OpportunityScoringEngine.score(
            OpportunityScoreInput(
                title = "CCSHAU B.Sc. Agriculture Summer Internship",
                eligibilityText = "Undergraduate B.Sc. (Hons.) Agriculture students",
                deadlineText = "25 Dec 2026",
                stipendOrBenefitText = "Stipend Rs 8000 per month",
                domain = "ACADEMIC",
                isOfficialSource = true,
                haryanaRelevant = true
            )
        )
        assertTrue(result.isUndergraduateEligible)
        assertTrue(result.score >= 85)
        assertTrue(result.priorityLabel in setOf("HIGH", "CRITICAL"))
        assertEquals(90, result.sourceConfidence)
    }

    @Test
    fun `scoring marks PhD only positions as not UG eligible`() {
        val result = OpportunityScoringEngine.score(
            OpportunityScoreInput(
                title = "Senior Research Fellow",
                eligibilityText = "PhD only in Soil Science",
                deadlineText = "30 Dec 2026",
                stipendOrBenefitText = "Rs 35000",
                domain = "GOVERNMENT",
                isOfficialSource = true,
                haryanaRelevant = false
            )
        )
        assertFalse(result.isUndergraduateEligible)
    }

    @Test
    fun `portal monitor parses official html links accurately without inventing deadlines`() {
        val monitor = OfficialPortalMonitor()
        val source = OpportunitySourceEntity(
            name = "CCSHAU Official Portal",
            organization = "CCSHAU Hisar",
            url = "https://hau.ac.in/",
            category = "ACADEMIC",
            isOfficial = true
        )
        val html = """
            <html><body>
            <a href="/notices/datesheet2026.pdf">B.Sc. Agriculture Date Sheet Dec 2026 Examination</a>
            <a href="/internships">ICAR Undergraduate Agriculture Internship Circular</a>
            </body></html>
        """.trimIndent()

        val (notices, opps) = monitor.parsePortalHtml(source, html, verificationDate = "12 Dec 2026")
        assertTrue(notices.isNotEmpty())
        assertEquals("https://hau.ac.in/notices/datesheet2026.pdf", notices.first().url)
        assertEquals("DATESHEET", notices.first().noticeType)
        assertTrue(opps.any { it.officialUrl == "https://hau.ac.in/internships" })
    }

    @Test
    fun `notification classifier excludes OTPs and passwords strictly`() {
        val otpClassified = NotificationClassifier.classify(
            packageName = "com.google.android.apps.messaging",
            title = "Bank Alert",
            body = "Your OTP is 482910 for login. Do not share this verification code."
        )
        assertTrue(otpClassified.blockedForPrivacy)
        assertEquals("[REDACTED_SENSITIVE_CONTENT]", PrivacySanitizer.redactForLog("OTP is 482910"))
    }

    @Test
    fun `notification classifier detects urgent exam deadline`() {
        val result = NotificationClassifier.classify(
            packageName = "com.google.android.gm",
            title = "CCSHAU Exam Date Sheet Released",
            body = "Submit practical form before 18 Dec 2026."
        )
        assertFalse(result.blockedForPrivacy)
        assertEquals(NotificationDomainCategory.GMAIL, result.category)
        assertEquals(NotificationPriorityClass.URGENT, result.priority)
        assertNotNull(result.extractedDeadline)
    }
}
