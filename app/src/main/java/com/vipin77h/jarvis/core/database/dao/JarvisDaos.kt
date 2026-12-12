package com.vipin77h.jarvis.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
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
import kotlinx.coroutines.flow.Flow

@Dao
interface MemoryDao {
    @Query("SELECT * FROM saved_notes WHERE isArchived = 0 ORDER BY isPinned DESC, updatedAt DESC")
    fun observeActiveNotes(): Flow<List<SavedNoteEntity>>

    @Query("SELECT * FROM saved_notes ORDER BY isPinned DESC, updatedAt DESC")
    fun observeAllNotes(): Flow<List<SavedNoteEntity>>

    @Query("SELECT * FROM saved_notes WHERE title LIKE '%' || :query || '%' OR content LIKE '%' || :query || '%' OR tags LIKE '%' || :query || '%' ORDER BY isPinned DESC, updatedAt DESC")
    suspend fun searchNotes(query: String): List<SavedNoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: SavedNoteEntity): Long

    @Update
    suspend fun updateNote(note: SavedNoteEntity)

    @Query("DELETE FROM saved_notes WHERE id = :id")
    suspend fun deleteNoteById(id: Long)

    @Query("SELECT * FROM tasks ORDER BY isCompleted ASC, CASE priority WHEN 'HIGH' THEN 0 WHEN 'MEDIUM' THEN 1 ELSE 2 END, createdAt DESC")
    fun observeTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE isCompleted = 0 ORDER BY createdAt DESC")
    suspend fun getPendingTasks(): List<TaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity): Long

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteTaskById(id: Long)

    @Query("SELECT * FROM reminders ORDER BY triggerAt ASC")
    fun observeReminders(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders WHERE status = 'SCHEDULED' ORDER BY triggerAt ASC")
    suspend fun getScheduledReminders(): List<ReminderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminder(reminder: ReminderEntity): Long

    @Query("UPDATE reminders SET status = :status, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateReminderStatus(id: Long, status: String, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun deleteReminderById(id: Long)

    @Query("SELECT * FROM business_ideas ORDER BY isPinned DESC, createdAt DESC")
    fun observeBusinessIdeas(): Flow<List<BusinessIdeaEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBusinessIdea(idea: BusinessIdeaEntity): Long

    @Update
    suspend fun updateBusinessIdea(idea: BusinessIdeaEntity)

    @Query("DELETE FROM business_ideas WHERE id = :id")
    suspend fun deleteBusinessIdeaById(id: Long)

    @Query("SELECT * FROM user_preferences ORDER BY key ASC")
    fun observeUserPreferences(): Flow<List<UserPreferenceEntity>>

    @Query("SELECT * FROM user_preferences WHERE `key` = :key LIMIT 1")
    suspend fun getUserPreference(key: String): UserPreferenceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUserPreference(pref: UserPreferenceEntity)

    @Query("SELECT * FROM saved_notes")
    suspend fun getAllNotesSnapshot(): List<SavedNoteEntity>

    @Query("SELECT * FROM tasks")
    suspend fun getAllTasksSnapshot(): List<TaskEntity>

    @Query("SELECT * FROM reminders")
    suspend fun getAllRemindersSnapshot(): List<ReminderEntity>

    @Query("SELECT * FROM business_ideas")
    suspend fun getAllBusinessIdeasSnapshot(): List<BusinessIdeaEntity>

    @Query("DELETE FROM saved_notes")
    suspend fun clearNotes()

    @Query("DELETE FROM tasks")
    suspend fun clearTasks()

    @Query("DELETE FROM reminders")
    suspend fun clearReminders()

    @Query("DELETE FROM business_ideas")
    suspend fun clearBusinessIdeas()
}

@Dao
interface IntelligenceDao {
    @Query("SELECT * FROM notification_records WHERE isExcluded = 0 ORDER BY receivedAt DESC")
    fun observeNotifications(): Flow<List<NotificationRecordEntity>>

    @Query("SELECT * FROM notification_records WHERE isExcluded = 0 AND (title LIKE '%' || :query || '%' OR bodyPreview LIKE '%' || :query || '%' OR appLabel LIKE '%' || :query || '%') ORDER BY receivedAt DESC")
    suspend fun searchNotifications(query: String): List<NotificationRecordEntity>

    @Query("SELECT * FROM notification_records WHERE dedupeHash = :hash AND receivedAt >= :since LIMIT 1")
    suspend fun findRecentDuplicate(hash: String, since: Long): NotificationRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(record: NotificationRecordEntity): Long

    @Query("UPDATE notification_records SET duplicateCount = duplicateCount + 1, receivedAt = :receivedAt WHERE id = :id")
    suspend fun incrementDuplicateCount(id: Long, receivedAt: Long)

    @Query("UPDATE notification_records SET status = :status, needsFollowUp = :needsFollowUp WHERE id = :id")
    suspend fun updateNotificationStatus(id: Long, status: String, needsFollowUp: Boolean)

    @Query("DELETE FROM notification_records")
    suspend fun clearNotifications()

    @Query("SELECT * FROM opportunity_sources ORDER BY category ASC, name ASC")
    fun observeSources(): Flow<List<OpportunitySourceEntity>>

    @Query("SELECT * FROM opportunity_sources WHERE isEnabled = 1")
    suspend fun getEnabledSources(): List<OpportunitySourceEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSourcesIgnore(sources: List<OpportunitySourceEntity>)

    @Query("UPDATE opportunity_sources SET lastCheckedAt = :checkedAt, lastStatus = :status WHERE id = :id")
    suspend fun updateSourceCheck(id: Long, checkedAt: Long, status: String)

    @Query("SELECT * FROM opportunities ORDER BY score DESC, updatedAt DESC")
    fun observeOpportunities(): Flow<List<OpportunityEntity>>

    @Query("SELECT * FROM opportunities WHERE isSaved = 1 ORDER BY score DESC")
    fun observeSavedOpportunities(): Flow<List<OpportunityEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOpportunities(items: List<OpportunityEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertOpportunitiesIgnore(items: List<OpportunityEntity>)

    @Query("SELECT * FROM opportunities WHERE officialUrl IN (:urls)")
    suspend fun getOpportunitiesByUrls(urls: List<String>): List<OpportunityEntity>

    @Query("SELECT officialUrl FROM opportunities")
    suspend fun getKnownOpportunityUrls(): List<String>

    @Query("SELECT * FROM opportunities WHERE isNewNotice = 1 AND alertNotifiedAt IS NULL AND eligibilityCategory IN ('CONFIRMED_ELIGIBLE', 'LIKELY_ELIGIBLE_VERIFY') ORDER BY score DESC")
    suspend fun getUnnotifiedEligibleNewOpportunities(): List<OpportunityEntity>

    @Query("UPDATE opportunities SET alertNotifiedAt = :notifiedAt WHERE id = :id")
    suspend fun markOpportunityNotified(id: Long, notifiedAt: Long = System.currentTimeMillis())

    @Query("UPDATE opportunities SET isSaved = :isSaved, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setOpportunitySaved(id: Long, isSaved: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE opportunity_sources SET isEnabled = :enabled WHERE id = :id")
    suspend fun setSourceEnabled(id: Long, enabled: Boolean)

    @Query("SELECT * FROM academic_notices ORDER BY createdAt DESC")
    fun observeAcademicNotices(): Flow<List<AcademicNoticeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAcademicNotices(notices: List<AcademicNoticeEntity>)

    @Query("SELECT * FROM email_summaries ORDER BY receivedAt DESC")
    fun observeEmailSummaries(): Flow<List<EmailSummaryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEmailSummaries(emails: List<EmailSummaryEntity>)
}

@Dao
interface SystemDao {
    @Query("SELECT * FROM conversation_history ORDER BY timestamp ASC")
    fun observeConversationHistory(): Flow<List<ConversationHistoryEntity>>

    @Insert
    suspend fun insertConversationMessage(entry: ConversationHistoryEntity): Long

    @Query("DELETE FROM conversation_history")
    suspend fun clearConversationHistory()

    @Query("SELECT * FROM automation_rules ORDER BY createdAt ASC")
    fun observeAutomationRules(): Flow<List<AutomationRuleEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAutomationRulesIgnore(rules: List<AutomationRuleEntity>)

    @Query("UPDATE automation_rules SET isEnabled = :enabled WHERE id = :id")
    suspend fun setAutomationRuleEnabled(id: Long, enabled: Boolean)

    @Query("UPDATE automation_rules SET lastRunAt = :lastRunAt, status = :status WHERE triggerType = :triggerType")
    suspend fun updateRuleRun(triggerType: String, lastRunAt: Long, status: String)

    @Query("SELECT * FROM conversation_sessions ORDER BY updatedAt DESC")
    fun observeConversationSessions(): Flow<List<ConversationSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConversationSession(session: ConversationSessionEntity)

    @Query("DELETE FROM conversation_sessions WHERE id = :sessionId")
    suspend fun deleteConversationSession(sessionId: String)

    @Query("DELETE FROM conversation_sessions")
    suspend fun clearConversationSessions()

    @Query("SELECT * FROM live_conversation_turns WHERE conversationId = :conversationId ORDER BY timestamp ASC")
    fun observeLiveTurnsForSession(conversationId: String): Flow<List<LiveConversationTurnEntity>>

    @Query("SELECT * FROM live_conversation_turns WHERE conversationId = :conversationId ORDER BY timestamp ASC")
    suspend fun getLiveTurnsSnapshot(conversationId: String): List<LiveConversationTurnEntity>

    @Query("SELECT * FROM live_conversation_turns WHERE userMessage LIKE '%' || :query || '%' OR aiResponse LIKE '%' || :query || '%' OR conversationTitle LIKE '%' || :query || '%' ORDER BY timestamp DESC LIMIT 100")
    suspend fun searchLiveTurns(query: String): List<LiveConversationTurnEntity>

    @Insert
    suspend fun insertLiveTurn(turn: LiveConversationTurnEntity): Long

    @Query("DELETE FROM live_conversation_turns WHERE conversationId = :conversationId")
    suspend fun deleteLiveTurnsForSession(conversationId: String)

    @Query("DELETE FROM live_conversation_turns")
    suspend fun clearAllLiveTurns()

    @Query("SELECT * FROM execution_logs ORDER BY timestamp DESC LIMIT 100")
    fun observeExecutionLogs(): Flow<List<ExecutionLogEntity>>

    @Insert
    suspend fun insertExecutionLog(log: ExecutionLogEntity): Long

    @Query("DELETE FROM execution_logs")
    suspend fun clearExecutionLogs()
}
