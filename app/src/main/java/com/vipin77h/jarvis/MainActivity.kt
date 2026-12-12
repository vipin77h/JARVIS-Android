package com.vipin77h.jarvis

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.vipin77h.jarvis.core.ai.configureAppCheck
import com.vipin77h.jarvis.core.voice.JarvisWakeWordService
import com.vipin77h.jarvis.ui.screens.AssistantScreen
import com.vipin77h.jarvis.ui.screens.HomeScreen
import com.vipin77h.jarvis.ui.screens.MemoryScreen
import com.vipin77h.jarvis.ui.screens.NotificationsScreen
import com.vipin77h.jarvis.ui.screens.OpportunitiesScreen
import com.vipin77h.jarvis.ui.screens.SettingsScreen
import com.vipin77h.jarvis.ui.theme.JarvisDeepNavy
import com.vipin77h.jarvis.ui.theme.JarvisElectricBlue
import com.vipin77h.jarvis.ui.theme.JarvisTextSecondary
import com.vipin77h.jarvis.ui.theme.JarvisTheme
import com.vipin77h.jarvis.ui.theme.JarvisVoidBlack
import com.vipin77h.jarvis.ui.viewmodel.AssistantMode
import com.vipin77h.jarvis.ui.viewmodel.JarvisViewModel

sealed class JarvisRoute(val route: String, val label: String, val icon: ImageVector) {
    data object Home : JarvisRoute("home", "Home", Icons.Default.Home)
    data object Assistant : JarvisRoute("assistant", "Assistant", Icons.Default.AutoAwesome)
    data object Notifications : JarvisRoute("notifications", "Alerts", Icons.Default.Notifications)
    data object Opportunities : JarvisRoute("opportunities", "Radar", Icons.Default.Radar)
    data object Memory : JarvisRoute("memory", "Memory", Icons.Default.Bookmark)
    data object Settings : JarvisRoute("settings", "Settings", Icons.Default.Settings)
}

class MainActivity : FragmentActivity() {

    private var launchActionState by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Must run synchronously before ViewModels, Compose UI, or Firebase AI calls initialize.
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        launchActionState = intent?.action

        setContent {
            JarvisTheme {
                JarvisRootApp(
                    launchAction = launchActionState,
                    onConsumeLaunchAction = { launchActionState = null },
                    onRequestBiometricUnlock = { onUnlocked ->
                        triggerBiometricPrompt(onUnlocked)
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        launchActionState = intent.action
    }

    private fun triggerBiometricPrompt(onUnlocked: () -> Unit) {
        val biometricManager = BiometricManager.from(this)
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_WEAK or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
        if (biometricManager.canAuthenticate(authenticators) != BiometricManager.BIOMETRIC_SUCCESS) {
            onUnlocked()
            return
        }
        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onUnlocked()
                }
            }
        )
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock JARVIS")
            .setSubtitle("Verify your identity to access personal memory and alerts")
            .setAllowedAuthenticators(authenticators)
            .build()
        prompt.authenticate(promptInfo)
    }
}

