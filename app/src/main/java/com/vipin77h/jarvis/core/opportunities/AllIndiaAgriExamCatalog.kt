package com.vipin77h.jarvis.core.opportunities

import com.vipin77h.jarvis.core.database.entity.OpportunityEntity
import com.vipin77h.jarvis.core.database.entity.OpportunitySourceEntity

/**
 * Comprehensive All-India official portal registry & verified baseline examination profiles
 * for B.Sc. (Hons.) Agriculture graduates across India.
 * Baseline exam profiles are explicitly tagged isNewNotice = false so they are never confused
 * with newly published live recruitment notices.
 */
object AllIndiaAgriExamCatalog {

    fun getDefaultOfficialSources(): List<OpportunitySourceEntity> = listOf(
        // 1. NABARD
        OpportunitySourceEntity(
            name = "NABARD Careers & Notices",
            organization = "National Bank for Agriculture and Rural Development",
            url = "https://www.nabard.org/careers-notices1.aspx",
            category = "BANKING_INSURANCE"
        ),
        // 2. RBI
        OpportunitySourceEntity(
            name = "RBI Opportunities Portal",
            organization = "Reserve Bank of India",
            url = "https://opportunities.rbi.org.in/",
            category = "BANKING_INSURANCE"
        ),
        // 3. IBPS (AFO)
        OpportunitySourceEntity(
            name = "IBPS Official Recruitment",
            organization = "Institute of Banking Personnel Selection (CRP SPL AFO)",
            url = "https://www.ibps.in/",
            category = "BANKING_INSURANCE"
        ),
        // 4. HPSC & Haryana
        OpportunitySourceEntity(
            name = "HPSC Recruitment Portal",
            organization = "Haryana Public Service Commission (ADO & State Services)",
            url = "https://hpsc.gov.in/",
            category = "STATE"
        ),
        OpportunitySourceEntity(
            name = "Haryana State Portal",
            organization = "Government of Haryana & Agri Dept",
            url = "https://haryana.gov.in/",
            category = "STATE"
        ),
        // 5. Other State ADO / State PSCs
        OpportunitySourceEntity(
            name = "UPPSC Agriculture / State PSC",
            organization = "Uttar Pradesh Public Service Commission",
            url = "https://uppsc.up.nic.in/",
            category = "STATE"
        ),
        OpportunitySourceEntity(
            name = "MPPSC State Recruitment",
            organization = "Madhya Pradesh Public Service Commission",
            url = "https://mppsc.mp.gov.in/",
            category = "STATE"
        ),
        OpportunitySourceEntity(
            name = "RPSC Recruitment Portal",
            organization = "Rajasthan Public Service Commission",
            url = "https://rpsc.rajasthan.gov.in/",
            category = "STATE"
        ),
        OpportunitySourceEntity(
            name = "PPSC Recruitment Portal",
            organization = "Punjab Public Service Commission",
            url = "https://ppsc.gov.in/",
            category = "STATE"
        ),
        OpportunitySourceEntity(
            name = "BPSC Official Portal",
            organization = "Bihar Public Service Commission (BAO/SDAO)",
            url = "https://bpsc.bih.nic.in/",
            category = "STATE"
        ),
        // 6 & 12 & 13. ICAR & ASRB
        OpportunitySourceEntity(
            name = "ICAR Official Portal",
            organization = "Indian Council of Agricultural Research",
            url = "https://icar.org.in/",
            category = "RESEARCH_ICAR"
        ),
        OpportunitySourceEntity(
            name = "ASRB Recruitment Board",
            organization = "Agricultural Scientists Recruitment Board",
            url = "https://asrb.org.in/",
            category = "RESEARCH_ICAR"
        ),
        // 7 & 14. Agricultural Universities & NTA AIEEA PG
        OpportunitySourceEntity(
            name = "CCSHAU Official Portal",
            organization = "Chaudhary Charan Singh Haryana Agricultural University, Hisar",
            url = "https://hau.ac.in/",
            category = "ACADEMIC"
        ),
        OpportunitySourceEntity(
            name = "ICAR-IARI Official Portal",
            organization = "Indian Agricultural Research Institute, New Delhi",
            url = "https://www.iari.res.in/",
            category = "ACADEMIC"
        ),
        OpportunitySourceEntity(
            name = "NTA Examinations Portal",
            organization = "National Testing Agency (ICAR AIEEA PG / CUET PG)",
            url = "https://nta.ac.in/",
            category = "UNIVERSITY_PG"
        ),
        // 8. Agriculture Insurance Company
        OpportunitySourceEntity(
            name = "AIC of India Careers",
            organization = "Agriculture Insurance Company of India Ltd.",
            url = "https://www.aicofindia.com/",
            category = "BANKING_INSURANCE"
        ),
        // 9. FCI & Agri PSUs
        OpportunitySourceEntity(
            name = "FCI Recruitment Portal",
            organization = "Food Corporation of India",
            url = "https://fci.gov.in/",
            category = "PSU"
        ),
        OpportunitySourceEntity(
            name = "National Seeds Corporation",
            organization = "National Seeds Corporation Ltd. (PSU)",
            url = "https://www.indiaseeds.com/",
            category = "PSU"
        ),
        // 10. UPSC
        OpportunitySourceEntity(
            name = "UPSC Examinations Portal",
            organization = "Union Public Service Commission (IFoS / CSE)",
            url = "https://upsc.gov.in/",
            category = "CENTRAL"
        ),
        // 11. SSC
        OpportunitySourceEntity(
            name = "SSC Official Portal",
            organization = "Staff Selection Commission (CGL / Selection Posts)",
            url = "https://ssc.gov.in/",
            category = "CENTRAL"
        ),
        // 15. Scholarships, Fellowships & Training
        OpportunitySourceEntity(
            name = "National Scholarship Portal",
            organization = "Government of India Scholarships",
            url = "https://scholarships.gov.in/",
            category = "INTERNSHIP_FELLOWSHIP"
        ),
        OpportunitySourceEntity(
            name = "MANAGE Hyderabad",
            organization = "National Institute of Agricultural Extension Management",
            url = "https://www.manage.gov.in/",
            category = "INTERNSHIP_FELLOWSHIP"
        )
    )

