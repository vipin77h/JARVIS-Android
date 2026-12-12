package com.vipin77h.jarvis.core.opportunities

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

enum class EligibilityClassification(val code: String, val displayLabel: String) {
    CONFIRMED_ELIGIBLE("CONFIRMED_ELIGIBLE", "A. CONFIRMED ELIGIBLE"),
    LIKELY_ELIGIBLE_VERIFY("LIKELY_ELIGIBLE_VERIFY", "B. LIKELY ELIGIBLE — FINAL VERIFICATION REQUIRED"),
    NOT_ELIGIBLE("NOT_ELIGIBLE", "C. NOT ELIGIBLE"),
    INSUFFICIENT_INFO("INSUFFICIENT_INFO", "D. INSUFFICIENT INFORMATION")
}

@JsonClass(generateAdapter = true)
data class AgriEligibilityReport(
    val classification: String,
    val bscAgriAccepted: String,
    val bscHonsAgriAccepted: String,
    val specializationRequired: String,
    val postgradMandatory: Boolean,
    val minMarksOrOgpa: String,
    val ageLimitAndRelaxation: String,
    val nationalityAndDomicile: String,
    val experienceRequired: String,
    val finalYearEligible: String,
    val otherEducationalConditions: String,
    val reasonSummary: String
)

data class EligibilityVerificationInput(
    val title: String,
    val rawDetailsText: String,
    val organization: String,
    val isOfficialAuthority: Boolean,
    val defaultExamScope: String = "CENTRAL"
)

object AgriEligibilityVerifier {

    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val adapter = moshi.adapter(AgriEligibilityReport::class.java)

    private val pgOnlyMarkers = listOf(
        "phd only", "ph.d. only", "ph.d. mandatory", "m.sc. mandatory", "m.sc. required",
        "master's degree mandatory", "master's degree required", "postgraduate only",
        "post graduate degree required", "net/phd", "net mandatory", "ars net", "srf (",
        "senior research fellow", "research associate"
    )

    private val nonAgriOnlyMarkers = listOf(
        "b.tech only", "be/b.tech", "mbbs", "bds", "llb only", "ca/icwa", "chartered accountant",
        "b.pharm only", "gnm/b.sc nursing"
    )

    private val experienceRequiredMarkers = listOf(
        "minimum 2 years experience", "3 years experience required", "5 years experience",
        "post qualification experience mandatory"
    )

    private val bscAgExplicitMarkers = listOf(
        "b.sc. agriculture", "b.sc agriculture", "b.sc. (ag.)", "b.sc (ag)",
        "b.sc. (hons.) agriculture", "b.sc (hons) agriculture", "b.sc.(hons.) ag",
        "agriculture field officer", "agriculture development officer", "ado",
        "icar aieea", "aieea (pg)", "ifos", "indian forest service",
        "agriculture insurance", "fci technical", "assistant grade iii (technical)"
    )

    private val graduateExamMarkers = listOf(
        "any graduate", "bachelor's degree", "graduate level", "rbi grade b",
        "ssc cgl", "civil services", "upsc", "nabard grade a", "state psc", "combined graduate"
    )

    private val specializationMarkers = listOf(
        "soil science", "agronomy", "plant breeding", "entomology",
        "plant pathology", "horticulture only", "agricultural engineering only", "fisheries only"
    )

