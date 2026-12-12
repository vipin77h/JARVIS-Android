package com.vipin77h.jarvis.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.NoteAlt
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vipin77h.jarvis.core.briefing.DailyBriefingSummary
import com.vipin77h.jarvis.core.data.JarvisSettingsState
import com.vipin77h.jarvis.core.database.entity.AcademicNoticeEntity
import com.vipin77h.jarvis.core.database.entity.NotificationRecordEntity
import com.vipin77h.jarvis.core.database.entity.SavedNoteEntity
import com.vipin77h.jarvis.core.database.entity.TaskEntity
import com.vipin77h.jarvis.core.opportunities.AgriBusinessEvaluation
import com.vipin77h.jarvis.core.voice.AssistantVoiceStatus
import com.vipin77h.jarvis.core.voice.WakeServiceStatus
import com.vipin77h.jarvis.ui.components.JarvisCoreOrb
import com.vipin77h.jarvis.ui.components.JarvisHudCard
import com.vipin77h.jarvis.ui.theme.JarvisAmberWarning
import com.vipin77h.jarvis.ui.theme.JarvisBorderBlue
import com.vipin77h.jarvis.ui.theme.JarvisCrimsonAlert
import com.vipin77h.jarvis.ui.theme.JarvisCyanGlow
import com.vipin77h.jarvis.ui.theme.JarvisDeepNavy
import com.vipin77h.jarvis.ui.theme.JarvisElectricBlue
import com.vipin77h.jarvis.ui.theme.JarvisEmeraldOk
import com.vipin77h.jarvis.ui.theme.JarvisPanelNavy
import com.vipin77h.jarvis.ui.theme.JarvisTextMuted
import com.vipin77h.jarvis.ui.theme.JarvisTextSecondary