    fun getBaselineExamProfiles(): List<OpportunityEntity> {
        data class ExamProfileSeed(
            val title: String,
            val org: String,
            val scope: String,
            val url: String,
            val benefit: String,
            val report: AgriEligibilityReport,
            val score: Int
        )

        val seeds = listOf(
            ExamProfileSeed(
                title = "NABARD Grade A (Assistant Manager - RDBS Agriculture)",
                org = "NABARD",
                scope = "BANKING_INSURANCE",
                url = "https://www.nabard.org/careers-notices1.aspx#baseline-grade-a",
                benefit = "Pay scale ₹44,500+ (Group A Officer) · Verify cycle",
                report = AgriEligibilityReport(
                    classification = EligibilityClassification.CONFIRMED_ELIGIBLE.code,
                    bscAgriAccepted = "Yes (Agriculture discipline explicitly accepted)",
                    bscHonsAgriAccepted = "Yes (4-year B.Sc. (Hons.) Agriculture accepted)",
                    specializationRequired = "None (General Agriculture stream available)",
                    postgradMandatory = false,
                    minMarksOrOgpa = "60% aggregate (55% for SC/ST/PWBD) — verify yearly notice",
                    ageLimitAndRelaxation = "21 to 30 years + category relaxation",
                    nationalityAndDomicile = "Indian Citizen (All-India)",
                    experienceRequired = "Fresher eligible (0 years)",
                    finalYearEligible = "Degree required by cutoff date specified in annual notification",
                    otherEducationalConditions = "Recognized degree in Agriculture / Agri-discipline",
                    reasonSummary = "Confirmed eligible stream for B.Sc. (Hons.) Agriculture when marks cutoff is met."
                ),
                score = 93
            ),
            ExamProfileSeed(
                title = "IBPS CRP SPL — Agriculture Field Officer (AFO Scale I)",
                org = "IBPS (Public Sector Banks)",
                scope = "BANKING_INSURANCE",
                url = "https://www.ibps.in/#baseline-ibps-afo",
                benefit = "Scale I Officer across PSU Banks · Annual cycle",
                report = AgriEligibilityReport(
                    classification = EligibilityClassification.CONFIRMED_ELIGIBLE.code,
                    bscAgriAccepted = "Yes (4-year Degree in Agriculture)",
                    bscHonsAgriAccepted = "Yes (4-year B.Sc. (Hons.) Agriculture explicitly accepted)",
                    specializationRequired = "None (Agriculture & allied degrees eligible)",
                    postgradMandatory = false,
                    minMarksOrOgpa = "Pass in 4-year graduation (verify bank-specific norms)",
                    ageLimitAndRelaxation = "20 to 30 years + OBC/SC/ST/PwBD relaxation",
                    nationalityAndDomicile = "Indian Citizen (All-India)",
                    experienceRequired = "Fresher eligible (0 years)",
                    finalYearEligible = "Result must be declared on or before closing date",
                    otherEducationalConditions = "4-year degree duration strictly checked",
                    reasonSummary = "Primary All-India banking recruitment specifically for 4-year Agriculture graduates."
                ),
                score = 94
            ),
            ExamProfileSeed(
                title = "HPSC Agriculture Development Officer (ADO)",
                org = "Haryana Public Service Commission",
                scope = "STATE",
                url = "https://hpsc.gov.in/#baseline-hpsc-ado",
                benefit = "Group B Gazetted Haryana State Officer · Check new advt",
                report = AgriEligibilityReport(
                    classification = EligibilityClassification.CONFIRMED_ELIGIBLE.code,
                    bscAgriAccepted = "Yes (B.Sc. Agriculture)",
                    bscHonsAgriAccepted = "Yes (B.Sc. (Hons.) Agriculture accepted)",
                    specializationRequired = "None (General B.Sc. Ag)",
                    postgradMandatory = false,
                    minMarksOrOgpa = "Recognized degree (check advt cutoff)",
                    ageLimitAndRelaxation = "18 to 42 years (Haryana Govt relaxation rules)",
                    nationalityAndDomicile = "Indian Citizen; Haryana domicile needed for state reservation",
                    experienceRequired = "Fresher eligible (0 years)",
                    finalYearEligible = "Degree completion required by closing date",
                    otherEducationalConditions = "Hindi/Sanskrit up to Matric/10+2 per Haryana rules",
                    reasonSummary = "Confirmed eligible for Haryana B.Sc. (Hons.) Agriculture graduate with Matric Hindi/Sanskrit."
                ),
                score = 95
            ),
            ExamProfileSeed(
                title = "State Agriculture Development Officer / BAO / AAO (UPPSC, MPPSC, RPSC, BPSC)",
                org = "State Public Service Commissions",
                scope = "STATE",
                url = "https://uppsc.up.nic.in/#baseline-state-ado",
                benefit = "State Gazetted / Technical Agriculture Services",
                report = AgriEligibilityReport(
                    classification = EligibilityClassification.LIKELY_ELIGIBLE_VERIFY.code,
                    bscAgriAccepted = "Yes (B.Sc. Agriculture in most state ADO/BAO posts)",
                    bscHonsAgriAccepted = "Yes (Verify 4-year equivalence in state gazette)",
                    specializationRequired = "Usually General Agriculture; some posts specify Agronomy/Soil",
                    postgradMandatory = false,
                    minMarksOrOgpa = "Pass / state-notified minimum",
                    ageLimitAndRelaxation = "21 to 40/42 years (varies by state)",
                    nationalityAndDomicile = "All-India UR often allowed; state domicile required for reservation/local language",
                    experienceRequired = "Fresher eligible for entry ADO/BAO",
                    finalYearEligible = "Usually requires completed degree by closing date",
                    otherEducationalConditions = "Some states require regional language proficiency",
                    reasonSummary = "Likely eligible across states; always verify state language and UR domicile rules per notice."
                ),
                score = 84
            ),
            ExamProfileSeed(
                title = "RBI Grade B (General Stream)",
                org = "Reserve Bank of India",
                scope = "BANKING_INSURANCE",
                url = "https://opportunities.rbi.org.in/#baseline-rbi-grade-b",
                benefit = "Central Bank Officer Grade B · All-India",
                report = AgriEligibilityReport(
                    classification = EligibilityClassification.CONFIRMED_ELIGIBLE.code,
                    bscAgriAccepted = "Yes (Any graduate discipline accepted for General stream)",
                    bscHonsAgriAccepted = "Yes (4-year B.Sc. (Hons.) Ag accepted as graduate degree)",
                    specializationRequired = "None for General stream",
                    postgradMandatory = false,
                    minMarksOrOgpa = "60% in graduation (50% for SC/ST/PwBD) — verify yearly advt",
                    ageLimitAndRelaxation = "21 to 30 years + relaxation",
                    nationalityAndDomicile = "Indian Citizen (All-India)",
                    experienceRequired = "Fresher eligible",
                    finalYearEligible = "Degree result required before notification cutoff",
                    otherEducationalConditions = "DEPR/DSIM streams require PG; General stream accepts B.Sc.",
                    reasonSummary = "Eligible for RBI Grade B (General) if minimum 60% (50% reserved) marks condition is met."
                ),
                score = 87
            ),
            ExamProfileSeed(
                title = "AIC of India — Management Trainee (Agriculture)",
                org = "Agriculture Insurance Company of India Ltd.",
                scope = "BANKING_INSURANCE",
                url = "https://www.aicofindia.com/#baseline-aic-mt",
                benefit = "PSU Insurance Officer (Agriculture Stream)",
                report = AgriEligibilityReport(
                    classification = EligibilityClassification.CONFIRMED_ELIGIBLE.code,
                    bscAgriAccepted = "Yes (B.Sc. Agriculture explicitly accepted)",
                    bscHonsAgriAccepted = "Yes (B.Sc. (Hons.) Agriculture accepted)",
                    specializationRequired = "None (General Agriculture stream)",
                    postgradMandatory = false,
                    minMarksOrOgpa = "60% (55% SC/ST) — verify latest advt",
                    ageLimitAndRelaxation = "21 to 30 years + relaxation",
                    nationalityAndDomicile = "Indian Citizen (All-India)",
                    experienceRequired = "Fresher eligible",
                    finalYearEligible = "Verify cutoff date in official advertisement",
                    otherEducationalConditions = "Recognized Indian university agriculture degree",
                    reasonSummary = "Confirmed eligible All-India PSU insurance recruitment for Agriculture graduates."
                ),
                score = 89
            ),
            ExamProfileSeed(
                title = "FCI Assistant Grade III (Technical) / Management Trainee (Technical)",
                org = "Food Corporation of India",
                scope = "PSU",
                url = "https://fci.gov.in/#baseline-fci-tech",
                benefit = "Central PSU Technical Cadre · All-India",
                report = AgriEligibilityReport(
                    classification = EligibilityClassification.CONFIRMED_ELIGIBLE.code,
                    bscAgriAccepted = "Yes (B.Sc. in Agriculture explicitly listed)",
                    bscHonsAgriAccepted = "Yes (B.Sc. (Hons.) Agriculture accepted)",
                    specializationRequired = "None (Agriculture / Botany / Zoology / Biotech accepted)",
                    postgradMandatory = false,
                    minMarksOrOgpa = "Pass (check zone-wise notification)",
                    ageLimitAndRelaxation = "Up to 27/28 years (check post-wise age limit + relaxation)",
                    nationalityAndDomicile = "Indian Citizen (All-India, zone-wise posting)",
                    experienceRequired = "Fresher eligible",
                    finalYearEligible = "Must hold degree on/before cutoff date",
                    otherEducationalConditions = "Computer proficiency check in some cycles",
                    reasonSummary = "Confirmed eligible All-India PSU technical recruitment for B.Sc. Agriculture."
                ),
                score = 88
            ),
            ExamProfileSeed(
                title = "UPSC Indian Forest Service (IFoS) & Civil Services (CSE)",
                org = "Union Public Service Commission",
                scope = "CENTRAL",
                url = "https://upsc.gov.in/#baseline-upsc-ifos",
                benefit = "All-India Group A Service (Agriculture Optional available)",
                report = AgriEligibilityReport(
                    classification = EligibilityClassification.CONFIRMED_ELIGIBLE.code,
                    bscAgriAccepted = "Yes (B.Sc. Agriculture explicitly eligible for both IFoS & CSE)",
                    bscHonsAgriAccepted = "Yes (B.Sc. (Hons.) Agriculture accepted)",
                    specializationRequired = "None",
                    postgradMandatory = false,
                    minMarksOrOgpa = "Pass degree (no percentage cutoff)",
                    ageLimitAndRelaxation = "21 to 32 years + category relaxation",
                    nationalityAndDomicile = "Indian Citizen (All-India)",
                    experienceRequired = "Fresher eligible",
                    finalYearEligible = "Final-year students eligible to appear in Prelims (degree before Mains DAF)",
                    otherEducationalConditions = "Agriculture & Forestry optional subjects align strongly",
                    reasonSummary = "Confirmed eligible including final-year appearing candidates."
                ),
                score = 91
            ),
            ExamProfileSeed(
                title = "SSC CGL & Graduate-Level Selection Posts",
                org = "Staff Selection Commission",
                scope = "CENTRAL",
                url = "https://ssc.gov.in/#baseline-ssc-cgl",
                benefit = "Central Ministries Group B & C Posts · Annual",
                report = AgriEligibilityReport(
                    classification = EligibilityClassification.CONFIRMED_ELIGIBLE.code,
                    bscAgriAccepted = "Yes (Any Bachelor's degree)",
                    bscHonsAgriAccepted = "Yes (4-year Bachelor's degree accepted)",
                    specializationRequired = "None for general posts (JSO/AAO have specific criteria)",
                    postgradMandatory = false,
                    minMarksOrOgpa = "Pass degree",
                    ageLimitAndRelaxation = "18–27 / 20–30 / up to 32 years depending on post + relaxation",
                    nationalityAndDomicile = "Indian Citizen (All-India)",
                    experienceRequired = "Fresher eligible",
                    finalYearEligible = "Eligible if result declared on or before SSC cutoff date",
                    otherEducationalConditions = "Verify post-wise physical/typing requirements",
                    reasonSummary = "Confirmed eligible central graduate examination."
                ),
                score = 82
            ),
            ExamProfileSeed(
                title = "ICAR AIEEA (PG) — M.Sc. Agriculture Entrance & JRF",
                org = "NTA / ICAR",
                scope = "UNIVERSITY_PG",
                url = "https://nta.ac.in/#baseline-icar-aieea-pg",
                benefit = "National PG Admission & ICAR-PG Scholarship",
                report = AgriEligibilityReport(
                    classification = EligibilityClassification.CONFIRMED_ELIGIBLE.code,
                    bscAgriAccepted = "Yes (4-year B.Sc. Agriculture)",
                    bscHonsAgriAccepted = "Yes (4-year B.Sc. (Hons.) Agriculture required by ICAR)",
                    specializationRequired = "Major subject group chosen during application",
                    postgradMandatory = false,
                    minMarksOrOgpa = "6.60/10.0 OGPA or 60% (5.60/50% for SC/ST/PwBD) — verify bulletin",
                    ageLimitAndRelaxation = "Minimum 19 years (no upper limit for admission)",
                    nationalityAndDomicile = "Indian Citizen (All-India)",
                    experienceRequired = "None",
                    finalYearEligible = "Final-year B.Sc. (Hons.) Ag students eligible to apply",
                    otherEducationalConditions = "Degree must be from ICAR-accredited / recognized agricultural university",
                    reasonSummary = "Confirmed eligible national PG entrance and scholarship exam for 4-year B.Sc. (Hons.) Agriculture."
                ),
                score = 92
            ),
            ExamProfileSeed(
                title = "ICAR-ARS / Scientist (ASRB NET + M.Sc. Mandatory Reference)",
                org = "Agricultural Scientists Recruitment Board (ICAR)",
                scope = "RESEARCH_ICAR",
                url = "https://asrb.org.in/#baseline-asrb-ars",
                benefit = "Research Scientist (Master's Degree Required)",
                report = AgriEligibilityReport(
                    classification = EligibilityClassification.NOT_ELIGIBLE.code,
                    bscAgriAccepted = "No — Master's degree (M.Sc.) mandatory",
                    bscHonsAgriAccepted = "No — Eligible only after M.Sc.",
                    specializationRequired = "Specific M.Sc. discipline required",
                    postgradMandatory = true,
                    minMarksOrOgpa = "Master's degree in concerned discipline",
                    ageLimitAndRelaxation = "21 to 32 years",
                    nationalityAndDomicile = "Indian Citizen",
                    experienceRequired = "None beyond Master's",
                    finalYearEligible = "Not eligible at B.Sc. level",
                    otherEducationalConditions = "Requires ICAR AIEEA PG -> M.Sc. first",
                    reasonSummary = "Classified NOT ELIGIBLE for bachelor's graduates because M.Sc. is mandatory."
                ),
                score = 30
            )
        )

        return seeds.map { seed ->
            val priority = when {
                seed.score >= 90 -> "CRITICAL"
                seed.score >= 75 -> "HIGH"
                seed.score >= 50 -> "MEDIUM"
                else -> "LOW"
            }
            OpportunityEntity(
                domain = "EXAM_RADAR",
                title = seed.title,
                organization = seed.org,
                eligibility = seed.report.reasonSummary,
                qualification = seed.report.bscHonsAgriAccepted,
                stipendOrBenefit = seed.benefit,
                openingDate = "Annual / Periodic Official Cycle",
                deadline = "Check live portal notification",
                officialUrl = seed.url,
                publicationDate = "Verified Official Eligibility Pattern",
                verificationDate = "Official Criteria Baseline",
                isOfficialSource = true,
                sourceConfidence = 92,
                score = seed.score,
                priorityLabel = priority,
                verificationStatus = "OFFICIAL_PATTERN_CHECK_PORTAL",
                detailsJson = seed.report.otherEducationalConditions,
                eligibilityCategory = seed.report.classification,
                eligibilityBreakdownJson = AgriEligibilityVerifier.encodeReport(seed.report),
                examScope = seed.scope,
                isNewNotice = false,
                sourceAuthorityType = "OFFICIAL_AUTHORITY"
            )
        }
    }
}
