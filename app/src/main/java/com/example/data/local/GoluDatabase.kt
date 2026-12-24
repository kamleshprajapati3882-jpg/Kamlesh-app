package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        UserSettingsEntity::class,
        LocalMemoryEntity::class,
        ConversationLogEntity::class,
        ActivityLogEntity::class,
        LocalModelRecordEntity::class,
        TaskReminderEntity::class,
        FinanceEntryEntity::class,
        SavingsGoalEntity::class,
        ShoppingItemEntity::class,
        FlashcardEntity::class,
        PackingItemEntity::class,
        PrivateNoteEntity::class,
        SpecialDayEntity::class,
        HabitEntity::class,
        PersonalGoalEntity::class,
        WaterLogEntity::class,
        JournalEntryEntity::class,
        RoutineItemEntity::class,
        ClipboardItemEntity::class,
        CustomCommandEntity::class,
        VoiceProfileEntity::class,
        PlaylistTrackEntity::class,
        GameStatEntity::class,
        AiDocumentDraftEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class GoluDatabase : RoomDatabase() {
    abstract fun settingsDao(): SettingsDao
    abstract fun memoryDao(): MemoryDao
    abstract fun conversationDao(): ConversationDao
    abstract fun activityLogDao(): ActivityLogDao
    abstract fun localModelDao(): LocalModelDao
    abstract fun productivityDao(): ProductivityDao
    abstract fun financeDao(): FinanceDao
    abstract fun studioDataDao(): StudioDataDao
    abstract fun personalLifeDao(): PersonalLifeDao
    abstract fun novaExpansionDao(): NovaExpansionDao

    companion object {
        private const val DATABASE_NAME = "golu_local.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_settings ADD COLUMN voiceRepliesEnabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE user_settings ADD COLUMN autoDetectLanguage INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE user_settings ADD COLUMN preferOfflineRecognition INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE user_settings ADD COLUMN selectedTtsVoiceName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE user_settings ADD COLUMN saveConversationMemory INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE user_settings ADD COLUMN selectedModelId TEXT NOT NULL DEFAULT 'rule_fallback'")
                db.execSQL("ALTER TABLE conversation_logs ADD COLUMN inputMode TEXT NOT NULL DEFAULT 'text'")
                db.execSQL("ALTER TABLE conversation_logs ADD COLUMN engineUsed TEXT NOT NULL DEFAULT 'rule_fallback'")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS local_model_records (
                        modelId TEXT NOT NULL PRIMARY KEY,
                        displayName TEXT NOT NULL,
                        fileName TEXT NOT NULL,
                        filePath TEXT NOT NULL,
                        sizeBytes INTEGER NOT NULL,
                        formatTag TEXT NOT NULL,
                        headerVerified INTEGER NOT NULL,
                        verificationNote TEXT NOT NULL,
                        importedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_settings ADD COLUMN lowPerformanceMode INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_settings ADD COLUMN gestureNavEnabled INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_settings ADD COLUMN vaultPinHash TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE user_settings ADD COLUMN vaultPinSalt TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS tasks_reminders (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        notes TEXT NOT NULL,
                        taskType TEXT NOT NULL,
                        dueAtMillis INTEGER NOT NULL,
                        isCompleted INTEGER NOT NULL,
                        priority INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS finance_entries (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        amount REAL NOT NULL,
                        isIncome INTEGER NOT NULL,
                        category TEXT NOT NULL,
                        timestamp INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS savings_goals (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        targetAmount REAL NOT NULL,
                        savedAmount REAL NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS shopping_items (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        quantity TEXT NOT NULL,
                        estimatedCost REAL NOT NULL,
                        isChecked INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS flashcards (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        subject TEXT NOT NULL,
                        question TEXT NOT NULL,
                        answer TEXT NOT NULL,
                        mastered INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS packing_items (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        tripName TEXT NOT NULL,
                        itemName TEXT NOT NULL,
                        isPacked INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS private_notes (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        content TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS special_days (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, personName TEXT NOT NULL, eventType TEXT NOT NULL, monthDay TEXT NOT NULL, notes TEXT NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS habits (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, streakCount INTEGER NOT NULL, lastCompletedDate TEXT NOT NULL, targetPerDay INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS personal_goals (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL, currentValue REAL NOT NULL, targetValue REAL NOT NULL, unit TEXT NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS water_logs (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, dateKey TEXT NOT NULL, glassesCount INTEGER NOT NULL, dailyGoal INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS journal_entries (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL, body TEXT NOT NULL, mood TEXT NOT NULL, createdAt INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS routine_items (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, timeLabel TEXT NOT NULL, title TEXT NOT NULL, period TEXT NOT NULL, isDoneToday INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS clipboard_history (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, content TEXT NOT NULL, savedAt INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS custom_commands (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, triggerPhrase TEXT NOT NULL, actionType TEXT NOT NULL, actionPayload TEXT NOT NULL, isMultiStep INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS voice_profiles (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, languageCode TEXT NOT NULL, speed REAL NOT NULL, pitch REAL NOT NULL, isActive INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS playlist_tracks (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, playlistName TEXT NOT NULL, title TEXT NOT NULL, uriString TEXT NOT NULL, durationMs INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS game_stats (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, gameName TEXT NOT NULL, minutesPlayed INTEGER NOT NULL, wins INTEGER NOT NULL, losses INTEGER NOT NULL, bestScore TEXT NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS ai_document_drafts (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, toolType TEXT NOT NULL, title TEXT NOT NULL, content TEXT NOT NULL, languageCode TEXT NOT NULL, updatedAt INTEGER NOT NULL)")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_settings ADD COLUMN voiceGender TEXT NOT NULL DEFAULT 'male'")
                db.execSQL("ALTER TABLE user_settings ADD COLUMN voicePitch REAL NOT NULL DEFAULT 0.94")
                db.execSQL("ALTER TABLE user_settings ADD COLUMN voiceVolume REAL NOT NULL DEFAULT 1.0")
                db.execSQL("ALTER TABLE user_settings ADD COLUMN continuousConversation INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE user_settings ADD COLUMN backgroundWakeWordEnabled INTEGER NOT NULL DEFAULT 0")
            }
        }

        @Volatile
        private var instance: GoluDatabase? = null

        fun getInstance(context: Context): GoluDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    GoluDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
