package com.vipin77h.jarvis.core.opportunities

import com.vipin77h.jarvis.core.database.entity.OpportunityEntity

data class AgriBusinessEvaluation(
    val title: String,
    val category: String,
    val initialInvestmentInr: String,
    val workingCapitalInr: String,
    val landRequirement: String,
    val inputCosts: String,
    val expectedRevenueEstimate: String,
    val estimatedNetProfitDisclaimer: String,
    val buyerAvailability: String,
    val marketDemand: String,
    val governmentAssistance: String,
    val paybackWindow: String,
    val mainRisks: String,
    val haryanaSuitability: String,
    val verificationStatus: String,
    val officialReferenceUrl: String,
    val score: Int,
    val priorityLabel: String
)

/**
 * Dedicated Agri Opportunity Radar baseline for 10 acres in Haryana with limited starting capital.
 * Explicitly separates official portal schemes from estimated small-scale trial projections.
 * Never guarantees profits.
 */
object AgriBusinessRadarCatalog {

    fun getHaryanaSmallScaleEvaluations(): List<AgriBusinessEvaluation> {
        val raw = listOf(
            AgriBusinessEvaluation(
                title = "Certified Seed Multiplication Pilot (Wheat / Mustard)",
                category = "Seed Production Trial",
                initialInvestmentInr = "₹18,000 – ₹28,000 (2-acre trial plot)",
                workingCapitalInr = "₹12,000 per season",
                landRequirement = "1 to 2 acres out of 10 acres (isolated plot)",
                inputCosts = "Foundation seed from CCSHAU/HSDC, rogueing labor, seed certification fee",
                expectedRevenueEstimate = "ESTIMATE: ₹75,000 – ₹1,05,000/acre gross (subject to yield & MSP/seed premium)",
                estimatedNetProfitDisclaimer = "ESTIMATE ONLY (not guaranteed): ~15–25% premium over grain mandi price if germination & purity pass lab tests.",
                buyerAvailability = "Haryana Seed Development Corporation (HSDC), local FPOs, registered seed dealers",
                marketDemand = "Consistent seasonal demand in Haryana Rabi cycle",
                governmentAssistance = "Check Haryana Agriculture Dept / Seed Village subsidy & CCSHAU Breeder Seed availability",
                paybackWindow = "1 crop season (5–6 months)",
                mainRisks = "Field inspection rejection, unseasonal rain/lodging, storage moisture damage",
                haryanaSuitability = "HIGH — Directly aligned with Kaul/Hisar wheat-mustard belt & B.Sc. Ag training",
                verificationStatus = "ESTIMATED_MODEL (Verify current HSDC rates on official portal)",
                officialReferenceUrl = "https://hau.ac.in/",
                score = 88,
                priorityLabel = "HIGH"
            ),
            AgriBusinessEvaluation(
                title = "Low-Cost Oyster Mushroom Trial Unit",
                category = "Low-Capex Agri-Input / Value Add",
                initialInvestmentInr = "₹15,000 – ₹25,000 (existing room or thatch shed)",
                workingCapitalInr = "₹6,000 – ₹10,000 per 45-day cycle",
                landRequirement = "250–400 sq. ft. shaded space (preserves full 10 acres)",
                inputCosts = "Wheat/paddy straw substrate, polybags, spawn (from CCSHAU/KVK), sprayer",
                expectedRevenueEstimate = "ESTIMATE: ₹25,000 – ₹45,000 per cycle at local wholesale/retail rates",
                estimatedNetProfitDisclaimer = "ESTIMATE ONLY (not guaranteed): Margin depends heavily on local buyer tie-up before harvest.",
                buyerAvailability = "Local vegetable mandis, Kaul/Kurukshetra/Karnal retail & hotels, dry-mushroom buyers",
                marketDemand = "High winter demand in North India (Oct–Mar)",
                governmentAssistance = "Verify Haryana Horticulture Dept mushroom subsidy & KVK Kaul training",
                paybackWindow = "2 to 3 cycles (~4–5 months)",
                mainRisks = "Contamination (green mold), temperature spikes above 28°C, perishable shelf life without cold chain",
                haryanaSuitability = "HIGH — Zero expensive polyhouse needed; utilizes farm crop residue",
                verificationStatus = "ESTIMATED_MODEL (Confirm KVK training schedule first)",
                officialReferenceUrl = "https://hau.ac.in/",
                score = 84,
                priorityLabel = "HIGH"
            ),
            AgriBusinessEvaluation(
                title = "Apiculture (20-Box Pilot) Alongside Mustard/Berseem",
                category = "Allied Low-Investment Enterprise",
                initialInvestmentInr = "₹45,000 – ₹65,000 (20 wooden hive boxes + starter colonies)",
                workingCapitalInr = "₹8,000 per season",
                landRequirement = "Field bunds / orchard edge on 10 acres (zero crop displacement)",
                inputCosts = "Bee boxes, protective gear, smoker, manual extractor, sugar feed in lean months",
                expectedRevenueEstimate = "ESTIMATE: Honey + pollination yield boost (highly variable by flora & weather)",
                estimatedNetProfitDisclaimer = "ESTIMATE ONLY (not guaranteed): First year should focus on colony survival & direct local sales.",
                buyerAvailability = "Direct local buyers, FPO honey aggregation, Khadi/NBB registered processors",
                marketDemand = "Steady demand for raw mustard/multiflora honey",
                governmentAssistance = "National Beekeeping & Honey Mission (NBHM) / Haryana Horticulture schemes",
                paybackWindow = "12–18 months",
                mainRisks = "Pesticide spray drift from neighboring fields, varroa mites, summer heat stress",
                haryanaSuitability = "HIGH — Mustard & berseem in Haryana support strong winter nectar flow",
                verificationStatus = "ESTIMATED_MODEL (Verify NBHM subsidy guidelines)",
                officialReferenceUrl = "https://haryana.gov.in/",
                score = 79,
                priorityLabel = "HIGH"
            ),
            AgriBusinessEvaluation(
                title = "Shade-Bed Vermicompost & Bio-Enriched Manure Trial",
                category = "Agri-Input Business",
                initialInvestmentInr = "₹12,000 – ₹20,000 (4 HDPE vermibeds + Eisenia fetida culture)",
                workingCapitalInr = "₹5,000 (cow dung, farm waste, sieve, packaging bags)",
                landRequirement = "300 sq. ft. shaded corner near tube-well",
                inputCosts = "HDPE beds, earthworm culture (CCSHAU/KVK), shade net, labor",
                expectedRevenueEstimate = "ESTIMATE: Saves own 10-acre fertilizer bill + ₹4–₹7/kg local nursery/farmer sales",
                estimatedNetProfitDisclaimer = "ESTIMATE ONLY (not guaranteed): Start with 4 beds for own-farm testing before commercial scaling.",
                buyerAvailability = "Own 10-acre farm + nearby nurseries, kitchen gardeners, organic vegetable growers",
                marketDemand = "Growing local demand for organic soil carbon inputs",
                governmentAssistance = "Verify Paramparagat Krishi Vikas Yojana (PKVY) / Haryana organic input assistance",
                paybackWindow = "6–9 months",
                mainRisks = "Ants/rodents, overheating in May–June, slow cash conversion if buyer network isn't built",
                haryanaSuitability = "HIGH — Practical field-based pilot with minimal capital risk",
                verificationStatus = "ESTIMATED_MODEL",
                officialReferenceUrl = "https://www.agriclinics.net/",
                score = 82,
                priorityLabel = "HIGH"
            )
        )
        return raw.sortedByDescending { it.score }
    }

