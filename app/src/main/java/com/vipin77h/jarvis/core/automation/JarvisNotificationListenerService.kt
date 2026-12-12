package com.vipin77h.jarvis.core.automation

import android.app.Notification
import android.app.RemoteInput
import android.content.Intent
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.vipin77h.jarvis.JarvisApplication
import com.vipin77h.jarvis.core.database.entity.NotificationRecordEntity
import com.vipin77h.jarvis.core.notifications.NotificationClassifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

data class CachedReplyAction(
    val action: Notification.Action,
    val remoteInput: RemoteInput
)

class JarvisNotificationListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val notification = sbn?.notification ?: return
        val pkg = sbn.packageName ?: return
        if (pkg == packageName || sbn.isOngoing) return

        val extras = notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty().trim()
        val body = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: extras.getCharSequence(Notification.EXTRA_TEXT))
            ?.toString()
            .orEmpty()
            .trim()

        if (title.isBlank() && body.isBlank()) return

        val classified = NotificationClassifier.classify(pkg, title, body)
        if (classified.blockedForPrivacy) {
            return
        }

        val app = applicationContext as? JarvisApplication ?: return
        serviceScope.launch {
            val settings = app.container.preferences.settingsFlow.first()
            if (pkg in settings.excludedNotificationPackages) return@launch

            val appLabel = runCatching {
                val ai = packageManager.getApplicationInfo(pkg, 0)
                packageManager.getApplicationLabel(ai).toString()
            }.getOrElse { pkg.substringAfterLast('.') }

            val replyAction = findReplyAction(notification)
            val recordId = app.container.repository.recordNotification(
                NotificationRecordEntity(
                    packageName = pkg,
                    appLabel = appLabel,
                    category = classified.category.name,
                    classification = classified.priority.name,
                    title = title.take(140),
                    bodyPreview = body.take(360),
                    extractedDeadline = classified.extractedDeadline,
                    hasReplyAction = replyAction != null,
                    needsFollowUp = classified.needsFollowUp,
                    dedupeHash = classified.dedupeHash,
                    receivedAt = sbn.postTime
                )
            )
            if (replyAction != null) {
                replyCache[recordId] = replyAction
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    private fun findReplyAction(notification: Notification): CachedReplyAction? {
        val actions = notification.actions ?: return null
        for (action in actions) {
            val remoteInputs = action.remoteInputs ?: continue
            val input = remoteInputs.firstOrNull { it.allowFreeFormInput }
            if (input != null) {
                return CachedReplyAction(action, input)
            }
        }
        return null
    }

    companion object {
        private val replyCache = ConcurrentHashMap<Long, CachedReplyAction>()

        fun hasLiveReplyAction(recordId: Long): Boolean = replyCache.containsKey(recordId)

        fun sendReplyWithConfirmation(recordId: Long, replyText: String): Result<String> {
            val cached = replyCache[recordId]
                ?: return Result.failure(IllegalStateException("Live notification reply action has expired. Open the app directly to reply."))
            return runCatching {
                val intent = Intent()
                val bundle = Bundle().apply {
                    putCharSequence(cached.remoteInput.resultKey, replyText)
                }
                RemoteInput.addResultsToIntent(arrayOf(cached.remoteInput), intent, bundle)
                cached.action.actionIntent.send(null, 0, intent)
                "Reply dispatched via Android notification action."
            }
        }
    }
}
