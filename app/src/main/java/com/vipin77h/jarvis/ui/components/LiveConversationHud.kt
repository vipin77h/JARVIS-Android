package com.vipin77h.jarvis.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vipin77h.jarvis.core.data.JarvisSettingsState
import com.vipin77h.jarvis.core.database.entity.ConversationSessionEntity
import com.vipin77h.jarvis.core.database.entity.LiveConversationTurnEntity
import com.vipin77h.jarvis.core.voice.AssistantVoiceStatus
import com.vipin77h.jarvis.core.voice.WakeServiceStatus
import com.vipin77h.jarvis.ui.theme.JarvisAmberWarning
import com.vipin77h.jarvis.ui.theme.JarvisBorderBlue
import com.vipin77h.jarvis.ui.theme.JarvisCrimsonAlert
import com.vipin77h.jarvis.ui.theme.JarvisCyanGlow
import com.vipin77h.jarvis.ui.theme.JarvisDeepNavy
import com.vipin77h.jarvis.ui.theme.JarvisElectricBlue
import com.vipin77h.jarvis.ui.theme.JarvisEmeraldOk
import com.vipin77h.jarvis.ui.theme.JarvisTextMuted
import com.vipin77h.jarvis.ui.theme.JarvisTextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveConversationHud(
    voiceStatus: AssistantVoiceStatus,
    voiceAmplitude: Float,
    partialTranscript: String,
    streamingReplyText: String,
    liveErrorBanner: String?,
    isLiveCallActive: Boolean,
    isLiveMuted: Boolean,
    wakeServiceStatus: WakeServiceStatus,
    settings: JarvisSettingsState,
    hasMicPermission: Boolean,
    turns: List<LiveConversationTurnEntity>,
    sessions: List<ConversationSessionEntity>,
    activeSessionId: String,
    searchResults: List<LiveConversationTurnEntity>,
    onRequestMicPermission: () -> Unit,
    onStartLiveCall: () -> Unit,
    onEndLiveCall: () -> Unit,
    onToggleMute: () -> Unit,
    onInterruptSpeak: () -> Unit,
    onEnableCloudAi: () -> Unit,
    onNewSession: () -> Unit,
    onSelectSession: (String) -> Unit,
    onDeleteSession: (String) -> Unit,
    onClearAllSessions: () -> Unit,
    onToggleSaveConversations: (Boolean) -> Unit,
    onSearchHistory: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showSessionsSheet by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var confirmClearAll by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(turns.size, streamingReplyText.length) {
        if (turns.isNotEmpty()) {
            listState.animateScrollToItem(turns.lastIndex)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("live_conversation_hud")
    ) {
        // Minimal top live control strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                val wakeColor = when (wakeServiceStatus) {
                    WakeServiceStatus.STANDBY_LISTENING -> JarvisEmeraldOk
                    WakeServiceStatus.PAUSED_FOR_CONVERSATION -> JarvisCyanGlow
                    WakeServiceStatus.PERMISSION_MISSING, WakeServiceStatus.AUDIO_ERROR -> JarvisCrimsonAlert
                    else -> JarvisTextMuted
                }
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(wakeColor)
                )
                Text(
                    text = when (wakeServiceStatus) {
                        WakeServiceStatus.STANDBY_LISTENING -> "Wake: \"Hey JARVIS\" Ready"
                        WakeServiceStatus.PAUSED_FOR_CONVERSATION -> "Wake: Handed to Voice"
                        WakeServiceStatus.PAUSED_BY_USER -> "Wake: Paused"
                        WakeServiceStatus.PERMISSION_MISSING -> "Wake: Mic Needed"
                        WakeServiceStatus.AUDIO_ERROR -> "Wake: Mic Busy"
                        WakeServiceStatus.STOPPED -> "Wake: Off"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = wakeColor
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(
                    onClick = onNewSession,
                    modifier = Modifier.testTag("live_new_session_button")
                ) {
                    Icon(Icons.Default.AddComment, contentDescription = "New Conversation", tint = JarvisCyanGlow)
                }
                IconButton(
                    onClick = { showSessionsSheet = true },
                    modifier = Modifier.testTag("live_sessions_button")
                ) {
                    Icon(Icons.Default.History, contentDescription = "Conversation History", tint = JarvisElectricBlue)
                }
            }
        }

        // Unified scrollable Live Voice HUD (Orb + controls + optional Cloud AI card + transcript)
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("live_conversation_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                JarvisHudCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = if (isLiveCallActive) JarvisCyanGlow.copy(alpha = 0.7f) else JarvisBorderBlue
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        JarvisCoreOrb(
                            status = voiceStatus,
                            amplitude = voiceAmplitude,
                            onToggleVoice = {
                                if (!hasMicPermission) {
                                    onRequestMicPermission()
                                } else if (voiceStatus == AssistantVoiceStatus.SPEAKING ||
                                    voiceStatus == AssistantVoiceStatus.THINKING ||
                                    voiceStatus == AssistantVoiceStatus.SEARCHING ||
                                    voiceStatus == AssistantVoiceStatus.EXECUTING
                                ) {
                                    onInterruptSpeak()
                                } else if (isLiveCallActive) {
                                    onEndLiveCall()
                                } else {
                                    onStartLiveCall()
                                }
                            },
                            orbSize = 112.dp
                        )

                        if (partialTranscript.isNotBlank() && voiceStatus == AssistantVoiceStatus.LISTENING) {
                            Text(
                                text = "\"$partialTranscript\"",
                                style = MaterialTheme.typography.bodyMedium,
                                color = JarvisCyanGlow
                            )
                        }

                        if (!liveErrorBanner.isNullOrBlank()) {
                            Text(
                                text = liveErrorBanner,
                                style = MaterialTheme.typography.bodySmall,
                                color = JarvisCrimsonAlert
                            )
                        }

                    }
                }
            }

            item {
                // Minimal Voice Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!isLiveCallActive) {
                        Button(
                            onClick = {
                                if (hasMicPermission) onStartLiveCall() else onRequestMicPermission()
                            },
                            modifier = Modifier.testTag("live_start_call_button")
                        ) {
                            Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Start Live Voice")
                        }
                    } else {
                        FilterChip(
                            selected = isLiveMuted,
                            onClick = onToggleMute,
                            label = { Text(if (isLiveMuted) "Muted" else "Mute") },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (isLiveMuted) Icons.Default.MicOff else Icons.Default.Mic,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier.testTag("live_mute_chip")
                        )
                        if (voiceStatus == AssistantVoiceStatus.SPEAKING ||
                            voiceStatus == AssistantVoiceStatus.THINKING ||
                            voiceStatus == AssistantVoiceStatus.SEARCHING ||
                            voiceStatus == AssistantVoiceStatus.EXECUTING
                        ) {
                            OutlinedButton(
                                onClick = onInterruptSpeak,
                                modifier = Modifier.testTag("live_interrupt_button")
                            ) {
                                Icon(Icons.Default.PanTool, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Interrupt")
                            }
                        }
                        Button(
                            onClick = onEndLiveCall,
                            colors = ButtonDefaults.buttonColors(containerColor = JarvisCrimsonAlert),
                            modifier = Modifier.testTag("live_end_call_button")
                        ) {
                            Icon(Icons.Default.CallEnd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("End")
                        }
                    }
                }
            }
            if (!settings.cloudAiConsentGranted) {
                item {
                    JarvisHudCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = JarvisAmberWarning
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Enable Cloud Gemini AI?",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = JarvisAmberWarning
                                )
                                Text(
                                    text = "Offline tasks work locally. Turn on free-tier Gemini via App Check for open-ended two-way voice conversation.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = JarvisTextSecondary
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = onEnableCloudAi,
                                modifier = Modifier.testTag("live_enable_cloud_ai_button")
                            ) {
                                Text("Enable")
                            }
                        }
                    }
                }
            }

            if (turns.isEmpty() && streamingReplyText.isBlank()) {
                item {
                    JarvisHudCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Natural Voice Companion Ready",
                                style = MaterialTheme.typography.titleMedium,
                                color = JarvisElectricBlue
                            )
                            Text(
                                text = "Tap Start Live Voice or say \"Hey JARVIS\" (if background wake-word is enabled). Ask study questions, switch topics, or ask for reminders, Chrome search, notes, and Maps navigation mid-conversation.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = JarvisTextSecondary
                            )
                        }
                    }
                }
            } else {
                items(turns, key = { it.id }) { turn ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        JarvisHudCard(
                            modifier = Modifier.fillMaxWidth(),
                            borderColor = JarvisBorderBlue
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "YOU · ${turn.language}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = JarvisTextMuted
                                )
                                Text(
                                    text = turn.userMessage,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                        JarvisHudCard(
                            modifier = Modifier.fillMaxWidth(),
                            borderColor = JarvisElectricBlue.copy(alpha = 0.65f)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "JARVIS · ${turn.providerLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = JarvisElectricBlue
                                )
                                Text(
                                    text = turn.aiResponse,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                    }
                }
            }

            if (streamingReplyText.isNotBlank()) {
                item {
                    JarvisHudCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = JarvisEmeraldOk
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "JARVIS · STREAMING",
                                style = MaterialTheme.typography.labelSmall,
                                color = JarvisEmeraldOk
                            )
                            Text(
                                text = streamingReplyText,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSessionsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSessionsSheet = false },
            containerColor = JarvisDeepNavy
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "CONVERSATION MEMORY",
                        style = MaterialTheme.typography.titleMedium,
                        color = JarvisElectricBlue
                    )
                    if (sessions.isNotEmpty()) {
                        TextButton(onClick = { confirmClearAll = true }) {
                            Text("Clear All", color = JarvisCrimsonAlert)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Save Conversations Locally", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "OTPs, PINs, and passwords are always filtered out.",
                            style = MaterialTheme.typography.bodySmall,
                            color = JarvisTextSecondary
                        )
                    }
                    Switch(
                        checked = settings.saveConversationsEnabled,
                        onCheckedChange = onToggleSaveConversations,
                        modifier = Modifier.testTag("live_save_toggle")
                    )
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = {
                        searchQuery = it
                        onSearchHistory(it)
                    },
                    placeholder = { Text("Search past conversations...", color = JarvisTextMuted) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = JarvisElectricBlue,
                        unfocusedBorderColor = JarvisBorderBlue
                    )
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (searchQuery.isNotBlank()) {
                        if (searchResults.isEmpty()) {
                            item {
                                Text(
                                    text = "No conversation turns matched \"$searchQuery\".",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = JarvisTextMuted
                                )
                            }
                        } else {
                            items(searchResults, key = { it.id }) { turn ->
                                JarvisHudCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onSelectSession(turn.conversationId)
                                            showSessionsSheet = false
                                        }
                                ) {
                                    Text(
                                        text = turn.conversationTitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = JarvisCyanGlow
                                    )
                                    Text(
                                        text = "You: ${turn.userMessage}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "JARVIS: ${turn.aiResponse}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = JarvisTextSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    } else if (sessions.isEmpty()) {
                        item {
                            Text(
                                text = "No saved conversation sessions yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = JarvisTextMuted
                            )
                        }
                    } else {
                        items(sessions, key = { it.id }) { session ->
                            val isSelected = session.id == activeSessionId
                            val ts = SimpleDateFormat("dd MMM HH:mm", Locale.ENGLISH).format(Date(session.updatedAt))
                            JarvisHudCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelectSession(session.id)
                                        showSessionsSheet = false
                                    },
                                borderColor = if (isSelected) JarvisElectricBlue else JarvisBorderBlue
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = session.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "$ts · ${session.language}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = JarvisTextMuted
                                        )
                                    }
                                    IconButton(onClick = { onDeleteSession(session.id) }) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Delete conversation",
                                            tint = JarvisCrimsonAlert
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (confirmClearAll) {
        AlertDialog(
            onDismissRequest = { confirmClearAll = false },
            title = { Text("Clear all conversation sessions?") },
            text = { Text("This deletes saved Live Conversation history from local Room storage.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmClearAll = false
                        onClearAllSessions()
                        showSessionsSheet = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = JarvisCrimsonAlert)
                ) {
                    Text("Clear All")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearAll = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
