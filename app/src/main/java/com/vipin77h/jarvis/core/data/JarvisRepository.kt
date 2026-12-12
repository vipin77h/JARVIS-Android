package com.vipin77h.jarvis.core.data

import com.vipin77h.jarvis.core.database.JarvisDatabase
import com.vipin77h.jarvis.core.database.entity.AcademicNoticeEntity
import com.vipin77h.jarvis.core.database.entity.AutomationRuleEntity
import com.vipin77h.jarvis.core.database.entity.BusinessIdeaEntity
import com.vipin77h.jarvis.core.database.entity.ConversationHistoryEntity
import com.vipin77h.jarvis.core.database.entity.ConversationSessionEntity
import com.vipin77h.jarvis.core.database.entity.EmailSummaryEntity
import com.vipin77h.jarvis.core.database.entity.ExecutionLogEntity
import com.vipin77h.jarvis.core.database.entity.LiveConversationTurnEntity
import com.vipin77h.jarvis.core.database.entity.NotificationRecordEntity
import com.vipin77h.jarvis.core.database.entity.OpportunityEntity
import com.vipin77h.jarvis.core.database.entity.OpportunitySourceEntity
import com.vipin77h.jarvis.core.database.entity.ReminderEntity
import com.vipin77h.jarvis.core.database.entity.SavedNoteEntity
import com.vipin77h.jarvis.core.database.entity.TaskEntity
import com.vipin77h.jarvis.core.database.entity.UserPreferenceEntity
import com.vipin77h.jarvis.core.opportunities.AllIndiaAgriExamCatalog
import com.vipin77h.jarvis.core.security.PrivacySanitizer
import kotlinx.coroutines.flow.Flow

class JarvisRepository(private val db: JarvisDatabase) {
    private val memoryDao = db.memoryDao()
    private val intelligenceDao = db.intelligenceDao()
    private val systemDao = db.systemDao()

    // Reactive streams
    val activeNotes: Flow<List<SavedNoteEntity>> = memoryDao.observeActiveNotes()
    val allNotes: Flow<List<SavedNoteEntity>> = memoryDao.observeAllNotes()
    val tasks: Flow<List<TaskEntity>> = memoryDao.observeTasks()
    val reminders: Flow<List<ReminderEntity>> = memoryDao.observeReminders()
    val businessIdeas: Flow<List<BusinessIdeaEntity>> = memoryDao.observeBusinessIdeas()
    val userPreferences: Flow<List<UserPreferenceEntity>> = memoryDao.observeUserPreferences()

    val notifications: Flow<List<NotificationRecordEntity>> = intelligenceDao.observeNotifications()
    val sources: Flow<List<OpportunitySourceEntity>> = intelligenceDao.observeSources()
    val opportunities: Flow<List<OpportunityEntity>> = intelligenceDao.observeOpportunities()
    val savedOpportunities: Flow<List<OpportunityEntity>> = intelligenceDao.observeSavedOpportunities()
    val academicNotices: Flow<List<AcademicNoticeEntity>> = intelligenceDao.observeAcademicNotices()
    val emailSummaries: Flow<List<EmailSummaryEntity>> = intelligenceDao.observeEmailSummaries()

    val conversationHistory: Flow<List<ConversationHistoryEntity>> = systemDao.observeConversationHistory()
    val conversationSessions: Flow<List<ConversationSessionEntity>> = systemDao.observeConversationSessions()
    val automationRules: Flow<List<AutomationRuleEntity>> = systemDao.observeAutomationRules()
    val executionLogs: Flow<List<ExecutionLogEntity>> = systemDao.observeExecutionLogs()

    suspend fun ensureDefaultsSeeded() {
        val defaultSources = AllIndiaAgriExamCatalog.getDefaultOfficialSources()
        intelligenceDao.insertSourcesIgnore(defaultSources)

        val defaultRules = listOf(
            AutomationRuleEntity(
                name = "Morning Daily Briefing",
                triggerType = "DAILY_BRIEFING",
                scheduleLabel = "Daily (WorkManager flexible window)",
                actionSummary = "Compiles tasks, reminders, notifications, and radar updates locally",
                isEnabled = true,
                requiresConfirmation = false
            ),
            AutomationRuleEntity(
                name = "Official Portal Sync",
                triggerType = "PORTAL_SYNC",
                scheduleLabel = "Every 12 hours when connected",
                actionSummary = "Checks CCSHAU, ICAR, NTA, Haryana Gov, and HPSC official pages",
                isEnabled = true,
                requiresConfirmation = false
            ),
            AutomationRuleEntity(
                name = "Deadline Alert Check",
                triggerType = "DEADLINE_REMINDER",
                scheduleLabel = "Every 6 hours",
                actionSummary = "Checks upcoming local reminders and due tasks",
                isEnabled = true,
                requiresConfirmation = false
            )
        )
        systemDao.insertAutomationRulesIgnore(defaultRules)

        // Seed owner academic profile preferences (non-sensitive)
        if (memoryDao.getUserPreference("owner_degree") == null) {
            memoryDao.upsertUserPreference(
                UserPreferenceEntity(
                    key = "owner_degree",
                    value = "B.Sc. (Hons.) Agriculture - 3rd Year (CoA Kaul, CCSHAU)",
                    category = "ACADEMIC"
                )
            )
            memoryDao.upsertUserPreference(
                UserPreferenceEntity(
                    key = "owner_land_acres",
                    value = "10 acres (Haryana conditions, low-capital preference)",
                    category = "AGRICULTURE"
                )
            )
        }
    }