@Composable
fun HomeScreen(
    voiceStatus: AssistantVoiceStatus,
    voiceAmplitude: Float,
    wakeStandbyAmplitude: Float,
    wakeServiceStatus: WakeServiceStatus,
    partialTranscript: String,
    settings: JarvisSettingsState,
    briefing: DailyBriefingSummary?,
    notifications: List<NotificationRecordEntity>,
    tasks: List<TaskEntity>,
    academicNotices: List<AcademicNoticeEntity>,
    agriEvaluations: List<AgriBusinessEvaluation>,
    notes: List<SavedNoteEntity>,
    onToggleVoice: () -> Unit,
    onToggleWakeWord: (Boolean) -> Unit,
    onOpenLiveConversation: () -> Unit,
    onSubmitCommand: (String) -> Unit,
    onPlayBriefing: () -> Unit,
    onOpenTab: (String) -> Unit,
    onQuickAddNote: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var quickCommand by rememberSaveable { mutableStateOf("") }
    var quickNote by rememberSaveable { mutableStateOf("") }

    val effectiveVoiceStatus = if (voiceStatus == AssistantVoiceStatus.IDLE && wakeServiceStatus == WakeServiceStatus.STANDBY_LISTENING) {
        AssistantVoiceStatus.WAKE_STANDBY
    } else {
        voiceStatus
    }
    val effectiveAmplitude = if (effectiveVoiceStatus == AssistantVoiceStatus.WAKE_STANDBY) {
        wakeStandbyAmplitude
    } else {
        voiceAmplitude
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("home_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "J.A.R.V.I.S.",
                        style = MaterialTheme.typography.displaySmall,
                        color = JarvisElectricBlue
                    )
                    Text(
                        text = "OWNER: ${settings.ownerName.uppercase()} · VOICE-FIRST HUD",
                        style = MaterialTheme.typography.labelSmall,
                        color = JarvisTextMuted
                    )
                }
                IconButton(
                    onClick = { onOpenTab("settings") },
                    modifier = Modifier.testTag("home_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Open Settings",
                        tint = JarvisElectricBlue
                    )
                }
            }
        }

        item {
            JarvisHudCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = JarvisElectricBlue.copy(alpha = 0.55f)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    JarvisCoreOrb(
                        status = effectiveVoiceStatus,
                        amplitude = effectiveAmplitude,
                        onToggleVoice = onToggleVoice,
                        orbSize = 148.dp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = settings.wakeWordEnabled,
                            onClick = { onToggleWakeWord(!settings.wakeWordEnabled) },
                            label = {
                                Text(
                                    if (settings.wakeWordEnabled) "\"Hey JARVIS\" ON" else "\"Hey JARVIS\" OFF"
                                )
                            },
                            leadingIcon = {
                                Icon(Icons.Default.Hearing, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("home_wake_chip")
                        )
                        OutlinedButton(
                            onClick = onOpenLiveConversation,
                            modifier = Modifier.testTag("home_live_mode_button")
                        ) {
                            Icon(Icons.Default.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Live Voice")
                        }
                    }
                    if (partialTranscript.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "\"$partialTranscript\"",
                            style = MaterialTheme.typography.bodyMedium,
                            color = JarvisCyanGlow
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    OutlinedTextField(
                        value = quickCommand,
                        onValueChange = { quickCommand = it },
                        placeholder = {
                            Text(
                                "Ask JARVIS (English / Hindi / Hinglish)...",
                                color = JarvisTextMuted,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_command_input"),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = JarvisElectricBlue,
                            unfocusedBorderColor = JarvisBorderBlue,
                            focusedContainerColor = JarvisDeepNavy,
                            unfocusedContainerColor = JarvisDeepNavy,
                            focusedTextColor = MaterialTheme.colorScheme.onBackground,
                            unfocusedTextColor = MaterialTheme.colorScheme.onBackground
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (quickCommand.isNotBlank()) {
                                    onSubmitCommand(quickCommand)
                                    quickCommand = ""
                                    onOpenTab("assistant")
                                }
                            }
                        ),
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    if (quickCommand.isNotBlank()) {
                                        onSubmitCommand(quickCommand)
                                        quickCommand = ""
                                        onOpenTab("assistant")
                                    }
                                },
                                modifier = Modifier.testTag("home_send_command_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Send command",
                                    tint = JarvisElectricBlue
                                )
                            }
                        }
                    )
                }
            }
        }

        item {
            JarvisHudCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "DAILY BRIEFING",
                                style = MaterialTheme.typography.labelMedium,
                                color = JarvisElectricBlue
                            )
                            Text(
                                text = briefing?.generatedAtLabel ?: "Ready to compile",
                                style = MaterialTheme.typography.labelSmall,
                                color = JarvisTextMuted
                            )
                        }
                        Button(
                            onClick = onPlayBriefing,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = JarvisElectricBlue.copy(alpha = 0.16f),
                                contentColor = JarvisElectricBlue
                            ),
                            modifier = Modifier.testTag("home_play_briefing_button")
                        ) {
                            Icon(
                                imageVector = if (settings.speakResponses) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Brief Me", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Text(
                        text = briefing?.spokenText ?: "Tap Brief Me to compile your local tasks, alerts, and radar updates.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = JarvisTextSecondary,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        item {
            val urgentCount = notifications.count { it.classification in setOf("URGENT", "IMPORTANT") && it.status == "UNREAD" }
            val pendingTasks = tasks.filter { !it.isCompleted }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HudModuleTile(
                    title = "Important Alerts",
                    metric = "$urgentCount unread",
                    subtitle = if (notifications.isEmpty()) "Authorize Notification Access" else notifications.first().title,
                    icon = Icons.Default.NotificationsActive,
                    accent = if (urgentCount > 0) JarvisCrimsonAlert else JarvisElectricBlue,
                    onClick = { onOpenTab("notifications") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tile_alerts")
                )
                HudModuleTile(
                    title = "Daily Tasks",
                    metric = "${pendingTasks.size} pending",
                    subtitle = pendingTasks.firstOrNull()?.title ?: "All tasks clear",
                    icon = Icons.Default.CheckCircle,
                    accent = JarvisEmeraldOk,
                    onClick = { onOpenTab("memory") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tile_tasks")
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HudModuleTile(
                    title = "CCSHAU Updates",
                    metric = "${academicNotices.size} notices",
                    subtitle = academicNotices.firstOrNull()?.title ?: "Sync hau.ac.in in Radar",
                    icon = Icons.Default.School,
                    accent = JarvisCyanGlow,
                    onClick = { onOpenTab("opportunities") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tile_academic")
                )
                HudModuleTile(
                    title = "Agri Radar",
                    metric = "${agriEvaluations.size} pilots",
                    subtitle = agriEvaluations.firstOrNull()?.title ?: "10-acre Haryana models",
                    icon = Icons.Default.Agriculture,
                    accent = JarvisAmberWarning,
                    onClick = { onOpenTab("opportunities") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tile_agri")
                )
            }
        }

        item {
            JarvisHudCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.NoteAlt,
                                contentDescription = null,
                                tint = JarvisElectricBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "QUICK NOTE (${notes.size} SAVED)",
                                style = MaterialTheme.typography.labelMedium,
                                color = JarvisElectricBlue
                            )
                        }
                        TextButton(onClick = { onOpenTab("memory") }) {
                            Text("Open Memory", color = JarvisCyanGlow)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = quickNote,
                            onValueChange = { quickNote = it },
                            placeholder = {
                                Text("Capture quick field or lecture note...", color = JarvisTextMuted)
                            },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_quick_note_input"),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = JarvisElectricBlue,
                                unfocusedBorderColor = JarvisBorderBlue,
                                focusedContainerColor = JarvisDeepNavy,
                                unfocusedContainerColor = JarvisDeepNavy
                            )
                        )
                        Button(
                            onClick = {
                                if (quickNote.isNotBlank()) {
                                    onQuickAddNote(quickNote)
                                    quickNote = ""
                                }
                            },
                            modifier = Modifier.testTag("home_quick_note_save")
                        ) {
                            Text("Save")
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun HudModuleTile(
    title: String,
    metric: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    JarvisHudCard(
        modifier = modifier.clickable(onClick = onClick),
        borderColor = accent.copy(alpha = 0.45f)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = metric,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = JarvisTextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
