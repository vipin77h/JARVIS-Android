package com.vipin77h.jarvis.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Terminal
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
import com.vipin77h.jarvis.core.database.entity.ConversationSessionEntity
import com.vipin77h.jarvis.core.database.entity.LiveConversationTurnEntity
import com.vipin77h.jarvis.core.planner.PlannerExecutionReport
import com.vipin77h.jarvis.core.voice.AssistantVoiceStatus
import com.vipin77h.jarvis.core.voice.WakeServiceStatus
import com.vipin77h.jarvis.ui.components.JarvisHudCard
import com.vipin77h.jarvis.ui.components.LiveConversationHud
import com.vipin77h.jarvis.ui.theme.JarvisBorderBlue
import com.vipin77h.jarvis.ui.theme.JarvisCrimsonAlert
import com.vipin77h.jarvis.ui.theme.JarvisCyanGlow
import com.vipin77h.jarvis.ui.theme.JarvisDeepNavy
import com.vipin77h.jarvis.ui.theme.JarvisElectricBlue
import com.vipin77h.jarvis.ui.theme.JarvisEmeraldOk
import com.vipin77h.jarvis.ui.theme.JarvisPanelNavy
import com.vipin77h.jarvis.ui.theme.JarvisTextMuted
import com.vipin77h.jarvis.ui.theme.JarvisTextSecondary
import com.vipin77h.jarvis.ui.viewmodel.AssistantMode

@Composable
fun AssistantScreen(
    assistantMode: AssistantMode,
    voiceStatus: AssistantVoiceStatus,
    voiceAmplitude: Float,
    partialTranscript: String,
    voiceError: String?,
    voiceLatencyMs: Long?,
    settings: JarvisSettingsState,
    hasMicPermission: Boolean,
    history: List<ConversationHistoryEntity>,
    plannerReport: PlannerExecutionReport?,
    isLiveCallActive: Boolean,
    isLiveMuted: Boolean,
    streamingReplyText: String,
    liveErrorBanner: String?,
    wakeServiceStatus: WakeServiceStatus,
    liveTurns: List<LiveConversationTurnEntity>,
    liveSessions: List<ConversationSessionEntity>,
    activeSessionId: String,
    historySearchResults: List<LiveConversationTurnEntity>,
    onSelectMode: (AssistantMode) -> Unit,
    onRequestMicPermission: () -> Unit,
    onToggleVoice: () -> Unit,
    onStopSpeaking: () -> Unit,
    onSubmitCommand: (String) -> Unit,
    onSelectLanguage: (String) -> Unit,
    onPrepareWhatsApp: (String, String) -> Unit,
    onStartLiveCall: () -> Unit,
    onEndLiveCall: () -> Unit,
    onToggleLiveMute: () -> Unit,
    onInterruptLiveSpeak: () -> Unit,
    onEnableCloudAi: () -> Unit,
    onNewLiveSession: () -> Unit,
    onSelectLiveSession: (String) -> Unit,
    onDeleteLiveSession: (String) -> Unit,
    onClearAllLiveSessions: () -> Unit,
    onToggleSaveConversations: (Boolean) -> Unit,
    onSearchLiveHistory: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var commandText by rememberSaveable { mutableStateOf("") }
    var waRecipient by rememberSaveable { mutableStateOf("") }
    var waMessage by rememberSaveable { mutableStateOf("") }

    BackHandler(enabled = assistantMode == AssistantMode.LIVE_CONVERSATION && isLiveCallActive) {
        onEndLiveCall()
    }

    val quickPrompts = listOf(
        "Remind me to study at 7 PM",
        "Open Chrome and search for today's agriculture job opportunities",
        "What do I have to do today?",
        "Open my college notes",
        "Navigate to CCSHAU Hisar",
        "Jarvis, WhatsApp kholo",
        "Jarvis, CCSHAU ki latest updates batao"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("assistant_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (assistantMode == AssistantMode.LIVE_CONVERSATION) "LIVE CONVERSATION" else "COMMAND ENGINE",
                        style = MaterialTheme.typography.headlineSmall,
                        color = JarvisElectricBlue
                    )
                    Text(
                        text = buildString {
                            append("STATUS: ${voiceStatus.name}")
                            if (voiceLatencyMs != null) append(" · ${voiceLatencyMs}ms")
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

            // Mode A vs Mode B Selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = assistantMode == AssistantMode.COMMAND,
                    onClick = { onSelectMode(AssistantMode.COMMAND) },
                    label = { Text("Mode A: Commands") },
                    leadingIcon = { Icon(Icons.Default.Terminal, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mode_command_chip"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = JarvisElectricBlue.copy(alpha = 0.22f),
                        selectedLabelColor = JarvisElectricBlue
                    )
                )
                FilterChip(
                    selected = assistantMode == AssistantMode.LIVE_CONVERSATION,
                    onClick = { onSelectMode(AssistantMode.LIVE_CONVERSATION) },
                    label = { Text("Mode B: Live AI") },
                    leadingIcon = { Icon(Icons.Default.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mode_live_chip"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = JarvisCyanGlow.copy(alpha = 0.22f),
                        selectedLabelColor = JarvisCyanGlow
                    )
                )
            }

            if (!hasMicPermission && assistantMode == AssistantMode.COMMAND) {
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
                                text = "Required for voice commands and \"Hey JARVIS\" wake-word standby.",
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
        }

        if (assistantMode == AssistantMode.LIVE_CONVERSATION) {
            LiveConversationHud(
                voiceStatus = voiceStatus,
                voiceAmplitude = voiceAmplitude,
                partialTranscript = partialTranscript,
                streamingReplyText = streamingReplyText,
                liveErrorBanner = liveErrorBanner ?: voiceError,
                isLiveCallActive = isLiveCallActive,
                isLiveMuted = isLiveMuted,
                wakeServiceStatus = wakeServiceStatus,
                settings = settings,
                hasMicPermission = hasMicPermission,
                turns = liveTurns,
                sessions = liveSessions,
                activeSessionId = activeSessionId,
                searchResults = historySearchResults,
                onRequestMicPermission = onRequestMicPermission,
                onStartLiveCall = onStartLiveCall,
                onEndLiveCall = onEndLiveCall,
                onToggleMute = onToggleLiveMute,
                onInterruptSpeak = onInterruptLiveSpeak,
                onEnableCloudAi = onEnableCloudAi,
                onNewSession = onNewLiveSession,
                onSelectSession = onSelectLiveSession,
                onDeleteSession = onDeleteLiveSession,
                onClearAllSessions = onClearAllLiveSessions,
                onToggleSaveConversations = onToggleSaveConversations,
                onSearchHistory = onSearchLiveHistory,
                modifier = Modifier.weight(1f)
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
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
                                    text = "Tap a quick prompt above, speak a command, or switch to Mode B for natural two-way Gemini conversation.",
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
        }

        // Manual Input Bar (works in both Mode A and Mode B)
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
                    if (voiceStatus == AssistantVoiceStatus.SPEAKING ||
                        voiceStatus == AssistantVoiceStatus.THINKING ||
                        voiceStatus == AssistantVoiceStatus.SEARCHING ||
                        voiceStatus == AssistantVoiceStatus.EXECUTING
                    ) {
                        if (assistantMode == AssistantMode.LIVE_CONVERSATION) {
                            onInterruptLiveSpeak()
                        } else {
                            onStopSpeaking()
                        }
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
                placeholder = {
                    Text(
                        if (assistantMode == AssistantMode.LIVE_CONVERSATION) "Type message or speak..." else "Type command...",
                        color = JarvisTextMuted
                    )
                },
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
