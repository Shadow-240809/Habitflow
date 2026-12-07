package com.habitflow.app

import com.habitflow.app.data.HabitScheduleEngine
import com.habitflow.app.data.HabitTimeFormatter
import com.habitflow.app.data.SmartTitleParser
import com.habitflow.app.data.StreakCalculator
import com.habitflow.app.data.backup.HabitDataImporter
import com.habitflow.app.data.db.CompletionEntity
import com.habitflow.app.data.db.HabitEntity
import com.habitflow.app.data.db.HabitIntervalType
import com.habitflow.app.data.db.HabitKind
import com.habitflow.app.data.db.VacationPeriod
import com.habitflow.app.ui.components.HabitIconCatalog
import com.habitflow.app.ui.components.HabitIconCategory
import com.habitflow.app.ui.theme.HabitCategory
import com.habitflow.app.ui.theme.ThemeConfig
import com.habitflow.app.widget.WidgetThemeChoice
import com.habitflow.app.widget.WidgetVisualConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class StreakParityUnitTest {

    @Test
    fun quantitativeAndAvoidHabitMetricsComputeCorrectly() {
        val today = "2026-12-07"
        val anchorEpoch = StreakCalculator.toEpochDay("2026-12-04")!!
        val createdMillis = Calendar.getInstance().apply {
            clear()
            set(2026, 11, 4, 9, 0, 0)
        }.timeInMillis

        val quantHabit = HabitEntity(
            id = "q1",
            title = "Read",
            habitKind = HabitKind.QUANTITATIVE.name,
            perDayTarget = 20.0,
            unitLabel = "pages",
            incrementAmount = 5.0,
            createdAt = createdMillis
        )
        val comps = mapOf(
            "2026-12-05" to CompletionEntity(habitId = "q1", dateString = "2026-12-05", amount = 20.0),
            "2026-12-06" to CompletionEntity(habitId = "q1", dateString = "2026-12-06", amount = 25.0),
            "2026-12-07" to CompletionEntity(habitId = "q1", dateString = "2026-12-07", amount = 10.0)
        )
        val quantMetrics = HabitScheduleEngine.calculateHabitMetrics(quantHabit, comps, today)
        assertEquals(2, quantMetrics.streak.currentStreak)
        assertFalse(quantMetrics.isDoneOnToday)
        assertEquals(10.0, quantMetrics.todayAmount, 0.001)
        assertTrue(quantMetrics.strengthPct in 1..100)

        val avoidHabit = HabitEntity(
            id = "a1",
            title = "No Sugar",
            habitKind = HabitKind.AVOID.name,
            dailyCost = 4.0,
            createdAt = createdMillis
        )
        val avoidComps = mapOf(
            "2026-12-05" to CompletionEntity(habitId = "a1", dateString = "2026-12-05", amount = 1.0)
        )
        val avoidMetrics = HabitScheduleEngine.calculateHabitMetrics(avoidHabit, avoidComps, today)
        // Dec 4 clean, Dec 5 relapse, Dec 6 & Dec 7 clean = 2d streak, 3 clean days out of 4
        assertEquals(2, avoidMetrics.streak.currentStreak)
        assertEquals(3, avoidMetrics.cleanDays)
        assertEquals(12.0, avoidMetrics.moneySaved, 0.001)
        assertTrue(anchorEpoch > 0)
    }

    @Test
    fun vacationAndSecondChanceProtectStreakAcrossMissedDays() {
        val createdMillis = Calendar.getInstance().apply {
            clear()
            set(2026, 10, 1, 9, 0, 0)
        }.timeInMillis

        // 30 consecutive days (Nov 1..Nov 30) earns 1 Second Chance; skip Dec 1, resume Dec 2..Dec 4
        val dates = ((0 until 30).map { d ->
            val e = StreakCalculator.toEpochDay("2026-11-01")!! + d
            val s = StreakCalculator.epochDayToDateString(e)
            s to CompletionEntity(habitId = "s1", dateString = s, amount = 1.0)
        } + listOf("2026-12-02", "2026-12-03", "2026-12-04").map { s ->
            s to CompletionEntity(habitId = "s1", dateString = s, amount = 1.0)
        }).toMap()

        val habit = HabitEntity(
            id = "s1",
            title = "Run",
            vacationsJson = HabitEntity.encodeVacations(listOf(VacationPeriod("2026-12-05", "2026-12-06"))),
            createdAt = createdMillis
        )
        val metrics = HabitScheduleEngine.calculateHabitMetrics(
            habit = habit,
            completions = dates,
            todayDateString = "2026-12-07",
            secondChancesEnabled = true
        )
        assertEquals(33, metrics.streak.currentStreak)
        assertTrue("2026-12-01" in metrics.savedDates)
    }

    @Test
    fun weekdayAndEveryXDaysSchedulingWorksAccurately() {
        val createdMillis = Calendar.getInstance().apply {
            clear()
            set(2026, 11, 1, 9, 0, 0) // Dec 1, 2026 = Tuesday (ISO 2)
        }.timeInMillis
        val weekdayHabit = HabitEntity(
            id = "w1",
            title = "MWF Lift",
            intervalType = HabitIntervalType.WEEKDAYS.name,
            scheduleWeekdaysCsv = "1,3,5",
            createdAt = createdMillis
        )
        assertFalse(HabitScheduleEngine.isScheduledOn(weekdayHabit, "2026-12-01")) // Tue
        assertTrue(HabitScheduleEngine.isScheduledOn(weekdayHabit, "2026-12-02"))  // Wed

        val every3Days = HabitEntity(
            id = "e1",
            title = "Water Plants",
            intervalType = HabitIntervalType.EVERY_X_DAYS.name,
            scheduleEveryDays = 3,
            fromLastDone = false,
            createdAt = createdMillis
        )
        assertTrue(HabitScheduleEngine.isScheduledOn(every3Days, "2026-12-01"))
        assertFalse(HabitScheduleEngine.isScheduledOn(every3Days, "2026-12-02"))
        assertTrue(HabitScheduleEngine.isScheduledOn(every3Days, "2026-12-04"))
    }

    @Test
    fun smartTitleParserExtractsScheduleTimeAndSpacedRepetition() {
        val now = Calendar.getInstance().apply {
            clear()
            set(2026, 11, 7, 10, 0, 0)
        }.timeInMillis
        val parsed = SmartTitleParser.parse("Deep review tomorrow at 6pm spaced review", now)
        assertNotNull(parsed)
        assertEquals("Deep review", parsed!!.cleanTitle)
        assertEquals(18 * 60, parsed.dueTimeMinutes)
        assertEquals("SPACED:1", parsed.repeatRule)
        assertEquals("SPACED:2", SmartTitleParser.advanceRepeatRule(parsed.repeatRule))
    }

    @Test
    fun importerParsesCsvAndJsonFormatsOffline() {
        val csv = """
            HabitName,Date,Status
            Meditation,2026-12-05,1
            Meditation,2026-12-06,1
        """.trimIndent()
        val csvRes = HabitDataImporter.parseBytes(csv.toByteArray())
        assertEquals(1, csvRes.habits.size)
        assertEquals("Meditation", csvRes.habits.first().title)
        assertEquals(2, csvRes.completions.size)

        val json = """
            {"habits":[{"name":"Read","colorHex":"#3B82F6","completions":["2026-12-05","2026-12-07"]}]}
        """.trimIndent()
        val jsonRes = HabitDataImporter.parseBytes(json.toByteArray())
        assertEquals(1, jsonRes.habits.size)
        assertEquals("Read", jsonRes.habits.first().title)
        assertEquals(2, jsonRes.completions.size)
    }

    @Test
    fun weekDatesAnchoredAndMonthLayoutHonorWeekStart() {
        val monAnchored = StreakCalculator.weekDatesAnchored("2026-12-07", weekStartIso = 1)
        assertEquals("2026-12-07", monAnchored.first().first)
        assertEquals("Mon", monAnchored.first().second)

        val sunAnchored = StreakCalculator.weekDatesAnchored("2026-12-07", weekStartIso = 7)
        assertEquals("2026-12-06", sunAnchored.first().first)
        assertEquals("Sun", sunAnchored.first().second)

        // Dec 1, 2026 is Tuesday -> Monday-first offset = 1, Sunday-first offset = 2
        val (daysMon, offsetMon) = StreakCalculator.monthLayout(2026, 12, weekStartIso = 1)
        assertEquals(31, daysMon)
        assertEquals(1, offsetMon)
        val (_, offsetSun) = StreakCalculator.monthLayout(2026, 12, weekStartIso = 7)
        assertEquals(2, offsetSun)
    }

    @Test
    fun expandedHabitIconAndEmojiCatalogResolvesCategoriesAndAliases() {
        assertTrue(HabitIconCatalog.ALL_ICONS.size >= 130)
        assertEquals(11, HabitIconCategory.entries.size)
        HabitIconCategory.entries.forEach { cat ->
            assertTrue("Category ${cat.label} has icons", HabitIconCatalog.searchIcons("", cat).isNotEmpty())
            assertTrue("Category ${cat.label} has emojis", HabitIconCatalog.emojisForCategory(cat).isNotEmpty())
        }

        // Streak/Lucide aliases resolve cleanly to vector icons and categories
        assertEquals("fitness", HabitIconCatalog.resolveIconEntry("dumbbell")?.key)
        assertEquals("water", HabitIconCatalog.resolveIconEntry("glassWater")?.key)
        assertEquals("spark", HabitIconCatalog.resolveIconEntry("sparkles")?.key)
        assertEquals("savings", HabitIconCatalog.resolveIconEntry("piggyBank")?.key)
        assertEquals(HabitCategory.MOVEMENT, HabitCategory.forIconKey("dumbbell"))
        assertEquals(HabitCategory.FOCUS, HabitCategory.forIconKey("savings"))

        // Emojis classify without throwing and distinguish cleanly from vector keys
        assertTrue(HabitIconCatalog.isEmojiIconKey("🏋️"))
        assertFalse(HabitIconCatalog.isEmojiIconKey("fitness"))
        assertEquals(HabitIconCategory.FOOD, HabitIconCatalog.categoryForKey("🥑"))
        assertEquals(HabitCategory.MOVEMENT, HabitCategory.forIconKey("🥑"))
    }

    @Test
    fun streakTimeLogicHandlesCutoffHourScheduledWeekdaysAndHourlyRepeats() {
        // 1. Formatting 12h/24h, storage, durations & time range
        assertEquals("09:05", HabitTimeFormatter.formatStorageClock(9 * 60 + 5))
        assertEquals("9:05 AM", HabitTimeFormatter.formatClockDisplay(9 * 60 + 5, is24Hour = false))
        assertEquals("21:30", HabitTimeFormatter.formatClockDisplay(21 * 60 + 30, is24Hour = true))
        assertEquals("1h 30m", HabitTimeFormatter.formatDuration(90))
        assertEquals("9:00 AM – 9:30 AM", HabitTimeFormatter.formatTimeRange(9 * 60, 30, is24Hour = false))

        // 2. Post-midnight creation (Dec 8, 01:30 AM) with cutoffHour = 4 anchors on Dec 7!
        val postMidnightCal = Calendar.getInstance().apply {
            clear()
            set(2026, 11, 8, 1, 30, 0)
        }
        val anchorWithCutoff = StreakCalculator.dateStringFromMillis(postMidnightCal.timeInMillis, cutoffHour = 4)
        assertEquals("2026-12-07", anchorWithCutoff)

        val nightHabit = HabitEntity(
            id = "night1",
            title = "Night Reading",
            createdAt = postMidnightCal.timeInMillis
        )
        val anchorDate = HabitScheduleEngine.anchorDateString(nightHabit, emptyMap(), cutoffHour = 4)
        assertEquals("2026-12-07", anchorDate)
        val nightMetrics = HabitScheduleEngine.calculateHabitMetrics(
            habit = nightHabit,
            completions = mapOf("2026-12-07" to CompletionEntity(habitId = "night1", dateString = "2026-12-07")),
            todayDateString = "2026-12-07",
            cutoffHour = 4
        )
        assertTrue(nightMetrics.isDoneOnToday)
        assertEquals(1, nightMetrics.streak.currentStreak)

        // 3. Weekday-only habit reminder skips unscheduled days (Mon=2026-12-07, Wed=2026-12-09)
        val monMorning = Calendar.getInstance().apply {
            clear()
            set(2026, 11, 7, 10, 0, 0) // Dec 7, 2026 is Monday; 10:00 > 08:00 start -> should pick Wed Dec 9
        }.timeInMillis
        val mwfHabit = HabitEntity(
            id = "mwf",
            title = "MWF Gym",
            intervalType = HabitIntervalType.WEEKDAYS.name,
            scheduleWeekdaysCsv = "1,3,5",
            reminderEnabled = true,
            reminderTime = "08:00"
        )
        val nextTrigger = HabitTimeFormatter.nextScheduledTriggerMillis(
            nowMillis = monMorning,
            startMinute = 8 * 60,
            habit = mwfHabit
        )
        assertNotNull(nextTrigger)
        assertEquals("2026-12-09", StreakCalculator.dateStringFromMillis(nextTrigger!!))

        // 4. Hourly repeat window picks next slot today (08:00 + every 2h -> 10:00 when now = 09:15)
        val mon915 = Calendar.getInstance().apply {
            clear()
            set(2026, 11, 7, 9, 15, 0)
        }.timeInMillis
        val waterHourly = HabitEntity(
            id = "wh",
            title = "Hydrate",
            reminderEnabled = true,
            reminderTime = "08:00",
            repeatEveryMinutes = 120,
            repeatUntilMinute = 20 * 60
        )
        val nextHourly = HabitTimeFormatter.nextScheduledTriggerMillis(
            nowMillis = mon915,
            startMinute = 8 * 60,
            habit = waterHourly
        )
        assertNotNull(nextHourly)
        val calOut = Calendar.getInstance().apply { timeInMillis = nextHourly!! }
        assertEquals(10, calOut.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, calOut.get(Calendar.MINUTE))
    }

    @Test
    fun focusPomodoroCustomTimeAndDialSnapWorkAccurately() {
        // 1. Countdown formatting (sub-hour MM:SS vs >= 1h H:MM:SS)
        assertEquals("00:00", HabitTimeFormatter.formatCountdown(0))
        assertEquals("25:00", HabitTimeFormatter.formatCountdown(25 * 60))
        assertEquals("1:30:00", HabitTimeFormatter.formatCountdown(90 * 60))

        // 2. End-at clock preview works in 12h & 24h
        val noonMillis = Calendar.getInstance().apply {
            clear()
            set(2026, 11, 8, 13, 15, 0)
        }.timeInMillis
        assertEquals("Ends 1:40 PM", HabitTimeFormatter.formatFocusEndAt(noonMillis, 25 * 60, is24Hour = false))
        assertEquals("Ends 13:40", HabitTimeFormatter.formatFocusEndAt(noonMillis, 25 * 60, is24Hour = true))

        // 3. FocusProfile parsing, bounds, Flowtime collapse & labels
        val pomo = HabitTimeFormatter.FocusProfile.parse("35:7:3")
        assertNotNull(pomo)
        assertEquals(35, pomo!!.safeTarget)
        assertEquals(7, pomo.safeBreak)
        assertEquals(3, pomo.safeRounds)
        assertEquals("35/7m • 3x", HabitTimeFormatter.formatFocusProfileLabel(pomo))

        val flow = HabitTimeFormatter.FocusProfile.parse("0:10:4")
        assertNotNull(flow)
        assertEquals(0, flow!!.safeTarget)
        assertEquals(0, flow.safeBreak)
        assertEquals(1, flow.safeRounds)
        assertEquals("Flowtime", HabitTimeFormatter.formatFocusProfileLabel(flow))

        // 4. Dial snap maps clockwise angles cleanly (quarter=30m, half=60m) & blocks 12h wraparound jump
        assertEquals(30, HabitTimeFormatter.snapFocusDialMinutes(Math.PI / 2.0, currentMinutes = 25))
        assertEquals(60, HabitTimeFormatter.snapFocusDialMinutes(Math.PI, currentMinutes = 30))
        assertEquals(120, HabitTimeFormatter.snapFocusDialMinutes(0.05, currentMinutes = 115))
        assertEquals(5, HabitTimeFormatter.snapFocusDialMinutes(2.0 * Math.PI - 0.05, currentMinutes = 5))
    }

    @Test
    fun widgetGlassOptionAndAlphaResolutionWorkAccurately() {
        val glassOn = WidgetVisualConfig(
            glassEnabled = true,
            themeChoice = WidgetThemeChoice.DARK,
            opacityPercent = 60
        )
        assertEquals(153, glassOn.resolvedAlphaByte())

        val glassOff = glassOn.copy(glassEnabled = false)
        assertEquals(255, glassOff.resolvedAlphaByte())

        val cfg = ThemeConfig(widgetGlassEnabled = false)
        assertFalse(cfg.widgetGlassEnabled)
    }

    @Test
    fun taskIconKeyAndGlassManualTonalTranslucentRoundTripAccurately() {
        // 1. TaskEntity supports empty default, Material icon keys, and emoji keys cleanly
        val plainTask = com.habitflow.app.data.db.TaskEntity(title = "Pay rent")
        assertEquals("", plainTask.iconKey)

        val iconTask = plainTask.copy(iconKey = "fitness")
        assertFalse(HabitIconCatalog.isEmojiIconKey(iconTask.iconKey))
        assertNotNull(HabitIconCatalog.resolveIconEntry(iconTask.iconKey))

        val emojiTask = plainTask.copy(iconKey = "🛒")
        assertTrue(HabitIconCatalog.isEmojiIconKey(emojiTask.iconKey))

        // 2. TaskBackupDto preserves iconKey and defaults safely when omitted in older backups
        val dto = com.habitflow.app.data.backup.HabitFlowBackupManager.TaskBackupDto(
            title = "Grocery run",
            iconKey = "🛒"
        )
        assertEquals("🛒", dto.iconKey)
        assertEquals("", com.habitflow.app.data.backup.HabitFlowBackupManager.TaskBackupDto(title = "Old").iconKey)

        // 3. GlassConfig supports independent manual Tonal Translucent & Auto 60 FPS toggles + legacy JSON decode
        val defaultGlass = com.habitflow.app.ui.theme.GlassConfig()
        assertFalse(defaultGlass.preferTonalTranslucent)
        assertTrue(defaultGlass.autoStepDown60Fps)

        val manualTonalOnly = com.habitflow.app.ui.theme.GlassConfig(
            preferTonalTranslucent = true,
            autoStepDown60Fps = false
        )
        val roundTripped = com.habitflow.app.ui.theme.GlassConfig.fromJson(manualTonalOnly.toJson()).getOrThrow()
        assertTrue(roundTripped.preferTonalTranslucent)
        assertFalse(roundTripped.autoStepDown60Fps)

        val legacyParsed = com.habitflow.app.ui.theme.GlassConfig.fromJson(
            """{"enabled":true,"autoStepDown60Fps":false}"""
        ).getOrThrow()
        assertFalse(legacyParsed.preferTonalTranslucent)
        assertFalse(legacyParsed.autoStepDown60Fps)
    }
}