    fun verify(input: EligibilityVerificationInput): AgriEligibilityReport {
        val combined = "${input.title} ${input.rawDetailsText} ${input.organization}".lowercase()

        val hasExplicitBscAg = bscAgExplicitMarkers.any { it in combined }
        val hasGraduateExam = graduateExamMarkers.any { it in combined }
        val hasBachelorAllowance = "b.sc" in combined || "bachelor" in combined || "graduate" in combined

        val isPgMandatory = pgOnlyMarkers.any { it in combined } && !hasExplicitBscAg
        val isNonAgriOnly = nonAgriOnlyMarkers.any { it in combined } && !hasExplicitBscAg
        val needsMandatoryExp = experienceRequiredMarkers.any { it in combined }

        val specialization = specializationMarkers.firstOrNull { it in combined }
            ?.replaceFirstChar { it.uppercase() }
            ?: if ("horticulture only" in combined) "Horticulture specialization" else "General Agriculture (Verify notice)"

        val minMarks = extractPattern(
            combined,
            Regex("""(\d{2}%\s*(?:marks|aggregate)?|ogpa\s*(?:of\s*)?\d\.\d+(?:/\d{1,2}\.\d+)?)""")
        ) ?: "Check official notification (commonly 50%–60% or 6.0/10 OGPA)"

        val ageLimit = extractPattern(
            combined,
            Regex("""(\d{2}\s*(?:to|-|–)\s*\d{2}\s*years|max(?:imum)?\s*age\s*\d{2}\s*years)""")
        ) ?: "Check official notice (typically 21–30/35 yrs + Govt relaxation)"

        val domicile = when {
            "haryana" in combined || "hpsc" in combined -> "Indian Citizen (Check Haryana domicile/reservation rules)"
            input.defaultExamScope == "STATE" -> "Indian Citizen (Check state domicile / local language rules)"
            else -> "Indian Citizen (All-India eligible)"
        }

        val finalYear = when {
            "final year" in combined && "not eligible" in combined -> "Not eligible (degree required by closing date)"
            "appearing" in combined || "final year" in combined -> "Final-year / appearing candidates check cutoff date"
            "aieea" in combined || "upsc" in combined || "ssc" in combined -> "Final-year eligible subject to degree proof before cutoff"
            else -> "Verify degree completion cutoff date in official notice"
        }

        val classification: EligibilityClassification
        val reason: String

        when {
            isPgMandatory -> {
                classification = EligibilityClassification.NOT_ELIGIBLE
                reason = "Requires postgraduate/doctoral qualification (M.Sc./Ph.D./NET). Never classified as eligible for B.Sc. graduates."
            }
            isNonAgriOnly -> {
                classification = EligibilityClassification.NOT_ELIGIBLE
                reason = "Requires a non-agriculture professional stream."
            }
            needsMandatoryExp -> {
                classification = EligibilityClassification.NOT_ELIGIBLE
                reason = "Mandatory prior post-qualification work experience indicated."
            }
            !input.isOfficialAuthority -> {
                classification = EligibilityClassification.INSUFFICIENT_INFO
                reason = "Discovered via third-party/non-authoritative source; verify on official authority portal before treating as eligible."
            }
            hasExplicitBscAg -> {
                classification = EligibilityClassification.CONFIRMED_ELIGIBLE
                reason = "Official authority notification matching B.Sc. / B.Sc. (Hons.) Agriculture stream."
            }
            hasGraduateExam || hasBachelorAllowance -> {
                classification = EligibilityClassification.LIKELY_ELIGIBLE_VERIFY
                reason = "Graduate-level or broad eligibility stream; verify specific percentage, age, and stream clauses in official PDF."
            }
            else -> {
                classification = EligibilityClassification.INSUFFICIENT_INFO
                reason = "Official notice snippet lacks full educational criteria; open official link to verify."
            }
        }

        val bscAgLabel = when (classification) {
            EligibilityClassification.CONFIRMED_ELIGIBLE -> "Yes (Explicitly matched)"
            EligibilityClassification.LIKELY_ELIGIBLE_VERIFY -> "Likely (Verify graduate/stream clause)"
            EligibilityClassification.NOT_ELIGIBLE -> "No"
            EligibilityClassification.INSUFFICIENT_INFO -> "Unverified — check official PDF"
        }

        val bscHonsLabel = when {
            classification == EligibilityClassification.NOT_ELIGIBLE -> "No"
            "hons" in combined || classification == EligibilityClassification.CONFIRMED_ELIGIBLE ->
                "Yes (4-year B.Sc. (Hons.) Agriculture accepted)"
            else -> "Check 4-year ICAR-accredited recognition in notice"
        }

        return AgriEligibilityReport(
            classification = classification.code,
            bscAgriAccepted = bscAgLabel,
            bscHonsAgriAccepted = bscHonsLabel,
            specializationRequired = specialization,
            postgradMandatory = isPgMandatory,
            minMarksOrOgpa = minMarks,
            ageLimitAndRelaxation = ageLimit,
            nationalityAndDomicile = domicile,
            experienceRequired = if (needsMandatoryExp) "Prior experience mandatory" else "Fresher eligible / verify notice",
            finalYearEligible = finalYear,
            otherEducationalConditions = if ("icar" in combined) {
                "ICAR-accredited university degree preferred/required — verify clause"
            } else {
                "Recognized university degree; check official notification PDF"
            },
            reasonSummary = reason
        )
    }

    fun encodeReport(report: AgriEligibilityReport): String = adapter.toJson(report)

    fun decodeReport(json: String): AgriEligibilityReport? =
        if (json.isBlank()) null else runCatching { adapter.fromJson(json) }.getOrNull()

    fun isOlderOrArchiveNotice(text: String, currentYear: Int = 2026): Boolean {
        val years = Regex("""\b(201\d|202\d)\b""").findAll(text).mapNotNull { it.value.toIntOrNull() }.toList()
        if (years.isEmpty()) return false
        return years.max() < currentYear
    }

    private fun extractPattern(text: String, regex: Regex): String? =
        regex.find(text)?.value?.replaceFirstChar { it.uppercase() }
}
