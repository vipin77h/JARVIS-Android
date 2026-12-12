package com.vipin77h.jarvis.core.command

enum class LanguageHint {
    ENGLISH,
    HINDI,
    HINGLISH
}

enum class JarvisIntentType {
    OPEN_APP,
    OPEN_WEBSITE,
    WEB_SEARCH,
    LAUNCH_NAVIGATION,
    CREATE_REMINDER,
    SAVE_NOTE,
    SAVE_BUSINESS_IDEA,
    SEARCH_MEMORY,
    CREATE_TASK,
    LIST_PENDING_TASKS,
    READ_NOTIFICATIONS,
    CHECK_EMAILS,
    CCSHAU_UPDATES,
    OPPORTUNITY_PLANNER,
    SPEAK_TIME,
    SET_ALARM,
    SHOW_ALARMS,
    PREPARE_WHATSAPP,
    OPEN_ANDROID_SETTINGS,
    BATTERY_SETTINGS,
    DAILY_BRIEFING,
    COMPOUND_MULTI_STEP,
    UNSUPPORTED_ACTION,
    AMBIGUOUS_CLARIFICATION,
    UNKNOWN
}

data class CommandMatch(
    val intent: JarvisIntentType,
    val confidence: Float,
    val languageHint: LanguageHint,
    val parameters: Map<String, String> = emptyMap(),
    val clarificationQuestion: String? = null,
    val subSteps: List<CommandMatch> = emptyList()
)

data class PendingSensitiveAction(
    val id: String,
    val title: String,
    val description: String,
    val actionType: JarvisIntentType,
    val payload: Map<String, String>
)

data class CommandExecutionResult(
    val replyText: String,
    val intent: JarvisIntentType,
    val confidence: Float,
    val languageHint: LanguageHint,
    val pendingConfirmation: PendingSensitiveAction? = null,
    val navigateToRoute: String? = null
)

/**
 * Extension point for optional Cloud AI integration.
 * Runs only when explicit user consent is granted and device is online.
 */
interface OptionalCloudAiEngine {
    val isConfigured: Boolean
    val statusLabel: String
    suspend fun assist(prompt: String): Result<String>
}

class DisabledCloudAiEngine : OptionalCloudAiEngine {
    override val isConfigured: Boolean = false
    override val statusLabel: String = "Offline Engine Active (Enable Cloud Gemini in Live Mode or Settings)"

    override suspend fun assist(prompt: String): Result<String> =
        Result.failure(IllegalStateException("Cloud AI is not enabled."))
}
