package com.vipin77h.jarvis.core.command

import java.util.Calendar
import java.util.Locale

data class RegisteredCommandDefinition(
    val intent: JarvisIntentType,
    val description: String,
    val examples: List<String>,
    val matcher: (normalized: String, original: String, lang: LanguageHint) -> CommandMatch?
)

/**
 * Reusable local intent recognition & command registry supporting English, Hindi, and Hinglish.
 * Uses confidence scoring and triggers clarification when input is ambiguous.
 */
class CommandRegistry {

    private val commands: List<RegisteredCommandDefinition> = listOf(
        RegisteredCommandDefinition(
            intent = JarvisIntentType.DAILY_BRIEFING,
            description = "Compile and read today's personal briefing",
            examples = listOf("Give me my daily briefing", "Aaj ki briefing sunao"),
            matcher = { norm, _, lang ->
                if (norm.containsAny("briefing", "daily summary", "aaj ka update", "subah ka summary")) {
                    CommandMatch(JarvisIntentType.DAILY_BRIEFING, 0.94f, lang)
                } else null
            }
        ),
        RegisteredCommandDefinition(
            intent = JarvisIntentType.OPPORTUNITY_PLANNER,
            description = "Multi-step academic/agri/job search and reminder creation",
            examples = listOf("Find an agriculture internship and remind me before the deadline"),
            matcher = { norm, orig, lang ->
                val isSearch = norm.containsAny("find", "search", "dhundo", "batao", "check")
                val isOpp = norm.containsAny("internship", "scholarship", "fellowship", "vacancy", "recruitment", "agri business", "opportunity")
                val wantsReminder = norm.containsAny("remind", "yaad", "deadline")
                when {
                    isSearch && isOpp && wantsReminder ->
                        CommandMatch(JarvisIntentType.OPPORTUNITY_PLANNER, 0.93f, lang, mapOf("query" to orig))
                    norm.containsAny("summarize examination", "exam updates") && norm.containsAny("email", "ccshau", "hau") ->
                        CommandMatch(JarvisIntentType.OPPORTUNITY_PLANNER, 0.90f, lang, mapOf("query" to orig))
                    else -> null
                }
            }
        ),
        RegisteredCommandDefinition(
            intent = JarvisIntentType.CCSHAU_UPDATES,
            description = "Check All-India B.Sc. Agriculture exams, NABARD, IBPS AFO, ADO, and CCSHAU notices",
            examples = listOf(
                "Jarvis, CCSHAU ki latest updates batao",
                "Check NABARD and IBPS AFO eligibility",
                "Show All-India B.Sc. Agriculture exams"
            ),
            matcher = { norm, orig, lang ->
                if (norm.containsAny(
                        "ccshau", "hau", "icar", "nta", "hpsc", "kaul", "academic update", "date sheet", "datesheet",
                        "nabard", "ibps", "afo", "ado", "fci", "aic", "aieea", "ifos", "asrb", "all-india", "all india", "agri exam"
                    )
                ) {
                    CommandMatch(JarvisIntentType.CCSHAU_UPDATES, 0.92f, lang, mapOf("query" to orig))
                } else null
            }
        ),
        RegisteredCommandDefinition(
            intent = JarvisIntentType.CHECK_EMAILS,
            description = "Inspect permitted email alerts and Gmail status",
            examples = listOf("Jarvis, mere important emails check karo", "Check my unread emails"),
            matcher = { norm, _, lang ->
                if (norm.containsAny("email", "emails", "gmail", "mail check", "inbox")) {
                    CommandMatch(JarvisIntentType.CHECK_EMAILS, 0.90f, lang)
                } else null
            }
        ),
        RegisteredCommandDefinition(
            intent = JarvisIntentType.PREPARE_WHATSAPP,
            description = "Prepare a WhatsApp message or reply with confirmation",
            examples = listOf(
                "Send Papa a message that I will reach home tomorrow",
                "Prepare a reply saying I am busy",
                "WhatsApp message bhejo"
            ),
            matcher = { norm, orig, lang ->
                val hasMessagingVerb = norm.containsAny("send", "message", "reply", "msg", "sandesh", "bhejo", "likho")
                val isOnlyAppLaunch = norm.containsAny("kholo", "open", "launch", "start", "chalao") && !hasMessagingVerb
                val isReminderToReply = norm.containsAny("remind", "yaad")
                if (hasMessagingVerb && !isOnlyAppLaunch && !isReminderToReply) {
                    val parsed = parseWhatsAppMessage(orig)
                    if (parsed.second.isBlank()) {
                        CommandMatch(
                            intent = JarvisIntentType.AMBIGUOUS_CLARIFICATION,
                            confidence = 0.55f,
                            languageHint = lang,
                            clarificationQuestion = "Who should I prepare the WhatsApp message for, and what text would you like to send?"
                        )
                    } else {
                        CommandMatch(
                            intent = JarvisIntentType.PREPARE_WHATSAPP,
                            confidence = 0.91f,
                            languageHint = lang,
                            parameters = mapOf(
                                "recipient" to parsed.first,
                                "body" to parsed.second
                            )
                        )
                    }
                } else null
            }
        ),
        RegisteredCommandDefinition(
            intent = JarvisIntentType.CREATE_REMINDER,
            description = "Create a local reminder and schedule notification",
            examples = listOf(
                "Jarvis, kal mujhe exam ki yaad dilana",
                "Remind me to reply to Amit",
                "Remind me tomorrow at 8 am"
            ),
            matcher = { norm, orig, lang ->
                if (norm.containsAny("remind", "reminder", "yaad dilana", "yaad dila", "yaad rakhna", "kal mujhe")) {
                    val title = extractReminderTitle(orig)
                    val triggerAt = parseRelativeTimeMillis(norm)
                    if (title.length < 3) {
                        CommandMatch(
                            intent = JarvisIntentType.AMBIGUOUS_CLARIFICATION,
                            confidence = 0.58f,
                            languageHint = lang,
                            clarificationQuestion = "What exactly should I remind you about, and when?"
                        )
                    } else {
                        CommandMatch(
                            intent = JarvisIntentType.CREATE_REMINDER,
                            confidence = 0.91f,
                            languageHint = lang,
                            parameters = mapOf(
                                "title" to title,
                                "triggerAt" to triggerAt.toString()
                            )
                        )
                    }
                } else null
            }
        ),
        RegisteredCommandDefinition(
            intent = JarvisIntentType.SET_ALARM,
            description = "Set a device alarm via Android Clock",
            examples = listOf("Set alarm for 6:30 am", "Subah 6 baje ka alarm lagao"),
            matcher = { norm, _, lang ->
                if (norm.containsAny("alarm", "jago", "wake me")) {
                    val (hour, minute) = extractAlarmHourMinute(norm)
                    if (hour == null) {
                        CommandMatch(
                            intent = JarvisIntentType.AMBIGUOUS_CLARIFICATION,
                            confidence = 0.60f,
                            languageHint = lang,
                            clarificationQuestion = "What time should I set the alarm for? For example, 6:30 AM."
                        )
                    } else {
                        CommandMatch(
                            intent = JarvisIntentType.SET_ALARM,
                            confidence = 0.92f,
                            languageHint = lang,
                            parameters = mapOf("hour" to hour.toString(), "minute" to minute.toString())
                        )
                    }
                } else null
            }
        ),
        RegisteredCommandDefinition(
            intent = JarvisIntentType.SPEAK_TIME,
            description = "Speak and show the current local time",
            examples = listOf("What time is it", "Abhi kitne baje hain", "Samay batao"),
            matcher = { norm, _, lang ->
                if (norm.containsAny("what time", "current time", "kitne baje", "samay batao", "time kya hai", "time batao")) {
                    CommandMatch(JarvisIntentType.SPEAK_TIME, 0.95f, lang)
                } else null
            }
        ),
        RegisteredCommandDefinition(
            intent = JarvisIntentType.LIST_PENDING_TASKS,
            description = "Show pending local tasks",
            examples = listOf("What tasks are pending?", "Pending tasks dikhao", "Show my tasks"),
            matcher = { norm, _, lang ->
                if (norm.containsAny("pending task", "tasks are pending", "my tasks", "show tasks", "kaam baki", "task list")) {
                    CommandMatch(JarvisIntentType.LIST_PENDING_TASKS, 0.92f, lang)
                } else null
            }
        ),
        RegisteredCommandDefinition(
            intent = JarvisIntentType.CREATE_TASK,
            description = "Create a local task in Room",
            examples = listOf("Add task submit soil report", "Create task revise agronomy notes"),
            matcher = { norm, orig, lang ->
                if (norm.containsAny("add task", "create task", "new task", "task add", "task banao")) {
                    val title = orig.replace(Regex("(?i)^(jarvis[, ]*)?(add|create|new)?\\s*task\\s*(banao|add)?[: ]*"), "").trim()
                    if (title.isBlank()) {
                        CommandMatch(
                            intent = JarvisIntentType.AMBIGUOUS_CLARIFICATION,
                            confidence = 0.55f,
                            languageHint = lang,
                            clarificationQuestion = "What task title would you like me to add?"
                        )
                    } else {
                        CommandMatch(JarvisIntentType.CREATE_TASK, 0.90f, lang, mapOf("title" to title))
                    }
                } else null
            }
        ),
        RegisteredCommandDefinition(
            intent = JarvisIntentType.SAVE_BUSINESS_IDEA,
            description = "Save an agricultural or business idea in local memory",
            examples = listOf("Save business idea mushroom cultivation", "Show my saved business ideas"),
            matcher = { norm, orig, lang ->
                when {
                    norm.containsAny("show", "list", "dikhao", "find") && norm.containsAny("business idea", "business ideas") ->
                        CommandMatch(JarvisIntentType.SEARCH_MEMORY, 0.91f, lang, mapOf("query" to "business", "filter" to "IDEAS"))
                    norm.containsAny("business idea", "agri idea") -> {
                        val idea = orig.replace(Regex("(?i).*(business idea|agri idea)[: ]*"), "").trim()
                        CommandMatch(
                            JarvisIntentType.SAVE_BUSINESS_IDEA,
                            0.89f,
                            lang,
                            mapOf("title" to idea.ifBlank { orig })
                        )
                    }
                    else -> null
                }
            }
        ),
        RegisteredCommandDefinition(
            intent = JarvisIntentType.SEARCH_MEMORY,
            description = "Search saved notes, memory, and ideas",
            examples = listOf("Find the note I saved yesterday", "Search memory practical"),
            matcher = { norm, orig, lang ->
                if (norm.containsAny("find", "search", "show", "kahan", "dikhao", "dhundo") &&
                    norm.containsAny("note", "notes", "memory", "saved")
                ) {
                    val query = orig
                        .replace(Regex("(?i)(jarvis|find|search|show|the|my|note|notes|memory|saved|i|yesterday|dikhao|dhundo)"), " ")
                        .replace(Regex("\\s+"), " ")
                        .trim()
                    CommandMatch(JarvisIntentType.SEARCH_MEMORY, 0.88f, lang, mapOf("query" to query))
                } else null
            }
        ),
        RegisteredCommandDefinition(
            intent = JarvisIntentType.SAVE_NOTE,
            description = "Save personal info or note locally",
            examples = listOf("Remember my practical examination next week", "Save note Wheat irrigation schedule"),
            matcher = { norm, orig, lang ->
                if (norm.containsAny("remember", "save note", "note save", "yaad rakh", "likh lo", "note down")) {
                    val content = orig.replace(
                        Regex("(?i)^(jarvis[, ]*)?(please\\s+)?(remember(\\s+that)?|save\\s+note|note\\s+save|note\\s+down|yaad\\s+rakh(na|o)?|likh\\s+lo)[: ,]*"),
                        ""
                    ).trim()
                    if (content.length < 3) {
                        CommandMatch(
                            intent = JarvisIntentType.AMBIGUOUS_CLARIFICATION,
                            confidence = 0.52f,
                            languageHint = lang,
                            clarificationQuestion = "What information would you like me to remember?"
                        )
                    } else {
                        CommandMatch(JarvisIntentType.SAVE_NOTE, 0.90f, lang, mapOf("content" to content))
                    }
                } else null
            }
        ),
        RegisteredCommandDefinition(
            intent = JarvisIntentType.READ_NOTIFICATIONS,
            description = "Read permitted notifications stored locally",
            examples = listOf("Read notifications", "Important notifications batao"),
            matcher = { norm, _, lang ->
                if (norm.containsAny("notification", "notifications", "alerts", "alert padho")) {
                    CommandMatch(JarvisIntentType.READ_NOTIFICATIONS, 0.91f, lang)
                } else null
            }
        ),
        RegisteredCommandDefinition(
            intent = JarvisIntentType.OPEN_ANDROID_SETTINGS,
            description = "Launch Android settings pages",
            examples = listOf("Open Wi-Fi settings", "Open notification settings", "Settings kholo"),
            matcher = { norm, _, lang ->
                if (norm.containsAny("settings", "setting", "wifi", "wi-fi", "bluetooth", "notification access")) {
                    val target = when {
                        "wifi" in norm || "wi-fi" in norm -> "WIFI"
                        "bluetooth" in norm -> "BLUETOOTH"
                        "notification" in norm -> "NOTIFICATION_LISTENER"
                        else -> "MAIN"
                    }
                    CommandMatch(JarvisIntentType.OPEN_ANDROID_SETTINGS, 0.89f, lang, mapOf("target" to target))
                } else null
            }
        ),
        RegisteredCommandDefinition(
            intent = JarvisIntentType.OPEN_WEBSITE,
            description = "Open a website URL in browser",
            examples = listOf("Open hau.ac.in", "Open website icar.org.in"),
            matcher = { norm, orig, lang ->
                val urlMatch = Regex("(https?://\\S+|\\b[a-z0-9-]+\\.(ac\\.in|gov\\.in|org\\.in|org|com|in|net)\\S*)")
                    .find(norm)
                if (urlMatch != null) {
                    val rawUrl = urlMatch.value
                    val url = if (rawUrl.startsWith("http")) rawUrl else "https://$rawUrl"
                    CommandMatch(JarvisIntentType.OPEN_WEBSITE, 0.93f, lang, mapOf("url" to url))
                } else if (norm.containsAny("website", "portal")) {
                    CommandMatch(
                        intent = JarvisIntentType.AMBIGUOUS_CLARIFICATION,
                        confidence = 0.55f,
                        languageHint = lang,
                        clarificationQuestion = "Which website or official portal (e.g., hau.ac.in, icar.org.in) should I open?"
                    )
                } else null
            }
        ),
        RegisteredCommandDefinition(
            intent = JarvisIntentType.OPEN_APP,
            description = "Launch an installed Android app",
            examples = listOf("Jarvis, WhatsApp kholo", "Jarvis, Chrome open karo", "Open Camera"),
            matcher = { norm, orig, lang ->
                val trigger = norm.containsAny("open", "launch", "start", "kholo", "chalao", "open karo")
                if (trigger) {
                    val appName = orig
                        .replace(Regex("(?i)\\b(hey\\s+jarvis|jarvis|please|open|launch|start|app|kholo|chalao|karo)\\b"), " ")
                        .replace(Regex("[,.:!?]"), " ")
                        .replace(Regex("\\s+"), " ")
                        .trim()
                    if (appName.isBlank()) {
                        CommandMatch(
                            intent = JarvisIntentType.AMBIGUOUS_CLARIFICATION,
                            confidence = 0.50f,
                            languageHint = lang,
                            clarificationQuestion = "Which app would you like me to open?"
                        )
                    } else {
                        CommandMatch(JarvisIntentType.OPEN_APP, 0.89f, lang, mapOf("appName" to appName))
                    }
                } else null
            }
        )
    )

