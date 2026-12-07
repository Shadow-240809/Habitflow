package com.habitflow.app

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.habitflow.app.data.db.AppDatabase
import com.habitflow.app.data.db.CompletionEntity
import com.habitflow.app.data.db.HabitEntity
import com.habitflow.app.data.repository.HabitFlowRepository
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Verifies Room schema integrity, non-destructive migration from HabitFlow v24 -> v30,
 * @Upsert edit safety (no accidental ON DELETE CASCADE completion wipe), and FK cascade delete.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppDatabaseMigrationTest {

    private lateinit var context: Context
    private var openDb: AppDatabase? = null

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @After
    fun tearDown() {
        openDb?.close()
        openDb = null
    }

    @Test
    fun migration24To30_preservesAllFiveTablesAndForeignKeys() = runTest {
        val dbName = "migration_test_24_to_30.db"
        context.deleteDatabase(dbName)

        // Create a real SQLite database at user_version = 24 with all 5 HabitFlow tables populated
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(dbFile, null).use { sql ->
            sql.version = 24
            sql.execSQL(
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
            sql.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `completions` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `habitId` TEXT NOT NULL,
                    `dateString` TEXT NOT NULL,
                    FOREIGN KEY(`habitId`) REFERENCES `habits`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            sql.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS `index_completions_habitId_dateString` ON `completions` (`habitId`, `dateString`)"
            )
            sql.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_completions_dateString` ON `completions` (`dateString`)"
            )
            sql.execSQL(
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
            sql.execSQL(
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
            sql.execSQL(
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
            sql.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_water_logs_dateString` ON `water_logs` (`dateString`)"
            )

            // Seed user data at v24
            sql.execSQL(
                "INSERT INTO habits VALUES ('h1', 'Morning Meditation', 'meditate', 4278216820, 7, '07:30', 1, 0, 1700000000000)"
            )
            sql.execSQL(
                "INSERT INTO completions (habitId, dateString) VALUES ('h1', '2026-12-01'), ('h1', '2026-12-02')"
            )
            sql.execSQL(
                "INSERT INTO routine_items (title, block, timeString, isCompleted, lastCompletedDate, reminderEnabled, sortOrder) VALUES ('Sunlight', 'Morning', '07:00', 1, '2026-12-02', 0, 0)"
            )
            sql.execSQL(
                "INSERT INTO tasks (title, notes, dueDateMillis, priority, isCompleted, sortOrder, createdAt) VALUES ('Ship 2.1', 'Verify migrations', 1700000000000, 'High', 0, 0, 1700000000000)"
            )
            sql.execSQL(
                "INSERT INTO water_logs (amountMl, drinkType, timestamp, dateString) VALUES (500, 'Water', 1700000000000, '2026-12-02')"
            )
        }

        // Open with Room at v30 using MIGRATION_24_30 and NO destructive fallback
        val migrated = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(*AppDatabase.ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()
        openDb = migrated

        val dao = migrated.habitFlowDao()
        val habits = dao.getAllHabitsOnce()
        val completions = dao.getAllCompletionsOnce()
        val routines = dao.getAllRoutineItemsOnce()
        val tasks = dao.getAllTasksOnce()
        val water = dao.getAllWaterLogsOnce()

        assertEquals(1, habits.size)
        assertEquals("Morning Meditation", habits.first().title)
        assertEquals(2, completions.size)
        assertEquals(1, routines.size)
        assertEquals("Sunlight", routines.first().title)
        assertEquals(1, tasks.size)
        assertEquals("Ship 2.1", tasks.first().title)
        assertEquals(1, water.size)
        assertEquals(500, water.first().amountMl)

        migrated.close()
        openDb = null
        context.deleteDatabase(dbName)
    }

    @Test
    fun upsertHabit_editingExistingHabit_preservesCompletionHistory() = runTest {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        openDb = db
        val dao = db.habitFlowDao()
        val repo = HabitFlowRepository(dao)

        val original = HabitEntity(id = "habit_edit_test", title = "Read 10 Pages", frequencyPerWeek = 7)
        repo.upsertHabit(original)
        dao.insertCompletion(CompletionEntity(habitId = original.id, dateString = "2026-12-01"))
        dao.insertCompletion(CompletionEntity(habitId = original.id, dateString = "2026-12-02"))
        dao.insertCompletion(CompletionEntity(habitId = original.id, dateString = "2026-12-03"))

        // Edit the habit title & frequency — previously @Insert(REPLACE) triggered ON DELETE CASCADE!
        repo.upsertHabit(original.copy(title = "Read 25 Pages", frequencyPerWeek = 5))

        val savedHabits = dao.getAllHabitsOnce()
        val savedCompletions = dao.getAllCompletionsOnce()
        assertEquals(1, savedHabits.size)
        assertEquals("Read 25 Pages", savedHabits.first().title)
        assertEquals(5, savedHabits.first().frequencyPerWeek)
        assertEquals("Completions must survive habit edits", 3, savedCompletions.size)
    }

    @Test
    fun deleteHabit_cascadesToCompletions_andRestoreHabitWithCompletionsRecoversHistory() = runTest {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        openDb = db
        val dao = db.habitFlowDao()
        val repo = HabitFlowRepository(dao)

        val habit = HabitEntity(id = "habit_undo_test", title = "Stretch", frequencyPerWeek = 7)
        repo.upsertHabit(habit)
        dao.insertCompletion(CompletionEntity(habitId = habit.id, dateString = "2026-12-04"))
        dao.insertCompletion(CompletionEntity(habitId = habit.id, dateString = "2026-12-05"))

        val snapshotCompletions = repo.getCompletionsForHabit(habit.id)
        assertEquals(2, snapshotCompletions.size)

        repo.deleteHabit(habit)
        assertTrue(dao.getAllHabitsOnce().isEmpty())
        assertTrue(dao.getAllCompletionsOnce().isEmpty())

        // Undo restore recovers both habit and its completion history
        repo.restoreHabitWithCompletions(habit, snapshotCompletions)
        assertEquals(1, dao.getAllHabitsOnce().size)
        assertEquals(2, dao.getAllCompletionsOnce().size)
    }

    @Test
    fun uniqueIndex_preventsDuplicateCompletionsOnSameDate() = runTest {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        openDb = db
        val dao = db.habitFlowDao()

        val habit = HabitEntity(id = "habit_dedup", title = "Journal")
        dao.upsertHabit(habit)
        dao.insertCompletion(CompletionEntity(habitId = habit.id, dateString = "2026-12-05"))
        dao.insertCompletion(CompletionEntity(habitId = habit.id, dateString = "2026-12-05"))

        assertEquals(1, dao.getAllCompletionsOnce().size)
    }
}
