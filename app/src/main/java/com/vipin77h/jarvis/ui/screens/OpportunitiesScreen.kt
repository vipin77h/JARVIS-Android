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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.AlarmAdd
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.vipin77h.jarvis.core.data.JarvisSettingsState
import com.vipin77h.jarvis.core.database.entity.AcademicNoticeEntity
import com.vipin77h.jarvis.core.database.entity.OpportunityEntity
import com.vipin77h.jarvis.core.database.entity.OpportunitySourceEntity
import com.vipin77h.jarvis.core.opportunities.AgriBusinessEvaluation
import com.vipin77h.jarvis.core.opportunities.AgriEligibilityVerifier
import com.vipin77h.jarvis.core.opportunities.EligibilityClassification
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
fun OpportunitiesScreen(
    settings: JarvisSettingsState,
    isSyncing: Boolean,
    academicNotices: List<AcademicNoticeEntity>,
    opportunities: List<OpportunityEntity>,
    sources: List<OpportunitySourceEntity>,
    agriEvaluations: List<AgriBusinessEvaluation>,
    onSyncPortals: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onToggleSaveOpportunity: (OpportunityEntity) -> Unit,
    onScheduleOpportunityReminder: (OpportunityEntity) -> Unit,
    onAddCustomSource: (String, String, String, String) -> Unit,
    onToggleSourceEnabled: (Long, Boolean) -> Unit,
    onAddCalendarEvent: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by rememberSaveable { mutableStateOf("ALL-INDIA EXAMS") }
    var eligibilityFilter by rememberSaveable { mutableStateOf("ALL") }
    var scopeFilter by rememberSaveable { mutableStateOf("ALL") }
    var newOnlyFilter by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    var newSourceName by rememberSaveable { mutableStateOf("") }
    var newSourceOrg by rememberSaveable { mutableStateOf("") }
    var newSourceUrl by rememberSaveable { mutableStateOf("") }
    var newSourceCategory by rememberSaveable { mutableStateOf("CENTRAL") }

    val tabs = listOf("ALL-INDIA EXAMS", "CCSHAU", "AGRI RADAR", "PORTALS")

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("opportunities_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ALL-INDIA & AGRI RADAR",
                        style = MaterialTheme.typography.headlineSmall,
                        color = JarvisElectricBlue
                    )
                    val syncTime = if (settings.lastPortalSyncAt > 0L) {
                        SimpleDateFormat("dd MMM, hh:mm a", Locale.ENGLISH).format(Date(settings.lastPortalSyncAt))
                    } else {
                        "Not synced yet"
                    }
                    Text(
                        text = "Last check: $syncTime · ${sources.count { it.isEnabled }} active official portals",
                        style = MaterialTheme.typography.labelSmall,
                        color = JarvisTextMuted
                    )
                }
                Button(
                    onClick = onSyncPortals,
                    enabled = !isSyncing,
                    modifier = Modifier.testTag("radar_sync_button")
                ) {
                    if (isSyncing) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sync")
                }
            }
            Text(
                text = settings.lastPortalSyncStatus,
                style = MaterialTheme.typography.bodyMedium,
                color = JarvisTextSecondary
            )
        }

        item {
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
                        label = { Text(tab) },
                        modifier = Modifier.testTag("radar_tab_${tab.lowercase().replace(" ", "_")}")
                    )
                }
            }
        }

        when (selectedTab) {
            "ALL-INDIA EXAMS" -> {
                val examItems = opportunities.filter { it.domain != "AGRICULTURE" }.filter { opp ->
                    val matchesElig = eligibilityFilter == "ALL" || opp.eligibilityCategory == eligibilityFilter
                    val matchesScope = scopeFilter == "ALL" || opp.examScope == scopeFilter
                    val matchesNew = !newOnlyFilter || opp.isNewNotice
                    val matchesQuery = searchQuery.isBlank() ||
                        opp.title.contains(searchQuery, true) ||
                        opp.organization.contains(searchQuery, true) ||
                        opp.examScope.contains(searchQuery, true)
                    matchesElig && matchesScope && matchesNew && matchesQuery
                }

                item {
                    JarvisHudCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = JarvisCyanGlow.copy(alpha = 0.55f)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "B.SC. (HONS.) AGRICULTURE — ALL-INDIA EXAMINATION MONITOR",
                                style = MaterialTheme.typography.labelMedium,
                                color = JarvisCyanGlow
                            )
                            Text(
                                text = "Covers Central, State ADO/PSC, Banking/Insurance (NABARD, RBI, IBPS AFO, AIC), PSUs (FCI, NSC), ICAR/ASRB, UPSC IFoS/CSE, SSC, and ICAR AIEEA PG. Postgraduate-only vacancies are always marked C. NOT ELIGIBLE.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = JarvisTextSecondary
                            )
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                label = { Text("Filter exams (NABARD, IBPS AFO, ADO, FCI, UPSC...)") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("exam_radar_search_input")
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    "ALL" to "All Statuses",
                                    EligibilityClassification.CONFIRMED_ELIGIBLE.code to "A. Confirmed",
                                    EligibilityClassification.LIKELY_ELIGIBLE_VERIFY.code to "B. Likely",
                                    EligibilityClassification.NOT_ELIGIBLE.code to "C. Not Eligible",
                                    EligibilityClassification.INSUFFICIENT_INFO.code to "D. Insufficient"
                                ).forEach { (code, label) ->
                                    FilterChip(
                                        selected = eligibilityFilter == code,
                                        onClick = { eligibilityFilter = code },
                                        label = { Text(label) }
                                    )
                                }
                                FilterChip(
                                    selected = newOnlyFilter,
                                    onClick = { newOnlyFilter = !newOnlyFilter },
                                    label = { Text("New Notices Only") }
                                )
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    "ALL" to "All Sectors",
                                    "BANKING_INSURANCE" to "Banking/Insurance",
                                    "STATE" to "State ADO/PSC",
                                    "CENTRAL" to "UPSC/SSC",
                                    "PSU" to "FCI/PSUs",
                                    "UNIVERSITY_PG" to "AIEEA PG",
                                    "RESEARCH_ICAR" to "ICAR/ASRB"
                                ).forEach { (code, label) ->
                                    FilterChip(
                                        selected = scopeFilter == code,
                                        onClick = { scopeFilter = code },
                                        label = { Text(label) }
                                    )
                                }
                            }
                        }
                    }
                }

                if (examItems.isEmpty()) {
                    item {
                        JarvisHudCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "No examinations match these filters. Clear filters or tap Sync when connected to check all enabled All-India portals.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = JarvisTextSecondary
                            )
                        }
                    }
                } else {
                    items(examItems, key = { it.id }) { opp ->
                        AllIndiaOpportunityCard(
                            opp = opp,
                            onToggleSave = { onToggleSaveOpportunity(opp) },
                            onScheduleReminder = { onScheduleOpportunityReminder(opp) },
                            onOpenUrl = { onOpenUrl(opp.officialUrl) }
                        )
                    }
                }
            }

            "CCSHAU" -> {
                item {
                    JarvisHudCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = JarvisCyanGlow.copy(alpha = 0.5f)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "OWNER PROFILE · B.Sc. (Hons.) Agriculture (3rd Year)",
                                style = MaterialTheme.typography.labelMedium,
                                color = JarvisCyanGlow
                            )
                            Text(
                                text = "College of Agriculture, Kaul · CCSHAU Hisar. Monitoring hau.ac.in, icar.org.in, iari.res.in, and nta.ac.in directly. Deadlines are never invented.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = JarvisTextSecondary
                            )
                        }
                    }
                }
                if (academicNotices.isEmpty()) {
                    item {
                        JarvisHudCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "No cached notices yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = JarvisElectricBlue
                                )
                                Text(
                                    text = "Tap Sync above when connected to the internet to fetch live notices from hau.ac.in, icar.org.in, and nta.ac.in.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = JarvisTextSecondary
                                )
                                OutlinedButton(onClick = { onOpenUrl("https://hau.ac.in/") }) {
                                    Icon(Icons.Default.OpenInBrowser, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Open hau.ac.in")
                                }
                            }
                        }
                    }
                } else {
                    items(academicNotices, key = { it.id }) { notice ->
                        JarvisHudCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "${notice.noticeType} · ${notice.sourceName} · ${if (notice.isOfficial) "OFFICIAL" else "THIRD-PARTY"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = JarvisCyanGlow
                                )
                                Text(
                                    text = notice.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = "Eligibility: ${notice.eligibility}\nPublished: ${notice.publicationDate} · Deadline: ${notice.deadline} · Verified: ${notice.verificationDate}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = JarvisTextSecondary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { onOpenUrl(notice.url) }) {
                                        Icon(Icons.Default.OpenInBrowser, contentDescription = null)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Official Link")
                                    }
                                    OutlinedButton(onClick = {
                                        onAddCalendarEvent(notice.title, "Source: ${notice.sourceName} | ${notice.url}")
                                    }) {
                                        Icon(Icons.Default.CalendarMonth, contentDescription = null)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Calendar")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "AGRI RADAR" -> {
                item {
                    JarvisHudCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = JarvisAmberWarning
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "HARYANA 10-ACRE LOW-CAPEX RADAR",
                                style = MaterialTheme.typography.labelMedium,
                                color = JarvisAmberWarning
                            )
                            Text(
                                text = "Financial figures below are ESTIMATED SMALL-SCALE TRIAL MODELS (not guaranteed profits). Always verify subsidies and buyer rates before investing.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = JarvisTextSecondary
                            )
                        }
                    }
                }
                items(agriEvaluations, key = { it.title }) { eval ->
                    JarvisHudCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = JarvisEmeraldOk.copy(alpha = 0.5f)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "${eval.category.uppercase()} · SCORE ${eval.score}/100 (${eval.priorityLabel})",
                                style = MaterialTheme.typography.labelSmall,
                                color = JarvisEmeraldOk
                            )
                            Text(
                                text = eval.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "• Initial Investment: ${eval.initialInvestmentInr}\n" +
                                    "• Working Capital: ${eval.workingCapitalInr}\n" +
                                    "• Land Requirement: ${eval.landRequirement}\n" +
                                    "• Input Costs: ${eval.inputCosts}\n" +
                                    "• Revenue Projection: ${eval.expectedRevenueEstimate}\n" +
                                    "• Profit Note: ${eval.estimatedNetProfitDisclaimer}\n" +
                                    "• Buyers: ${eval.buyerAvailability}\n" +
                                    "• Demand: ${eval.marketDemand}\n" +
                                    "• Govt Assistance: ${eval.governmentAssistance}\n" +
                                    "• Recovery Window: ${eval.paybackWindow}\n" +
                                    "• Main Risks: ${eval.mainRisks}\n" +
                                    "• Haryana Fit: ${eval.haryanaSuitability}\n" +
                                    "• Status: ${eval.verificationStatus}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = JarvisTextSecondary
                            )
                            OutlinedButton(onClick = { onOpenUrl(eval.officialReferenceUrl) }) {
                                Icon(Icons.Default.OpenInBrowser, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Verify on Official Portal")
                            }
                        }
                    }
                }
            }

            "PORTALS" -> {
                item {
                    JarvisHudCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "DISCOVER & ADD RECRUITMENT SOURCE",
                                style = MaterialTheme.typography.labelMedium,
                                color = JarvisElectricBlue
                            )
                            Text(
                                text = "Never restricted to a fixed list. Add any new university, state PSC, PSU, or recruitment portal accepting B.Sc. Agriculture.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = JarvisTextSecondary
                            )
                            OutlinedTextField(
                                value = newSourceName,
                                onValueChange = { newSourceName = it },
                                label = { Text("Portal / Exam Name (e.g., UKPSC ADO)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = newSourceOrg,
                                onValueChange = { newSourceOrg = it },
                                label = { Text("Organization") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = newSourceUrl,
                                onValueChange = { newSourceUrl = it },
                                label = { Text("Official URL (e.g., https://psc.uk.gov.in/)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("CENTRAL", "STATE", "BANKING_INSURANCE", "PSU", "RESEARCH_ICAR", "ACADEMIC", "INTERNSHIP_FELLOWSHIP")
                                    .forEach { cat ->
                                        FilterChip(
                                            selected = newSourceCategory == cat,
                                            onClick = { newSourceCategory = cat },
                                            label = { Text(cat) }
                                        )
                                    }
                            }
                            Button(onClick = {
                                if (newSourceName.isNotBlank() && newSourceUrl.isNotBlank()) {
                                    onAddCustomSource(newSourceName, newSourceOrg, newSourceUrl, newSourceCategory)
                                    newSourceName = ""
                                    newSourceOrg = ""
                                    newSourceUrl = ""
                                }
                            }) {
                                Icon(Icons.Default.AddCircleOutline, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add Source to Monitor")
                            }
                        }
                    }
                }
                items(sources, key = { it.id }) { src ->
                    JarvisHudCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${src.category} · ${if (src.isOfficial) "OFFICIAL AUTHORITY" else "DISCOVERY ONLY"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (src.isOfficial) JarvisEmeraldOk else JarvisAmberWarning
                                )
                                Text(
                                    text = src.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = "${src.url}\nStatus: ${src.lastStatus}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = JarvisTextSecondary
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Switch(
                                    checked = src.isEnabled,
                                    onCheckedChange = { onToggleSourceEnabled(src.id, it) }
                                )
                                IconButton(onClick = { onOpenUrl(src.url) }) {
                                    Icon(
                                        imageVector = Icons.Default.OpenInBrowser,
                                        contentDescription = "Open ${src.name}",
                                        tint = JarvisCyanGlow
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun AllIndiaOpportunityCard(
    opp: OpportunityEntity,
    onToggleSave: () -> Unit,
    onScheduleReminder: () -> Unit,
    onOpenUrl: () -> Unit
) {
    var expanded by remember(opp.id) { mutableStateOf(false) }
    val parsedReport = remember(opp.eligibilityBreakdownJson) {
        AgriEligibilityVerifier.decodeReport(opp.eligibilityBreakdownJson)
    }

    val eligColor = when (opp.eligibilityCategory) {
        EligibilityClassification.CONFIRMED_ELIGIBLE.code -> JarvisEmeraldOk
        EligibilityClassification.LIKELY_ELIGIBLE_VERIFY.code -> JarvisCyanGlow
        EligibilityClassification.NOT_ELIGIBLE.code -> JarvisCrimsonAlert
        else -> JarvisAmberWarning
    }
    val eligDisplay = EligibilityClassification.entries
        .firstOrNull { it.code == opp.eligibilityCategory }
        ?.displayLabel
        ?: opp.eligibilityCategory

    JarvisHudCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = eligColor.copy(alpha = 0.6f)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = eligDisplay,
                        style = MaterialTheme.typography.labelMedium,
                        color = eligColor
                    )
                    Text(
                        text = "${if (opp.isNewNotice) "NEW NOTICE" else "BASELINE / OLDER"} · ${opp.examScope} · SCORE ${opp.score}/100 (${opp.priorityLabel})",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (opp.isNewNotice) JarvisElectricBlue else JarvisTextMuted
                    )
                }
                IconButton(onClick = onToggleSave) {
                    Icon(
                        imageVector = if (opp.isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = "Save opportunity",
                        tint = JarvisElectricBlue
                    )
                }
            }

            Text(
                text = opp.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            Text(
                text = "Org: ${opp.organization}\n" +
                    "Authority: ${opp.sourceAuthorityType} (Confidence ${opp.sourceConfidence}%)\n" +
                    "Published: ${opp.publicationDate} · Deadline: ${opp.deadline} · Verified: ${opp.verificationDate}\n" +
                    "Summary: ${opp.eligibility}",
                style = MaterialTheme.typography.bodyMedium,
                color = JarvisTextSecondary
            )

            if (parsedReport != null) {
                TextButton(onClick = { expanded = !expanded }) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (expanded) "Hide 10-Point Eligibility Check" else "View 10-Point Eligibility Check")
                }

                if (expanded) {
                    Text(
                        text = "1. B.Sc. Agriculture: ${parsedReport.bscAgriAccepted}\n" +
                            "2. B.Sc. (Hons.) Agriculture: ${parsedReport.bscHonsAgriAccepted}\n" +
                            "3. Specialization: ${parsedReport.specializationRequired}\n" +
                            "4. Postgraduate Mandatory: ${if (parsedReport.postgradMandatory) "Yes (Blocks UG)" else "No"}\n" +
                            "5. Min Marks / OGPA: ${parsedReport.minMarksOrOgpa}\n" +
                            "6. Age Limit & Relaxation: ${parsedReport.ageLimitAndRelaxation}\n" +
                            "7. Nationality & Domicile: ${parsedReport.nationalityAndDomicile}\n" +
                            "8. Experience: ${parsedReport.experienceRequired}\n" +
                            "9. Final-Year Student: ${parsedReport.finalYearEligible}\n" +
                            "10. Other Conditions: ${parsedReport.otherEducationalConditions}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = JarvisCyanGlow
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onOpenUrl) {
                    Icon(Icons.Default.OpenInBrowser, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Official Link")
                }
                OutlinedButton(onClick = onScheduleReminder) {
                    Icon(Icons.Default.AlarmAdd, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Remind")
                }
            }
        }
    }
}
