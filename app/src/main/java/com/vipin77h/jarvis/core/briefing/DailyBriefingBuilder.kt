package com.vipin77h.jarvis.core.briefing

import com.vipin77h.jarvis.core.data.JarvisRepository
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DailyBriefingSummary(
    val generatedAtLabel: String,
    val unreadEmailAlerts: Int,
    val urgentNotifications: Int,
    val pendingTasksCount: Int,
    val examNoticesCount: Int,
    val academicUpdatesCount: Int,
    val internshipCount: Int,
    val govtVacancyCount: Int,
    val agriRadarCount: Int,
    val activeRemindersCount: Int,
    val followUpCount: Int,
    val spokenText: String
)

class DailyBriefingBuilder(private val repository: JarvisRepository) {

    suspend fun buildBriefing(): DailyBriefingSummary {
        val notifications = repository.notifications.first()
        val tasks = repository.tasks.first().filter { !it.isCompleted }
        val reminders = repository.reminders.first().filter { it.status == "SCHEDULED" }
        val notices = repository.academicNotices.first()
        val opportunities = repository.opportunities.first()

        val unreadEmails = notifications.count {
            (it.packageName == "com.google.android.gm" || it.category == "GMAIL") && it.status == "UNREAD"
        }
        val urgentAlerts = notifications.count {
            it.classification in setOf("URGENT", "IMPORTANT") && it.status == "UNREAD"
        }
        val followUps = notifications.count { it.needsFollowUp && it.status == "UNREAD" }
        val examNotices = notices.count { it.noticeType in setOf("EXAM", "DATESHEET", "RESULT") }
        val internships = opportunities.count { "intern" in it.title.lowercase() }
        val govt = opportunities.count {
            it.domain in setOf("GOVERNMENT", "EXAM_RADAR") && it.eligibilityCategory != "NOT_ELIGIBLE"
        }
        val newEligible = opportunities.count {
            it.isNewNotice && it.eligibilityCategory in setOf("CONFIRMED_ELIGIBLE", "LIKELY_ELIGIBLE_VERIFY")
        }
        val agri = opportunities.count { it.domain == "AGRICULTURE" }

        val dateLabel = SimpleDateFormat("EEE, dd MMM · hh:mm a", Locale.ENGLISH).format(Date())

        val spoken = buildString {
            append("Good day, Vipin. Here is your JARVIS briefing for $dateLabel. ")
            append("You have ${tasks.size} pending tasks and ${reminders.size} scheduled reminders. ")
            append("$urgentAlerts urgent or important notifications need attention, with $followUps pending follow-ups. ")
            if (notices.isNotEmpty()) {
                append("${notices.size} official academic notices are tracked, including $examNotices exam updates. ")
            } else {
                append("No cached CCSHAU notices yet; run portal sync when online. ")
            }
            append("$govt eligible All-India exam & recruitment items ($newEligible newly discovered) and $agri Haryana agriculture models are in your Radar.")
        }

        return DailyBriefingSummary(
            generatedAtLabel = dateLabel,
            unreadEmailAlerts = unreadEmails,
            urgentNotifications = urgentAlerts,
            pendingTasksCount = tasks.size,
            examNoticesCount = examNotices,
            academicUpdatesCount = notices.size,
            internshipCount = internships,
            govtVacancyCount = govt,
            agriRadarCount = agri,
            activeRemindersCount = reminders.size,
            followUpCount = followUps,
            spokenText = spoken
        )
    }
}
