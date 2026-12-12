package com.vipin77h.jarvis.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "notification_records",
    indices = [
        Index(value = ["packageName"]),
        Index(value = ["classification"]),
        Index(value = ["receivedAt"]),
        Index(value = ["dedupeHash"])
    ]
)
data class NotificationRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageName: String,
    val appLabel: String,
    val category: String,
    val classification: String,
    val title: String,
    val bodyPreview: String,
    val extractedDeadline: String? = null,
    val hasReplyAction: Boolean = false,
    val needsFollowUp: Boolean = false,
    val isExcluded: Boolean = false,
    val status: String = "UNREAD",
    val dedupeHash: String,
    val duplicateCount: Int = 1,
    val receivedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "opportunity_sources",
    indices = [Index(value = ["url"], unique = true), Index(value = ["category"])]
)
data class OpportunitySourceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val organization: String,
    val url: String,
    val category: String,
    val isOfficial: Boolean = true,
    val isEnabled: Boolean = true,
    val lastCheckedAt: Long? = null,
    val lastStatus: String = "NOT_CHECKED",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "opportunities",
    indices = [
        Index(value = ["domain"]),
        Index(value = ["score"]),
        Index(value = ["isSaved"]),
        Index(value = ["eligibilityCategory"]),
        Index(value = ["examScope"]),
        Index(value = ["officialUrl"], unique = true)
    ]
)
data class OpportunityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val domain: String, // ACADEMIC, AGRICULTURE, GOVERNMENT, EXAM_RADAR
    val title: String,
    val organization: String,
    val eligibility: String,
    val qualification: String,
    val stipendOrBenefit: String,
    val openingDate: String,
    val deadline: String,
    val officialUrl: String,
    val publicationDate: String,
    val verificationDate: String,
    val isOfficialSource: Boolean,
    val sourceConfidence: Int, // 0..100
    val score: Int, // 0..100
    val priorityLabel: String, // CRITICAL, HIGH, MEDIUM, LOW
    val verificationStatus: String, // VERIFIED_PORTAL, ESTIMATED_MODEL, AWAITING_VERIFICATION
    val detailsJson: String = "",
    val eligibilityCategory: String = "INSUFFICIENT_INFO", // CONFIRMED_ELIGIBLE, LIKELY_ELIGIBLE_VERIFY, NOT_ELIGIBLE, INSUFFICIENT_INFO
    val eligibilityBreakdownJson: String = "",
    val examScope: String = "CENTRAL", // CENTRAL, STATE, BANKING_INSURANCE, PSU, RESEARCH_ICAR, UNIVERSITY_PG, INTERNSHIP_FELLOWSHIP
    val isNewNotice: Boolean = false,
    val alertNotifiedAt: Long? = null,
    val sourceAuthorityType: String = "OFFICIAL_AUTHORITY", // OFFICIAL_AUTHORITY, THIRD_PARTY_DISCOVERY
    val isSaved: Boolean = false,
    val status: String = "ACTIVE",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "academic_notices",
    indices = [Index(value = ["sourceName"]), Index(value = ["noticeType"]), Index(value = ["url"], unique = true)]
)
data class AcademicNoticeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val sourceName: String,
    val noticeType: String, // EXAM, DATESHEET, RESULT, CIRCULAR, INTERNSHIP, SCHOLARSHIP
    val eligibility: String,
    val publicationDate: String,
    val deadline: String,
    val url: String,
    val isOfficial: Boolean = true,
    val verificationDate: String,
    val status: String = "NEW",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "email_summaries",
    indices = [Index(value = ["category"]), Index(value = ["receivedAt"]), Index(value = ["messageId"], unique = true)]
)
data class EmailSummaryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val messageId: String,
    val sender: String,
    val subject: String,
    val summary: String,
    val category: String,
    val importance: String,
    val extractedDeadline: String? = null,
    val isUnread: Boolean = true,
    val needsFollowUp: Boolean = false,
    val status: String = "UNREAD",
    val receivedAt: Long = System.currentTimeMillis()
)
