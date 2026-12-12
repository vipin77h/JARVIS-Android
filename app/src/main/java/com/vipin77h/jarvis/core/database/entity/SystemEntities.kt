package com.vipin77h.jarvis.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "conversation_history",
    indices = [Index(value = ["timestamp"]), Index(value = ["role"])]
)
data class ConversationHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String, // USER, JARVIS, SYSTEM
    val message: String,
    val languageHint: String = "HINGLISH",
    val matchedIntent: String? = null,
    val confidence: Float = 1.0f,
    val status: String = "DELIVERED",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "automation_rules",
    indices = [Index(value = ["isEnabled"]), Index(value = ["triggerType"])]
)
data class AutomationRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val triggerType: String, // DAILY_BRIEFING, PORTAL_SYNC, DEADLINE_REMINDER
    val scheduleLabel: String,
    val actionSummary: String,
    val isEnabled: Boolean = true,
    val requiresConfirmation: Boolean = true,
    val lastRunAt: Long? = null,
    val status: String = "READY",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "execution_logs",
    indices = [Index(value = ["module"]), Index(value = ["timestamp"])]
)
data class ExecutionLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val module: String,
    val action: String,
    val outcome: String, // SUCCESS, DENIED, ERROR, AWAITING_CONFIG
    val summary: String,
    val timestamp: Long = System.currentTimeMillis()
)
