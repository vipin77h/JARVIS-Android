package com.vipin77h.jarvis.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.vipin77h.jarvis.core.database.entity.BusinessIdeaEntity
import com.vipin77h.jarvis.core.database.entity.ReminderEntity
import com.vipin77h.jarvis.core.database.entity.SavedNoteEntity
import com.vipin77h.jarvis.core.database.entity.TaskEntity
import com.vipin77h.jarvis.ui.components.JarvisHudCard
import com.vipin77h.jarvis.ui.theme.JarvisAmberWarning
import com.vipin77h.jarvis.ui.theme.JarvisCrimsonAlert
import com.vipin77h.jarvis.ui.theme.JarvisCyanGlow
import com.vipin77h.jarvis.ui.theme.JarvisElectricBlue
import com.vipin77h.jarvis.ui.theme.JarvisEmeraldOk
import com.vipin77h.jarvis.ui.theme.JarvisTextMuted
import com.vipin77h.jarvis.ui.theme.JarvisTextSecondary
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MemoryScreen(
    notes: List<SavedNoteEntity>,
    tasks: List<TaskEntity>,
    reminders: List<ReminderEntity>,
    ideas: List<BusinessIdeaEntity>,
    onAddNote: (String, String, String) -> Unit,
    onToggleNotePin: (SavedNoteEntity) -> Unit,
    onArchiveNote: (SavedNoteEntity) -> Unit,
    onDeleteNote: (Long) -> Unit,
    onAddTask: (String, String) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onAddReminder: (String, Long) -> Unit,
    onDeleteReminder: (Long) -> Unit,
    onAddIdea: (String, String, Long, Double) -> Unit,
    onDeleteIdea: (Long) -> Unit,
    onExportJson: suspend () -> String,
    onImportJson: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTab by rememberSaveable { mutableStateOf("NOTES") }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    var noteTitle by rememberSaveable { mutableStateOf("") }
    var noteContent by rememberSaveable { mutableStateOf("") }
    var noteCategory by rememberSaveable { mutableStateOf("ACADEMIC") }

    var taskTitle by rememberSaveable { mutableStateOf("") }
    var taskPriority by rememberSaveable { mutableStateOf("HIGH") }

    var reminderTitle by rememberSaveable { mutableStateOf("") }
    var reminderMinutes by rememberSaveable { mutableStateOf("60") }

    var ideaTitle by rememberSaveable { mutableStateOf("") }
    var ideaSummary by rememberSaveable { mutableStateOf("") }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = onExportJson()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray())
                    }
                    onShowMessage("Local backup exported securely.")
                }.onFailure {
                    onShowMessage("Export failed: ${it.message}")
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: error("Empty file")
                    onImportJson(json)
                }.onFailure {
                    onShowMessage("Import failed: ${it.message}")
                }
            }
        }
    }

    val tabs = listOf("NOTES", "TASKS", "REMINDERS", "IDEAS")

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("memory_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "PERSONAL MEMORY VAULT",
                style = MaterialTheme.typography.headlineSmall,
                color = JarvisElectricBlue
            )
            Text(
                text = "100% local Room/SQLite persistence. Data stays on your phone.",
                style = MaterialTheme.typography.labelSmall,
                color = JarvisTextMuted
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { exportLauncher.launch("jarvis_backup_${System.currentTimeMillis()}.json") },
                    modifier = Modifier.testTag("memory_export_button")
                ) {
                    Icon(Icons.Default.Download, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Backup JSON")
                }
                OutlinedButton(
                    onClick = { importLauncher.launch(arrayOf("application/json")) },
                    modifier = Modifier.testTag("memory_import_button")
                ) {
                    Icon(Icons.Default.Upload, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Restore")
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search memory...") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("memory_search_input")
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tabs.forEach { tab ->
                    FilterChip(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        label = { Text(tab) }
                    )
                }
            }
        }

        when (selectedTab) {
            "NOTES" -> {
                item {
                    JarvisHudCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("NEW NOTE", style = MaterialTheme.typography.labelMedium, color = JarvisElectricBlue)
                            OutlinedTextField(
                                value = noteTitle,
                                onValueChange = { noteTitle = it },
                                label = { Text("Title") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("memory_note_title_input")
                            )
                            OutlinedTextField(
                                value = noteContent,
                                onValueChange = { noteContent = it },
                                label = { Text("Details") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("memory_note_content_input")
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("ACADEMIC", "AGRI", "GENERAL", "PREFERENCE").forEach { cat ->
                                    FilterChip(
                                        selected = noteCategory == cat,
                                        onClick = { noteCategory = cat },
                                        label = { Text(cat) }
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    if (noteTitle.isNotBlank() || noteContent.isNotBlank()) {
                                        onAddNote(noteTitle, noteContent, noteCategory)
                                        noteTitle = ""
                                        noteContent = ""
                                    }
                                },
                                modifier = Modifier.testTag("memory_save_note_button")
                            ) {
                                Text("Save Note")
                            }
                        }
                    }
                }
                val filteredNotes = notes.filter {
                    searchQuery.isBlank() ||
                        it.title.contains(searchQuery, true) ||
                        it.content.contains(searchQuery, true)
                }
                items(filteredNotes, key = { it.id }) { note ->
                    JarvisHudCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${note.category}${if (note.isPinned) " · PINNED" else ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (note.isPinned) JarvisAmberWarning else JarvisCyanGlow
                                )
                                Row {
                                    IconButton(onClick = { onToggleNotePin(note) }) {
                                        Icon(Icons.Default.PushPin, contentDescription = "Pin note", tint = JarvisAmberWarning)
                                    }
                                    IconButton(onClick = { onArchiveNote(note) }) {
                                        Icon(Icons.Default.Archive, contentDescription = "Archive note", tint = JarvisTextMuted)
                                    }
                                    IconButton(onClick = { onDeleteNote(note.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete note", tint = JarvisCrimsonAlert)
                                    }
                                }
                            }
                            Text(note.title, style = MaterialTheme.typography.titleMedium)
                            Text(note.content, style = MaterialTheme.typography.bodyMedium, color = JarvisTextSecondary)
                        }
                    }
                }
            }

            "TASKS" -> {
                item {
                    JarvisHudCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("NEW TASK", style = MaterialTheme.typography.labelMedium, color = JarvisEmeraldOk)
                            OutlinedTextField(
                                value = taskTitle,
                                onValueChange = { taskTitle = it },
                                label = { Text("Task title") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("memory_task_input")
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("HIGH", "MEDIUM", "LOW").forEach { prio ->
                                    FilterChip(
                                        selected = taskPriority == prio,
                                        onClick = { taskPriority = prio },
                                        label = { Text(prio) }
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    if (taskTitle.isNotBlank()) {
                                        onAddTask(taskTitle, taskPriority)
                                        taskTitle = ""
                                    }
                                },
                                modifier = Modifier.testTag("memory_add_task_button")
                            ) {
                                Text("Add Task")
                            }
                        }
                    }
                }
                val filteredTasks = tasks.filter {
                    searchQuery.isBlank() || it.title.contains(searchQuery, true)
                }
                items(filteredTasks, key = { it.id }) { task ->
                    JarvisHudCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = { onToggleTask(task) }) {
                                    Icon(
                                        imageVector = if (task.isCompleted) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                                        contentDescription = "Toggle task",
                                        tint = if (task.isCompleted) JarvisEmeraldOk else JarvisElectricBlue
                                    )
                                }
                                Column {
                                    Text(task.title, style = MaterialTheme.typography.titleMedium)
                                    Text("${task.priority} · ${task.status}", style = MaterialTheme.typography.labelSmall, color = JarvisTextMuted)
                                }
                            }
                            IconButton(onClick = { onDeleteTask(task.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete task", tint = JarvisCrimsonAlert)
                            }
                        }
                    }
                }
            }

            "REMINDERS" -> {
                item {
                    JarvisHudCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("SCHEDULE REMINDER", style = MaterialTheme.typography.labelMedium, color = JarvisElectricBlue)
                            OutlinedTextField(
                                value = reminderTitle,
                                onValueChange = { reminderTitle = it },
                                label = { Text("Remind me to...") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("memory_reminder_input")
                            )
                            OutlinedTextField(
                                value = reminderMinutes,
                                onValueChange = { reminderMinutes = it.filter(Char::isDigit) },
                                label = { Text("Minutes from now") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    val mins = reminderMinutes.toLongOrNull()?.coerceAtLeast(1L) ?: 60L
                                    if (reminderTitle.isNotBlank()) {
                                        onAddReminder(reminderTitle, mins)
                                        reminderTitle = ""
                                    }
                                },
                                modifier = Modifier.testTag("memory_add_reminder_button")
                            ) {
                                Text("Schedule Reminder")
                            }
                        }
                    }
                }
                items(reminders, key = { it.id }) { rem ->
                    val timeStr = SimpleDateFormat("dd MMM, hh:mm a", Locale.ENGLISH).format(Date(rem.triggerAt))
                    JarvisHudCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rem.title, style = MaterialTheme.typography.titleMedium)
                                Text("$timeStr · ${rem.status}", style = MaterialTheme.typography.labelSmall, color = JarvisCyanGlow)
                            }
                            IconButton(onClick = { onDeleteReminder(rem.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete reminder", tint = JarvisCrimsonAlert)
                            }
                        }
                    }
                }
            }

            "IDEAS" -> {
                item {
                    JarvisHudCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("SAVE AGRI / BUSINESS IDEA", style = MaterialTheme.typography.labelMedium, color = JarvisAmberWarning)
                            OutlinedTextField(
                                value = ideaTitle,
                                onValueChange = { ideaTitle = it },
                                label = { Text("Idea title") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = ideaSummary,
                                onValueChange = { ideaSummary = it },
                                label = { Text("Summary & Haryana field notes") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(onClick = {
                                if (ideaTitle.isNotBlank()) {
                                    onAddIdea(ideaTitle, ideaSummary, 20000L, 1.0)
                                    ideaTitle = ""
                                    ideaSummary = ""
                                }
                            }) {
                                Text("Save Idea")
                            }
                        }
                    }
                }
                items(ideas, key = { it.id }) { idea ->
                    JarvisHudCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(idea.title, style = MaterialTheme.typography.titleMedium)
                                Text(idea.summary, style = MaterialTheme.typography.bodyMedium, color = JarvisTextSecondary)
                            }
                            IconButton(onClick = { onDeleteIdea(idea.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete idea", tint = JarvisCrimsonAlert)
                            }
                        }
                    }
                }
            }
        }
    }
}
