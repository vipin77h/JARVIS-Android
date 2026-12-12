package com.vipin77h.jarvis.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.vipin77h.jarvis.core.database.dao.IntelligenceDao
import com.vipin77h.jarvis.core.database.dao.MemoryDao
import com.vipin77h.jarvis.core.database.dao.SystemDao
import com.vipin77h.jarvis.core.database.entity.AcademicNoticeEntity
import com.vipin77h.jarvis.core.database.entity.AutomationRuleEntity
import com.vipin77h.jarvis.core.database.entity.BusinessIdeaEntity
import com.vipin77h.jarvis.core.database.entity.ConversationHistoryEntity
import com.vipin77h.jarvis.core.database.entity.ConversationSessionEntity
import com.vipin77h.jarvis.core.database.entity.EmailSummaryEntity
import com.vipin77h.jarvis.core.database.entity.ExecutionLogEntity
import com.vipin77h.jarvis.core.database.entity.LiveConversationTurnEntity
import com.vipin77h.jarvis.core.database.entity.NotificationRecordEntity
import com.vipin77h.jarvis.core.database.entity.OpportunityEntity
import com.vipin77h.jarvis.core.database.entity.OpportunitySourceEntity
import com.vipin77h.jarvis.core.database.entity.ReminderEntity
import com.vipin77h.jarvis.core.database.entity.SavedNoteEntity
import com.vipin77h.jarvis.core.database.entity.TaskEntity
import com.vipin77h.jarvis.core.database.entity.UserPreferenceEntity

@Database(
    entities = [
        UserPreferenceEntity::class,
        SavedNoteEntity::class,
        TaskEntity::class,
        ReminderEntity::class,
        NotificationRecordEntity::class,
        OpportunityEntity::class,
        OpportunitySourceEntity::class,
        EmailSummaryEntity::class,
        AcademicNoticeEntity::class,
        BusinessIdeaEntity::class,
        ConversationHistoryEntity::class,
        ConversationSessionEntity::class,
        LiveConversationTurnEntity::class,
        AutomationRuleEntity::class,
        ExecutionLogEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class JarvisDatabase : RoomDatabase() {
    abstract fun memoryDao(): MemoryDao
    abstract fun intelligenceDao(): IntelligenceDao
    abstract fun systemDao(): SystemDao

    companion object {
        const val DATABASE_NAME = "jarvis_local.db"

        // Safe non-destructive migration preserving all user data across updates.
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE opportunities ADD COLUMN eligibilityCategory TEXT NOT NULL DEFAULT 'INSUFFICIENT_INFO'")
                db.execSQL("ALTER TABLE opportunities ADD COLUMN eligibilityBreakdownJson TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE opportunities ADD COLUMN examScope TEXT NOT NULL DEFAULT 'CENTRAL'")
                db.execSQL("ALTER TABLE opportunities ADD COLUMN isNewNotice INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE opportunities ADD COLUMN alertNotifiedAt INTEGER")
                db.execSQL("ALTER TABLE opportunities ADD COLUMN sourceAuthorityType TEXT NOT NULL DEFAULT 'OFFICIAL_AUTHORITY'")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_opportunities_eligibilityCategory ON opportunities(eligibilityCategory)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_opportunities_examScope ON opportunities(examScope)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS conversation_sessions (
                        id TEXT NOT NULL PRIMARY KEY,
                        title TEXT NOT NULL,
                        language TEXT NOT NULL DEFAULT 'HINGLISH',
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_conversation_sessions_updatedAt ON conversation_sessions(updatedAt)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS live_conversation_turns (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        conversationId TEXT NOT NULL,
                        conversationTitle TEXT NOT NULL,
                        userMessage TEXT NOT NULL,
                        aiResponse TEXT NOT NULL,
                        language TEXT NOT NULL DEFAULT 'HINGLISH',
                        providerLabel TEXT NOT NULL DEFAULT 'LOCAL',
                        timestamp INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_live_conversation_turns_conversationId ON live_conversation_turns(conversationId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_live_conversation_turns_timestamp ON live_conversation_turns(timestamp)")
            }
        }

        @Volatile
        private var instance: JarvisDatabase? = null

        fun getInstance(context: Context): JarvisDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    JarvisDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
