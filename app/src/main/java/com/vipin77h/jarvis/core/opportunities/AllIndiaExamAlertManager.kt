package com.vipin77h.jarvis.core.opportunities

import android.content.Context
import com.vipin77h.jarvis.core.automation.AndroidAutomationEngine
import com.vipin77h.jarvis.core.automation.JarvisNotificationHelper
import com.vipin77h.jarvis.core.data.JarvisRepository
import com.vipin77h.jarvis.core.database.entity.OpportunityEntity
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Dispatches immediate duplicate-free local alerts for newly discovered, verified, eligible
 * All-India B.Sc. Agriculture opportunities and schedules reminders when explicit future
 * deadlines are parsed from official notices.
 */
class AllIndiaExamAlertManager(
    private val context: Context,
    private val repository: JarvisRepository,
    private val automation: AndroidAutomationEngine
) {
    private val dateFormats = listOf("dd MMM yyyy", "dd-MM-yyyy", "dd/MM/yyyy", "dd.MM.yyyy")

    suspend fun notifyNewlyDiscoveredEligible(): Int {
        val pendingAlerts = repository.getUnnotifiedEligibleNewOpportunities()
        if (pendingAlerts.isEmpty()) return 0

        var alertedCount = 0
        pendingAlerts.take(5).forEach { opp ->
            val badge = if (opp.eligibilityCategory == EligibilityClassification.CONFIRMED_ELIGIBLE.code) {
                "CONFIRMED ELIGIBLE"
            } else {
                "LIKELY ELIGIBLE (Verify)"
            }
            JarvisNotificationHelper.showNotification(
                context = context,
                channelId = JarvisNotificationHelper.CHANNEL_BRIEFING,
                notificationId = (3000 + (opp.id % 1000)).toInt(),
                title = "New B.Sc. Ag Opportunity [$badge]",
                body = "${opp.title} (${opp.organization}) · Deadline: ${opp.deadline} · Verified ${opp.verificationDate}"
            )
            repository.markOpportunityNotified(opp.id)
            scheduleDeadlineReminderIfExplicit(opp)
            alertedCount++
        }

        if (alertedCount > 0) {
            repository.logAction(
                "EXAM_RADAR",
                "NEW_OPPORTUNITY_ALERT",
                "SUCCESS",
                "Sent $alertedCount deduplicated notification(s) for eligible All-India notices"
            )
        }
        return alertedCount
    }

    suspend fun scheduleDeadlineReminderIfExplicit(opp: OpportunityEntity): Boolean {
        val parsedMillis = parseFutureDateMillis(opp.deadline) ?: return false
        val fortyEightHoursBefore = parsedMillis - 48L * 60L * 60L * 1000L
        val triggerAt = maxOf(fortyEightHoursBefore, System.currentTimeMillis() + 2 * 60 * 60 * 1000L)
        if (triggerAt >= parsedMillis) return false

        val reminderId = repository.saveReminder(
            title = "Deadline approaching: ${opp.title.take(55)}",
            triggerAt = triggerAt,
            notes = "Organization: ${opp.organization} | Deadline: ${opp.deadline} | Official link: ${opp.officialUrl}",
            relatedEntityId = opp.id,
            relatedEntityType = "OPPORTUNITY_DEADLINE"
        )
        automation.scheduleLocalReminder(
            reminderId = reminderId,
            title = "Exam/Recruitment Deadline Alert",
            notes = "${opp.title} closes on ${opp.deadline}",
            triggerAtMillis = triggerAt
        )
        return true
    }

    fun parseFutureDateMillis(dateText: String): Long? {
        val clean = dateText.trim()
        if (clean.isBlank() || "verify" in clean.lowercase() || "check" in clean.lowercase()) return null
        val now = System.currentTimeMillis()
        for (pattern in dateFormats) {
            val parsed = runCatching {
                SimpleDateFormat(pattern, Locale.ENGLISH).apply { isLenient = false }.parse(clean)?.time
            }.getOrNull()
            if (parsed != null && parsed > now + 3 * 60 * 60 * 1000L) {
                return parsed
            }
        }
        return null
    }
}
