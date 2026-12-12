package com.vipin77h.jarvis.ui.viewmodel

import android.app.Application
import android.content.pm.PackageManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vipin77h.jarvis.JarvisApplication
import com.vipin77h.jarvis.core.ai.LiveTurnProgress
import com.vipin77h.jarvis.core.automation.JarvisNotificationListenerService
import com.vipin77h.jarvis.core.briefing.DailyBriefingSummary
import com.vipin77h.jarvis.core.command.CommandExecutionResult
import com.vipin77h.jarvis.core.command.CommandMatch
import com.vipin77h.jarvis.core.command.JarvisIntentType
import com.vipin77h.jarvis.core.command.PendingSensitiveAction
import com.vipin77h.jarvis.core.data.JarvisSettingsState
import com.vipin77h.jarvis.core.database.entity.AcademicNoticeEntity
import com.vipin77h.jarvis.core.database.entity.AutomationRuleEntity
import com.vipin77h.jarvis.core.database.entity.BusinessIdeaEntity
import com.vipin77h.jarvis.core.database.entity.ConversationHistoryEntity
import com.vipin77h.jarvis.core.database.entity.ConversationSessionEntity
import com.vipin77h.jarvis.core.database.entity.ExecutionLogEntity
import com.vipin77h.jarvis.core.database.entity.LiveConversationTurnEntity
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
import com.vipin77h.jarvis.core.voice.JarvisVoiceManager
import com.vipin77h.jarvis.core.voice.JarvisWakeWordService
import com.vipin77h.jarvis.core.voice.VoiceOptionInfo
import com.vipin77h.jarvis.core.voice.WakeServiceStatus
import com.vipin77h.jarvis.core.workers.JarvisWorkScheduler
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class AssistantMode {
    COMMAND,
    LIVE_CONVERSATION
}

