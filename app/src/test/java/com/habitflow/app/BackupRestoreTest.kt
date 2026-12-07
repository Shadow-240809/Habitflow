package com.habitflow.app

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.habitflow.app.data.backup.HabitFlowBackupManager
import com.habitflow.app.data.db.AppDatabase
import com.habitflow.app.data.db.CompletionEntity
import com.habitflow.app.data.db.HabitEntity
import com.habitflow.app.data.db.RoutineItemEntity
import com.habitflow.app.data.db.TaskEntity
import com.habitflow.app.data.db.WaterLogEntity
import com.habitflow.app.data.repository.HabitFlowRepository
import com.habitflow.app.ui.theme.CardStyle
import com.habitflow.app.ui.theme.ThemeConfig
import com.habitflow.app.ui.theme.ThemeMode
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Tests complete offline JSON Backup & Restore lifecycle:
 * - Full 5-table + ThemeConfig export/import round-trip
 * - Atomic transactional replacement preserving FK relationships
 * - Rejection of corrupted JSON, unsupported format versions, orphan FK completions, and invalid values
 * - Zero secrets/API keys leaked in backup output
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BackupRestoreTest {

    private lateinit var db: AppDatabase
    private lateinit var repository: HabitFlowRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = HabitFlowRepository(db.habitFlowDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun exportAndRestore_roundTripPreservesAllFiveCollectionsAndThemeConfig() = runTest {
        val h1 = HabitEntity(id = "h_meditate", title = "Meditate", iconKey = "meditate", colorArgb = 0xFF006874L, frequencyPerWeek = 7)
        val h2 = HabitEntity(id = "h_run", title = "Run 5K", iconKey = "run", colorArgb = 0xFF1B6B4FL, frequencyPerWeek = 3)
        repository.upsertHabit(h1)
        repository.upsertHabit(h2)
        repository.setHabitCompletion(h1.id, true, "2026-12-01")
        repository.setHabitCompletion(h1.id, true, "2026-12-02")
        repository.setHabitCompletion(h2.id, true, "2026-12-02")
        repository.upsertRoutineItem(RoutineItemEntity(title = "Morning Stretch", block = "Morning", timeString = "07:15", isCompleted = true, lastCompletedDate = "2026-12-02"))
        repository.upsertTask(TaskEntity(title = "Prepare quarterly review", notes = "Include metrics", priority = "High", isCompleted = false, sortOrder = 0))
        repository.addWater(500, "Water", "2026-12-02")
        repository.addWater(250, "Tea", "2026-12-02")

        val theme = ThemeConfig(
            seedColorArgb = 0xFF6750A4L,
            themeMode = ThemeMode.DARK,
            pureBlackAmoled = true,
            cardStyle = CardStyle.GLASS,
            dailyWaterGoalMl = 3000,
            hasCompletedOnboarding = true
        )

        val snapshot = repository.captureBackupSnapshot()
        val exportedJson = HabitFlowBackupManager.exportToJson(
            habits = snapshot.habits,
            completions = snapshot.completions,
            routineItems = snapshot.routineItems,
            tasks = snapshot.tasks,
            waterLogs = snapshot.waterLogs,
            themeConfig = theme
        )

        // Verify metadata & ensure zero secrets/credentials are ever present
        assertTrue(exportedJson.contains("\"formatVersion\": 1"))
        assertTrue(exportedJson.contains("\"createdAtIso\""))
        assertFalse(exportedJson.contains("apiKey", ignoreCase = true))
        assertFalse(exportedJson.contains("secret", ignoreCase = true))
        assertFalse(exportedJson.contains("password", ignoreCase = true))

        // Overwrite DB with completely different temporary data before restoring
        repository.restoreBackupAtomically(
            habits = listOf(HabitEntity(id = "temp_only", title = "Temp Habit")),
            completions = emptyList(),
            routineItems = emptyList(),
            tasks = emptyList(),
            waterLogs = emptyList()
        )
        assertEquals(1, repository.captureBackupSnapshot().habits.size)

        // Parse, validate, and restore atomically
        val parsed = HabitFlowBackupManager.parseAndValidate(exportedJson)
        assertTrue("Expected valid backup parse, got: ${parsed.exceptionOrNull()}", parsed.isSuccess)
        val validated = parsed.getOrThrow()

        assertEquals(2, validated.summary.habitCount)
        assertEquals(3, validated.summary.completionCount)
        assertEquals(1, validated.summary.routineCount)
        assertEquals(1, validated.summary.taskCount)
        assertEquals(2, validated.summary.waterLogCount)
        assertTrue(validated.summary.includesThemeConfig)

        repository.restoreBackupAtomically(
            habits = validated.habits,
            completions = validated.completions,
            routineItems = validated.routineItems,
            tasks = validated.tasks,
            waterLogs = validated.waterLogs
        )

        val restored = repository.captureBackupSnapshot()
        assertEquals(2, restored.habits.size)
        assertEquals(3, restored.completions.size)
        assertEquals(1, restored.routineItems.size)
        assertEquals("Morning Stretch", restored.routineItems.first().title)
        assertEquals(1, restored.tasks.size)
        assertEquals("Prepare quarterly review", restored.tasks.first().title)
        assertEquals(2, restored.waterLogs.size)
        assertEquals(750, restored.waterLogs.sumOf { it.amountMl })
        assertNotNull(validated.themeConfig)
        assertEquals(3000, validated.themeConfig?.dailyWaterGoalMl)
        assertEquals(ThemeMode.DARK, validated.themeConfig?.themeMode)
        assertTrue(validated.themeConfig?.pureBlackAmoled == true)
    }

    @Test
    fun parseAndValidate_rejectsCorruptedJson_andLeavesDatabaseUntouched() = runTest {
        repository.upsertHabit(HabitEntity(id = "keep_me", title = "Existing Habit"))

        val result = HabitFlowBackupManager.parseAndValidate("{not valid json!!!")
        assertTrue(result.isFailure)

        // Existing data remains completely intact
        assertEquals(1, repository.captureBackupSnapshot().habits.size)
        assertEquals("Existing Habit", repository.captureBackupSnapshot().habits.first().title)
    }

    @Test
    fun parseAndValidate_rejectsUnsupportedFutureFormatVersion() {
        val futureJson = """
            {
              "app": "HabitFlow",
              "formatVersion": 99,
              "createdAtMillis": 1700000000000,
              "createdAtIso": "2026-12-05T00:00:00Z",
              "habits": []
            }
        """.trimIndent()

        val result = HabitFlowBackupManager.parseAndValidate(futureJson)
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message?.contains("newer version") == true)
    }

    @Test
    fun parseAndValidate_rejectsOrphanedCompletionForeignKeyViolation() {
        val orphanJson = """
            {
              "app": "HabitFlow",
              "formatVersion": 1,
              "createdAtMillis": 1700000000000,
              "createdAtIso": "2026-12-05T00:00:00Z",
              "habits": [
                { "id": "h1", "title": "Hydrate" }
              ],
              "completions": [
                { "habitId": "missing_habit_id", "dateString": "2026-12-05" }
              ]
            }
        """.trimIndent()

        val result = HabitFlowBackupManager.parseAndValidate(orphanJson)
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message?.contains("foreign-key") == true)
    }

    @Test
    fun parseAndValidate_rejectsNegativeWaterAmount() {
        val invalidWaterJson = """
            {
              "app": "HabitFlow",
              "formatVersion": 1,
              "createdAtMillis": 1700000000000,
              "createdAtIso": "2026-12-05T00:00:00Z",
              "waterLogs": [
                { "amountMl": -250, "drinkType": "Water", "dateString": "2026-12-05" }
              ]
            }
        """.trimIndent()

        val result = HabitFlowBackupManager.parseAndValidate(invalidWaterJson)
        assertTrue(result.isFailure)
    }
}