    fun toBaselineEntities(): List<OpportunityEntity> {
        return getHaryanaSmallScaleEvaluations().map { eval ->
            OpportunityEntity(
                domain = "AGRICULTURE",
                title = eval.title,
                organization = "Haryana Small-Scale Agri Radar (10-Acre Model)",
                eligibility = "10-acre Haryana farm · Low-capital pilot",
                qualification = "Practical field trial (no heavy infrastructure)",
                stipendOrBenefit = "${eval.initialInvestmentInr} | ${eval.expectedRevenueEstimate}",
                openingDate = "Seasonal / Trial-ready",
                deadline = "Seasonal planning window",
                officialUrl = "${eval.officialReferenceUrl}#agri-${eval.title.lowercase().replace(Regex("[^a-z0-9]+"), "-")}",
                publicationDate = "Baseline Reference",
                verificationDate = "Model Estimate (Verify locally)",
                isOfficialSource = false,
                sourceConfidence = 60,
                score = eval.score,
                priorityLabel = eval.priorityLabel,
                verificationStatus = "ESTIMATED_MODEL",
                detailsJson = "${eval.estimatedNetProfitDisclaimer}\nRisks: ${eval.mainRisks}\nSchemes: ${eval.governmentAssistance}"
            )
        }
    }
}