@OptIn(ExperimentalCoroutinesApi::class)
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
    private val conversationEngine = container.conversationEngine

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

    val conversationSessions: StateFlow<List<ConversationSessionEntity>> = repository.conversationSessions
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
    val availableVoices: StateFlow<List<VoiceOptionInfo>> = voiceManager.availableVoices

    val wakeServiceStatus: StateFlow<WakeServiceStatus> = JarvisWakeWordService.serviceStatus
    val wakeStandbyAmplitude: StateFlow<Float> = JarvisWakeWordService.standbyAmplitude

    private val _assistantMode = MutableStateFlow(AssistantMode.COMMAND)
    val assistantMode: StateFlow<AssistantMode> = _assistantMode.asStateFlow()

    private val _activeSessionId = MutableStateFlow(UUID.randomUUID().toString())
    val activeSessionId: StateFlow<String> = _activeSessionId.asStateFlow()

    val activeLiveTurns: StateFlow<List<LiveConversationTurnEntity>> = _activeSessionId
        .flatMapLatest { sessionId -> repository.observeLiveTurns(sessionId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isLiveCallActive = MutableStateFlow(false)
    val isLiveCallActive: StateFlow<Boolean> = _isLiveCallActive.asStateFlow()

    private val _isLiveMuted = MutableStateFlow(false)
    val isLiveMuted: StateFlow<Boolean> = _isLiveMuted.asStateFlow()

    private val _streamingReplyText = MutableStateFlow("")
    val streamingReplyText: StateFlow<String> = _streamingReplyText.asStateFlow()

    private val _liveErrorBanner = MutableStateFlow<String?>(null)
    val liveErrorBanner: StateFlow<String?> = _liveErrorBanner.asStateFlow()

    private val _historySearchResults = MutableStateFlow<List<LiveConversationTurnEntity>>(emptyList())
    val historySearchResults: StateFlow<List<LiveConversationTurnEntity>> = _historySearchResults.asStateFlow()

    private val _isCalibratingWakeWord = MutableStateFlow(false)
    val isCalibratingWakeWord: StateFlow<Boolean> = _isCalibratingWakeWord.asStateFlow()

    private val _ignoringBatteryOptimizations = MutableStateFlow(automation.isIgnoringBatteryOptimizations())
    val ignoringBatteryOptimizations: StateFlow<Boolean> = _ignoringBatteryOptimizations.asStateFlow()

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

    private val _navigationRequests = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val navigationRequests: SharedFlow<String> = _navigationRequests.asSharedFlow()

    val agriEvaluations: List<AgriBusinessEvaluation> = AgriBusinessRadarCatalog.getHaryanaSmallScaleEvaluations()

    private var liveTurnJob: Job? = null

    init {
        voiceManager.initializeTts("en-IN")
        refreshBriefing()
        observeWakeEvents()
        observeVoiceConfigChanges()
        restoreWakeServiceIfEnabled()
    }

    private fun observeVoiceConfigChanges() {
        viewModelScope.launch {
            preferences.settingsFlow.collect { s ->
                voiceManager.updateVoiceConfig(
                    languageTag = s.voiceLanguage,
                    speechRate = s.voiceSpeechRate,
                    speechPitch = s.voicePitch,
                    preferredVoiceName = s.preferredTtsVoiceName,
                    soundFeedbackEnabled = s.voiceSoundFeedbackEnabled,
                    inactivityTimeoutSec = s.liveInactivityTimeoutSec
                )
            }
        }
    }

    private fun observeWakeEvents() {
        viewModelScope.launch {
            JarvisWakeWordService.wakeEvents.collect {
                onWakeWordTriggered()
            }
        }
    }

    private fun restoreWakeServiceIfEnabled() {
        viewModelScope.launch {
            val s = preferences.settingsFlow.first()
            val hasMic = getApplication<Application>()
                .checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
            if (s.wakeWordEnabled && hasMic && wakeServiceStatus.value == WakeServiceStatus.STOPPED) {
                JarvisWakeWordService.start(getApplication())
            }
        }
    }

    fun refreshPermissionSnapshot() {
        _notificationAccessGranted.value = automation.isNotificationListenerEnabled()
        _ignoringBatteryOptimizations.value = automation.isIgnoringBatteryOptimizations()
    }

    fun dismissBanner() {
        _statusBanner.value = null
    }

    fun showBanner(message: String) {
        _statusBanner.value = message
    }

    fun setAssistantMode(mode: AssistantMode) {
        if (_assistantMode.value == mode) return
        if (mode == AssistantMode.COMMAND && _isLiveCallActive.value) {
            endLiveConversation()
        }
        _assistantMode.value = mode
    }

    fun onWakeWordTriggered() {
        _assistantMode.value = AssistantMode.LIVE_CONVERSATION
        _isLiveCallActive.value = true
        _isLiveMuted.value = false
        _liveErrorBanner.value = null
        _navigationRequests.tryEmit("assistant")
        JarvisWakeWordService.pauseForActiveConversation(getApplication())

        if (settings.value.speakResponses) {
            voiceManager.speak("Yes, I'm listening.", settings.value.voiceLanguage) {
                if (_isLiveCallActive.value && !_isLiveMuted.value) {
                    startLiveListeningTurn()
                }
            }
        } else {
            startLiveListeningTurn()
        }
    }

    fun startLiveConversation() {
        _assistantMode.value = AssistantMode.LIVE_CONVERSATION
        _isLiveCallActive.value = true
        _isLiveMuted.value = false
        _liveErrorBanner.value = null
        JarvisWakeWordService.pauseForActiveConversation(getApplication())
        startLiveListeningTurn()
    }

    fun endLiveConversation() {
        liveTurnJob?.cancel()
        liveTurnJob = null
        _isLiveCallActive.value = false
        _isLiveMuted.value = false
        _streamingReplyText.value = ""
        voiceManager.stopListening(preserveContinuousMode = false)
        voiceManager.stopSpeaking()
        if (settings.value.wakeWordEnabled) {
            JarvisWakeWordService.resumeAfterConversation(getApplication())
            voiceManager.setIdle(wakeStandby = true)
        } else {
            voiceManager.setIdle(wakeStandby = false)
        }
    }

    fun toggleLiveMute() {
        val nextMuted = !_isLiveMuted.value
        _isLiveMuted.value = nextMuted
        if (nextMuted) {
            voiceManager.stopListening(preserveContinuousMode = false)
        } else if (_isLiveCallActive.value) {
            startLiveListeningTurn()
        }
    }

    fun interruptSpeakingAndListen() {
        liveTurnJob?.cancel()
        liveTurnJob = null
        _streamingReplyText.value = ""
        _isLiveCallActive.value = true
        _isLiveMuted.value = false
        voiceManager.interruptAndListen(
            languageTag = settings.value.voiceLanguage,
            continuousMode = true,
            onInactivityTimeout = { handleLiveInactivityTimeout() },
            onErrorExhausted = { err ->
                _liveErrorBanner.value = err
            },
            onResult = { transcript ->
                submitLiveMessage(transcript)
            }
        )
    }

    private fun handleLiveInactivityTimeout() {
        _isLiveCallActive.value = false
        _isLiveMuted.value = false
        if (settings.value.wakeWordEnabled) {
            JarvisWakeWordService.resumeAfterConversation(getApplication())
            voiceManager.setIdle(wakeStandby = true)
            _statusBanner.value = "Live listening paused after inactivity. Say \"Hey JARVIS\" anytime."
        } else {
            voiceManager.setIdle(wakeStandby = false)
            _statusBanner.value = "Live listening paused after inactivity. Tap Start Live Voice to resume."
        }
    }

    private fun startLiveListeningTurn() {
        if (!_isLiveCallActive.value || _isLiveMuted.value) return
        _liveErrorBanner.value = null
        voiceManager.startListening(
            languageTag = settings.value.voiceLanguage,
            continuousMode = true,
            onInactivityTimeout = { handleLiveInactivityTimeout() },
            onErrorExhausted = { err ->
                _liveErrorBanner.value = err
            },
            onResult = { transcript ->
                submitLiveMessage(transcript)
            }
        )
    }

    fun submitLiveMessage(rawInput: String) {
        val clean = rawInput.trim()
        if (clean.isBlank()) return
        liveTurnJob?.cancel()
        _liveErrorBanner.value = null
        _streamingReplyText.value = ""
        voiceManager.setThinking()

        liveTurnJob = viewModelScope.launch {
            val sessionId = _activeSessionId.value
            val snapshot = repository.getLiveTurnsSnapshot(sessionId)
            val currentSettings = settings.value
            val sessionTitle = snapshot.firstOrNull()?.conversationTitle ?: clean.take(48)

            conversationEngine.processLiveTurn(
                userInput = clean,
                recentTurns = snapshot,
                ownerName = currentSettings.ownerName,
                preferredVoiceLanguage = currentSettings.voiceLanguage,
                cloudAiConsentGranted = currentSettings.cloudAiConsentGranted,
                executeDeviceCommand = { match, raw ->
                    updateVisualStateForIntent(match.intent)
                    executeCommandMatch(match.intent, match.parameters, match.clarificationQuestion, raw, match.subSteps)
                }
            ).collect { progress ->
                when (progress) {
                    is LiveTurnProgress.StreamingText -> {
                        _streamingReplyText.value = progress.text
                    }
                    is LiveTurnProgress.Finished -> {
                        _streamingReplyText.value = ""
                        val res = progress.result
                        if (res.isError) {
                            _liveErrorBanner.value = res.replyText
                        }

                        if (currentSettings.saveConversationsEnabled && !res.isError) {
                            repository.saveLiveTurn(
                                conversationId = sessionId,
                                conversationTitle = sessionTitle,
                                userMessage = res.userMessage,
                                aiResponse = res.replyText,
                                language = res.languageHint.name,
                                providerLabel = res.providerLabel
                            )
                        }

                        val shouldResumeAutoListen = _isLiveCallActive.value &&
                            !_isLiveMuted.value &&
                            !res.requiresCloudConsent &&
                            !res.isError

                        val spokenTag = JarvisVoiceManager.resolveReplyLanguageTag(
                            replyText = res.replyText,
                            detectedHint = res.languageHint,
                            preferredLanguageTag = currentSettings.voiceLanguage,
                            autoDetectLanguage = currentSettings.autoDetectLanguage
                        )

                        if (currentSettings.speakResponses) {
                            voiceManager.speak(res.replyText, spokenTag) {
                                if (shouldResumeAutoListen) {
                                    startLiveListeningTurn()
                                } else {
                                    voiceManager.setIdle(wakeStandby = currentSettings.wakeWordEnabled && !_isLiveCallActive.value)
                                }
                            }
                        } else if (shouldResumeAutoListen) {
                            startLiveListeningTurn()
                        } else {
                            voiceManager.setIdle(wakeStandby = currentSettings.wakeWordEnabled && !_isLiveCallActive.value)
                        }
                    }
                }
            }
        }
    }

    private fun updateVisualStateForIntent(intent: JarvisIntentType) {
        when (intent) {
            JarvisIntentType.WEB_SEARCH,
            JarvisIntentType.CCSHAU_UPDATES,
            JarvisIntentType.OPPORTUNITY_PLANNER,
            JarvisIntentType.SEARCH_MEMORY -> voiceManager.setSearching()
            JarvisIntentType.OPEN_APP,
            JarvisIntentType.OPEN_WEBSITE,
            JarvisIntentType.LAUNCH_NAVIGATION,
            JarvisIntentType.CREATE_REMINDER,
            JarvisIntentType.SAVE_NOTE,
            JarvisIntentType.SAVE_BUSINESS_IDEA,
            JarvisIntentType.CREATE_TASK,
            JarvisIntentType.SET_ALARM,
            JarvisIntentType.SHOW_ALARMS,
            JarvisIntentType.OPEN_ANDROID_SETTINGS,
            JarvisIntentType.BATTERY_SETTINGS,
            JarvisIntentType.PREPARE_WHATSAPP,
            JarvisIntentType.COMPOUND_MULTI_STEP -> voiceManager.setExecuting()
            else -> voiceManager.setThinking()
        }
    }

    fun startNewLiveSession() {
        liveTurnJob?.cancel()
        _streamingReplyText.value = ""
        _liveErrorBanner.value = null
        _activeSessionId.value = UUID.randomUUID().toString()
    }

    fun selectLiveSession(sessionId: String) {
        liveTurnJob?.cancel()
        _streamingReplyText.value = ""
        _liveErrorBanner.value = null
        _activeSessionId.value = sessionId
    }

    fun deleteLiveSession(sessionId: String) {
        viewModelScope.launch {
            repository.deleteConversationSession(sessionId)
            if (_activeSessionId.value == sessionId) {
                _activeSessionId.value = UUID.randomUUID().toString()
            }
            _statusBanner.value = "Conversation deleted."
        }
    }

    fun clearAllLiveSessions() {
        viewModelScope.launch {
            repository.clearAllLiveConversations()
            _activeSessionId.value = UUID.randomUUID().toString()
            _historySearchResults.value = emptyList()
            _statusBanner.value = "All live conversation history cleared."
        }
    }

    fun searchLiveHistory(query: String) {
        viewModelScope.launch {
            _historySearchResults.value = repository.searchLiveConversationHistory(query)
        }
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
        if (_assistantMode.value == AssistantMode.LIVE_CONVERSATION) {
            if (_isLiveCallActive.value) endLiveConversation() else startLiveConversation()
            return
        }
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

    fun onAppBackgrounded() {
        // Release active SpeechRecognizer on background unless dedicated wake-word FGS handles standby.
        if (voiceStatus.value == AssistantVoiceStatus.LISTENING) {
            voiceManager.stopListening(preserveContinuousMode = false)
        }
        if (_isLiveCallActive.value) {
            endLiveConversation()
        } else {
            voiceManager.stopSpeaking()
        }
    }

    fun submitCommand(rawText: String) {
        val trimmed = rawText.trim()
        if (trimmed.isBlank()) return
        if (_assistantMode.value == AssistantMode.LIVE_CONVERSATION) {
            submitLiveMessage(trimmed)
            return
        }

        viewModelScope.launch {
            voiceManager.setThinking()
            val match = commandRegistry.recognize(trimmed)
            updateVisualStateForIntent(match.intent)
            repository.appendConversation(
                role = "USER",
                message = trimmed,
                languageHint = match.languageHint.name,
                matchedIntent = match.intent.name,
                confidence = match.confidence
            )

            val result = executeCommandMatch(
                intent = match.intent,
                params = match.parameters,
                clarification = match.clarificationQuestion,
                original = trimmed,
                subSteps = match.subSteps
            )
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

            val currentSettings = settings.value
            val spokenTag = JarvisVoiceManager.resolveReplyLanguageTag(
                replyText = result.replyText,
                detectedHint = result.languageHint,
                preferredLanguageTag = currentSettings.voiceLanguage,
                autoDetectLanguage = currentSettings.autoDetectLanguage
            )
            if (currentSettings.speakResponses) {
                voiceManager.speak(result.replyText, spokenTag)
            } else {
                voiceManager.setIdle(wakeStandby = currentSettings.wakeWordEnabled)
            }
        }
    }

    private suspend fun executeCommandMatch(
        intent: JarvisIntentType,
        params: Map<String, String>,
        clarification: String?,
        original: String,
        subSteps: List<CommandMatch> = emptyList()
    ): CommandExecutionResult {
        val lang = commandRegistry.detectLanguageHint(original)
        return when (intent) {
            JarvisIntentType.COMPOUND_MULTI_STEP -> {
                if (subSteps.isEmpty()) {
                    CommandExecutionResult("Could not break down the multi-step command.", intent, 0.5f, lang)
                } else {
                    val stepResults = subSteps.map { step ->
                        executeCommandMatch(
                            intent = step.intent,
                            params = step.parameters,
                            clarification = step.clarificationQuestion,
                            original = original,
                            subSteps = step.subSteps
                        )
                    }
                    val combined = stepResults.joinToString(" ") { it.replyText }
                    val pending = stepResults.firstNotNullOfOrNull { it.pendingConfirmation }
                    repository.logAction("AUTOMATION", "MULTI_STEP", "SUCCESS", combined)
                    CommandExecutionResult(
                        replyText = combined,
                        intent = intent,
                        confidence = 0.91f,
                        languageHint = lang,
                        pendingConfirmation = pending
                    )
                }
            }

            JarvisIntentType.AMBIGUOUS_CLARIFICATION -> CommandExecutionResult(
                replyText = clarification ?: "Could you please clarify what you would like me to do?",
                intent = intent,
                confidence = 0.55f,
                languageHint = lang
            )

            JarvisIntentType.SPEAK_TIME -> {
                val timeStr = SimpleDateFormat("hh:mm a, EEEE dd MMMM yyyy", Locale.ENGLISH).format(Date())
                CommandExecutionResult(
                    replyText = "It is $timeStr.",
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

            JarvisIntentType.WEB_SEARCH -> {
                val query = params["query"].orEmpty()
                val preferChrome = params["preferChrome"]?.toBooleanStrictOrNull() ?: false
                val res = automation.searchWeb(query, preferChrome = preferChrome)
                val msg = res.getOrElse { it.message ?: "Unable to open web search." }
                repository.logAction("AUTOMATION", "WEB_SEARCH", if (res.isSuccess) "SUCCESS" else "ERROR", msg)
                CommandExecutionResult(msg, intent, 0.92f, lang)
            }

            JarvisIntentType.LAUNCH_NAVIGATION -> {
                val dest = params["destination"].orEmpty()
                val res = automation.launchNavigation(dest)
                val msg = res.getOrElse { it.message ?: "Unable to start navigation." }
                repository.logAction("AUTOMATION", "NAVIGATION", if (res.isSuccess) "SUCCESS" else "ERROR", msg)
                CommandExecutionResult(msg, intent, 0.93f, lang)
            }

            JarvisIntentType.OPEN_ANDROID_SETTINGS -> {
                val target = params["target"] ?: "MAIN"
                val res = automation.openAndroidSettings(target)
                val msg = res.getOrElse { it.message ?: "Unable to open Android settings." }
                CommandExecutionResult(msg, intent, 0.89f, lang)
            }

            JarvisIntentType.BATTERY_SETTINGS -> {
                val res = automation.openBatteryOptimizationSettings()
                val msg = res.getOrElse { it.message ?: "Unable to open battery optimization settings." }
                CommandExecutionResult(msg, intent, 0.92f, lang)
            }

            JarvisIntentType.SET_ALARM -> {
                val hour = params["hour"]?.toIntOrNull() ?: 6
                val minute = params["minute"]?.toIntOrNull() ?: 0
                val res = automation.setSystemAlarm(hour, minute)
                val msg = res.getOrElse { it.message ?: "Unable to open Clock alarm screen." }
                CommandExecutionResult(msg, intent, 0.92f, lang)
            }

            JarvisIntentType.SHOW_ALARMS -> {
                val res = automation.showSystemAlarms()
                val msg = res.getOrElse { it.message ?: "Unable to open system Clock alarms." }
                CommandExecutionResult(msg, intent, 0.93f, lang)
            }

            JarvisIntentType.CREATE_REMINDER -> {
                val title = params["title"].orEmpty()
                val triggerAt = params["triggerAt"]?.toLongOrNull() ?: (System.currentTimeMillis() + 3600_000L)
                val id = repository.saveReminder(title = title, triggerAt = triggerAt, notes = "Voice/Text command")
                automation.scheduleLocalReminder(id, "JARVIS Reminder", title, triggerAt)
                val formatted = SimpleDateFormat("dd MMM, hh:mm a", Locale.ENGLISH).format(Date(triggerAt))
                refreshBriefing()
                CommandExecutionResult(
                    replyText = "Reminder set for $formatted: $title.",
                    intent = intent,
                    confidence = 0.92f,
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
                val scheduledReminders = repository.getScheduledReminders().take(3)
                val msg = buildString {
                    if (pending.isEmpty()) {
                        append("You have no pending tasks right now.")
                    } else {
                        append("You have ${pending.size} pending task(s): ")
                        append(pending.take(5).joinToString("; ") { it.title })
                        append(".")
                    }
                    if (scheduledReminders.isNotEmpty()) {
                        append(" Upcoming reminders: ")
                        append(scheduledReminders.joinToString("; ") { it.title })
                        append(".")
                    }
                }
                CommandExecutionResult(msg, intent, 0.93f, lang)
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
                    val fallbackNotes = if (matchedNotes.isEmpty() && query.isNotBlank()) notes.value else matchedNotes
                    val msg = when {
                        matchedNotes.isNotEmpty() ->
                            "Found ${matchedNotes.size} note(s): " + matchedNotes.take(4).joinToString("; ") { "${it.title}: ${it.content}" }
                        fallbackNotes.isNotEmpty() ->
                            "No exact note matched \"$query\", opening your ${fallbackNotes.size} saved note(s): " +
                                fallbackNotes.take(3).joinToString("; ") { it.title }
                        else -> "You don't have any saved notes matching \"$query\" yet."
                    }
                    CommandExecutionResult(msg, intent, 0.90f, lang, navigateToRoute = "memory")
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
                    "Gmail API OAuth is not connected yet (JARVIS never uses your password). No permitted Gmail alerts captured yet."
                } else {
                    "${snapshot.permittedGmailAlerts.size} Gmail notification(s) captured: " +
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

            JarvisIntentType.UNSUPPORTED_ACTION -> {
                val suggested = params["suggestedSettings"] ?: "MAIN"
                automation.openAndroidSettings(suggested)
                CommandExecutionResult(
                    replyText = "Android restricts apps from toggling system hardware settings silently without root/system privileges. I have opened Android $suggested settings so you can adjust it directly.",
                    intent = intent,
                    confidence = 0.91f,
                    languageHint = lang
                )
            }

            JarvisIntentType.UNKNOWN -> CommandExecutionResult(
                replyText = "Offline Command Mode didn't recognize a device action for \"$original\". Switch to Live Conversation Mode with Gemini AI enabled for open-ended questions, or try commands like \"Open Chrome and search for agriculture jobs\", \"Remind me to study at 7 PM\", or \"Navigate to CCSHAU Hisar\".",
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
                    OpportunitySourceEntity(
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

    fun openBatteryOptimizationGuidance() {
        automation.openBatteryOptimizationSettings().onFailure {
            _statusBanner.value = it.message ?: "Unable to open battery settings."
        }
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

    // Voice, Wake Word & Cloud AI Settings
    fun setVoiceLanguage(langTag: String) {
        viewModelScope.launch {
            preferences.setVoiceLanguage(langTag)
            voiceManager.applyTtsLanguage(langTag)
        }
    }

    fun setAutoDetectLanguage(enabled: Boolean) {
        viewModelScope.launch { preferences.setAutoDetectLanguage(enabled) }
    }

    fun setSpeakResponses(enabled: Boolean) {
        viewModelScope.launch { preferences.setSpeakResponses(enabled) }
    }

    fun setVoiceSpeechRate(rate: Float) {
        viewModelScope.launch { preferences.setVoiceSpeechRate(rate) }
    }

    fun setVoicePitch(pitch: Float) {
        viewModelScope.launch { preferences.setVoicePitch(pitch) }
    }

    fun setPreferredTtsVoiceName(voiceName: String) {
        viewModelScope.launch { preferences.setPreferredTtsVoiceName(voiceName) }
    }

    fun setVoiceSoundFeedbackEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setVoiceSoundFeedbackEnabled(enabled) }
    }

    fun setLiveInactivityTimeoutSec(seconds: Int) {
        viewModelScope.launch { preferences.setLiveInactivityTimeoutSec(seconds) }
    }

    fun testVoicePlayback() {
        val current = settings.value
        val sample = if (current.voiceLanguage == "hi-IN") {
            "नमस्ते, मैं जार्विस हूँ। आवाज़ की गति और स्पष्टता बिल्कुल ठीक है।"
        } else {
            "Yes, I'm listening. Speech rate and voice clarity are calibrated."
        }
        voiceManager.speak(sample, current.voiceLanguage)
    }

    fun setCloudAiConsentGranted(granted: Boolean) {
        viewModelScope.launch {
            preferences.setCloudAiConsentGranted(granted)
            _statusBanner.value = if (granted) {
                "Cloud Gemini AI enabled for Live Conversation Mode."
            } else {
                "Cloud Gemini AI disabled. Offline Command Mode remains active."
            }
        }
    }

    fun setSaveConversationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setSaveConversationsEnabled(enabled)
        }
    }

    fun setWakeWordEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setWakeWordEnabled(enabled)
            if (enabled) {
                JarvisWakeWordService.start(getApplication())
                if (!_isLiveCallActive.value && voiceStatus.value == AssistantVoiceStatus.IDLE) {
                    voiceManager.setIdle(wakeStandby = true)
                }
                _statusBanner.value = "Background \"Hey JARVIS\" wake-word standby started."
            } else {
                JarvisWakeWordService.stop(getApplication())
                if (voiceStatus.value == AssistantVoiceStatus.WAKE_STANDBY) {
                    voiceManager.setIdle(wakeStandby = false)
                }
                _statusBanner.value = "Wake-word microphone service stopped."
            }
        }
    }

    fun setWakeWordSensitivity(value: Float) {
        viewModelScope.launch {
            preferences.setWakeWordSensitivity(value)
        }
    }

    fun calibrateWakeWordTemplate() {
        if (_isCalibratingWakeWord.value) return
        viewModelScope.launch {
            _isCalibratingWakeWord.value = true
            val res = voiceManager.captureWakeWordCalibrationSample()
            _isCalibratingWakeWord.value = false
            res.onSuccess { template ->
                preferences.setWakeWordTemplateJson(template)
                _statusBanner.value = "Personalized \"Hey JARVIS\" voice template calibrated."
            }.onFailure { err ->
                _statusBanner.value = err.message ?: "Calibration failed."
            }
            if (settings.value.wakeWordEnabled) {
                JarvisWakeWordService.resumeAfterConversation(getApplication())
            }
        }
    }

    fun resetWakeWordTemplate() {
        viewModelScope.launch {
            preferences.setWakeWordTemplateJson("")
            _statusBanner.value = "Reset to generic \"Hey JARVIS\" acoustic detector."
        }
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
            _activeSessionId.value = UUID.randomUUID().toString()
            refreshBriefing()
            _statusBanner.value = "All local user records cleared."
        }
    }

    fun cloudAiStatusLabel(): String = container.cloudAiEngine.statusLabel

    override fun onCleared() {
        super.onCleared()
        liveTurnJob?.cancel()
        voiceManager.release()
    }
}
