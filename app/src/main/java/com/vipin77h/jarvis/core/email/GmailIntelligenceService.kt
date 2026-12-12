package com.vipin77h.jarvis.core.email

import com.vipin77h.jarvis.core.database.entity.NotificationRecordEntity

enum class EmailIntegrationStatus {
    AWAITING_EXTERNAL_CONFIGURATION,
    CONNECTED_READ_ONLY
}

data class EmailIntelligenceSnapshot(
    val status: EmailIntegrationStatus,
    val statusMessage: String,
    val permittedGmailAlerts: List<NotificationRecordEntity>
)

/**
 * Gmail Intelligence module.
 * Never asks for Gmail password and never fabricates inbox messages.
 * Requires Google OAuth Client ID + Gmail Read-Only scope (gmail.readonly) configured externally.
 * While unconfigured, cleanly reports AWAITING_EXTERNAL_CONFIGURATION and surfaces any
 * user-permitted Gmail notifications captured by NotificationListenerService.
 */
class GmailIntelligenceService {

    fun getStatus(gmailNotifications: List<NotificationRecordEntity>): EmailIntelligenceSnapshot {
        val unreadAlerts = gmailNotifications.filter {
            it.packageName == "com.google.android.gm" || it.category == "GMAIL"
        }
        return EmailIntelligenceSnapshot(
            status = EmailIntegrationStatus.AWAITING_EXTERNAL_CONFIGURATION,
            statusMessage = "Gmail API OAuth is awaiting external Google Cloud OAuth Client configuration (zero-cost read-only scope). Never uses your password. Permitted Gmail notifications from Notification Access appear below.",
            permittedGmailAlerts = unreadAlerts
        )
    }

    fun draftReplyTemplate(subject: String, sender: String): String {
        return "Respected $sender,\n\nThank you for the update regarding \"$subject\". I have noted the details and will respond shortly.\n\nRegards,\nVipin"
    }
}
