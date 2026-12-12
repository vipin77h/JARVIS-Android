package com.vipin77h.jarvis.core.opportunities

import com.vipin77h.jarvis.core.database.entity.AcademicNoticeEntity
import com.vipin77h.jarvis.core.database.entity.OpportunityEntity
import com.vipin77h.jarvis.core.database.entity.OpportunitySourceEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URI
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

data class PortalSyncOutcome(
    val notices: List<AcademicNoticeEntity>,
    val opportunities: List<OpportunityEntity>,
    val discoveredSources: List<OpportunitySourceEntity>
)

/**
 * Fetches live HTML from approved official All-India portals (NABARD, RBI, IBPS, HPSC, State PSCs,
 * ICAR, ASRB, CCSHAU, IARI, NTA, AIC, FCI, UPSC, SSC, NSP, MANAGE).
 * Never invents notices or deadlines; enforces strict B.Sc. Agriculture eligibility checks
 * and continuous discovery of linked official recruitment pages.
 */
class OfficialPortalMonitor(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) {

    private val relevantKeywords = listOf(
        "exam", "date sheet", "datesheet", "result", "notice", "circular",
        "admission", "scholarship", "fellowship", "internship", "recruit",
        "vacancy", "advt", "advertisement", "agriculture", "bsc", "b.sc",
        "training", "scheme", "farmer", "icar", "hau", "hpsc", "nabard", "rbi",
        "ibps", "afo", "ado", "fci", "upsc", "ifos", "ssc", "aic", "aieea",
        "assistant", "officer", "research", "fellow"
    )

    private val officialDomains = listOf(
        ".gov.in", ".ac.in", ".nic.in", ".res.in", ".ernet.in",
        "nabard.org", "rbi.org.in", "ibps.in", "icar.org.in", "asrb.org.in",
        "aicofindia.com", "indiaseeds.com", "pau.edu", "manage.gov.in"
    )

