package com.vipin77h.jarvis.core.data

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import com.vipin77h.jarvis.core.database.entity.BusinessIdeaEntity
import com.vipin77h.jarvis.core.database.entity.ReminderEntity
import com.vipin77h.jarvis.core.database.entity.SavedNoteEntity
import com.vipin77h.jarvis.core.database.entity.TaskEntity

@JsonClass(generateAdapter = true)
data class JarvisBackupPayload(
    val schemaVersion: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val notes: List<BackupNote> = emptyList(),
    val tasks: List<BackupTask> = emptyList(),
    val reminders: List<BackupReminder> = emptyList(),
    val businessIdeas: List<BackupBusinessIdea> = emptyList()
)

@JsonClass(generateAdapter = true)
data class BackupNote(
    val title: String,
    val content: String,
    val category: String,
    val tags: String,
    val isPinned: Boolean,
    val isArchived: Boolean,
    val createdAt: Long
)

@JsonClass(generateAdapter = true)
data class BackupTask(
    val title: String,
    val description: String,
    val category: String,
    val priority: String,
    val isCompleted: Boolean,
    val dueAt: Long?,
    val createdAt: Long
)

@JsonClass(generateAdapter = true)
data class BackupReminder(
    val title: String,
    val notes: String,
    val triggerAt: Long,
    val repeatInterval: String,
    val status: String
)

@JsonClass(generateAdapter = true)
data class BackupBusinessIdea(
    val title: String,
    val summary: String,
    val estimatedInvestmentInr: Long,
    val landRequiredAcres: Double,
    val haryanaSuitability: String,
    val notes: String,
    val isPinned: Boolean
)

class BackupManager(private val repository: JarvisRepository) {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val adapter = moshi.adapter(JarvisBackupPayload::class.java).indent("  ")

    suspend fun exportToJson(): String {
        val payload = JarvisBackupPayload(
            notes = repository.getNotesSnapshot().map {
                BackupNote(
                    title = it.title,
                    content = it.content,
                    category = it.category,
                    tags = it.tags,
                    isPinned = it.isPinned,
                    isArchived = it.isArchived,
                    createdAt = it.createdAt
                )
            },
            tasks = repository.getTasksSnapshot().map {
                BackupTask(
                    title = it.title,
                    description = it.description,
                    category = it.category,
                    priority = it.priority,
                    isCompleted = it.isCompleted,
                    dueAt = it.dueAt,
                    createdAt = it.createdAt
                )
            },
            reminders = repository.getRemindersSnapshot().map {
                BackupReminder(
                    title = it.title,
                    notes = it.notes,
                    triggerAt = it.triggerAt,
                    repeatInterval = it.repeatInterval,
                    status = it.status
                )
            },
            businessIdeas = repository.getBusinessIdeasSnapshot().map {
                BackupBusinessIdea(
                    title = it.title,
                    summary = it.summary,
                    estimatedInvestmentInr = it.estimatedInvestmentInr,
                    landRequiredAcres = it.landRequiredAcres,
                    haryanaSuitability = it.haryanaSuitability,
                    notes = it.notes,
                    isPinned = it.isPinned
                )
            }
        )
        return adapter.toJson(payload)
    }

    suspend fun importFromJson(json: String): Result<String> = runCatching {
        val payload = adapter.fromJson(json)
            ?: error("Invalid JARVIS backup JSON format.")
        repository.restoreSnapshot(
            notes = payload.notes.map {
                SavedNoteEntity(
                    title = it.title,
                    content = it.content,
                    category = it.category,
                    tags = it.tags,
                    isPinned = it.isPinned,
                    isArchived = it.isArchived,
                    createdAt = it.createdAt
                )
            },
            tasks = payload.tasks.map {
                TaskEntity(
                    title = it.title,
                    description = it.description,
                    category = it.category,
                    priority = it.priority,
                    isCompleted = it.isCompleted,
                    status = if (it.isCompleted) "COMPLETED" else "PENDING",
                    dueAt = it.dueAt,
                    createdAt = it.createdAt
                )
            },
            reminders = payload.reminders.map {
                ReminderEntity(
                    title = it.title,
                    notes = it.notes,
                    triggerAt = it.triggerAt,
                    repeatInterval = it.repeatInterval,
                    status = it.status
                )
            },
            ideas = payload.businessIdeas.map {
                BusinessIdeaEntity(
                    title = it.title,
                    summary = it.summary,
                    estimatedInvestmentInr = it.estimatedInvestmentInr,
                    landRequiredAcres = it.landRequiredAcres,
                    haryanaSuitability = it.haryanaSuitability,
                    notes = it.notes,
                    isPinned = it.isPinned
                )
            }
        )
        "Restored ${payload.notes.size} notes, ${payload.tasks.size} tasks, ${payload.reminders.size} reminders, and ${payload.businessIdeas.size} business ideas."
    }
}
