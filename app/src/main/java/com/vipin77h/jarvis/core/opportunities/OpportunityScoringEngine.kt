package com.vipin77h.jarvis.core.opportunities

data class OpportunityScoreInput(
    val title: String,
    val eligibilityText: String,
    val deadlineText: String,
    val stipendOrBenefitText: String,
    val domain: String,
    val isOfficialSource: Boolean,
    val haryanaRelevant: Boolean,
    val lowInvestmentPractical: Boolean = true
)

data class OpportunityScoreResult(
    val score: Int,
    val priorityLabel: String,
    val sourceConfidence: Int,
    val isUndergraduateEligible: Boolean
)

object OpportunityScoringEngine {

    private val postgradOnlyMarkers = listOf(
        "phd only", "ph.d. only", "m.sc. required", "master's degree required",
        "postgraduate only", "m.sc. agriculture mandatory", "net/phd"
    )
    private val undergradFriendlyMarkers = listOf(
        "b.sc", "undergraduate", "student", "agriculture", "agronomy",
        "intern", "internship", "fellowship", "scholarship", "haryana", "ccshau", "icar"
    )

    fun score(input: OpportunityScoreInput): OpportunityScoreResult {
        val combined = "${input.title} ${input.eligibilityText}".lowercase()
        val isPgOnly = postgradOnlyMarkers.any { it in combined } && "b.sc" !in combined
        val isUgEligible = !isPgOnly

        val eligibilityScore = when {
            isPgOnly -> 4
            undergradFriendlyMarkers.count { it in combined } >= 2 -> 24
            else -> 18
        }

        val deadlineScore = computeDeadlineUrgency(input.deadlineText)
        val financialScore = when {
            Regex("""(₹|rs\.?|inr|stipend|fellowship|scholarship|grant)""", RegexOption.IGNORE_CASE)
                .containsMatchIn(input.stipendOrBenefitText) -> 13
            else -> 8
        }
        val relevanceScore = if (input.haryanaRelevant || input.domain == "ACADEMIC") 14 else 10
        val reliabilityScore = if (input.isOfficialSource) 15 else 7
        val feasibilityScore = if (input.lowInvestmentPractical) 9 else 5

        val total = (eligibilityScore + deadlineScore + financialScore + relevanceScore + reliabilityScore + feasibilityScore)
            .coerceIn(0, 100)

        val priority = when {
            total >= 90 -> "CRITICAL"
            total >= 75 -> "HIGH"
            total >= 50 -> "MEDIUM"
            else -> "LOW"
        }

        val confidence = if (input.isOfficialSource) 90 else 55

        return OpportunityScoreResult(
            score = total,
            priorityLabel = priority,
            sourceConfidence = confidence,
            isUndergraduateEligible = isUgEligible
        )
    }

    private fun computeDeadlineUrgency(deadlineText: String): Int {
        val lower = deadlineText.lowercase()
        return when {
            "today" in lower || "tomorrow" in lower || "urgent" in lower -> 20
            Regex("""\b\d{1,2}\s+[a-z]{3,}""", RegexOption.IGNORE_CASE).containsMatchIn(lower) -> 16
            "rolling" in lower || "seasonal" in lower -> 12
            else -> 9
        }
    }
}