@Composable
fun JarvisRootApp(
    launchAction: String? = null,
    onConsumeLaunchAction: () -> Unit = {},
    onRequestBiometricUnlock: ((() -> Unit) -> Unit)? = null,
    vm: JarvisViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val settings by vm.settings.collectAsStateWithLifecycle()
    val notes by vm.notes.collectAsStateWithLifecycle()
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val reminders by vm.reminders.collectAsStateWithLifecycle()
    val ideas by vm.businessIdeas.collectAsStateWithLifecycle()
    val notifications by vm.notifications.collectAsStateWithLifecycle()
    val sources by vm.sources.collectAsStateWithLifecycle()
    val opportunities by vm.opportunities.collectAsStateWithLifecycle()
    val academicNotices by vm.academicNotices.collectAsStateWithLifecycle()
    val history by vm.conversationHistory.collectAsStateWithLifecycle()
    val automationRules by vm.automationRules.collectAsStateWithLifecycle()
    val executionLogs by vm.executionLogs.collectAsStateWithLifecycle()

    val assistantMode by vm.assistantMode.collectAsStateWithLifecycle()
    val voiceStatus by vm.voiceStatus.collectAsStateWithLifecycle()
    val partialTranscript by vm.partialTranscript.collectAsStateWithLifecycle()
    val voiceAmplitude by vm.voiceAmplitude.collectAsStateWithLifecycle()
    val wakeStandbyAmplitude by vm.wakeStandbyAmplitude.collectAsStateWithLifecycle()
    val wakeServiceStatus by vm.wakeServiceStatus.collectAsStateWithLifecycle()
    val voiceError by vm.voiceError.collectAsStateWithLifecycle()
    val voiceLatencyMs by vm.voiceLatencyMs.collectAsStateWithLifecycle()
    val availableVoices by vm.availableVoices.collectAsStateWithLifecycle()
    val availableVoices by vm.availableVoices.collectAsStateWithLifecycle()

    val isLiveCallActive by vm.isLiveCallActive.collectAsStateWithLifecycle()
    val isLiveMuted by vm.isLiveMuted.collectAsStateWithLifecycle()
    val streamingReplyText by vm.streamingReplyText.collectAsStateWithLifecycle()
    val liveErrorBanner by vm.liveErrorBanner.collectAsStateWithLifecycle()
    val liveTurns by vm.activeLiveTurns.collectAsStateWithLifecycle()
    val liveSessions by vm.conversationSessions.collectAsStateWithLifecycle()
    val activeSessionId by vm.activeSessionId.collectAsStateWithLifecycle()
    val historySearchResults by vm.historySearchResults.collectAsStateWithLifecycle()
    val isCalibratingWakeWord by vm.isCalibratingWakeWord.collectAsStateWithLifecycle()
    val ignoringBatteryOptimizations by vm.ignoringBatteryOptimizations.collectAsStateWithLifecycle()

    val pendingConfirmation by vm.pendingConfirmation.collectAsStateWithLifecycle()
    val latestBriefing by vm.latestBriefing.collectAsStateWithLifecycle()
    val latestPlannerReport by vm.latestPlannerReport.collectAsStateWithLifecycle()
    val isSyncingPortals by vm.isSyncingPortals.collectAsStateWithLifecycle()
    val statusBanner by vm.statusBanner.collectAsStateWithLifecycle()
    val notificationAccessGranted by vm.notificationAccessGranted.collectAsStateWithLifecycle()

    var hasMicPermission by remember {
        mutableStateOf(
            context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    var pendingMicAction by remember { mutableStateOf<String>("VOICE") }
    var biometricUnlocked by remember { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (granted) {
            when (pendingMicAction) {
                "WAKE" -> vm.setWakeWordEnabled(true)
                "CALIBRATE" -> vm.calibrateWakeWordTemplate()
                "LIVE" -> vm.startLiveConversation()
                else -> vm.toggleVoiceListening()
            }
        } else {
            vm.showBanner("Microphone permission denied. Text commands continue to work offline.")
        }
    }

    fun requestMicFor(actionKey: String, onAlreadyGranted: () -> Unit) {
        if (hasMicPermission) {
            onAlreadyGranted()
        } else {
            pendingMicAction = actionKey
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasMicPermission = context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) ==
                    PackageManager.PERMISSION_GRANTED
                vm.refreshPermissionSnapshot()
            } else if (event == Lifecycle.Event.ON_STOP) {
                vm.onAppBackgrounded()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        vm.refreshPermissionSnapshot()
        vm.navigationRequests.collect { route ->
            navController.navigate(route) { launchSingleTop = true }
        }
    }

    LaunchedEffect(launchAction) {
        when (launchAction) {
            "com.vipin77h.jarvis.ACTION_VOICE_COMMAND" -> {
                navController.navigate(JarvisRoute.Assistant.route) { launchSingleTop = true }
                if (hasMicPermission) vm.toggleVoiceListening()
                onConsumeLaunchAction()
            }
            "com.vipin77h.jarvis.ACTION_DAILY_BRIEFING" -> {
                navController.navigate(JarvisRoute.Home.route) { launchSingleTop = true }
                vm.refreshBriefing(speakAloud = true)
                onConsumeLaunchAction()
            }
            JarvisWakeWordService.ACTION_WAKE_CONVERSATION -> {
                navController.navigate(JarvisRoute.Assistant.route) { launchSingleTop = true }
                vm.onWakeWordTriggered()
                onConsumeLaunchAction()
            }
        }
    }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            vm.dismissBanner()
        }
    }

    if (settings.biometricLockEnabled && !biometricUnlocked) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(JarvisVoidBlack)
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(24.dp)
            ) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = JarvisElectricBlue)
                Text("JARVIS Locked", style = MaterialTheme.typography.headlineSmall, color = JarvisElectricBlue)
                Text(
                    "Biometric verification is enabled to protect your personal memory and alerts.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = JarvisTextSecondary
                )
                Button(onClick = { onRequestBiometricUnlock?.invoke { biometricUnlocked = true } ?: run { biometricUnlocked = true } }) {
                    Text("Unlock JARVIS")
                }
            }
        }
        return
    }

    val navItems = listOf(
        JarvisRoute.Home,
        JarvisRoute.Assistant,
        JarvisRoute.Notifications,
        JarvisRoute.Opportunities,
        JarvisRoute.Memory,
        JarvisRoute.Settings
    )
    val navBackStack by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStack?.destination?.route ?: JarvisRoute.Home.route
    val isExpandedScreen = LocalConfiguration.current.screenWidthDp >= 840

    val navigateTo: (String) -> Unit = { route ->
        vm.refreshPermissionSnapshot()
        navController.navigate(route) {
            popUpTo(JarvisRoute.Home.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(JarvisVoidBlack),
        containerColor = JarvisVoidBlack,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (!isExpandedScreen) {
                NavigationBar(
                    containerColor = JarvisDeepNavy,
                    windowInsets = WindowInsets.navigationBars
                ) {
                    navItems.forEach { dest ->
                        NavigationBarItem(
                            selected = currentRoute == dest.route,
                            onClick = { navigateTo(dest.route) },
                            icon = { Icon(dest.icon, contentDescription = dest.label) },
                            label = { Text(dest.label, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("nav_${dest.route}")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (isExpandedScreen) {
                NavigationRail(containerColor = JarvisDeepNavy) {
                    Spacer(modifier = Modifier.height(12.dp))
                    navItems.forEach { dest ->
                        NavigationRailItem(
                            selected = currentRoute == dest.route,
                            onClick = { navigateTo(dest.route) },
                            icon = { Icon(dest.icon, contentDescription = dest.label) },
                            label = { Text(dest.label) },
                            modifier = Modifier.testTag("rail_${dest.route}")
                        )
                    }
                }
            }

            NavHost(
                navController = navController,
                startDestination = JarvisRoute.Home.route,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
            ) {
                composable(JarvisRoute.Home.route) {
                    HomeScreen(
                        voiceStatus = voiceStatus,
                        voiceAmplitude = voiceAmplitude,
                        wakeStandbyAmplitude = wakeStandbyAmplitude,
                        wakeServiceStatus = wakeServiceStatus,
                        partialTranscript = partialTranscript,
                        settings = settings,
                        briefing = latestBriefing,
                        notifications = notifications,
                        tasks = tasks,
                        academicNotices = academicNotices,
                        agriEvaluations = vm.agriEvaluations,
                        notes = notes,
                        onToggleVoice = {
                            requestMicFor("VOICE") { vm.toggleVoiceListening() }
                        },
                        onToggleWakeWord = { enabled ->
                            if (enabled) {
                                requestMicFor("WAKE") { vm.setWakeWordEnabled(true) }
                            } else {
                                vm.setWakeWordEnabled(false)
                            }
                        },
                        onOpenLiveConversation = {
                            vm.setAssistantMode(AssistantMode.LIVE_CONVERSATION)
                            navigateTo(JarvisRoute.Assistant.route)
                            requestMicFor("LIVE") { vm.startLiveConversation() }
                        },
                        onSubmitCommand = { vm.submitCommand(it) },
                        onPlayBriefing = { vm.refreshBriefing(speakAloud = true) },
                        onOpenTab = navigateTo,
                        onQuickAddNote = { text -> vm.addNote(text.take(36), text, "GENERAL") }
                    )
                }

                composable(JarvisRoute.Assistant.route) {
                    AssistantScreen(
                        assistantMode = assistantMode,
                        voiceStatus = voiceStatus,
                        voiceAmplitude = voiceAmplitude,
                        partialTranscript = partialTranscript,
                        voiceError = voiceError,
                        voiceLatencyMs = voiceLatencyMs,
                        settings = settings,
                        hasMicPermission = hasMicPermission,
                        history = history,
                        plannerReport = latestPlannerReport,
                        isLiveCallActive = isLiveCallActive,
                        isLiveMuted = isLiveMuted,
                        streamingReplyText = streamingReplyText,
                        liveErrorBanner = liveErrorBanner,
                        wakeServiceStatus = wakeServiceStatus,
                        liveTurns = liveTurns,
                        liveSessions = liveSessions,
                        activeSessionId = activeSessionId,
                        historySearchResults = historySearchResults,
                        onSelectMode = { vm.setAssistantMode(it) },
                        onRequestMicPermission = {
                            requestMicFor("VOICE") { vm.toggleVoiceListening() }
                        },
                        onToggleVoice = { vm.toggleVoiceListening() },
                        onStopSpeaking = { vm.stopSpeaking() },
                        onSubmitCommand = { vm.submitCommand(it) },
                        onSelectLanguage = { vm.setVoiceLanguage(it) },
                        onPrepareWhatsApp = { r, m -> vm.prepareWhatsAppDraft(r, m) },
                        onStartLiveCall = {
                            requestMicFor("LIVE") { vm.startLiveConversation() }
                        },
                        onEndLiveCall = { vm.endLiveConversation() },
                        onToggleLiveMute = { vm.toggleLiveMute() },
                        onInterruptLiveSpeak = { vm.interruptSpeakingAndListen() },
                        onEnableCloudAi = { vm.setCloudAiConsentGranted(true) },
                        onNewLiveSession = { vm.startNewLiveSession() },
                        onSelectLiveSession = { vm.selectLiveSession(it) },
                        onDeleteLiveSession = { vm.deleteLiveSession(it) },
                        onClearAllLiveSessions = { vm.clearAllLiveSessions() },
                        onToggleSaveConversations = { vm.setSaveConversationsEnabled(it) },
                        onSearchLiveHistory = { vm.searchLiveHistory(it) }
                    )
                }

                composable(JarvisRoute.Notifications.route) {
                    NotificationsScreen(
                        notificationAccessGranted = notificationAccessGranted,
                        notifications = notifications,
                        emailSnapshot = vm.getEmailIntelligenceSnapshot(),
                        onOpenNotificationSettings = { vm.openNotificationListenerSettings() },
                        onMarkRead = { vm.markNotificationRead(it) },
                        onCreateReminder = { vm.createReminderFromNotification(it) },
                        onReplyToNotification = { rec, text -> vm.replyToNotification(rec, text) }
                    )
                }

                composable(JarvisRoute.Opportunities.route) {
                    OpportunitiesScreen(
                        settings = settings,
                        isSyncing = isSyncingPortals,
                        academicNotices = academicNotices,
                        opportunities = opportunities,
                        sources = sources,
                        agriEvaluations = vm.agriEvaluations,
                        onSyncPortals = { vm.syncAllOfficialPortals() },
                        onOpenUrl = { vm.openExternalUrl(it) },
                        onToggleSaveOpportunity = { vm.toggleSaveOpportunity(it) },
                        onScheduleOpportunityReminder = { vm.scheduleOpportunityReminder(it) },
                        onAddCustomSource = { name, org, url, cat ->
                            vm.addCustomOfficialSource(name, org, url, cat)
                        },
                        onToggleSourceEnabled = { id, enabled -> vm.toggleSourceEnabled(id, enabled) },
                        onAddCalendarEvent = { title, desc -> vm.addCalendarEventForNotice(title, desc) }
                    )
                }

                composable(JarvisRoute.Memory.route) {
                    MemoryScreen(
                        notes = notes,
                        tasks = tasks,
                        reminders = reminders,
                        ideas = ideas,
                        onAddNote = { t, c, cat -> vm.addNote(t, c, cat) },
                        onToggleNotePin = { vm.toggleNotePinned(it) },
                        onArchiveNote = { vm.archiveNote(it) },
                        onDeleteNote = { vm.deleteNote(it) },
                        onAddTask = { t, p -> vm.addTask(t, p) },
                        onToggleTask = { vm.toggleTask(it) },
                        onDeleteTask = { vm.deleteTask(it) },
                        onAddReminder = { t, m -> vm.addReminder(t, m) },
                        onDeleteReminder = { vm.deleteReminder(it) },
                        onAddIdea = { t, s, inv, land -> vm.addBusinessIdea(t, s, inv, land) },
                        onDeleteIdea = { vm.deleteBusinessIdea(it) },
                        onExportJson = { vm.exportBackupJson() },
                        onImportJson = { vm.importBackupJson(it) },
                        onShowMessage = { vm.showBanner(it) }
                    )
                }

                composable(JarvisRoute.Settings.route) {
                    SettingsScreen(
                        settings = settings,
                        cloudAiStatusLabel = vm.cloudAiStatusLabel(),
                        wakeServiceStatus = wakeServiceStatus,
                        isCalibratingWakeWord = isCalibratingWakeWord,
                        ignoringBatteryOptimizations = ignoringBatteryOptimizations,
                        notificationAccessGranted = notificationAccessGranted,
                        availableVoices = availableVoices,
                        automationRules = automationRules,
                        executionLogs = executionLogs,
                        onSelectVoiceLanguage = { vm.setVoiceLanguage(it) },
                        onToggleAutoDetectLanguage = { vm.setAutoDetectLanguage(it) },
                        onToggleSpeakResponses = { vm.setSpeakResponses(it) },
                        onChangeVoiceSpeechRate = { vm.setVoiceSpeechRate(it) },
                        onChangeVoicePitch = { vm.setVoicePitch(it) },
                        onSelectTtsVoice = { vm.setPreferredTtsVoiceName(it) },
                        onToggleVoiceSoundFeedback = { vm.setVoiceSoundFeedbackEnabled(it) },
                        onChangeInactivityTimeoutSec = { vm.setLiveInactivityTimeoutSec(it) },
                        onTestVoicePlayback = { vm.testVoicePlayback() },
                        onToggleWakeWord = { enabled ->
                            if (enabled) {
                                requestMicFor("WAKE") { vm.setWakeWordEnabled(true) }
                            } else {
                                vm.setWakeWordEnabled(false)
                            }
                        },
                        onChangeWakeWordSensitivity = { vm.setWakeWordSensitivity(it) },
                        onCalibrateWakeWord = {
                            requestMicFor("CALIBRATE") { vm.calibrateWakeWordTemplate() }
                        },
                        onResetWakeWordTemplate = { vm.resetWakeWordTemplate() },
                        onOpenBatterySettings = { vm.openBatteryOptimizationGuidance() },
                        onToggleCloudAiConsent = { vm.setCloudAiConsentGranted(it) },
                        onToggleSaveConversations = { vm.setSaveConversationsEnabled(it) },
                        onClearLiveConversations = { vm.clearAllLiveSessions() },
                        onToggleBiometricLock = { vm.setBiometricLock(it) },
                        onToggleBackgroundMonitoring = { vm.setBackgroundMonitoring(it) },
                        onToggleExcludedPackage = { pkg, ex -> vm.toggleExcludedPackage(pkg, ex) },
                        onToggleAutomationRule = { id, en -> vm.toggleAutomationRule(id, en) },
                        onOpenNotificationSettings = { vm.openNotificationListenerSettings() },
                        onClearAllData = { vm.clearAllLocalData() }
                    )
                }
            }
        }
    }

    val pending = pendingConfirmation
    if (pending != null) {
        AlertDialog(
            onDismissRequest = { vm.dismissPendingAction() },
            title = { Text(pending.title) },
            text = { Text(pending.description) },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { vm.confirmPendingAction(useSharesheet = true) }) {
                        Text("Sharesheet")
                    }
                    Button(onClick = { vm.confirmPendingAction(useSharesheet = false) }) {
                        Text("Open WhatsApp")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { vm.dismissPendingAction() }) {
                    Text("Cancel")
                }
            }
        )
    }
}
