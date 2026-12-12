package com.vipin77h.jarvis.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AlarmAdd
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.vipin77h.jarvis.core.automation.JarvisNotificationListenerService
import com.vipin77h.jarvis.core.database.entity.NotificationRecordEntity
import com.vipin77h.jarvis.core.email.EmailIntelligenceSnapshot
import com.vipin77h.jarvis.ui.components.JarvisHudCard
import com.vipin77h.jarvis.ui.theme.JarvisAmberWarning
import com.vipin77h.jarvis.ui.theme.JarvisCrimsonAlert
import com.vipin77h.jarvis.ui.theme.JarvisCyanGlow
import com.vipin77h.jarvis.ui.theme.JarvisElectricBlue
import com.vipin77h.jarvis.ui.theme.JarvisEmeraldOk
import com.vipin77h.jarvis.ui.theme.JarvisTextMuted
import com.vipin77h.jarvis.ui.theme.JarvisTextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NotificationsScreen(
    notificationAccessGranted: Boolean,
    notifications: List<NotificationRecordEntity>,
    emailSnapshot: EmailIntelligenceSnapshot,
    onOpenNotificationSettings: () -> Unit,
    onMarkRead: (Long) -> Unit,
    onCreateReminder: (NotificationRecordEntity) -> Unit,
    onReplyToNotification: (NotificationRecordEntity, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedPriority by rememberSaveable { mutableStateOf("ALL") }
    var replyDraftId by rememberSaveable { mutableStateOf<Long?>(null) }
    var replyDraftText by rememberSaveable { mutableStateOf("") }

    val priorities = listOf("ALL", "URGENT", "IMPORTANT", "NORMAL", "PROMOTIONAL")

    val filtered = notifications.filter { item ->
        val matchesPriority = selectedPriority == "ALL" || item.classification == selectedPriority
        val matchesQuery = searchQuery.isBlank() ||
            item.title.contains(searchQuery, ignoreCase = true) ||
            item.bodyPreview.contains(searchQuery, ignoreCase = true) ||
            item.appLabel.contains(searchQuery, ignoreCase = true)
        matchesPriority && matchesQuery
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("notifications_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "NOTIFICATION & EMAIL INTELLIGENCE",
                style = MaterialTheme.typography.headlineSmall,
                color = JarvisElectricBlue
            )
            Text(
                text = "OTPs, PINs, and passwords are automatically excluded before storage.",
                style = MaterialTheme.typography.labelSmall,
                color = JarvisTextMuted
            )
        }

        if (!notificationAccessGranted) {
            item {
                JarvisHudCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = JarvisAmberWarning
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Notification Access Required",
                            style = MaterialTheme.typography.titleMedium,
                            color = JarvisAmberWarning
                        )
                        Text(
                            text = "Android requires your explicit permission to read incoming notifications from Gmail, WhatsApp, SMS, and Calendar. Historical notifications before authorization cannot be accessed.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = JarvisTextSecondary
                        )
                        Button(
                            onClick = onOpenNotificationSettings,
                            modifier = Modifier.testTag("authorize_notification_listener_button")
                        ) {
                            Text("Authorize Notification Access")
                        }
                    }
                }
            }
        }

        item {
            JarvisHudCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = JarvisCyanGlow.copy(alpha = 0.5f)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Email, contentDescription = null, tint = JarvisCyanGlow)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "GMAIL INTELLIGENCE · ${emailSnapshot.status.name}",
                            style = MaterialTheme.typography.labelMedium,
                            color = JarvisCyanGlow
                        )
                    }
                    Text(
                        text = emailSnapshot.statusMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = JarvisTextSecondary
                    )
                    Text(
                        text = "Permitted Gmail notifications captured: ${emailSnapshot.permittedGmailAlerts.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = JarvisTextMuted
                    )
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search alerts...") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("notifications_search_input")
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                priorities.forEach { priority ->
                    FilterChip(
                        selected = selectedPriority == priority,
                        onClick = { selectedPriority = priority },
                        label = { Text(priority) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                JarvisHudCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsOff,
                            contentDescription = null,
                            tint = JarvisTextMuted
                        )
                        Text(
                            text = "No captured notifications match this filter.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = JarvisTextSecondary
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { item ->
                val accent = when (item.classification) {
                    "URGENT" -> JarvisCrimsonAlert
                    "IMPORTANT" -> JarvisAmberWarning
                    "PROMOTIONAL" -> JarvisTextMuted
                    else -> JarvisElectricBlue
                }
                val timeStr = SimpleDateFormat("dd MMM, hh:mm a", Locale.ENGLISH)
                    .format(Date(item.receivedAt))

                JarvisHudCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = accent.copy(alpha = 0.55f)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${item.classification} · ${item.appLabel} (${item.category})",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent
                            )
                            Text(
                                text = if (item.duplicateCount > 1) "$timeStr · x${item.duplicateCount}" else timeStr,
                                style = MaterialTheme.typography.labelSmall,
                                color = JarvisTextMuted
                            )
                        }
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        if (item.bodyPreview.isNotBlank()) {
                            Text(
                                text = item.bodyPreview,
                                style = MaterialTheme.typography.bodyMedium,
                                color = JarvisTextSecondary
                            )
                        }
                        if (!item.extractedDeadline.isNullOrBlank()) {
                            Text(
                                text = "Detected deadline/date: ${item.extractedDeadline}",
                                style = MaterialTheme.typography.labelSmall,
                                color = JarvisEmeraldOk
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(onClick = { onCreateReminder(item) }) {
                                Icon(Icons.Default.AlarmAdd, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Remind")
                            }
                            if (item.status == "UNREAD") {
                                OutlinedButton(onClick = { onMarkRead(item.id) }) {
                                    Icon(Icons.Default.Done, contentDescription = null)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Done")
                                }
                            }
                            if (item.hasReplyAction && JarvisNotificationListenerService.hasLiveReplyAction(item.id)) {
                                Button(onClick = {
                                    replyDraftId = item.id
                                    replyDraftText = ""
                                }) {
                                    Text("Reply")
                                }
                            }
                        }
                        if (replyDraftId == item.id) {
                            OutlinedTextField(
                                value = replyDraftText,
                                onValueChange = { replyDraftText = it },
                                label = { Text("Confirm reply text") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = {
                                    onReplyToNotification(item, replyDraftText)
                                    replyDraftId = null
                                }) {
                                    Text("Send Confirmed Reply")
                                }
                                OutlinedButton(onClick = { replyDraftId = null }) {
                                    Text("Cancel")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