    fun registeredCommands(): List<RegisteredCommandDefinition> = commands

    fun recognize(rawInput: String): CommandMatch {
        val original = rawInput.trim()
        val language = detectLanguageHint(original)
        if (original.isBlank()) {
            return CommandMatch(
                intent = JarvisIntentType.AMBIGUOUS_CLARIFICATION,
                confidence = 0.0f,
                languageHint = language,
                clarificationQuestion = "I am listening. Please speak or type a command."
            )
        }

        val normalized = original
            .lowercase(Locale.ROOT)
            .replace(Regex("^(hey\\s+jarvis|ok\\s+jarvis|jarvis)[,:\\s]*"), "")
            .trim()

        val candidates = commands.mapNotNull { it.matcher(normalized, original, language) }
        val best = candidates.maxByOrNull { it.confidence }
            ?: return CommandMatch(
                intent = JarvisIntentType.UNKNOWN,
                confidence = 0.20f,
                languageHint = language,
                parameters = mapOf("raw" to original)
            )

        return if (best.confidence in 0.45f..0.68f && best.clarificationQuestion != null) {
            best.copy(intent = JarvisIntentType.AMBIGUOUS_CLARIFICATION)
        } else {
            best
        }
    }

    fun detectLanguageHint(input: String): LanguageHint {
        val hasDevanagari = input.any { it in '\u0900'..'\u097F' }
        if (hasDevanagari) return LanguageHint.HINDI
        val lower = input.lowercase(Locale.ROOT)
        val hinglishTokens = listOf("kholo", "karo", "batao", "kal", "mujhe", "yaad", "mere", "baje", "sunao", "dikhao", "bhejo", "abhi", "kitne")
        return if (hinglishTokens.any { Regex("\\b$it\\b").containsMatchIn(lower) }) {
            LanguageHint.HINGLISH
        } else {
            LanguageHint.ENGLISH
        }
    }