    private val anchorRegex = Regex(
        """<a\s+[^>]*href\s*=\s*["']([^"'#]+)["'][^>]*>(.*?)</a>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )
    private val htmlTagRegex = Regex("""<[^>]+>""")
    private val dateRegex = Regex(
        """\b(\d{1,2}[-/.]\d{1,2}[-/.]\d{2,4}|\d{1,2}\s+(?:Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)[a-z]*\s+\d{4})\b""",
        RegexOption.IGNORE_CASE
    )

    suspend fun syncSource(
        source: OpportunitySourceEntity,
        knownUrls: Set<String> = emptySet()
    ): Result<PortalSyncOutcome> = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url(source.url)
                .header("User-Agent", "JARVIS-Android-Personal-Assistant/1.0")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("HTTP ${response.code} from ${source.name}")
                }
                val html = response.body?.string().orEmpty()
                if (html.isBlank()) {
                    error("Empty response from ${source.name}")
                }
                parsePortalHtmlOutcome(source, html, knownUrls = knownUrls)
            }
        }
    }

    fun parsePortalHtml(
        source: OpportunitySourceEntity,
        html: String,
        verificationDate: String = todayString()
    ): Pair<List<AcademicNoticeEntity>, List<OpportunityEntity>> {
        val outcome = parsePortalHtmlOutcome(source, html, verificationDate)
        return outcome.notices to outcome.opportunities
    }

    fun parsePortalHtmlOutcome(
        source: OpportunitySourceEntity,
        html: String,
        verificationDate: String = todayString(),
        knownUrls: Set<String> = emptySet()
    ): PortalSyncOutcome {
        val notices = mutableListOf<AcademicNoticeEntity>()
        val opportunities = mutableListOf<OpportunityEntity>()
        val discoveredSources = mutableListOf<OpportunitySourceEntity>()
        val seenUrls = mutableSetOf<String>()

        anchorRegex.findAll(html).forEach { match ->
            val rawHref = match.groupValues[1].trim()
            val cleanText = htmlTagRegex.replace(match.groupValues[2], " ")
                .replace("&amp;", "&")
                .replace("&nbsp;", " ")
                .replace(Regex("\\s+"), " ")
                .trim()

            if (cleanText.length !in 12..200) return@forEach
            val lower = cleanText.lowercase()
            val resolvedUrl = resolveUrl(source.url, rawHref) ?: return@forEach

            // Continuous improvement: discover new official recruitment/career sub-portals
            if (("recruit" in lower || "career" in lower || "vacanc" in lower || "notification" in lower) &&
                isOfficialAuthorityUrl(resolvedUrl) &&
                resolvedUrl != source.url &&
                !resolvedUrl.endsWith(".pdf", ignoreCase = true) &&
                discoveredSources.size < 3
            ) {
                discoveredSources += OpportunitySourceEntity(
                    name = "${source.name}: ${cleanText.take(40)}",
                    organization = source.organization,
                    url = resolvedUrl,
                    category = source.category,
                    isOfficial = true
                )
            }

            if (relevantKeywords.none { it in lower }) return@forEach
            if (!seenUrls.add(resolvedUrl)) return@forEach

            val extractedDate = dateRegex.find(cleanText)?.value ?: "Verify on official notice"
            val noticeType = classifyNoticeType(lower)
            val isOfficialAuthority = source.isOfficial && isOfficialAuthorityUrl(resolvedUrl)
            val isOlderNotice = AgriEligibilityVerifier.isOlderOrArchiveNotice(cleanText)
            val isBrandNew = !isOlderNotice && resolvedUrl !in knownUrls

            if (source.category == "ACADEMIC" || noticeType in setOf("EXAM", "DATESHEET", "RESULT", "CIRCULAR")) {
                notices.add(
                    AcademicNoticeEntity(
                        title = cleanText,
                        sourceName = source.name,
                        noticeType = noticeType,
                        eligibility = if ("pg" in lower || "ph.d" in lower) "Check portal (may include PG)" else "Check portal (UG/Graduate)",
                        publicationDate = if (isOlderNotice) "Archive/Older Notice" else extractedDate,
                        deadline = extractedDate,
                        url = resolvedUrl,
                        isOfficial = isOfficialAuthority,
                        verificationDate = verificationDate
                    )
                )
            }

            if (noticeType in setOf("INTERNSHIP", "SCHOLARSHIP", "VACANCY", "TRAINING", "SCHEME", "EXAM") ||
                source.category in setOf("GOVERNMENT", "BANKING_INSURANCE", "STATE", "CENTRAL", "PSU", "RESEARCH_ICAR", "UNIVERSITY_PG", "INTERNSHIP_FELLOWSHIP")
            ) {
                val verification = AgriEligibilityVerifier.verify(
                    EligibilityVerificationInput(
                        title = cleanText,
                        rawDetailsText = cleanText,
                        organization = source.organization,
                        isOfficialAuthority = isOfficialAuthority,
                        defaultExamScope = source.category
                    )
                )

                val scoreResult = OpportunityScoringEngine.score(
                    OpportunityScoreInput(
                        title = cleanText,
                        eligibilityText = cleanText,
                        deadlineText = extractedDate,
                        stipendOrBenefitText = cleanText,
                        domain = "EXAM_RADAR",
                        isOfficialSource = isOfficialAuthority,
                        haryanaRelevant = "haryana" in lower || "hau" in lower || "hpsc" in lower || "kaul" in lower
                    )
                )

                val finalScore = when (verification.classification) {
                    EligibilityClassification.NOT_ELIGIBLE.code -> minOf(scoreResult.score, 28)
                    EligibilityClassification.CONFIRMED_ELIGIBLE.code -> maxOf(scoreResult.score, 80)
                    else -> scoreResult.score
                }
                val finalPriority = when {
                    finalScore >= 90 -> "CRITICAL"
                    finalScore >= 75 -> "HIGH"
                    finalScore >= 50 -> "MEDIUM"
                    else -> "LOW"
                }

                opportunities.add(
                    OpportunityEntity(
                        domain = "EXAM_RADAR",
                        title = cleanText,
                        organization = source.organization,
                        eligibility = verification.reasonSummary,
                        qualification = verification.bscHonsAgriAccepted,
                        stipendOrBenefit = "Refer official circular",
                        openingDate = if (isOlderNotice) "Older Archive" else "Check official notice",
                        deadline = extractedDate,
                        officialUrl = resolvedUrl,
                        publicationDate = if (isOlderNotice) "Older Recruitment Notice" else extractedDate,
                        verificationDate = verificationDate,
                        isOfficialSource = isOfficialAuthority,
                        sourceConfidence = if (isOfficialAuthority) 92 else 45,
                        score = finalScore,
                        priorityLabel = finalPriority,
                        verificationStatus = if (isOfficialAuthority) "VERIFIED_PORTAL" else "THIRD_PARTY_DISCOVERY",
                        eligibilityCategory = verification.classification,
                        eligibilityBreakdownJson = AgriEligibilityVerifier.encodeReport(verification),
                        examScope = mapScope(source.category, lower),
                        isNewNotice = isBrandNew,
                        sourceAuthorityType = if (isOfficialAuthority) "OFFICIAL_AUTHORITY" else "THIRD_PARTY_DISCOVERY"
                    )
                )
            }

            if (notices.size >= 15 && opportunities.size >= 18) return@forEach
        }

        return PortalSyncOutcome(
            notices = notices.take(15),
            opportunities = opportunities.take(18),
            discoveredSources = discoveredSources
        )
    }

    fun isOfficialAuthorityUrl(url: String): Boolean {
        val host = runCatching { URI(url).host?.lowercase().orEmpty() }.getOrDefault("")
        return officialDomains.any { host.endsWith(it) || host.contains(it) }
    }

    private fun mapScope(sourceCategory: String, lower: String): String = when {
        "nabard" in lower || "ibps" in lower || "rbi" in lower || "aic" in lower -> "BANKING_INSURANCE"
        "fci" in lower || "seeds" in lower || "iffco" in lower || "kribhco" in lower -> "PSU"
        "hpsc" in lower || "uppsc" in lower || "mppsc" in lower || "rpsc" in lower || "ppsc" in lower || "bpsc" in lower || "ado" in lower -> "STATE"
        "aieea" in lower || "cuet" in lower || "pg" in lower -> "UNIVERSITY_PG"
        "icar" in lower || "asrb" in lower -> "RESEARCH_ICAR"
        "intern" in lower || "scholar" in lower || "fellow" in lower -> "INTERNSHIP_FELLOWSHIP"
        sourceCategory in setOf("BANKING_INSURANCE", "STATE", "CENTRAL", "PSU", "RESEARCH_ICAR", "UNIVERSITY_PG", "INTERNSHIP_FELLOWSHIP") -> sourceCategory
        else -> "CENTRAL"
    }

    private fun classifyNoticeType(lower: String): String = when {
        "date sheet" in lower || "datesheet" in lower -> "DATESHEET"
        "result" in lower -> "RESULT"
        "exam" in lower || "admit card" in lower || "aieea" in lower -> "EXAM"
        "intern" in lower -> "INTERNSHIP"
        "scholar" in lower || "fellowship" in lower -> "SCHOLARSHIP"
        "recruit" in lower || "vacancy" in lower || "advt" in lower || "hpsc" in lower || "ado" in lower || "afo" in lower -> "VACANCY"
        "scheme" in lower || "farmer" in lower -> "SCHEME"
        "training" in lower -> "TRAINING"
        else -> "CIRCULAR"
    }

    private fun resolveUrl(baseUrl: String, href: String): String? {
        if (href.startsWith("javascript:", ignoreCase = true) || href.startsWith("mailto:", ignoreCase = true)) {
            return null
        }
        return runCatching {
            URI(baseUrl).resolve(href).toString()
        }.getOrNull()
    }

    private fun todayString(): String =
        SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(Date())
}
