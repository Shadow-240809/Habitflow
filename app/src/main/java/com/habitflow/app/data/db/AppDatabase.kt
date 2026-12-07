package com.habitflow.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Local offline-first Room database for HabitFlow.
 *
 * Schema history & migration policy:
 * - Versions 1..23 belonged to legacy pre-HabitFlow prototype and had no exported Room schema.
 * - Versions 24..30 represent the 5-table HabitFlow 2.0 schema.
 * - Version 31 adds Streak-parity flexible scheduling, habit kinds, substeps, vacations, archival,
 *   day notes, focus sessions, and smart recurring tasks via non-destructive [MIGRATION_30_31].
 */
@Database(
    entities = [
        HabitEntity::class,
        CompletionEntity::class,
        RoutineItemEntity::class,
        TaskEntity::class,
        WaterLogEntity::class,
        HabitNoteEntity::class,
        FocusSessionEntity::class
    ],
    version = 33,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun habitFlowDao(): HabitFlowDao

    companion object {
        const val DATABASE_NAME = "habitflow_v2.db"

        /**
         * Non-destructive migration from HabitFlow 2.0 initial schema (v24) to v30.
         */
        val MIGRATION_24_30: Migration = object : Migration(24, 30) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `habits` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `iconKey` TEXT NOT NULL,
                        `colorArgb` INTEGER NOT NULL,
                        `frequencyPerWeek` INTEGER NOT NULL,
                        `reminderTime` TEXT NOT NULL,
                        `reminderEnabled` INTEGER NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `completions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `habitId` TEXT NOT NULL,
                        `dateString` TEXT NOT NULL,
                        FOREIGN KEY(`habitId`) REFERENCES `habits`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_completions_habitId_dateString` ON `completions` (`habitId`, `dateString`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_completions_dateString` ON `completions` (`dateString`)"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `routine_items` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `block` TEXT NOT NULL,
                        `timeString` TEXT NOT NULL,
                        `isCompleted` INTEGER NOT NULL,
                        `lastCompletedDate` TEXT NOT NULL,
                        `reminderEnabled` INTEGER NOT NULL,
                        `sortOrder` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `tasks` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        `dueDateMillis` INTEGER NOT NULL,
                        `priority` TEXT NOT NULL,
                        `isCompleted` INTEGER NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `water_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `amountMl` INTEGER NOT NULL,
                        `drinkType` TEXT NOT NULL,
                        `timestamp` INTEGER NOT NULL,
                        `dateString` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_water_logs_dateString` ON `water_logs` (`dateString`)"
                )
            }
        }

        /**
         * Non-destructive migration v30 -> v31 adding flexible schedules, habit kinds,
         * substeps, vacations, archival, day notes, focus sessions, and smart task fields.
         */
        val MIGRATION_30_31: Migration = object : Migration(30, 31) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Habits extended columns
                db.execSQL("ALTER TABLE `habits` ADD COLUMN `description` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `habits` ADD COLUMN `habitKind` TEXT NOT NULL DEFAULT 'POSITIVE'")
                db.execSQL("ALTER TABLE `habits` ADD COLUMN `intervalType` TEXT NOT NULL DEFAULT 'DAILY'")
                db.execSQL("ALTER TABLE `habits` ADD COLUMN `scheduleWeekdaysCsv` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `habits` ADD COLUMN `scheduleEveryDays` INTEGER NOT NULL DEFAULT 2")
                db.execSQL("ALTER TABLE `habits` ADD COLUMN `fromLastDone` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `habits` ADD COLUMN `perDayTarget` REAL NOT NULL DEFAULT 1.0")
                db.execSQL("ALTER TABLE `habits` ADD COLUMN `unitLabel` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `habits` ADD COLUMN `incrementAmount` REAL NOT NULL DEFAULT 1.0")
                db.execSQL("ALTER TABLE `habits` ADD COLUMN `dailyCost` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `habits` ADD COLUMN `keepReminding` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `habits` ADD COLUMN `substepsJson` TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE `habits` ADD COLUMN `vacationsJson` TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE `habits` ADD COLUMN `isArchived` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `habits` ADD COLUMN `archivedAt` INTEGER NOT NULL DEFAULT 0")

                // Completions extended columns
                db.execSQL("ALTER TABLE `completions` ADD COLUMN `amount` REAL NOT NULL DEFAULT 1.0")
                db.execSQL("ALTER TABLE `completions` ADD COLUMN `completedStepsCsv` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `completions` ADD COLUMN `loggedAtMillis` INTEGER NOT NULL DEFAULT 0")

                // Tasks extended columns
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `repeatRule` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `dueTimeMinutes` INTEGER NOT NULL DEFAULT -1")
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `tagsCsv` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `isPinned` INTEGER NOT NULL DEFAULT 0")

                // New habit_notes table
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `habit_notes` (
                        `id` TEXT NOT NULL,
                        `habitId` TEXT NOT NULL,
                        `dateString` TEXT NOT NULL,
                        `type` TEXT NOT NULL,
                        `text` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`habitId`) REFERENCES `habits`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_habit_notes_habitId_dateString` ON `habit_notes` (`habitId`, `dateString`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_habit_notes_dateString` ON `habit_notes` (`dateString`)"
                )

                // New focus_sessions table
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `focus_sessions` (
                        `id` TEXT NOT NULL,
                        `habitId` TEXT NOT NULL,
                        `label` TEXT NOT NULL,
                        `targetMinutes` INTEGER NOT NULL,
                        `elapsedSeconds` INTEGER NOT NULL,
                        `completed` INTEGER NOT NULL,
                        `startedAtMillis` INTEGER NOT NULL,
                        `dateString` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_focus_sessions_dateString` ON `focus_sessions` (`dateString`)"
                )
            }
        }

        /**
         * Non-destructive migration v31 -> v32 adding planned time-of-day, duration, snooze length,
         * and repeating hourly reminder columns to habits.
         */
        val MIGRATION_31_32: Migration = object : Migration(31, 32) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `habits` ADD COLUMN `plannedMinute` INTEGER NOT NULL DEFAULT -1")
                db.execSQL("ALTER TABLE `habits` ADD COLUMN `durationMinutes` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `habits` ADD COLUMN `snoozeMinutes` INTEGER NOT NULL DEFAULT 10")
                db.execSQL("ALTER TABLE `habits` ADD COLUMN `repeatEveryMinutes` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `habits` ADD COLUMN `repeatUntilMinute` INTEGER NOT NULL DEFAULT -1")
            }
        }

        /**
         * Non-destructive migration v32 -> v33 adding optional [TaskEntity.iconKey] column on tasks.
         */
        val MIGRATION_32_33: Migration = object : Migration(32, 33) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `iconKey` TEXT NOT NULL DEFAULT ''")
            }
        }

        val ALL_MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_24_30, MIGRATION_30_31, MIGRATION_31_32, MIGRATION_32_33)

        /** Legacy pre-HabitFlow prototype versions with no archived Room schemas. */
        val LEGACY_PRE_HABITFLOW_VERSIONS: IntArray = (1..23).toList().toIntArray()

        @Volatile
        private var INSTANCE: AppDatabase? = null

        @Volatile
        private var INSTANCE_CONTEXT: Context? = null

        fun getInstance(context: Context): AppDatabase {
            val appCtx = context.applicationContext ?: context
            val existing = INSTANCE
            if (existing != null && INSTANCE_CONTEXT === appCtx && existing.isOpen) {
                return existing
            }
            return synchronized(this) {
                val cached = INSTANCE
                if (cached != null && INSTANCE_CONTEXT === appCtx && cached.isOpen) {
                    cached
                } else {
                    Room.databaseBuilder(
                        appCtx,
                        AppDatabase::class.java,
                        DATABASE_NAME
                    )
                        .addMigrations(*ALL_MIGRATIONS)
                        .fallbackToDestructiveMigrationFrom(
                            true,
                            *LEGACY_PRE_HABITFLOW_VERSIONS
                        )
                        .build()
                        .also {
                            INSTANCE = it
                            INSTANCE_CONTEXT = appCtx
                        }
                }
            }
        }
    }
}
