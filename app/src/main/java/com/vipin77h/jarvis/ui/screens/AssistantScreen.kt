package com.vipin77h.jarvis.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.vipin77h.jarvis.core.data.JarvisSettingsState
import com.vipin77h.jarvis.core.database.entity.ConversationHistoryEntity
import com.vipin77h.jarvis.core.planner.PlannerExecutionReport
import com.vipin77h.jarvis.core.voice.AssistantVoiceStatus
import com.vipin77h.jarvis.ui.components.JarvisHudCard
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
fun AssistantScreen(
    voiceStatus: AssistantVoiceStatus,
    partialTranscript: String,
    voiceError: String?,
    voiceLatencyMs: Long?,
    settings: JarvisSettingsState,
    hasMicPermission: Boolean,
    history: List<ConversationHistoryEntity>,
    plannerReport: PlannerExecutionReport?,
    onRequestMicPermission: () -> Unit,
    onToggleVoice: () -> Unit,
    onStopSpeaking: () -> Unit,
    onSubmitCommand: (String) -> Unit,
    onSelectLanguage: (String) -> Unit,
    onPrepareWhatsApp: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var commandText by rememberSaveable { mutableStateOf("") }
    var waRecipient by rememberSaveable { mutableStateOf("") }
    var waMessage by rememberSaveable { mutableStateOf("") }

    val quickPrompts = listOf(
        "Jarvis, WhatsApp kholo",
        "Jarvis, kal mujhe exam ki yaad dilana",
        "Remember my practical examination next week",
        "Find an agriculture internship and remind me before the deadline",
        "Jarvis, CCSHAU ki latest updates batao",
        "What tasks are pending?",
        "Abhi kitne baje hain?"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("assistant_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "COMMAND ENGINE",
                        style = MaterialTheme.typography.headlineSmall,
                        color = JarvisElectricBlue
                    )
                    Text(
                        text = buildString {
                            append("STATUS: ${voiceStatus.name}")
                            if (voiceLatencyMs != null) append(" · MIC LATENCY: ${voiceLatencyMs}ms")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = JarvisTextMuted
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = settings.voiceLanguage == "en-IN",
                        onClick = { onSelectLanguage("en-IN") },
                        label = { Text("EN / Hinglish") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = JarvisElectricBlue.copy(alpha = 0.2f),
                            selectedLabelColor = JarvisElectricBlue
                        )
                    )
                    FilterChip(
                        selected = settings.voiceLanguage == "hi-IN",
                        onClick = { onSelectLanguage("hi-IN") },
                        label = { Text("Hindi") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = JarvisElectricBlue.copy(alpha = 0.2f),
                            selectedLabelColor = JarvisElectricBlue
                        )
                    )
                }
            }

            if (!hasMicPermission) {
                JarvisHudCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = JarvisCrimsonAlert
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Microphone Permission Needed",
                                style = MaterialTheme.typography.titleMedium,
                                color = JarvisCrimsonAlert
                            )
                            Text(
                                text = "Required only when you tap Speak. JARVIS never records silently.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = JarvisTextSecondary
                            )
                        }
                        Button(onClick = onRequestMicPermission) {
                            Text("Allow")
                        }
                    }
                }
            }

            if (!voiceError.isNullOrBlank()) {
                Text(
                    text = voiceError,
                    style = MaterialTheme.typography.bodyMedium,
                    color = JarvisCrimsonAlert
                )
            }
            if (partialTranscript.isNotBlank() && voiceStatus == AssistantVoiceStatus.LISTENING) {
                Text(
                    text = "Listening: $partialTranscript",
                    style = MaterialTheme.typography.bodyMedium,
                    color = JarvisCyanGlow
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickPrompts.forEach { sample ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(JarvisPanelNavy)
                            .border(1.dp, JarvisBorderBlue, RoundedCornerShape(50))
                            .clickable { onSubmitCommand(sample) }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = sample,
                            style = MaterialTheme.typography.labelSmall,
                            color = JarvisCyanGlow
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (plannerReport != null) {
                item {
                    JarvisHudCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = JarvisEmeraldOk
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "AUTONOMOUS PLANNER EXECUTION",
                                style = MaterialTheme.typography.labelMedium,
                                color = JarvisEmeraldOk
                            )
                            plannerReport.steps.forEachIndexed { idx, step ->
                                Text(
                                    text = "${idx + 1}. ${step.stepName}: ${step.detail}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = JarvisTextSecondary
                                )
                            }
                        }
                    }
                }
            }

            if (history.isEmpty()) {
                item {
                    JarvisHudCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Offline Command Ready",
                                style = MaterialTheme.typography.titleMedium,
                                color = JarvisElectricBlue
                            )
                            Text(
                                text = "Tap a quick prompt above, speak in English/Hindi/Hinglish, or type any command below.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = JarvisTextSecondary
                            )
                        }
                    }
                }
            } else {
                items(history, key = { it.id }) { msg ->
                    val isUser = msg.role == "USER"
                    JarvisHudCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = if (isUser) JarvisBorderBlue else JarvisElectricBlue.copy(alpha = 0.6f)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (isUser) "YOU (${msg.languageHint})" else "JARVIS · ${msg.matchedIntent ?: "ENGINE"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isUser) JarvisTextMuted else JarvisElectricBlue
                                )
                                if (!isUser) {
                                    Text(
                                        text = "${(msg.confidence * 100).toInt()}% conf",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = JarvisTextMuted
                                    )
                                }
                            }
                            Text(
                                text = msg.message,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }

            item {
                JarvisHudCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "WHATSAPP DRAFT ASSISTANT",
                            style = MaterialTheme.typography.labelMedium,
                            color = JarvisEmeraldOk
                        )
                        Text(
                            text = "Prepares a message locally and opens WhatsApp or Android Sharesheet only after your explicit confirmation.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = JarvisTextSecondary
                        )
                        OutlinedTextField(
                            value = waRecipient,
                            onValueChange = { waRecipient = it },
                            label = { Text("Recipient name (optional note)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = JarvisEmeraldOk,
                                unfocusedBorderColor = JarvisBorderBlue
                            )
                        )
                        OutlinedTextField(
                            value = waMessage,
                            onValueChange = { waMessage = it },
                            label = { Text("Message text") },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = JarvisEmeraldOk,
                                unfocusedBorderColor = JarvisBorderBlue
                            )
                        )
                        Button(
                            onClick = {
                                if (waMessage.isNotBlank()) {
                                    onPrepareWhatsApp(waRecipient, waMessage)
                                }
                            },
                            modifier = Modifier.testTag("whatsapp_prepare_button")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Review & Prepare Draft")
                        }
                    }
                }
            }
        }

        // Command Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(JarvisDeepNavy)
                .border(1.dp, JarvisBorderBlue)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = {
                    if (voiceStatus == AssistantVoiceStatus.SPEAKING) {
                        onStopSpeaking()
                    } else if (!hasMicPermission) {
                        onRequestMicPermission()
                    } else {
                        onToggleVoice()
                    }
                },
                modifier = Modifier.testTag("assistant_mic_button")
            ) {
                Icon(
                    imageVector = when {
                        voiceStatus == AssistantVoiceStatus.LISTENING || voiceStatus == AssistantVoiceStatus.SPEAKING -> Icons.Default.Stop
                        hasMicPermission -> Icons.Default.Mic
                        else -> Icons.Default.MicOff
                    },
                    contentDescription = "Toggle voice input",
                    tint = if (voiceStatus == AssistantVoiceStatus.LISTENING) JarvisCrimsonAlert else JarvisElectricBlue
                )
            }

            OutlinedTextField(
                value = commandText,
                onValueChange = { commandText = it },
                placeholder = { Text("Type command...", color = JarvisTextMuted) },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("assistant_command_input"),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = JarvisElectricBlue,
                    unfocusedBorderColor = JarvisBorderBlue
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (commandText.isNotBlank()) {
                            onSubmitCommand(commandText)
                            commandText = ""
                        }
                    }
                )
            )

            IconButton(
                onClick = {
                    if (commandText.isNotBlank()) {
                        onSubmitCommand(commandText)
                        commandText = ""
                    }
                },
                modifier = Modifier.testTag("assistant_send_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Execute command",
                    tint = JarvisElectricBlue
                )
            }
        }
    }
}
