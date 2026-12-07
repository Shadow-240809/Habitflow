package com.habitflow.app

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.habitflow.app.data.StreakCalculator
import com.habitflow.app.data.db.AppDatabase
import com.habitflow.app.data.db.HabitEntity
import com.habitflow.app.data.db.RoutineItemEntity
import com.habitflow.app.data.db.TaskEntity
import com.habitflow.app.data.repository.HabitFlowRepository
import com.habitflow.app.ui.theme.GlassConfig
import com.habitflow.app.ui.theme.GlassStyleMode
import com.habitflow.app.ui.theme.ThemeConfig
import com.habitflow.app.ui.theme.WallpaperConfig
import com.habitflow.app.ui.theme.WallpaperDisplayScope
import com.habitflow.app.ui.theme.WallpaperSourceType
import com.habitflow.app.ui.wallpaper.WallpaperColorExtractor
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Domain & Repository tests covering:
 * - Daily & weekly streak calculations (including grace day and leap/month boundaries)
 * - Monthly completion percentage (past, current elapsed days, future, and weekly-frequency scaling)
 * - Habit completion toggle, Task creation/completion/reordering, Water logging/deletion, Routine completion
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HabitFlowDomainTest {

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
    fun dailyStreak_countsConsecutiveDays_withYesterdayGraceAndBestStreak() {
        val dates = setOf(
            "2026-11-10", "2026-11-11", "2026-11-12", "2026-11-13", "2026-11-14", // 5-day best run
            "2026-12-02", "2026-12-03", "2026-12-04" // 3-day active streak with today=Dec 5 not logged yet
        )
        val info = StreakCalculator.calculateStreak(dates, frequencyPerWeek = 7, referenceDate = "2026-12-05")
        assertFalse(info.isWeeklyMode)
        assertEquals(3, info.currentStreak)
        assertEquals(5, info.bestStreak)
    }

    @Test
    fun weeklyStreak_countsConsecutiveMetWeeks() {
        // 2026-11-23..29 (Mon..Sun) = 3 completions; 2026-11-30..2026-12-06 (Mon..Sun) = 3 completions
        val dates = setOf(
            "2026-11-23", "2026-11-25", "2026-11-27",
            "2026-11-30", "2026-12-02", "2026-12-04"
        )
        val info = StreakCalculator.calculateStreak(dates, frequencyPerWeek = 3, referenceDate = "2026-12-05")
        assertTrue(info.isWeeklyMode)
        assertEquals(2, info.currentStreak)
        assertEquals(2, info.bestStreak)
        assertEquals(3, info.thisWeekCount)
    }

    @Test
    fun monthCompletionPercentage_usesElapsedDaysForCurrentMonth_andScalesWeeklyHabits() {
        // Reference date: 2026-12-05 (5 elapsed days in December)
        val dailyDates = setOf("2026-12-01", "2026-12-02", "2026-12-03", "2026-12-04", "2026-12-05")
        assertEquals(
            100,
            StreakCalculator.monthCompletionPercentage(dailyDates, 2026, 12, 7, "2026-12-05")
        )

        // Future month (Jan 2027) -> 0%
        assertEquals(
            0,
            StreakCalculator.monthCompletionPercentage(dailyDates, 2027, 1, 7, "2026-12-05")
        )

        // Past month (Nov 2026 has 30 days): 15/30 = 50% for daily habit
        val novDates = (1..15).map { StreakCalculator.formatDate(2026, 11, it) }.toSet()
        assertEquals(
            50,
            StreakCalculator.monthCompletionPercentage(novDates, 2026, 11, 7, "2026-12-05")
        )

        // Weekly habit (3x/wk) in a 30-day past month: expected = 30 * (3/7) = 12.86; 13 completions -> 100%
        val weeklyNovDates = (1..13).map { StreakCalculator.formatDate(2026, 11, it) }.toSet()
        assertEquals(
            100,
            StreakCalculator.monthCompletionPercentage(weeklyNovDates, 2026, 11, 3, "2026-12-05")
        )
    }

    @Test
    fun habitCompletionToggle_togglesOnAndOffCleanly() = runTest {
        val habit = HabitEntity(id = "h_toggle", title = "Walk 30m")
        repository.upsertHabit(habit)

        val first = repository.toggleHabitCompletion(habit.id, "2026-12-05")
        assertTrue(first)
        assertEquals(1, repository.captureBackupSnapshot().completions.size)

        val second = repository.toggleHabitCompletion(habit.id, "2026-12-05")
        assertFalse(second)
        assertEquals(0, repository.captureBackupSnapshot().completions.size)
    }

    @Test
    fun tasks_creationCompletionAndReordering_persistAccurately() = runTest {
        val id1 = repository.upsertTask(TaskEntity(title = "Task A", priority = "High", sortOrder = 0))
        val id2 = repository.upsertTask(TaskEntity(title = "Task B", priority = "Medium", sortOrder = 1))
        val id3 = repository.upsertTask(TaskEntity(title = "Task C", priority = "Low", sortOrder = 2))

        val initial = repository.captureBackupSnapshot().tasks
        assertEquals(listOf("Task A", "Task B", "Task C"), initial.map { it.title })

        // Reorder: move Task C to the top
        val reordered = listOf(initial[2], initial[0], initial[1])
        repository.reorderTasks(reordered)

        val afterReorder = repository.captureBackupSnapshot().tasks
        assertEquals(listOf("Task C", "Task A", "Task B"), afterReorder.map { it.title })
        assertEquals(listOf(0, 1, 2), afterReorder.map { it.sortOrder })

        // Complete Task A
        val taskA = afterReorder.first { it.id == id1 }
        repository.upsertTask(taskA.copy(isCompleted = true))
        val afterComplete = repository.captureBackupSnapshot().tasks
        assertTrue(afterComplete.first { it.id == id1 }.isCompleted)
        assertFalse(afterComplete.first { it.id == id2 }.isCompleted)
        assertFalse(afterComplete.first { it.id == id3 }.isCompleted)
    }

    @Test
    fun waterLogging_clampsNonPositiveInputs_andDeletionNeverProducesNegativeTotal() = runTest {
        val id1 = repository.addWater(250, "Water", "2026-12-05")
        val id2 = repository.addWater(500, "Tea", "2026-12-05")
        repository.addWater(-100, "Water", "2026-12-05") // clamped to 10 ml minimum

        val logs = repository.captureBackupSnapshot().waterLogs
        assertEquals(3, logs.size)
        assertEquals(760, logs.sumOf { it.amountMl })
        assertTrue(logs.all { it.amountMl > 0 })

        repository.deleteWaterLogById(id2)
        repository.deleteWaterLogById(id1)
        val remaining = repository.captureBackupSnapshot().waterLogs
        assertEquals(1, remaining.size)
        assertTrue(remaining.sumOf { it.amountMl } >= 0)
    }

    @Test
    fun routineCompletion_togglesForToday_andResetsNaturallyNextDay() = runTest {
        val id = repository.upsertRoutineItem(
            RoutineItemEntity(title = "Sunlight", block = "Morning", timeString = "07:00")
        )
        val created = repository.captureBackupSnapshot().routineItems.first { it.id == id }
        assertFalse(created.isCompleted)

        repository.toggleRoutineItem(created, today = "2026-12-05")
        val doneToday = repository.captureBackupSnapshot().routineItems.first { it.id == id }
        assertTrue(doneToday.isCompleted)
        assertEquals("2026-12-05", doneToday.lastCompletedDate)

        // On the next calendar day, item is not done for "2026-12-06"; toggling marks it done for the new day
        repository.toggleRoutineItem(doneToday, today = "2026-12-06")
        val doneTomorrow = repository.captureBackupSnapshot().routineItems.first { it.id == id }
        assertTrue(doneTomorrow.isCompleted)
        assertEquals("2026-12-06", doneTomorrow.lastCompletedDate)
    }

    @Test
    fun glassConfig_preservesLegacyJsonDefaults_andHonorsReduceTransparency() {
        val legacyJson = """{"enabled":true,"blurAmount":0.6,"tintOpacity":0.25}"""
        val parsed = GlassConfig.fromJson(legacyJson).getOrThrow()
        assertTrue(parsed.enabled)
        assertEquals(GlassStyleMode.REGULAR, parsed.styleMode)
        assertFalse(parsed.reduceTransparency)

        val clearConfig = parsed.copy(styleMode = GlassStyleMode.CLEAR)
        val roundTripped = GlassConfig.fromJson(clearConfig.toJson()).getOrThrow()
        assertEquals(GlassStyleMode.CLEAR, roundTripped.styleMode)

        assertTrue(ThemeConfig(glass = clearConfig).isGlassActive)
        assertFalse(ThemeConfig(glass = clearConfig.copy(reduceTransparency = true)).isGlassActive)
        assertTrue(ThemeConfig().isGlassActive)
        assertFalse(ThemeConfig(glass = GlassConfig(enabled = false)).isGlassActive)
    }

    @Test
    fun wallpaperConfig_scopeVisibilityClamping_andLegacyThemeJsonCompatibility() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val legacyThemeJson = """{"userName":"Alex","dailyWaterGoalMl":2200}"""
        val decoded = json.decodeFromString<ThemeConfig>(legacyThemeJson)
        assertEquals(WallpaperSourceType.NONE, decoded.wallpaper.sourceType)
        assertFalse(decoded.wallpaper.isActive)

        val clamped = WallpaperConfig(
            sourceType = WallpaperSourceType.CURATED_ART,
            presetId = "alpine_mist",
            blurRadiusDp = 99f,
            lightDimming = -0.5f,
            darkDimming = 2.0f
        ).sanitized()
        assertEquals(28f, clamped.blurRadiusDp, 0.001f)
        assertEquals(0f, clamped.lightDimming, 0.001f)
        assertEquals(0.85f, clamped.darkDimming, 0.001f)

        val allScreens = clamped.copy(displayScope = WallpaperDisplayScope.ALL_SCREENS)
        assertTrue(allScreens.isVisibleOnRoute("settings", isOnboarding = false))
        assertTrue(allScreens.isVisibleOnRoute("home", isOnboarding = true))

        val mainTabsOnly = clamped.copy(displayScope = WallpaperDisplayScope.MAIN_TABS_ONLY)
        assertTrue(mainTabsOnly.isVisibleOnRoute("habits", isOnboarding = false))
        assertFalse(mainTabsOnly.isVisibleOnRoute("settings", isOnboarding = false))
        assertFalse(mainTabsOnly.isVisibleOnRoute("home", isOnboarding = true))

        val homeOnly = clamped.copy(displayScope = WallpaperDisplayScope.HOME_ONLY)
        assertTrue(homeOnly.isVisibleOnRoute("home", isOnboarding = false))
        assertFalse(homeOnly.isVisibleOnRoute("water", isOnboarding = false))

        val emptyCustomPhoto = WallpaperConfig(sourceType = WallpaperSourceType.CUSTOM_PHOTO, customPhotoPath = null)
        assertFalse(emptyCustomPhoto.isActive)
    }

    @Test
    fun wallpaperColorExtractor_extractsChromaticAccentOverNeutralBackground() {
        val neutralWhite = 0xFFFDFDFD.toInt()
        val neutralBlack = 0xFF0A0A0A.toInt()
        val emeraldAccent = 0xFF1E8E64.toInt()
        val pixels = IntArray(100) { idx ->
            when {
                idx < 40 -> neutralWhite
                idx < 70 -> neutralBlack
                else -> emeraldAccent
            }
        }
        val extracted = WallpaperColorExtractor.extractDominantAccentFromPixels(pixels)
        val r = ((extracted shr 16) and 0xFF).toInt()
        val g = ((extracted shr 8) and 0xFF).toInt()
        val b = (extracted and 0xFF).toInt()
        // Green channel must dominate red and blue for the emerald sample
        assertTrue("Expected green-dominant accent, got r=$r g=$g b=$b", g > r && g > b)
    }
}