    private fun extractReminderTitle(original: String): String {
        return original
            .replace(Regex("(?i)\\b(hey\\s+jarvis|jarvis|please|remind\\s+me(\\s+to)?|kal|tomorrow|today|aaj|next\\s+week|mujhe|ki|yaad\\s+dilana|yaad\\s+dila\\s+dena)\\b"), " ")
            .replace(Regex("[,.:]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun parseRelativeTimeMillis(norm: String): Long {
        val cal = Calendar.getInstance()
        when {
            "kal" in norm || "tomorrow" in norm -> {
                cal.add(Calendar.DAY_OF_YEAR, 1)
                cal.set(Calendar.HOUR_OF_DAY, 9)
                cal.set(Calendar.MINUTE, 0)
            }
            "next week" in norm || "agle hafte" in norm -> {
                cal.add(Calendar.DAY_OF_YEAR, 7)
                cal.set(Calendar.HOUR_OF_DAY, 9)
                cal.set(Calendar.MINUTE, 0)
            }
            else -> {
                cal.add(Calendar.HOUR_OF_DAY, 1)
            }
        }
        val (hour, minute) = extractAlarmHourMinute(norm)
        if (hour != null) {
            cal.set(Calendar.HOUR_OF_DAY, hour)
            cal.set(Calendar.MINUTE, minute)
        }
        cal.set(Calendar.SECOND, 0)
        return cal.timeInMillis
    }

    private fun extractAlarmHourMinute(norm: String): Pair<Int?, Int> {
        val match = Regex("""\b(\d{1,2})(?::(\d{2}))?\s*(am|pm|baje)?\b""").find(norm) ?: return null to 0
        var hour = match.groupValues[1].toIntOrNull() ?: return null to 0
        val minute = match.groupValues[2].toIntOrNull()?.coerceIn(0, 59) ?: 0
        val period = match.groupValues[3]
        if (period == "pm" && hour in 1..11) hour += 12
        if (period == "am" && hour == 12) hour = 0
        if ("sham" in norm || "evening" in norm || "raat" in norm) {
            if (hour in 1..11) hour += 12
        }
        if (hour !in 0..23) return null to 0
        return hour to minute
    }

    private fun parseWhatsAppMessage(original: String): Pair<String, String> {
        val sendToMatch = Regex("(?i)(?:send|message|msg)\\s+([A-Za-z][A-Za-z0-9 ]{0,25}?)\\s+(?:a\\s+message\\s+)?(?:that|saying|:)\\s+(.+)$")
            .find(original)
        if (sendToMatch != null) {
            return sendToMatch.groupValues[1].trim() to sendToMatch.groupValues[2].trim()
        }
        val replyMatch = Regex("(?i)(?:prepare\\s+(?:a\\s+)?reply|reply)\\s+(?:saying|that|:)\\s+(.+)$")
            .find(original)
        if (replyMatch != null) {
            return "Selected Contact" to replyMatch.groupValues[1].trim()
        }
        val genericText = original
            .replace(Regex("(?i)^(hey\\s+jarvis|jarvis)?[, ]*(prepare|whatsapp|send|message|msg|bhejo)[: ]*"), "")
            .trim()
        return "Selected Contact" to genericText
    }

    private fun String.containsAny(vararg needles: String): Boolean = needles.any { it in this }
}
