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
    tableName = "conversation_sessions",
    indices = [Index(value = ["updatedAt"])]
)
data class ConversationSessionEntity(
    @PrimaryKey val id: String,
    val title: String,
    val language: String = "HINGLISH",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "live_conversation_turns",
    indices = [Index(value = ["conversationId"]), Index(value = ["timestamp"])]
)
data class LiveConversationTurnEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val conversationId: String,
    val conversationTitle: String,
    val userMessage: String,
    val aiResponse: String,
    val language: String = "HINGLISH",
    val providerLabel: String = "LOCAL",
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
