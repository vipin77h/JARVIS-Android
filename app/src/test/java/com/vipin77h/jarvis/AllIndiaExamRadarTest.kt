package com.vipin77h.jarvis

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.room.Room
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.test.core.app.ApplicationProvider
import com.vipin77h.jarvis.core.automation.AndroidAutomationEngine
import com.vipin77h.jarvis.core.automation.JarvisNotificationHelper
import com.vipin77h.jarvis.core.data.JarvisRepository
import com.vipin77h.jarvis.core.database.JarvisDatabase
import com.vipin77h.jarvis.core.database.entity.OpportunityEntity
import com.vipin77h.jarvis.core.database.entity.OpportunitySourceEntity
import com.vipin77h.jarvis.core.opportunities.AgriEligibilityVerifier
import com.vipin77h.jarvis.core.opportunities.AllIndiaAgriExamCatalog
import com.vipin77h.jarvis.core.opportunities.AllIndiaExamAlertManager
import com.vipin77h.jarvis.core.opportunities.EligibilityClassification
import com.vipin77h.jarvis.core.opportunities.EligibilityVerificationInput
import com.vipin77h.jarvis.core.opportunities.OfficialPortalMonitor
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AllIndiaExamRadarTest {

    @Test
    fun `eligibility verifier classifies confirmed, likely, pg-only not eligible, and third-party insufficient info`() {
        // A. CONFIRMED ELIGIBLE
        val ibpsAfo = AgriEligibilityVerifier.verify(
            EligibilityVerificationInput(
                title = "IBPS CRP SPL Agriculture Field Officer (AFO) 2026 — B.Sc. (Hons.) Agriculture",
                rawDetailsText = "4-year B.Sc. Agriculture / B.Sc. (Hons.) Agriculture accepted. Age 20-30 years.",
                organization = "IBPS",
                isOfficialAuthority = true,
                defaultExamScope = "BANKING_INSURANCE"
            )
        )
        assertEquals(EligibilityClassification.CONFIRMED_ELIGIBLE.code, ibpsAfo.classification)
        assertFalse(ibpsAfo.postgradMandatory)

        // B. LIKELY ELIGIBLE — FINAL VERIFICATION REQUIRED
        val generalGraduate = AgriEligibilityVerifier.verify(
            EligibilityVerificationInput(
                title = "State PSC Combined Graduate Level Examination 2026",
                rawDetailsText = "Any graduate / Bachelor's degree holder eligible. Verify specific optional clauses.",
                organization = "State PSC",
                isOfficialAuthority = true,
                defaultExamScope = "STATE"
            )
        )
        assertEquals(EligibilityClassification.LIKELY_ELIGIBLE_VERIFY.code, generalGraduate.classification)
        assertFalse(generalGraduate.postgradMandatory)

        // C. NOT ELIGIBLE — Postgraduate-only must NEVER be marked eligible
        val pgOnly = AgriEligibilityVerifier.verify(
            EligibilityVerificationInput(
                title = "Senior Research Fellow (SRF) Soil Science Vacancy 2026",
                rawDetailsText = "M.Sc. required in Agronomy/Soil Science with NET mandatory.",
                organization = "ICAR-IARI",
                isOfficialAuthority = true,
                defaultExamScope = "RESEARCH_ICAR"
            )
        )
        assertEquals(EligibilityClassification.NOT_ELIGIBLE.code, pgOnly.classification)
        assertTrue(pgOnly.postgradMandatory)

        // D. INSUFFICIENT INFORMATION — Third-party websites can never be final eligibility authority
        val thirdParty = AgriEligibilityVerifier.verify(
            EligibilityVerificationInput(
                title = "B.Sc. Agriculture ADO Vacancy 2026",
                rawDetailsText = "B.Sc. (Hons.) Agriculture apply online",
                organization = "Unofficial Job Aggregator",
                isOfficialAuthority = false,
                defaultExamScope = "STATE"
            )
        )
        assertEquals(EligibilityClassification.INSUFFICIENT_INFO.code, thirdParty.classification)

        // Moshi JSON encode/decode roundtrip
        val encoded = AgriEligibilityVerifier.encodeReport(ibpsAfo)
        val decoded = AgriEligibilityVerifier.decodeReport(encoded)
        assertNotNull(decoded)
        assertEquals(ibpsAfo.classification, decoded?.classification)
        assertEquals(ibpsAfo.bscHonsAgriAccepted, decoded?.bscHonsAgriAccepted)
    }

    @Test
    fun `catalog covers all-india sectors and marks baseline pg-only reference as not eligible`() {
        val sources = AllIndiaAgriExamCatalog.getDefaultOfficialSources()
        val categories = sources.map { it.category }.toSet()
        assertTrue(categories.contains("BANKING_INSURANCE"))
        assertTrue(categories.contains("STATE"))
        assertTrue(categories.contains("CENTRAL"))
        assertTrue(categories.contains("PSU"))
        assertTrue(categories.contains("RESEARCH_ICAR"))
        assertTrue(categories.contains("ACADEMIC"))
        assertTrue(categories.contains("UNIVERSITY_PG"))
        assertTrue(categories.contains("INTERNSHIP_FELLOWSHIP"))

        val urls = sources.map { it.url }
        assertTrue(urls.any { "nabard.org" in it })
        assertTrue(urls.any { "ibps.in" in it })
        assertTrue(urls.any { "rbi.org.in" in it })
        assertTrue(urls.any { "hpsc.gov.in" in it })
        assertTrue(urls.any { "fci.gov.in" in it })
        assertTrue(urls.any { "aicofindia.com" in it })
        assertTrue(urls.any { "upsc.gov.in" in it })
        assertTrue(urls.any { "ssc.gov.in" in it })
        assertTrue(urls.any { "nta.ac.in" in it })

        val baselines = AllIndiaAgriExamCatalog.getBaselineExamProfiles()
        assertTrue(baselines.all { !it.isNewNotice })
        val ars = baselines.first { "ARS" in it.title }
        assertEquals(EligibilityClassification.NOT_ELIGIBLE.code, ars.eligibilityCategory)
    }

    @Test
    fun `portal monitor distinguishes new vs older notices, enforces authority check, and discovers subportals`() {
        val monitor = OfficialPortalMonitor()
        val officialSource = OpportunitySourceEntity(
            name = "HPSC Recruitment Portal",
            organization = "HPSC",
            url = "https://hpsc.gov.in/",
            category = "STATE",
            isOfficial = true
        )
        val html = """
            <html><body>
            <a href="/advt/ado-2026">Advertisement for Agriculture Development Officer (ADO) B.Sc. Agriculture 2026 - Last Date 25 Dec 2027</a>
            <a href="/advt/ado-2024">Older Recruitment Notice Agriculture Development Officer 2024</a>
            <a href="/careers-2026">HPSC Official Recruitment Notices Portal</a>
            <a href="https://example-unofficial-blog.com/ado-update">HPSC ADO Vacancy Details B.Sc. Agriculture 2026</a>
            </body></html>
        """.trimIndent()

        val outcome = monitor.parsePortalHtmlOutcome(
            source = officialSource,
            html = html,
            verificationDate = "12 Dec 2026",
            knownUrls = setOf("https://hpsc.gov.in/advt/known-old")
        )

        val newAdo = outcome.opportunities.first { it.officialUrl == "https://hpsc.gov.in/advt/ado-2026" }
        assertTrue(newAdo.isNewNotice)
        assertEquals(EligibilityClassification.CONFIRMED_ELIGIBLE.code, newAdo.eligibilityCategory)
        assertEquals("OFFICIAL_AUTHORITY", newAdo.sourceAuthorityType)

        val oldAdo = outcome.opportunities.first { it.officialUrl == "https://hpsc.gov.in/advt/ado-2024" }
        assertFalse(oldAdo.isNewNotice)

        val thirdParty = outcome.opportunities.first { it.officialUrl == "https://example-unofficial-blog.com/ado-update" }
        assertEquals(EligibilityClassification.INSUFFICIENT_INFO.code, thirdParty.eligibilityCategory)
        assertEquals("THIRD_PARTY_DISCOVERY", thirdParty.sourceAuthorityType)

        assertTrue(outcome.discoveredSources.any { it.url == "https://hpsc.gov.in/careers-2026" })
    }

    @Test
    fun `alert manager sends deduplicated alerts only for new eligible opportunities and parses explicit future dates`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        JarvisNotificationHelper.ensureChannels(context)
        val db = Room.inMemoryDatabaseBuilder(context, JarvisDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val repo = JarvisRepository(db)
        val alertManager = AllIndiaExamAlertManager(context, repo, AndroidAutomationEngine(context))

        val baseOpp = OpportunityEntity(
            domain = "EXAM_RADAR",
            title = "IBPS AFO 2026 Recruitment",
            organization = "IBPS",
            eligibility = "4-year B.Sc. (Hons.) Agriculture",
            qualification = "B.Sc. (Hons.) Agriculture",
            stipendOrBenefit = "Scale I Officer",
            openingDate = "01 Nov 2026",
            deadline = "25 Dec 2027",
            officialUrl = "https://www.ibps.in/afo-2026",
            publicationDate = "01 Nov 2026",
            verificationDate = "12 Dec 2026",
            isOfficialSource = true,
            sourceConfidence = 95,
            score = 94,
            priorityLabel = "CRITICAL",
            verificationStatus = "VERIFIED_PORTAL",
            eligibilityCategory = EligibilityClassification.CONFIRMED_ELIGIBLE.code,
            examScope = "BANKING_INSURANCE",
            isNewNotice = true,
            sourceAuthorityType = "OFFICIAL_AUTHORITY"
        )
        val pgOpp = baseOpp.copy(
            title = "ASRB Senior Scientist (Ph.D. mandatory)",
            officialUrl = "https://asrb.org.in/scientist-pg",
            eligibilityCategory = EligibilityClassification.NOT_ELIGIBLE.code
        )
        val oldOpp = baseOpp.copy(
            title = "Old Baseline Profile",
            officialUrl = "https://nabard.org/baseline",
            isNewNotice = false
        )

        repo.upsertOpportunities(listOf(baseOpp, pgOpp, oldOpp))

        // First run alerts only the 1 newly discovered eligible item (and schedules a deadline reminder for 25 Dec 2027)
        val firstCount = alertManager.notifyNewlyDiscoveredEligible()
        assertEquals(1, firstCount)
        assertEquals(1, repo.reminders.first().size)

        // Second run must not duplicate notifications
        val secondCount = alertManager.notifyNewlyDiscoveredEligible()
        assertEquals(0, secondCount)

        // Re-upserting the same officialUrl during subsequent syncs must preserve alertNotifiedAt and isSaved
        val savedItem = repo.opportunities.first().first { it.officialUrl == "https://www.ibps.in/afo-2026" }
        repo.toggleSaveOpportunity(savedItem)
        repo.upsertOpportunities(listOf(baseOpp.copy(title = "IBPS AFO 2026 Recruitment (Updated)")))
        assertEquals(0, alertManager.notifyNewlyDiscoveredEligible())
        assertTrue(repo.savedOpportunities.first().any { it.officialUrl == "https://www.ibps.in/afo-2026" })

        // Explicit future date parsing
        assertNotNull(alertManager.parseFutureDateMillis("25 Dec 2027"))
        assertNull(alertManager.parseFutureDateMillis("Verify on official notice"))
        assertNull(alertManager.parseFutureDateMillis("10 Jan 2020"))

        db.close()
    }

    @Test
    fun `database migration 1 to 2 preserves existing opportunity records`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "jarvis_migration_test.db"
        context.deleteDatabase(dbName)

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                    override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE opportunities (
                                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                domain TEXT NOT NULL,
                                title TEXT NOT NULL,
                                organization TEXT NOT NULL,
                                eligibility TEXT NOT NULL,
                                qualification TEXT NOT NULL,
                                stipendOrBenefit TEXT NOT NULL,
                                openingDate TEXT NOT NULL,
                                deadline TEXT NOT NULL,
                                officialUrl TEXT NOT NULL,
                                publicationDate TEXT NOT NULL,
                                verificationDate TEXT NOT NULL,
                                isOfficialSource INTEGER NOT NULL,
                                sourceConfidence INTEGER NOT NULL,
                                score INTEGER NOT NULL,
                                priorityLabel TEXT NOT NULL,
                                verificationStatus TEXT NOT NULL,
                                detailsJson TEXT NOT NULL,
                                isSaved INTEGER NOT NULL,
                                status TEXT NOT NULL,
                                createdAt INTEGER NOT NULL,
                                updatedAt INTEGER NOT NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            INSERT INTO opportunities (
                                domain, title, organization, eligibility, qualification, stipendOrBenefit,
                                openingDate, deadline, officialUrl, publicationDate, verificationDate,
                                isOfficialSource, sourceConfidence, score, priorityLabel, verificationStatus,
                                detailsJson, isSaved, status, createdAt, updatedAt
                            ) VALUES (
                                'ACADEMIC', 'Saved v1 Opportunity', 'CCSHAU', 'UG', 'B.Sc. Ag', 'Stipend',
                                'Open', 'Check', 'https://hau.ac.in/v1', '2026', '2026',
                                1, 90, 88, 'HIGH', 'VERIFIED_PORTAL', '', 1, 'ACTIVE', 1000, 1000
                            )
                            """.trimIndent()
                        )
                    }

                    override fun onUpgrade(
                        db: androidx.sqlite.db.SupportSQLiteDatabase,
                        oldVersion: Int,
                        newVersion: Int
                    ) = Unit
                })
                .build()
        )

        val sqliteDb = helper.writableDatabase
        JarvisDatabase.MIGRATION_1_2.migrate(sqliteDb)

        sqliteDb.query("SELECT title, isSaved, eligibilityCategory, examScope, isNewNotice, sourceAuthorityType FROM opportunities")
            .use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("Saved v1 Opportunity", cursor.getString(0))
                assertEquals(1, cursor.getInt(1))
                assertEquals("INSUFFICIENT_INFO", cursor.getString(2))
                assertEquals("CENTRAL", cursor.getString(3))
                assertEquals(0, cursor.getInt(4))
                assertEquals("OFFICIAL_AUTHORITY", cursor.getString(5))
            }
        helper.close()
        context.deleteDatabase(dbName)
    }
}
