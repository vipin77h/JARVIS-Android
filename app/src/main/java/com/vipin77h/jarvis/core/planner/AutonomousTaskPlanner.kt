package com.vipin77h.jarvis.core.planner

import com.vipin77h.jarvis.core.data.JarvisRepository
import com.vipin77h.jarvis.core.database.entity.OpportunityEntity
import com.vipin77h.jarvis.core.opportunities.OfficialPortalMonitor
import kotlinx.coroutines.flow.first

data class PlannerStepReport(
    val stepName: String,
    val succeeded: Boolean,
    val detail: String
)

data class PlannerExecutionReport(
    val goal: String,
    val steps: List<PlannerStepReport>,
    val summary: String,
    val createdReminderId: Long? = null
)

/**
 * Multi-step autonomous task planner executing permitted local and official-source workflows.
 * Never executes arbitrary code or unrestricted shell/app actions.
 */
class AutonomousTaskPlanner(
    private val repository: JarvisRepository,
    private val portalMonitor: OfficialPortalMonitor
) {

    suspend fun executeOpportunityAndReminderWorkflow(query: String): PlannerExecutionReport {
        val steps = mutableListOf<PlannerStepReport>()
        val lower = query.lowercase()

        // Step 1: Sync enabled official portals (best-effort; continues offline using local cache)
        val sources = repository.getEnabledSources()
        val knownUrls = repository.getKnownOpportunityUrls()
        var syncedCount = 0
        var newOpps = 0
        sources.take(4).forEach { source ->
            val result = portalMonitor.syncSource(source, knownUrls)
            if (result.isSuccess) {
                syncedCount++
                val syncResult = result.getOrThrow()
                repository.upsertAcademicNotices(syncResult.notices)
                repository.upsertOpportunities(syncResult.opportunities)
                repository.addDiscoveredSources(syncResult.discoveredSources)
                repository.updateSourceCheck(
                    source.id,
                    System.currentTimeMillis(),
                    "OK (${syncResult.notices.size + syncResult.opportunities.size} items)"
                )
                newOpps += syncResult.opportunities.size
            } else {
                repository.updateSourceCheck(
                    source.id,
                    System.currentTimeMillis(),
                    "Offline/Error: ${result.exceptionOrNull()?.message?.take(40)}"
                )
            }
        }
        steps += PlannerStepReport(
            stepName = "Query Approved All-India Official Portals",
            succeeded = true,
            detail = if (syncedCount > 0) {
                "Checked $syncedCount official portals ($newOpps opportunities parsed)."
            } else {
                "Portals unreachable right now; continuing with verified local cache."
            }
        )

        // Step 2: Filter opportunities by query & B.Sc. (Hons.) Agriculture eligibility classification
        val allOpps = repository.opportunities.first()
        val matched = allOpps.filter { opp ->
            val text = "${opp.title} ${opp.domain} ${opp.organization} ${opp.eligibility}".lowercase()
            val matchesKeyword = when {
                "intern" in lower -> "intern" in text || opp.domain == "ACADEMIC"
                "scholar" in lower || "fellow" in lower -> "scholar" in text || "fellow" in text
                "agri" in lower -> opp.domain == "AGRICULTURE" || opp.domain == "EXAM_RADAR" || "agri" in text
                else -> true
            }
            val eligibleForBsc = opp.eligibilityCategory != "NOT_ELIGIBLE"
            matchesKeyword && eligibleForBsc
        }.sortedByDescending { it.score }

        steps += PlannerStepReport(
            stepName = "Check B.Sc. Agriculture UG Eligibility & Score",
            succeeded = matched.isNotEmpty(),
            detail = if (matched.isNotEmpty()) {
                "Found ${matched.size} candidate item(s). Top match: '${matched.first().title}' (Score ${matched.first().score}/100)."
            } else {
                "No verified matching opportunity found yet in local cache. Sync portals when online."
            }
        )

        // Step 3: Save top opportunity and create a deadline/follow-up reminder
        var reminderId: Long? = null
        val top: OpportunityEntity? = matched.firstOrNull()
        if (top != null) {
            if (!top.isSaved) {
                repository.toggleSaveOpportunity(top)
            }
            val triggerAt = System.currentTimeMillis() + 24 * 60 * 60 * 1000L
            reminderId = repository.saveReminder(
                title = "Check deadline: ${top.title.take(60)}",
                triggerAt = triggerAt,
                notes = "Source: ${top.organization} | Deadline: ${top.deadline} | Link: ${top.officialUrl}",
                relatedEntityId = top.id,
                relatedEntityType = "OPPORTUNITY"
            )
            steps += PlannerStepReport(
                stepName = "Save Opportunity & Schedule Follow-up Reminder",
                succeeded = true,
                detail = "Saved '${top.title.take(45)}' and scheduled a follow-up reminder in 24 hours."
            )
        } else {
            val triggerAt = System.currentTimeMillis() + 12 * 60 * 60 * 1000L
            reminderId = repository.saveReminder(
                title = "Re-check CCSHAU / ICAR internship portals",
                triggerAt = triggerAt,
                notes = "Requested via JARVIS Planner: $query"
            )
            steps += PlannerStepReport(
                stepName = "Create Fallback Portal Check Reminder",
                succeeded = true,
                detail = "Scheduled a reminder in 12 hours to re-check portals when internet is available."
            )
        }

        val summary = buildString {
            appendLine("Autonomous Planner finished ${steps.size} steps:")
            steps.forEachIndexed { idx, step ->
                appendLine("${idx + 1}. ${step.stepName}: ${step.detail}")
            }
        }.trim()

        repository.logAction("PLANNER", "MULTI_STEP_WORKFLOW", "SUCCESS", summary)
        return PlannerExecutionReport(
            goal = query,
            steps = steps,
            summary = summary,
            createdReminderId = reminderId
        )
    }

    suspend fun executeExamAndEmailSummaryWorkflow(): PlannerExecutionReport {
        val steps = mutableListOf<PlannerStepReport>()
        val notices = repository.academicNotices.first()
        val notifications = repository.notifications.first()
        val gmailAlerts = notifications.filter { it.packageName == "com.google.android.gm" || it.category == "GMAIL" }
        val examNotices = notices.filter {
            it.noticeType in setOf("EXAM", "DATESHEET", "RESULT") ||
                "exam" in it.title.lowercase() || "date sheet" in it.title.lowercase()
        }

        steps += PlannerStepReport(
            stepName = "Inspect Gmail Intelligence",
            succeeded = true,
            detail = if (gmailAlerts.isEmpty()) {
                "Gmail OAuth API is awaiting external configuration; 0 permitted Gmail alerts captured so far."
            } else {
                "Found ${gmailAlerts.size} permitted Gmail notification(s)."
            }
        )
        steps += PlannerStepReport(
            stepName = "Summarize Academic Examination Notices",
            succeeded = true,
            detail = if (examNotices.isEmpty()) {
                "No cached examination notices yet. Tap Sync on the Radar tab when connected to hau.ac.in."
            } else {
                "Found ${examNotices.size} academic notice(s): ${examNotices.take(2).joinToString { it.title }}"
            }
        )

        val summary = steps.joinToString("\n") { "• ${it.stepName}: ${it.detail}" }
        repository.logAction("PLANNER", "EXAM_EMAIL_SUMMARY", "SUCCESS", summary)
        return PlannerExecutionReport(
            goal = "Check emails and summarize examination updates",
            steps = steps,
            summary = summary
        )
    }
}
