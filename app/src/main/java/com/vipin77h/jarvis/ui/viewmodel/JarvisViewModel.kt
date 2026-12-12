package com.vipin77h.jarvis.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vipin77h.jarvis.JarvisApplication
import com.vipin77h.jarvis.core.automation.JarvisNotificationListenerService
import com.vipin77h.jarvis.core.briefing.DailyBriefingSummary
import com.vipin77h.jarvis.core.command.CommandExecutionResult
import com.vipin77h.jarvis.core.command.JarvisIntentType
import com.vipin77h.jarvis.core.command.PendingSensitiveAction
import com.vipin77h.jarvis.core.data.JarvisSettingsState
import com.vipin77h.jarvis.core.database.entity.AcademicNoticeEntity
import com.vipin77h.jarvis.core.database.entity.AutomationRuleEntity
import com.vipin77h.jarvis.core.database.entity.BusinessIdeaEntity
import com.vipin77h.jarvis.core.database.entity.ConversationHistoryEntity
import com.vipin77h.jarvis.core.database.entity.ExecutionLogEntity
import com.vipin77h.jarvis.core.database.entity.NotificationRecordEntity
import com.vipin77h.jarvis.core.database.entity.OpportunityEntity
import com.vipin77h.jarvis.core.database.entity.OpportunitySourceEntity
import com.vipin77h.jarvis.core.database.entity.ReminderEntity
import com.vipin77h.jarvis.core.database.entity.SavedNoteEntity
import com.vipin77h.jarvis.core.database.entity.TaskEntity
import com.vipin77h.jarvis.core.email.EmailIntelligenceSnapshot
import com.vipin77h.jarvis.core.opportunities.AgriBusinessEvaluation
import com.vipin77h.jarvis.core.opportunities.AgriBusinessRadarCatalog
import com.vipin77h.jarvis.core.planner.PlannerExecutionReport
import com.vipin77h.jarvis.core.voice.AssistantVoiceStatus
import com.vipin77h.jarvis.core.workers.JarvisWorkScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class JarvisViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as JarvisApplication).container
    private val repository = container.repository
    private val preferences = container.preferences
    private val automation = container.automationEngine
    private val voiceManager = container.voiceManager
    private val commandRegistry = container.commandRegistry
    private val portalMonitor = container.portalMonitor
    private val examAlertManager = container.examAlertManager
    private val taskPlanner = container.taskPlanner
    private val briefingBuilder = container.briefingBuilder
    private val gmailService = container.gmailService
    private val backupManager = container.backupManager

    val settings: StateFlow<JarvisSettingsState> = preferences.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), JarvisSettingsState())

    val notes: StateFlow<List<SavedNoteEntity>> = repository.activeNotes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tasks: StateFlow<List<TaskEntity>> = repository.tasks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reminders: StateFlow<List<ReminderEntity>> = repository.reminders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val businessIdeas: StateFlow<List<BusinessIdeaEntity>> = repository.businessIdeas
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notifications: StateFlow<List<NotificationRecordEntity>> = repository.notifications
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sources: StateFlow<List<OpportunitySourceEntity>> = repository.sources
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val opportunities: StateFlow<List<OpportunityEntity>> = repository.opportunities
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val academicNotices: StateFlow<List<AcademicNoticeEntity>> = repository.academicNotices
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val conversationHistory: StateFlow<List<ConversationHistoryEntity>> = repository.conversationHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val automationRules: StateFlow<List<AutomationRuleEntity>> = repository.automationRules
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val executionLogs: StateFlow<List<ExecutionLogEntity>> = repository.executionLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val voiceStatus: StateFlow<AssistantVoiceStatus> = voiceManager.status
    val partialTranscript: StateFlow<String> = voiceManager.partialTranscript
    val voiceAmplitude: StateFlow<Float> = voiceManager.amplitudeLevel
    val voiceError: StateFlow<String?> = voiceManager.lastError
    val voiceLatencyMs: StateFlow<Long?> = voiceManager.lastActivationLatencyMs

    private val _pendingConfirmation = MutableStateFlow<PendingSensitiveAction?>(null)
    val pendingConfirmation: StateFlow<PendingSensitiveAction?> = _pendingConfirmation.asStateFlow()

    private val _latestBriefing = MutableStateFlow<DailyBriefingSummary?>(null)
    val latestBriefing: StateFlow<DailyBriefingSummary?> = _latestBriefing.asStateFlow()

    private val _latestPlannerReport = MutableStateFlow<PlannerExecutionReport?>(null)
    val latestPlannerReport: StateFlow<PlannerExecutionReport?> = _latestPlannerReport.asStateFlow()

    private val _isSyncingPortals = MutableStateFlow(false)
    val isSyncingPortals: StateFlow<Boolean> = _isSyncingPortals.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _notificationAccessGranted = MutableStateFlow(automation.isNotificationListenerEnabled())
    val notificationAccessGranted: StateFlow<Boolean> = _notificationAccessGranted.asStateFlow()

    val agriEvaluations: List<AgriBusinessEvaluation> = AgriBusinessRadarCatalog.getHaryanaSmallScaleEvaluations()

    init {
        voiceManager.initializeTts("en-IN")
        refreshBriefing()
    }

    fun refreshPermissionSnapshot() {
        _notificationAccessGranted.value = automation.isNotificationListenerEnabled()
    }

    fun dismissBanner() {
        _statusBanner.value = null
    }

    fun showBanner(message: String) {
        _statusBanner.value = message
    }

    fun refreshBriefing(speakAloud: Boolean = false) {
        viewModelScope.launch {
            val briefing = briefingBuilder.buildBriefing()
            _latestBriefing.value = briefing
            if (speakAloud && settings.value.speakResponses) {
                voiceManager.speak(briefing.spokenText, settings.value.voiceLanguage)
            }
        }
    }

    fun toggleVoiceListening() {
        if (voiceStatus.value == AssistantVoiceStatus.LISTENING) {
            voiceManager.stopListening()
        } else {
            voiceManager.startListening(settings.value.voiceLanguage) { transcript ->
                submitCommand(transcript)
            }
        }
    }

    fun stopSpeaking() {
        voiceManager.stopSpeaking()
    }

    fun submitCommand(rawText: String) {
        val trimmed = rawText.trim()
        if (trimmed.isBlank()) return

        viewModelScope.launch {
            voiceManager.setThinking()
            val match = commandRegistry.recognize(trimmed)
            repository.appendConversation(
                role = "USER",
                message = trimmed,
                languageHint = match.languageHint.name,
                matchedIntent = match.intent.name,
                confidence = match.confidence
            )

            val result = executeCommandMatch(match.intent, match.parameters, match.clarificationQuestion, trimmed)
            repository.appendConversation(
                role = "JARVIS",
                message = result.replyText,
                languageHint = result.languageHint.name,
                matchedIntent = result.intent.name,
                confidence = result.confidence
            )

            if (result.pendingConfirmation != null) {
                _pendingConfirmation.value = result.pendingConfirmation
            }

            if (settings.value.speakResponses) {
                voiceManager.speak(result.replyText, settings.value.voiceLanguage)
            } else {
                voiceManager.setIdle()
            }
        }
    }

    private suspend fun executeCommandMatch(
        intent: JarvisIntentType,
        params: Map<String, String>,
        clarification: String?,
        original: String
    ): CommandExecutionResult {
        val lang = commandRegistry.detectLanguageHint(original)
        return when (intent) {
            JarvisIntentType.AMBIGUOUS_CLARIFICATION -> CommandExecutionResult(
                replyText = clarification ?: "Could you please clarify what you would like me to do?",
                intent = intent,
                confidence = 0.55f,
                languageHint = lang
            )

            JarvisIntentType.SPEAK_TIME -> {
                val timeStr = SimpleDateFormat("hh:mm a, EEEE dd MMM", Locale.ENGLISH).format(Date())
                CommandExecutionResult(
                    replyText = "The current time is $timeStr.",
                    intent = intent,
                    confidence = 0.95f,
                    languageHint = lang
                )
            }

            JarvisIntentType.OPEN_APP -> {
                val appName = params["appName"].orEmpty()
                val res = automation.launchAppByName(appName)
                val msg = res.getOrElse { it.message ?: "Unable to launch $appName." }
                repository.logAction("AUTOMATION", "OPEN_APP", if (res.isSuccess) "SUCCESS" else "ERROR", msg)
                CommandExecutionResult(msg, intent, 0.90f, lang)
            }

            JarvisIntentType.OPEN_WEBSITE -> {
                val url = params["url"].orEmpty()
                val res = automation.openWebsite(url)
                val msg = res.getOrElse { it.message ?: "Unable to open website." }
                repository.logAction("AUTOMATION", "OPEN_WEBSITE", if (res.isSuccess) "SUCCESS" else "ERROR", msg)
                CommandExecutionResult(msg, intent, 0.92f, lang)
            }

            JarvisIntentType.OPEN_ANDROID_SETTINGS -> {
                val target = params["target"] ?: "MAIN"
                val res = automation.openAndroidSettings(target)
                val msg = res.getOrElse { it.message ?: "Unable to open Android settings." }
                CommandExecutionResult(msg, intent, 0.89f, lang)
            }

            JarvisIntentType.SET_ALARM -> {
                val hour = params["hour"]?.toIntOrNull() ?: 6
                val minute = params["minute"]?.toIntOrNull() ?: 0
                val res = automation.setSystemAlarm(hour, minute)
                val msg = res.getOrElse { it.message ?: "Unable to open Clock alarm screen." }
                CommandExecutionResult(msg, intent, 0.92f, lang)
            }

            JarvisIntentType.CREATE_REMINDER -> {
                val title = params["title"].orEmpty()
                val triggerAt = params["triggerAt"]?.toLongOrNull() ?: (System.currentTimeMillis() + 3600_000L)
                val id = repository.saveReminder(title = title, triggerAt = triggerAt, notes = "Voice/Text command")
                automation.scheduleLocalReminder(id, "JARVIS Reminder", title, triggerAt)
                val formatted = SimpleDateFormat("dd MMM, hh:mm a", Locale.ENGLISH).format(Date(triggerAt))
                refreshBriefing()
                CommandExecutionResult(
                    replyText = "Reminder saved for $formatted: $title.",
                    intent = intent,
                    confidence = 0.91f,
                    languageHint = lang
                )
            }

            JarvisIntentType.SAVE_NOTE -> {
                val content = params["content"].orEmpty()
                val title = content.split(" ").take(5).joinToString(" ")
                val category = if ("exam" in content.lowercase() || "practical" in content.lowercase()) "ACADEMIC" else "GENERAL"
                repository.saveNote(title = title, content = content, category = category)
                CommandExecutionResult(
                    replyText = "Saved to your local JARVIS Memory under $category: \"$content\".",
                    intent = intent,
                    confidence = 0.90f,
                    languageHint = lang
                )
            }

            JarvisIntentType.SAVE_BUSINESS_IDEA -> {
                val title = params["title"].orEmpty()
                repository.saveBusinessIdea(title = title, summary = original)
                CommandExecutionResult(
                    replyText = "Saved business idea locally: \"$title\".",
                    intent = intent,
                    confidence = 0.89f,
                    languageHint = lang
                )
            }

            JarvisIntentType.CREATE_TASK -> {
                val title = params["title"].orEmpty()
                repository.saveTask(title = title)
                refreshBriefing()
                CommandExecutionResult(
                    replyText = "Added task: \"$title\".",
                    intent = intent,
                    confidence = 0.90f,
                    languageHint = lang
                )
            }

            JarvisIntentType.LIST_PENDING_TASKS -> {
                val pending = repository.getPendingTasks()
                val msg = if (pending.isEmpty()) {
                    "You have no pending tasks right now."
                } else {
                    "You have ${pending.size} pending task(s): " +
                        pending.take(5).joinToString("; ") { it.title }
                }
                CommandExecutionResult(msg, intent, 0.92f, lang)
            }

            JarvisIntentType.SEARCH_MEMORY -> {
                val query = params["query"].orEmpty()
                val filter = params["filter"]
                if (filter == "IDEAS") {
                    val ideas = businessIdeas.value
                    val msg = if (ideas.isEmpty()) {
                        "No saved business ideas yet. Check the Agri Radar tab for Haryana 10-acre low-investment models."
                    } else {
                        "Saved business ideas (${ideas.size}): " + ideas.take(4).joinToString("; ") { it.title }
                    }
                    CommandExecutionResult(msg, intent, 0.90f, lang)
                } else {
                    val matchedNotes = if (query.isBlank()) notes.value else repository.searchNotes(query)
                    val msg = if (matchedNotes.isEmpty()) {
                        "No saved notes matched \"$query\"."
                    } else {
                        "Found ${matchedNotes.size} note(s): " +
                            matchedNotes.take(4).joinToString("; ") { "${it.title}: ${it.content}" }
                    }
                    CommandExecutionResult(msg, intent, 0.88f, lang)
                }
            }

            JarvisIntentType.READ_NOTIFICATIONS -> {
                val enabled = automation.isNotificationListenerEnabled()
                _notificationAccessGranted.value = enabled
                val items = notifications.value
                val msg = when {
                    !enabled -> "Notification Access is not enabled yet. Open the Alerts tab or Android Notification Settings to authorize JARVIS."
                    items.isEmpty() -> "Notification Access is active, and no unread non-OTP alerts have been captured yet."
                    else -> "Latest alerts (${items.size}): " +
                        items.take(3).joinToString("; ") { "[${it.classification}] ${it.appLabel}: ${it.title}" }
                }
                CommandExecutionResult(msg, intent, 0.91f, lang)
            }

            JarvisIntentType.CHECK_EMAILS -> {
                val snapshot = getEmailIntelligenceSnapshot()
                val msg = if (snapshot.permittedGmailAlerts.isEmpty()) {
                    "Gmail API OAuth is awaiting external configuration (never uses your password). No permitted Gmail alerts captured yet."
                } else {
                    "Gmail OAuth API is awaiting configuration, but ${snapshot.permittedGmailAlerts.size} Gmail notification(s) were captured: " +
                        snapshot.permittedGmailAlerts.take(3).joinToString("; ") { it.title }
                }
                CommandExecutionResult(msg, intent, 0.90f, lang)
            }

            JarvisIntentType.CCSHAU_UPDATES -> {
                val report = taskPlanner.executeOpportunityAndReminderWorkflow(original)
                _latestPlannerReport.value = report
                val notices = repository.academicNotices.first()
                val eligibleOpps = repository.opportunities.first().filter {
                    it.domain == "EXAM_RADAR" && it.eligibilityCategory != "NOT_ELIGIBLE"
                }
                val msg = buildString {
                    append("All-India B.Sc. Agriculture & CCSHAU Radar: ${eligibleOpps.size} eligible exam/recruitment items and ${notices.size} academic notices tracked. ")
                    if (eligibleOpps.isNotEmpty()) {
                        append("Top matches: ${eligibleOpps.take(3).joinToString("; ") { "${it.title} (${it.eligibilityCategory})" }}.")
                    }
                }
                CommandExecutionResult(msg, intent, 0.92f, lang)
            }

            JarvisIntentType.OPPORTUNITY_PLANNER -> {
                val lower = original.lowercase()
                val report = if ("email" in lower && "exam" in lower) {
                    taskPlanner.executeExamAndEmailSummaryWorkflow()
                } else {
                    taskPlanner.executeOpportunityAndReminderWorkflow(original)
                }
                _latestPlannerReport.value = report
                refreshBriefing()
                CommandExecutionResult(report.summary, intent, 0.92f, lang)
            }

            JarvisIntentType.PREPARE_WHATSAPP -> {
                val recipient = params["recipient"] ?: "Contact"
                val body = params["body"].orEmpty()
                val pending = PendingSensitiveAction(
                    id = UUID.randomUUID().toString(),
                    title = "Confirm WhatsApp Draft",
                    description = "Recipient hint: $recipient\nDraft: \"$body\"\n\nJARVIS never sends messages silently. Choose how to proceed:",
                    actionType = JarvisIntentType.PREPARE_WHATSAPP,
                    payload = mapOf("recipient" to recipient, "body" to body)
                )
                CommandExecutionResult(
                    replyText = "Prepared WhatsApp draft for $recipient: \"$body\". Please confirm before opening WhatsApp or Sharesheet.",
                    intent = intent,
                    confidence = 0.91f,
                    languageHint = lang,
                    pendingConfirmation = pending
                )
            }

            JarvisIntentType.DAILY_BRIEFING -> {
                val briefing = briefingBuilder.buildBriefing()
                _latestBriefing.value = briefing
                CommandExecutionResult(briefing.spokenText, intent, 0.94f, lang)
            }

            JarvisIntentType.UNKNOWN -> CommandExecutionResult(
                replyText = "Offline engine could not confidently match \"$original\". Try commands like \"WhatsApp kholo\", \"Kal mujhe exam ki yaad dilana\", \"Remember my practical exam\", or \"CCSHAU updates batao\". (Cloud AI is disabled in V1.)",
                intent = intent,
                confidence = 0.25f,
                languageHint = lang
            )
        }
    }

    fun confirmPendingAction(useSharesheet: Boolean = false) {
        val action = _pendingConfirmation.value ?: return
        _pendingConfirmation.value = null
        viewModelScope.launch {
            if (action.actionType == JarvisIntentType.PREPARE_WHATSAPP) {
                val body = action.payload["body"].orEmpty()
                val res = if (useSharesheet) {
                    automation.shareTextViaSharesheet("Share JARVIS Draft", body)
                } else {
                    automation.openWhatsAppWithPreparedText(body)
                }
                val msg = res.getOrElse { it.message ?: "Unable to open target app." }
                repository.logAction("WHATSAPP", "OPEN_DRAFT", if (res.isSuccess) "SUCCESS" else "ERROR", msg)
                _statusBanner.value = msg
            }
        }
    }

    fun dismissPendingAction() {
        _pendingConfirmation.value = null
    }

    fun getEmailIntelligenceSnapshot(): EmailIntelligenceSnapshot =
        gmailService.getStatus(notifications.value)

    fun syncAllOfficialPortals() {
        if (_isSyncingPortals.value) return
        viewModelScope.launch {
            _isSyncingPortals.value = true
            val enabledSources = repository.getEnabledSources()
            val knownUrls = repository.getKnownOpportunityUrls()
            var succeeded = 0
            var itemsCount = 0
            var discoveredCount = 0
            enabledSources.forEach { source ->
                val result = portalMonitor.syncSource(source, knownUrls)
                if (result.isSuccess) {
                    succeeded++
                    val syncResult = result.getOrThrow()
                    repository.upsertAcademicNotices(syncResult.notices)
                    repository.upsertOpportunities(syncResult.opportunities)
                    repository.addDiscoveredSources(syncResult.discoveredSources)
                    discoveredCount += syncResult.discoveredSources.size
                    itemsCount += syncResult.notices.size + syncResult.opportunities.size
                    repository.updateSourceCheck(
                        source.id,
                        System.currentTimeMillis(),
                        "OK (${syncResult.notices.size + syncResult.opportunities.size} items)"
                    )
                } else {
                    repository.updateSourceCheck(
                        source.id,
                        System.currentTimeMillis(),
                        "Offline/Error: ${result.exceptionOrNull()?.message?.take(45)}"
                    )
                }
            }
            val alerted = examAlertManager.notifyNewlyDiscoveredEligible()
            val msg = if (succeeded > 0) {
                "Synced $succeeded/${enabledSources.size} All-India portals ($itemsCount items, $discoveredCount new sources, $alerted alerts)."
            } else {
                "Could not reach official portals (device offline or portal timeout). Verified local baseline & cache remain available."
            }
            preferences.updateSyncMetadata(System.currentTimeMillis(), msg)
            repository.logAction("RADAR", "MANUAL_PORTAL_SYNC", if (succeeded > 0) "SUCCESS" else "ERROR", msg)
            _statusBanner.value = msg
            refreshBriefing()
            _isSyncingPortals.value = false
        }
    }

    fun addCustomOfficialSource(name: String, organization: String, rawUrl: String, category: String) {
        val cleanUrl = rawUrl.trim().let { if (it.startsWith("http://") || it.startsWith("https://")) it else "https://$it" }
        if (name.isBlank() || cleanUrl.length < 10) return
        viewModelScope.launch {
            val isOfficial = portalMonitor.isOfficialAuthorityUrl(cleanUrl)
            repository.addDiscoveredSources(
                listOf(
                    com.vipin77h.jarvis.core.database.entity.OpportunitySourceEntity(
                        name = name.trim(),
                        organization = organization.ifBlank { name }.trim(),
                        url = cleanUrl,
                        category = category,
                        isOfficial = isOfficial
                    )
                )
            )
            _statusBanner.value = if (isOfficial) {
                "Added official portal '$name' to All-India monitor."
            } else {
                "Added '$name' as third-party discovery source (official portal verification still required)."
            }
        }
    }

    fun toggleSourceEnabled(sourceId: Long, enabled: Boolean) {
        viewModelScope.launch { repository.setSourceEnabled(sourceId, enabled) }
    }

    fun scheduleOpportunityReminder(opp: OpportunityEntity) {
        viewModelScope.launch {
            val scheduledExact = examAlertManager.scheduleDeadlineReminderIfExplicit(opp)
            if (scheduledExact) {
                _statusBanner.value = "Scheduled deadline alert 48h before ${opp.deadline}."
            } else {
                val triggerAt = System.currentTimeMillis() + 24 * 60 * 60 * 1000L
                val id = repository.saveReminder(
                    title = "Verify deadline: ${opp.title.take(55)}",
                    triggerAt = triggerAt,
                    notes = "${opp.organization} | ${opp.officialUrl}",
                    relatedEntityId = opp.id,
                    relatedEntityType = "OPPORTUNITY"
                )
                automation.scheduleLocalReminder(id, "JARVIS Exam Reminder", opp.title, triggerAt)
                _statusBanner.value = "Scheduled 24h follow-up reminder to verify ${opp.organization}."
            }
            refreshBriefing()
        }
    }

    // Direct UI actions
    fun addNote(title: String, content: String, category: String = "GENERAL") {
        if (title.isBlank() && content.isBlank()) return
        viewModelScope.launch {
            repository.saveNote(
                title = title.ifBlank { content.take(32) },
                content = content.ifBlank { title },
                category = category
            )
            _statusBanner.value = "Note saved locally."
        }
    }

    fun toggleNotePinned(note: SavedNoteEntity) {
        viewModelScope.launch {
            repository.updateNote(note.copy(isPinned = !note.isPinned))
        }
    }

    fun archiveNote(note: SavedNoteEntity) {
        viewModelScope.launch {
            repository.updateNote(note.copy(isArchived = true))
        }
    }

    fun deleteNote(id: Long) {
        viewModelScope.launch { repository.deleteNote(id) }
    }

    fun addTask(title: String, priority: String = "MEDIUM", category: String = "PERSONAL") {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.saveTask(title = title, priority = priority, category = category)
            refreshBriefing()
        }
    }

    fun toggleTask(task: TaskEntity) {
        viewModelScope.launch {
            repository.toggleTaskComplete(task)
            refreshBriefing()
        }
    }

    fun deleteTask(id: Long) {
        viewModelScope.launch {
            repository.deleteTask(id)
            refreshBriefing()
        }
    }

    fun addReminder(title: String, delayMinutes: Long, notes: String = "") {
        if (title.isBlank()) return
        viewModelScope.launch {
            val triggerAt = System.currentTimeMillis() + delayMinutes * 60_000L
            val id = repository.saveReminder(title = title, triggerAt = triggerAt, notes = notes)
            automation.scheduleLocalReminder(id, "JARVIS Reminder", title, triggerAt)
            refreshBriefing()
            _statusBanner.value = "Reminder scheduled in $delayMinutes min."
        }
    }

    fun deleteReminder(id: Long) {
        viewModelScope.launch {
            repository.deleteReminder(id)
            refreshBriefing()
        }
    }

    fun addBusinessIdea(title: String, summary: String, investmentInr: Long, landAcres: Double) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.saveBusinessIdea(title, summary, investmentInr, landAcres)
            _statusBanner.value = "Business idea saved."
        }
    }

    fun deleteBusinessIdea(id: Long) {
        viewModelScope.launch { repository.deleteBusinessIdea(id) }
    }

    fun toggleSaveOpportunity(item: OpportunityEntity) {
        viewModelScope.launch { repository.toggleSaveOpportunity(item) }
    }

    fun openExternalUrl(url: String) {
        automation.openWebsite(url).onFailure {
            _statusBanner.value = it.message ?: "Unable to open URL."
        }
    }

    fun openNotificationListenerSettings() {
        automation.openAndroidSettings("NOTIFICATION_LISTENER")
    }

    fun markNotificationRead(id: Long) {
        viewModelScope.launch { repository.markNotificationHandled(id) }
    }

    fun replyToNotification(record: NotificationRecordEntity, replyText: String) {
        if (replyText.isBlank()) return
        viewModelScope.launch {
            val result = JarvisNotificationListenerService.sendReplyWithConfirmation(record.id, replyText)
            if (result.isSuccess) {
                repository.markNotificationHandled(record.id, "REPLIED")
                repository.logAction("NOTIFICATIONS", "DIRECT_REPLY", "SUCCESS", "Replied to ${record.appLabel}")
                _statusBanner.value = result.getOrNull()
            } else {
                _statusBanner.value = result.exceptionOrNull()?.message
            }
        }
    }

    fun createReminderFromNotification(record: NotificationRecordEntity) {
        addReminder(
            title = "Follow up: ${record.appLabel} — ${record.title}",
            delayMinutes = 120,
            notes = record.bodyPreview
        )
    }

    fun prepareWhatsAppDraft(recipient: String, text: String) {
        if (text.isBlank()) return
        _pendingConfirmation.value = PendingSensitiveAction(
            id = UUID.randomUUID().toString(),
            title = "Confirm WhatsApp Draft",
            description = "Recipient: ${recipient.ifBlank { "Choose in WhatsApp" }}\nMessage: \"$text\"",
            actionType = JarvisIntentType.PREPARE_WHATSAPP,
            payload = mapOf("recipient" to recipient, "body" to text)
        )
    }

    fun addCalendarEventForNotice(title: String, notes: String) {
        automation.addCalendarEvent(
            title = title,
            startMillis = System.currentTimeMillis() + 24 * 60 * 60 * 1000L,
            notes = notes
        ).onFailure {
            _statusBanner.value = it.message
        }
    }

    // Settings & Security
    fun setVoiceLanguage(langTag: String) {
        viewModelScope.launch {
            preferences.setVoiceLanguage(langTag)
            voiceManager.applyTtsLanguage(langTag)
        }
    }

    fun setSpeakResponses(enabled: Boolean) {
        viewModelScope.launch { preferences.setSpeakResponses(enabled) }
    }

    fun setBiometricLock(enabled: Boolean) {
        viewModelScope.launch { preferences.setBiometricLock(enabled) }
    }

    fun setBackgroundMonitoring(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setBackgroundMonitoring(enabled)
            if (enabled) {
                JarvisWorkScheduler.scheduleAll(getApplication())
            } else {
                JarvisWorkScheduler.cancelAll(getApplication())
            }
        }
    }

    fun toggleExcludedPackage(packageName: String, excluded: Boolean) {
        viewModelScope.launch { preferences.toggleExcludedPackage(packageName, excluded) }
    }

    fun toggleAutomationRule(id: Long, enabled: Boolean) {
        viewModelScope.launch { repository.setAutomationRuleEnabled(id, enabled) }
    }

    suspend fun exportBackupJson(): String = backupManager.exportToJson()

    fun importBackupJson(json: String) {
        viewModelScope.launch {
            val res = backupManager.importFromJson(json)
            _statusBanner.value = res.getOrElse { "Restore failed: ${it.message}" }
        }
    }

    fun clearAllLocalData() {
        viewModelScope.launch {
            repository.clearAllUserData()
            refreshBriefing()
            _statusBanner.value = "All local user records cleared."
        }
    }

    fun cloudAiStatusLabel(): String = container.cloudAiEngine.statusLabel

    override fun onCleared() {
        super.onCleared()
        voiceManager.release()
    }
}
