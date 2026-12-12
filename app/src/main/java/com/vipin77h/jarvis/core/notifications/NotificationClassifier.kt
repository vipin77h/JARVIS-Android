package com.vipin77h.jarvis.core.notifications

import com.vipin77h.jarvis.core.security.PrivacySanitizer
import java.security.MessageDigest

enum class NotificationPriorityClass {
    URGENT,
    IMPORTANT,
    NORMAL,
    PROMOTIONAL,
    LOW_PRIORITY
}

enum class NotificationDomainCategory {
    GMAIL,
    WHATSAPP,
    SMS,
    CALENDAR,
    UNIVERSITY,
    GOVERNMENT,
    OTHER
}

data class ClassifiedNotification(
    val category: NotificationDomainCategory,
    val priority: NotificationPriorityClass,
    val extractedDeadline: String?,
    val needsFollowUp: Boolean,
    val dedupeHash: String,
    val blockedForPrivacy: Boolean
)

object NotificationClassifier {

    private val urgentKeywords = listOf(
        "urgent", "deadline today", "last date", "immediately", "exam tomorrow",
        "admit card", "date sheet", "datesheet", "interview", "cancelled", "rescheduled"
    )
    private val importantKeywords = listOf(
        "ccshau", "hau", "icar", "nta", "hpsc", "nabard", "exam", "practical",
        "assignment", "internship", "scholarship", "fellowship", "application",
        "reminder", "meeting", "submission", "syllabus", "result"
    )
    private val promoKeywords = listOf(
        "sale", "discount", "% off", "offer", "cashback", "coupon", "subscribe",
        "promo", "deal of the day", "limited time offer", "win prize"
    )

    private val dateRegex = Regex(
        """\b(\d{1,2}\s+(?:jan|feb|mar|apr|may|jun|jul|aug|sep|oct|nov|dec)[a-z]*\s*\d{0,4}|\d{1,2}[/-]\d{1,2}[/-]\d{2,4}|today|tomorrow|kal)\b""",
        RegexOption.IGNORE_CASE
    )

    fun classify(
        packageName: String,
        title: String,
        body: String
    ): ClassifiedNotification {
        val blocked = PrivacySanitizer.containsSensitiveAuthContent(title, body)
        val category = detectCategory(packageName, "$title $body")
        val text = "$title $body".lowercase()

        val priority = when {
            urgentKeywords.any { it in text } -> NotificationPriorityClass.URGENT
            promoKeywords.any { it in text } -> NotificationPriorityClass.PROMOTIONAL
            importantKeywords.any { it in text } || category in setOf(
                NotificationDomainCategory.UNIVERSITY,
                NotificationDomainCategory.GOVERNMENT,
                NotificationDomainCategory.CALENDAR
            ) -> NotificationPriorityClass.IMPORTANT
            packageName == "com.whatsapp" || category == NotificationDomainCategory.GMAIL ->
                NotificationPriorityClass.NORMAL
            else -> NotificationPriorityClass.LOW_PRIORITY
        }

        val extractedDeadline = dateRegex.find("$title $body")?.value
        val needsFollowUp = priority in setOf(NotificationPriorityClass.URGENT, NotificationPriorityClass.IMPORTANT) ||
            ("?" in body && category in setOf(NotificationDomainCategory.WHATSAPP, NotificationDomainCategory.GMAIL))

        return ClassifiedNotification(
            category = category,
            priority = priority,
            extractedDeadline = extractedDeadline,
            needsFollowUp = needsFollowUp,
            dedupeHash = sha256Short("$packageName|$title|${body.take(80)}"),
            blockedForPrivacy = blocked
        )
    }

    fun detectCategory(packageName: String, combinedText: String): NotificationDomainCategory {
        val lower = combinedText.lowercase()
        return when {
            packageName == "com.google.android.gm" -> NotificationDomainCategory.GMAIL
            packageName == "com.whatsapp" -> NotificationDomainCategory.WHATSAPP
            packageName == "com.google.android.calendar" -> NotificationDomainCategory.CALENDAR
            packageName.contains("messaging") || packageName.contains("mms") || packageName.contains("sms") ->
                NotificationDomainCategory.SMS
            "ccshau" in lower || "hau.ac.in" in lower || "icar" in lower || "university" in lower ->
                NotificationDomainCategory.UNIVERSITY
            "hpsc" in lower || "nabard" in lower || "haryana.gov" in lower || "recruitment" in lower ->
                NotificationDomainCategory.GOVERNMENT
            else -> NotificationDomainCategory.OTHER
        }
    }

    private fun sha256Short(raw: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray())
        return bytes.take(12).joinToString("") { "%02x".format(it) }
    }
}
