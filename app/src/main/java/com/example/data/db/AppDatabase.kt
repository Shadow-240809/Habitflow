package com.example.data.db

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
 * - Versions 1..23 belonged to the legacy pre-HabitFlow prototype and had no exported Room
 *   schema history in this repository; destructive fallback is strictly scoped ONLY to those
 *   legacy versions (`fallbackToDestructiveMigrationFrom(1..23)`).
 * - Versions 24..30 represent the 5-table HabitFlow 2.0+ schema (`habits`, `completions`,
 *   `routine_items`, `tasks`, `water_logs`) with foreign-key cascade and indexes.
 * - Blanket destructive migration fallback is intentionally disabled so all future schema
 *   changes (v30+) require an explicit, tested [Migration] preserving user data.
 */
@Database(
    entities = [
        HabitEntity::class,
        CompletionEntity::class,
        RoutineItemEntity::class,
        TaskEntity::class,
        WaterLogEntity::class
    ],
    version = 30,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun habitFlowDao(): HabitFlowDao

    companion object {
        const val DATABASE_NAME = "habitflow_v2.db"

        /**
         * Non-destructive migration from HabitFlow 2.0 initial schema (v24) to v30.
         * Verifies all five HabitFlow tables and required indexes exist without dropping
         * or altering any existing user rows.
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

        val ALL_MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_24_30)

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
