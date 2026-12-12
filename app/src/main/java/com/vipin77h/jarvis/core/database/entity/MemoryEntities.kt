package com.vipin77h.jarvis.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "user_preferences",
    indices = [Index(value = ["key"], unique = true)]
)
data class UserPreferenceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val key: String,
    val value: String,
    val category: String = "GENERAL",
    val isEncrypted: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "saved_notes",
    indices = [Index(value = ["category"]), Index(value = ["isPinned"]), Index(value = ["isArchived"])]
)
data class SavedNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String,
    val category: String = "GENERAL",
    val tags: String = "",
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val status: String = "ACTIVE",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "tasks",
    indices = [Index(value = ["status"]), Index(value = ["dueAt"]), Index(value = ["priority"])]
)
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val category: String = "PERSONAL",
    val priority: String = "MEDIUM",
    val status: String = "PENDING",
    val dueAt: Long? = null,
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "reminders",
    indices = [Index(value = ["triggerAt"]), Index(value = ["status"])]
)
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val notes: String = "",
    val triggerAt: Long,
    val repeatInterval: String = "NONE",
    val status: String = "SCHEDULED",
    val relatedEntityId: Long? = null,
    val relatedEntityType: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "business_ideas",
    indices = [Index(value = ["status"]), Index(value = ["haryanaSuitability"])]
)
data class BusinessIdeaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val summary: String,
    val estimatedInvestmentInr: Long = 0,
    val landRequiredAcres: Double = 0.0,
    val haryanaSuitability: String = "HIGH",
    val notes: String = "",
    val status: String = "SAVED",
    val isPinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