    // Memory CRUD
    suspend fun saveNote(
        title: String,
        content: String,
        category: String = "GENERAL",
        tags: String = ""
    ): Long {
        val id = memoryDao.insertNote(
            SavedNoteEntity(
                title = title.trim(),
                content = content.trim(),
                category = category,
                tags = tags.trim()
            )
        )
        logAction("MEMORY", "SAVE_NOTE", "SUCCESS", "Saved note: ${PrivacySanitizer.redactForLog(title)}")
        return id
    }

    suspend fun updateNote(note: SavedNoteEntity) {
        memoryDao.updateNote(note.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteNote(id: Long) {
        memoryDao.deleteNoteById(id)
        logAction("MEMORY", "DELETE_NOTE", "SUCCESS", "Deleted note #$id")
    }

    suspend fun searchNotes(query: String): List<SavedNoteEntity> = memoryDao.searchNotes(query)

    suspend fun saveTask(
        title: String,
        description: String = "",
        category: String = "PERSONAL",
        priority: String = "MEDIUM",
        dueAt: Long? = null
    ): Long {
        val id = memoryDao.insertTask(
            TaskEntity(
                title = title.trim(),
                description = description.trim(),
                category = category,
                priority = priority,
                dueAt = dueAt
            )
        )
        logAction("TASKS", "CREATE_TASK", "SUCCESS", "Created task: ${PrivacySanitizer.redactForLog(title)}")
        return id
    }

    suspend fun toggleTaskComplete(task: TaskEntity) {
        val nowCompleted = !task.isCompleted
        memoryDao.updateTask(
            task.copy(
                isCompleted = nowCompleted,
                status = if (nowCompleted) "COMPLETED" else "PENDING",
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteTask(id: Long) = memoryDao.deleteTaskById(id)

    suspend fun getPendingTasks(): List<TaskEntity> = memoryDao.getPendingTasks()

    suspend fun saveReminder(
        title: String,
        triggerAt: Long,
        notes: String = "",
        relatedEntityId: Long? = null,
        relatedEntityType: String? = null
    ): Long {
        val id = memoryDao.insertReminder(
            ReminderEntity(
                title = title.trim(),
                notes = notes.trim(),
                triggerAt = triggerAt,
                relatedEntityId = relatedEntityId,
                relatedEntityType = relatedEntityType
            )
        )
        logAction("REMINDERS", "CREATE_REMINDER", "SUCCESS", "Reminder scheduled: ${PrivacySanitizer.redactForLog(title)}")
        return id
    }

    suspend fun markReminderTriggered(id: Long) {
        memoryDao.updateReminderStatus(id, "TRIGGERED")
    }

    suspend fun deleteReminder(id: Long) = memoryDao.deleteReminderById(id)

    suspend fun getScheduledReminders(): List<ReminderEntity> = memoryDao.getScheduledReminders()

    suspend fun saveBusinessIdea(
        title: String,
        summary: String,
        investmentInr: Long = 0,
        landAcres: Double = 0.0,
        notes: String = ""
    ): Long {
        val id = memoryDao.insertBusinessIdea(
            BusinessIdeaEntity(
                title = title.trim(),
                summary = summary.trim(),
                estimatedInvestmentInr = investmentInr,
                landRequiredAcres = landAcres,
                notes = notes.trim()
            )
        )
        logAction("MEMORY", "SAVE_IDEA", "SUCCESS", "Saved business idea: ${PrivacySanitizer.redactForLog(title)}")
        return id
    }

    suspend fun toggleIdeaPinned(idea: BusinessIdeaEntity) {
        memoryDao.updateBusinessIdea(
            idea.copy(isPinned = !idea.isPinned, updatedAt = System.currentTimeMillis())
        )
    }

    suspend fun deleteBusinessIdea(id: Long) = memoryDao.deleteBusinessIdeaById(id)

    // Notifications
    suspend fun recordNotification(record: NotificationRecordEntity): Long {
        val tenMinutesAgo = System.currentTimeMillis() - 10 * 60 * 1000L
        val existing = intelligenceDao.findRecentDuplicate(record.dedupeHash, tenMinutesAgo)
        return if (existing != null) {
            intelligenceDao.incrementDuplicateCount(existing.id, record.receivedAt)
            existing.id
        } else {
            intelligenceDao.insertNotification(record)
        }
    }

    suspend fun searchNotifications(query: String) = intelligenceDao.searchNotifications(query)

    suspend fun markNotificationHandled(id: Long, status: String = "READ") {
        intelligenceDao.updateNotificationStatus(id, status, needsFollowUp = false)
    }

    suspend fun clearNotifications() {
        intelligenceDao.clearNotifications()
        logAction("NOTIFICATIONS", "CLEAR_ALL", "SUCCESS", "Cleared stored notification history")
    }

    // Opportunities & Sources
    suspend fun getEnabledSources(): List<OpportunitySourceEntity> = intelligenceDao.getEnabledSources()

    suspend fun addDiscoveredSources(newSources: List<OpportunitySourceEntity>) {
        if (newSources.isNotEmpty()) intelligenceDao.insertSourcesIgnore(newSources)
    }

    suspend fun setSourceEnabled(id: Long, enabled: Boolean) {
        intelligenceDao.setSourceEnabled(id, enabled)
    }

    suspend fun getKnownOpportunityUrls(): Set<String> = intelligenceDao.getKnownOpportunityUrls().toSet()

    suspend fun getUnnotifiedEligibleNewOpportunities(): List<OpportunityEntity> =
        intelligenceDao.getUnnotifiedEligibleNewOpportunities()

    suspend fun markOpportunityNotified(id: Long) {
        intelligenceDao.markOpportunityNotified(id)
    }

    suspend fun updateSourceCheck(id: Long, timestamp: Long, status: String) {
        intelligenceDao.updateSourceCheck(id, timestamp, status)
    }

    suspend fun upsertOpportunities(items: List<OpportunityEntity>) {
        if (items.isEmpty()) return
        val existingByUrl = intelligenceDao.getOpportunitiesByUrls(items.map { it.officialUrl })
            .associateBy { it.officialUrl }
        val merged = items.map { incoming ->
            val existing = existingByUrl[incoming.officialUrl]
            if (existing != null) {
                incoming.copy(
                    id = existing.id,
                    isSaved = existing.isSaved,
                    alertNotifiedAt = existing.alertNotifiedAt,
                    isNewNotice = existing.isNewNotice,
                    createdAt = existing.createdAt
                )
            } else {
                incoming
            }
        }
        intelligenceDao.upsertOpportunities(merged)
    }

    suspend fun seedBaselineOpportunities(items: List<OpportunityEntity>) {
        if (items.isNotEmpty()) intelligenceDao.insertOpportunitiesIgnore(items)
    }

    suspend fun toggleSaveOpportunity(item: OpportunityEntity) {
        intelligenceDao.setOpportunitySaved(item.id, !item.isSaved)
    }

    suspend fun upsertAcademicNotices(notices: List<AcademicNoticeEntity>) {
        if (notices.isNotEmpty()) intelligenceDao.upsertAcademicNotices(notices)
    }

    // Conversation & Automation Logs
    suspend fun appendConversation(
        role: String,
        message: String,
        languageHint: String = "HINGLISH",
        matchedIntent: String? = null,
        confidence: Float = 1.0f
    ) {
        systemDao.insertConversationMessage(
            ConversationHistoryEntity(
                role = role,
                message = message,
                languageHint = languageHint,
                matchedIntent = matchedIntent,
                confidence = confidence
            )
        )
    }

    suspend fun clearConversationHistory() {
        systemDao.clearConversationHistory()
    }

    fun observeLiveTurns(sessionId: String): Flow<List<LiveConversationTurnEntity>> =
        systemDao.observeLiveTurnsForSession(sessionId)

    suspend fun getLiveTurnsSnapshot(sessionId: String): List<LiveConversationTurnEntity> =
        systemDao.getLiveTurnsSnapshot(sessionId)

    suspend fun searchLiveConversationHistory(query: String): List<LiveConversationTurnEntity> {
        val clean = query.trim()
        if (clean.isBlank()) return emptyList()
        return systemDao.searchLiveTurns(clean)
    }

    suspend fun createOrUpdateSession(
        sessionId: String,
        title: String,
        language: String = "HINGLISH"
    ) {
        val now = System.currentTimeMillis()
        systemDao.upsertConversationSession(
            ConversationSessionEntity(
                id = sessionId,
                title = title.ifBlank { "Live Conversation" }.take(80),
                language = language,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    suspend fun saveLiveTurn(
        conversationId: String,
        conversationTitle: String,
        userMessage: String,
        aiResponse: String,
        language: String = "HINGLISH",
        providerLabel: String = "LOCAL"
    ): Long? {
        if (PrivacySanitizer.containsSensitiveAuthContent(userMessage, aiResponse)) {
            logAction("PRIVACY", "SKIP_SENSITIVE_TURN", "SUCCESS", "Skipped saving turn containing sensitive auth data")
            return null
        }
        val now = System.currentTimeMillis()
        val cleanTitle = conversationTitle.ifBlank { userMessage.take(48).ifBlank { "Live Conversation" } }
        systemDao.upsertConversationSession(
            ConversationSessionEntity(
                id = conversationId,
                title = cleanTitle.take(80),
                language = language,
                createdAt = now,
                updatedAt = now
            )
        )
        return systemDao.insertLiveTurn(
            LiveConversationTurnEntity(
                conversationId = conversationId,
                conversationTitle = cleanTitle.take(80),
                userMessage = userMessage,
                aiResponse = aiResponse,
                language = language,
                providerLabel = providerLabel,
                timestamp = now
            )
        )
    }

    suspend fun deleteConversationSession(sessionId: String) {
        systemDao.deleteLiveTurnsForSession(sessionId)
        systemDao.deleteConversationSession(sessionId)
        logAction("MEMORY", "DELETE_SESSION", "SUCCESS", "Deleted conversation session $sessionId")
    }

    suspend fun clearAllLiveConversations() {
        systemDao.clearAllLiveTurns()
        systemDao.clearConversationSessions()
        logAction("MEMORY", "CLEAR_SESSIONS", "SUCCESS", "Cleared all live conversation history")
    }

    suspend fun setAutomationRuleEnabled(id: Long, enabled: Boolean) {
        systemDao.setAutomationRuleEnabled(id, enabled)
    }

    suspend fun markRuleExecuted(triggerType: String, status: String) {
        systemDao.updateRuleRun(triggerType, System.currentTimeMillis(), status)
    }

    suspend fun logAction(module: String, action: String, outcome: String, summary: String) {
        systemDao.insertExecutionLog(
            ExecutionLogEntity(
                module = module,
                action = action,
                outcome = outcome,
                summary = PrivacySanitizer.redactForLog(summary)
            )
        )
    }

    suspend fun clearAllUserData() {
        memoryDao.clearNotes()
        memoryDao.clearTasks()
        memoryDao.clearReminders()
        memoryDao.clearBusinessIdeas()
        intelligenceDao.clearNotifications()
        systemDao.clearConversationHistory()
        systemDao.clearAllLiveTurns()
        systemDao.clearConversationSessions()
        systemDao.clearExecutionLogs()
        logAction("SECURITY", "WIPE_LOCAL_DATA", "SUCCESS", "User cleared local JARVIS records")
    }

    // Snapshot helpers for backup/restore
    suspend fun getNotesSnapshot() = memoryDao.getAllNotesSnapshot()
    suspend fun getTasksSnapshot() = memoryDao.getAllTasksSnapshot()
    suspend fun getRemindersSnapshot() = memoryDao.getAllRemindersSnapshot()
    suspend fun getBusinessIdeasSnapshot() = memoryDao.getAllBusinessIdeasSnapshot()

    suspend fun restoreSnapshot(
        notes: List<SavedNoteEntity>,
        tasks: List<TaskEntity>,
        reminders: List<ReminderEntity>,
        ideas: List<BusinessIdeaEntity>
    ) {
        notes.forEach { memoryDao.insertNote(it.copy(id = 0)) }
        tasks.forEach { memoryDao.insertTask(it.copy(id = 0)) }
        reminders.forEach { memoryDao.insertReminder(it.copy(id = 0)) }
        ideas.forEach { memoryDao.insertBusinessIdea(it.copy(id = 0)) }
        logAction(
            "BACKUP",
            "RESTORE_JSON",
            "SUCCESS",
            "Restored ${notes.size} notes, ${tasks.size} tasks, ${reminders.size} reminders, ${ideas.size} ideas"
        )
    }
}
