package com.vipin77h.jarvis

import android.app.Application
import com.vipin77h.jarvis.core.ai.ConversationEngine
import com.vipin77h.jarvis.core.ai.FirebaseGeminiConversationProvider
import com.vipin77h.jarvis.core.automation.AndroidAutomationEngine
import com.vipin77h.jarvis.core.automation.JarvisNotificationHelper
import com.vipin77h.jarvis.core.briefing.DailyBriefingBuilder
import com.vipin77h.jarvis.core.command.CommandRegistry
import com.vipin77h.jarvis.core.command.OptionalCloudAiEngine
import com.vipin77h.jarvis.core.data.BackupManager
import com.vipin77h.jarvis.core.data.JarvisPreferences
import com.vipin77h.jarvis.core.data.JarvisRepository
import com.vipin77h.jarvis.core.database.JarvisDatabase
import com.vipin77h.jarvis.core.email.GmailIntelligenceService
import com.vipin77h.jarvis.core.opportunities.AgriBusinessRadarCatalog
import com.vipin77h.jarvis.core.opportunities.AllIndiaAgriExamCatalog
import com.vipin77h.jarvis.core.opportunities.AllIndiaExamAlertManager
import com.vipin77h.jarvis.core.opportunities.OfficialPortalMonitor
import com.vipin77h.jarvis.core.planner.AutonomousTaskPlanner
import com.vipin77h.jarvis.core.security.KeystoreCryptoManager
import com.vipin77h.jarvis.core.voice.JarvisVoiceManager
import com.vipin77h.jarvis.core.workers.JarvisWorkScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class JarvisAppContainer(application: Application) {
    val database: JarvisDatabase by lazy { JarvisDatabase.getInstance(application) }
    val repository: JarvisRepository by lazy { JarvisRepository(database) }
    val preferences: JarvisPreferences by lazy { JarvisPreferences(application) }
    val cryptoManager: KeystoreCryptoManager by lazy { KeystoreCryptoManager() }
    val backupManager: BackupManager by lazy { BackupManager(repository) }
    val commandRegistry: CommandRegistry by lazy { CommandRegistry() }
    val automationEngine: AndroidAutomationEngine by lazy { AndroidAutomationEngine(application) }
    val voiceManager: JarvisVoiceManager by lazy { JarvisVoiceManager(application, automationEngine) }
    val portalMonitor: OfficialPortalMonitor by lazy { OfficialPortalMonitor() }
    val examAlertManager: AllIndiaExamAlertManager by lazy { AllIndiaExamAlertManager(application, repository, automationEngine) }
    val gmailService: GmailIntelligenceService by lazy { GmailIntelligenceService() }
    val taskPlanner: AutonomousTaskPlanner by lazy { AutonomousTaskPlanner(repository, portalMonitor) }
    val briefingBuilder: DailyBriefingBuilder by lazy { DailyBriefingBuilder(repository) }
    val geminiProvider: FirebaseGeminiConversationProvider by lazy { FirebaseGeminiConversationProvider(application) }
    val cloudAiEngine: OptionalCloudAiEngine by lazy { geminiProvider }
    val conversationEngine: ConversationEngine by lazy { ConversationEngine(commandRegistry, geminiProvider) }
}

class JarvisApplication : Application() {
    lateinit var container: JarvisAppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = JarvisAppContainer(this)
        JarvisNotificationHelper.ensureChannels(this)
        JarvisWorkScheduler.scheduleAll(this)
        appScope.launch {
            container.repository.ensureDefaultsSeeded()
            container.repository.seedBaselineOpportunities(AgriBusinessRadarCatalog.toBaselineEntities())
            container.repository.seedBaselineOpportunities(AllIndiaAgriExamCatalog.getBaselineExamProfiles())
        }
    }
}
