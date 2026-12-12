package com.vipin77h.jarvis.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.vipin77h.jarvis.core.data.JarvisSettingsState
import com.vipin77h.jarvis.core.database.entity.AutomationRuleEntity
import com.vipin77h.jarvis.core.database.entity.ExecutionLogEntity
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
fun SettingsScreen(
    settings: JarvisSettingsState,
    cloudAiStatusLabel: String,
    notificationAccessGranted: Boolean,
    automationRules: List<AutomationRuleEntity>,
    executionLogs: List<ExecutionLogEntity>,
    onSelectVoiceLanguage: (String) -> Unit,
    onToggleSpeakResponses: (Boolean) -> Unit,
    onToggleBiometricLock: (Boolean) -> Unit,
    onToggleBackgroundMonitoring: (Boolean) -> Unit,
    onToggleExcludedPackage: (String, Boolean) -> Unit,
    onToggleAutomationRule: (Long, Boolean) -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onClearAllData: () -> Unit,
    modifier: Modifier = Modifier
) {
    var confirmWipeDialog by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "SYSTEM & SECURITY SETTINGS",
                style = MaterialTheme.typography.headlineSmall,
                color = JarvisElectricBlue
            )
            Text(
                text = "Zero-cost architecture · Local-first Room + Android Keystore protection",
                style = MaterialTheme.typography.labelSmall,
                color = JarvisTextMuted
            )
        }

        item {
            JarvisHudCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("VOICE & LANGUAGE", style = MaterialTheme.typography.labelMedium, color = JarvisElectricBlue)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = settings.voiceLanguage == "en-IN",
                            onClick = { onSelectVoiceLanguage("en-IN") },
                            label = { Text("English / Hinglish") }
                        )
                        FilterChip(
                            selected = settings.voiceLanguage == "hi-IN",
                            onClick = { onSelectVoiceLanguage("hi-IN") },
                            label = { Text("Hindi (hi-IN)") }
                        )
                    }
                    SettingsSwitchRow(
                        title = "Spoken TTS Replies",
                        subtitle = "Speak JARVIS answers aloud using Android TextToSpeech",
                        checked = settings.speakResponses,
                        onCheckedChange = onToggleSpeakResponses,
                        tag = "switch_speak_responses"
                    )
                }
            }
        }

        item {
            JarvisHudCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("SECURITY & PRIVACY", style = MaterialTheme.typography.labelMedium, color = JarvisEmeraldOk)
                    SettingsSwitchRow(
                        title = "Biometric App Lock",
                        subtitle = "Require fingerprint / device credential before opening JARVIS",
                        checked = settings.biometricLockEnabled,
                        onCheckedChange = onToggleBiometricLock,
                        tag = "switch_biometric_lock"
                    )
                    SettingsSwitchRow(
                        title = "Background Monitoring (WorkManager)",
                        subtitle = "Periodic official portal sync & daily briefing compilation (subject to Android battery limits)",
                        checked = settings.backgroundMonitoringEnabled,
                        onCheckedChange = onToggleBackgroundMonitoring,
                        tag = "switch_background_monitoring"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Notification Listener", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = if (notificationAccessGranted) "Authorized (OTPs excluded automatically)" else "Not authorized yet",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (notificationAccessGranted) JarvisEmeraldOk else JarvisAmberWarning
                            )
                        }
                        OutlinedButton(onClick = onOpenNotificationSettings) {
                            Text("Configure")
                        }
                    }
                }
            }
        }

        item {
            JarvisHudCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("NOTIFICATION EXCLUSIONS", style = MaterialTheme.typography.labelMedium, color = JarvisCyanGlow)
                    listOf(
                        "com.whatsapp" to "WhatsApp",
                        "com.google.android.gm" to "Gmail",
                        "com.google.android.apps.messaging" to "SMS Messages",
                        "com.google.android.calendar" to "Calendar"
                    ).forEach { (pkg, label) ->
                        val excluded = pkg in settings.excludedNotificationPackages
                        SettingsSwitchRow(
                            title = "Exclude $label",
                            subtitle = if (excluded) "Excluded from JARVIS storage" else "Monitored when authorized",
                            checked = excluded,
                            onCheckedChange = { onToggleExcludedPackage(pkg, it) },
                            tag = "exclude_$pkg"
                        )
                    }
                }
            }
        }

        item {
            JarvisHudCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("CLOUD AI & EXTERNAL INTEGRATIONS", style = MaterialTheme.typography.labelMedium, color = JarvisAmberWarning)
                    Text(
                        text = "• Cloud AI Engine: $cloudAiStatusLabel\n" +
                            "• Gmail OAuth API: Awaiting external Google Cloud OAuth Client setup (read-only scope, no password)\n" +
                            "• Budget Guardrail: ₹0 — no paid APIs or cloud billing activated.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = JarvisTextSecondary
                    )
                }
            }
        }

        if (automationRules.isNotEmpty()) {
            item {
                JarvisHudCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("AUTOMATION RULES", style = MaterialTheme.typography.labelMedium, color = JarvisElectricBlue)
                        automationRules.forEach { rule ->
                            SettingsSwitchRow(
                                title = rule.name,
                                subtitle = "${rule.scheduleLabel} · ${rule.status}",
                                checked = rule.isEnabled,
                                onCheckedChange = { onToggleAutomationRule(rule.id, it) },
                                tag = "rule_${rule.triggerType}"
                            )
                        }
                    }
                }
            }
        }

        item {
            JarvisHudCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = JarvisCrimsonAlert.copy(alpha = 0.6f)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("DATA CONTROLS", style = MaterialTheme.typography.labelMedium, color = JarvisCrimsonAlert)
                    Text(
                        text = "Delete all locally stored notes, tasks, reminders, conversation history, and notification logs.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = JarvisTextSecondary
                    )
                    Button(
                        onClick = { confirmWipeDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = JarvisCrimsonAlert),
                        modifier = Modifier.testTag("settings_wipe_data_button")
                    ) {
                        Text("Clear All Local Data")
                    }
                }
            }
        }

        if (executionLogs.isNotEmpty()) {
            item {
                Text(
                    text = "RECENT AUDIT LOGS (PRIVACY-REDACTED)",
                    style = MaterialTheme.typography.labelMedium,
                    color = JarvisTextMuted
                )
            }
            items(executionLogs.take(15), key = { it.id }) { log ->
                val ts = SimpleDateFormat("dd MMM HH:mm", Locale.ENGLISH).format(Date(log.timestamp))
                JarvisHudCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "[$ts] ${log.module} · ${log.action} (${log.outcome})",
                        style = MaterialTheme.typography.labelSmall,
                        color = JarvisCyanGlow
                    )
                    Text(
                        text = log.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = JarvisTextSecondary
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (confirmWipeDialog) {
        AlertDialog(
            onDismissRequest = { confirmWipeDialog = false },
            title = { Text("Clear all local JARVIS data?") },
            text = { Text("This permanently deletes local notes, tasks, reminders, ideas, chat history, and alerts. Export a JSON backup in Memory first if needed.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmWipeDialog = false
                        onClearAllData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = JarvisCrimsonAlert)
                ) {
                    Text("Delete All")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmWipeDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = JarvisTextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag)
        )
    }
}
