package com.vipin77h.jarvis.core.workers

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.vipin77h.jarvis.JarvisApplication
import com.vipin77h.jarvis.core.automation.JarvisNotificationHelper
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

class PortalSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? JarvisApplication ?: return Result.failure()
        val container = app.container
        val settings = container.preferences.settingsFlow.first()
        if (!settings.backgroundMonitoringEnabled) {
            return Result.success()
        }

        val sources = container.repository.getEnabledSources()
        val knownUrls = container.repository.getKnownOpportunityUrls()
        var succeeded = 0
        var totalItems = 0
        var discoveredCount = 0

        sources.forEach { source ->
            val outcome = container.portalMonitor.syncSource(source, knownUrls)
            if (outcome.isSuccess) {
                succeeded++
                val syncResult = outcome.getOrThrow()
                container.repository.upsertAcademicNotices(syncResult.notices)
                container.repository.upsertOpportunities(syncResult.opportunities)
                container.repository.addDiscoveredSources(syncResult.discoveredSources)
                discoveredCount += syncResult.discoveredSources.size
                totalItems += syncResult.notices.size + syncResult.opportunities.size
                container.repository.updateSourceCheck(
                    source.id,
                    System.currentTimeMillis(),
                    "OK (${syncResult.notices.size + syncResult.opportunities.size} items)"
                )
            } else {
                container.repository.updateSourceCheck(
                    source.id,
                    System.currentTimeMillis(),
                    "Failed: ${outcome.exceptionOrNull()?.message?.take(45)}"
                )
            }
        }

        val alerted = container.examAlertManager.notifyNewlyDiscoveredEligible()
        val now = System.currentTimeMillis()
        val statusMsg = if (succeeded > 0) {
            "Synced $succeeded/${sources.size} portals ($totalItems items, $discoveredCount new sources, $alerted alerts)"
        } else {
            "Offline or portals unreachable (${sources.size} checked)"
        }
        container.preferences.updateSyncMetadata(now, statusMsg)
        container.repository.markRuleExecuted("PORTAL_SYNC", statusMsg)
        container.repository.logAction("WORKMANAGER", "PORTAL_SYNC", if (succeeded > 0) "SUCCESS" else "ERROR", statusMsg)

        return Result.success()
    }
}

class DailyBriefingWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? JarvisApplication ?: return Result.failure()
        val container = app.container
        val settings = container.preferences.settingsFlow.first()
        if (!settings.backgroundMonitoringEnabled) return Result.success()

        val briefing = container.briefingBuilder.buildBriefing()
        JarvisNotificationHelper.showNotification(
            context = applicationContext,
            channelId = JarvisNotificationHelper.CHANNEL_BRIEFING,
            notificationId = 2026,
            title = "JARVIS Daily Briefing",
            body = briefing.spokenText
        )
        container.repository.markRuleExecuted("DAILY_BRIEFING", "Briefing compiled")
        return Result.success()
    }
}

object JarvisWorkScheduler {
    private const val PORTAL_SYNC_WORK = "jarvis_periodic_portal_sync"
    private const val BRIEFING_WORK = "jarvis_periodic_daily_briefing"

    private fun getOrInitWorkManager(context: Context): WorkManager {
        if (!WorkManager.isInitialized()) {
            WorkManager.initialize(
                context.applicationContext,
                androidx.work.Configuration.Builder().build()
            )
        }
        return WorkManager.getInstance(context.applicationContext)
    }

    fun scheduleAll(context: Context) {
        val workManager = getOrInitWorkManager(context)

        val syncConstraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .setRequiresBatteryNotLow(true)
            .build()

        val portalSyncRequest = PeriodicWorkRequestBuilder<PortalSyncWorker>(12, TimeUnit.HOURS)
            .setConstraints(syncConstraints)
            .build()

        workManager.enqueueUniquePeriodicWork(
            PORTAL_SYNC_WORK,
            ExistingPeriodicWorkPolicy.KEEP,
            portalSyncRequest
        )

        val briefingRequest = PeriodicWorkRequestBuilder<DailyBriefingWorker>(24, TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(true).build())
            .build()

        workManager.enqueueUniquePeriodicWork(
            BRIEFING_WORK,
            ExistingPeriodicWorkPolicy.KEEP,
            briefingRequest
        )
    }

    fun cancelAll(context: Context) {
        val workManager = getOrInitWorkManager(context)
        workManager.cancelUniqueWork(PORTAL_SYNC_WORK)
        workManager.cancelUniqueWork(BRIEFING_WORK)
    }
}
