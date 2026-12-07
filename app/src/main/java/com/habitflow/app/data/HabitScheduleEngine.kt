package com.habitflow.app.data

import androidx.compose.runtime.Immutable
import com.habitflow.app.data.db.CompletionEntity
import com.habitflow.app.data.db.HabitEntity
import com.habitflow.app.data.db.HabitIntervalType
import com.habitflow.app.data.db.HabitKind
import kotlin.math.pow

@Immutable
data class HabitDetailedMetrics(
    val streak: HabitStreakInfo,
    val isDoneOnToday: Boolean,
    val isRelapseToday: Boolean,
    val isScheduledToday: Boolean,
    val isPausedToday: Boolean,
    val todayAmount: Double,
    val checkedStepsToday: Set<String>,
    val strengthPct: Int,
    val totalCompletions: Int,
    val totalAmount: Double,
    val thisMonthCount: Int,
    val secondChancesLeft: Int,
    val savedDates: Set<String>,
    val cleanDays: Int,
    val moneySaved: Double
)

@Immutable
data class PerfectDaySummary(
    val perfectDaysTotal: Int,
    val currentPerfectStreak: Int,
    val bestPerfectStreak: Int
)

/**
 * Pure Kotlin domain engine implementing Streak-style scheduling, vacation protection,
 * second chances, quantitative/avoid tracking, strength score (half-life decay), and insights.
 */
object HabitScheduleEngine {

    private const val STRENGTH_HALF_LIFE_DAYS = 12.0
    private const val STRENGTH_WINDOW_DAYS = 90
    private const val CHANCE_MILESTONE_DAYS = 30
    private const val CHANCE_CAP = 3

    fun anchorDateString(
        habit: HabitEntity,
        completions: Map<String, CompletionEntity>,
        cutoffHour: Int = 0
    ): String {
        val createdDate = StreakCalculator.dateStringFromMillis(habit.createdAt, cutoffHour)
        val createdEpoch = StreakCalculator.toEpochDay(createdDate) ?: Long.MAX_VALUE
        val earliestComp = completions.keys.minOfOrNull { StreakCalculator.toEpochDay(it) ?: Long.MAX_VALUE }
        val chosen = minOf(createdEpoch, earliestComp ?: createdEpoch)
        return StreakCalculator.epochDayToDateString(chosen)
    }

    fun isPausedOn(habit: HabitEntity, dateString: String): Boolean {
        val targetEpoch = StreakCalculator.toEpochDay(dateString) ?: return false
        return habit.vacations.any { vac ->
            val startEpoch = StreakCalculator.toEpochDay(vac.startDate) ?: return@any false
            val endEpoch = vac.endDate?.let { StreakCalculator.toEpochDay(it) } ?: Long.MAX_VALUE
            targetEpoch in startEpoch..endEpoch
        }
    }

    fun isScheduledOn(
        habit: HabitEntity,
        dateString: String,
        completedDates: Set<String> = emptySet(),
        cutoffHour: Int = 0
    ): Boolean {
        return when (habit.parsedInterval) {
            HabitIntervalType.DAILY,
            HabitIntervalType.WEEKLY,
            HabitIntervalType.MONTHLY -> true
            HabitIntervalType.WEEKDAYS -> {
                val allowed = habit.scheduledWeekdays
                if (allowed.isEmpty()) true else StreakCalculator.isoWeekday(dateString) in allowed
            }
            HabitIntervalType.EVERY_X_DAYS -> {
                val span = habit.scheduleEveryDays.coerceAtLeast(1)
                val targetEpoch = StreakCalculator.toEpochDay(dateString) ?: return true
                val startDate = StreakCalculator.dateStringFromMillis(habit.createdAt, cutoffHour)
                val startEpoch = StreakCalculator.toEpochDay(startDate) ?: return true
                if (targetEpoch < startEpoch) return false
                if (!habit.fromLastDone) {
                    (targetEpoch - startEpoch) % span == 0L
                } else {
                    val lastBefore = completedDates
                        .mapNotNull { StreakCalculator.toEpochDay(it) }
                        .filter { it < targetEpoch }
                        .maxOrNull()
                    if (lastBefore == null || lastBefore < startEpoch) true
                    else (targetEpoch - lastBefore) >= span
                }
            }
        }
    }

    fun dayProgressFraction(habit: HabitEntity, entry: CompletionEntity?): Double {
        return when (habit.parsedKind) {
            HabitKind.AVOID -> if (entry != null) 0.0 else 1.0
            HabitKind.POSITIVE -> {
                if (entry == null) return 0.0
                val steps = habit.substeps
                if (steps.isEmpty()) {
                    if (entry.amount >= 1.0) 1.0 else 0.0
                } else {
                    val doneCount = steps.count { it.id in entry.completedSteps }
                    (doneCount.toDouble() / steps.size).coerceIn(0.0, 1.0)
                }
            }
            HabitKind.QUANTITATIVE -> {
                if (entry == null) return 0.0
                val target = habit.perDayTarget.coerceAtLeast(0.01)
                (entry.amount / target).coerceIn(0.0, 1.0)
            }
        }
    }

    fun isCompletedOn(
        habit: HabitEntity,
        completions: Map<String, CompletionEntity>,
        dateString: String,
        anchorDate: String,
        todayDateString: String
    ): Boolean {
        if (dateString > todayDateString || dateString < anchorDate) return false
        val entry = completions[dateString]
        return when (habit.parsedKind) {
            HabitKind.AVOID -> entry == null
            HabitKind.POSITIVE -> {
                if (entry == null) return false
                val steps = habit.substeps
                if (steps.isEmpty()) entry.amount >= 1.0
                else steps.all { it.id in entry.completedSteps }
            }
            HabitKind.QUANTITATIVE -> {
                entry != null && entry.amount >= habit.perDayTarget.coerceAtLeast(0.01)
            }
        }
    }

    fun calculateHabitMetrics(
        habit: HabitEntity,
        completions: Map<String, CompletionEntity>,
        todayDateString: String,
        weekStartIso: Int = 1,
        secondChancesEnabled: Boolean = false,
        cutoffHour: Int = 0
    ): HabitDetailedMetrics {
        val anchorDate = anchorDateString(habit, completions, cutoffHour)
        val anchorEpoch = StreakCalculator.toEpochDay(anchorDate) ?: 0L
        val todayEpoch = StreakCalculator.toEpochDay(todayDateString) ?: 0L
        val kind = habit.parsedKind
        val interval = habit.parsedInterval

        val completedDaySet = completions.keys.filter { d ->
            isCompletedOn(habit, completions, d, anchorDate, todayDateString)
        }.toHashSet()

        val currentWeekIdx = StreakCalculator.weekIndexForEpochDay(todayEpoch, weekStartIso)
        val monthPrefix = todayDateString.take(8) // "YYYY-MM-"
        val thisWeekCount = if (kind == HabitKind.AVOID) {
            (0..6).count { ago ->
                val d = StreakCalculator.epochDayToDateString(todayEpoch - ago)
                StreakCalculator.weekIndexForEpochDay(todayEpoch - ago, weekStartIso) == currentWeekIdx &&
                    !isPausedOn(habit, d) && d !in completions && d >= anchorDate
            }
        } else {
            completedDaySet.count { d ->
                val e = StreakCalculator.toEpochDay(d) ?: return@count false
                StreakCalculator.weekIndexForEpochDay(e, weekStartIso) == currentWeekIdx
            }
        }
        val thisMonthCount = completedDaySet.count { it.startsWith(monthPrefix) }

        val targetPerWeek = when (interval) {
            HabitIntervalType.WEEKLY -> habit.frequencyPerWeek.coerceIn(1, 6)
            HabitIntervalType.WEEKDAYS -> habit.scheduledWeekdays.size.coerceIn(1, 7)
            else -> habit.frequencyPerWeek.coerceIn(1, 7)
        }
        val isWeeklyMode = interval == HabitIntervalType.WEEKLY || interval == HabitIntervalType.MONTHLY

        var currentStreak = 0
        var bestStreak = 0
        var chancesLeft = 0
        val savedDates = mutableSetOf<String>()

        if (kind == HabitKind.AVOID) {
            var run = 0
            var cur = anchorEpoch
            while (cur <= todayEpoch) {
                val d = StreakCalculator.epochDayToDateString(cur)
                if (isPausedOn(habit, d)) {
                    // neutral
                } else if (d !in completions) {
                    run++
                    if (run > bestStreak) bestStreak = run
                } else {
                    run = 0
                }
                cur++
            }
            var tail = 0
            var cursor = todayEpoch
            while (cursor >= anchorEpoch) {
                val d = StreakCalculator.epochDayToDateString(cursor)
                if (isPausedOn(habit, d)) {
                    // neutral
                } else if (d !in completions) {
                    tail++
                } else {
                    break
                }
                cursor--
            }
            currentStreak = tail
        } else if (interval == HabitIntervalType.WEEKLY) {
            val metWeeks = completedDaySet
                .mapNotNull { StreakCalculator.toEpochDay(it) }
                .groupingBy { StreakCalculator.weekIndexForEpochDay(it, weekStartIso) }
                .eachCount()
                .filterValues { it >= habit.frequencyPerWeek.coerceIn(1, 6) }
                .keys
                .toSortedSet()

            var cursor = when {
                metWeeks.contains(currentWeekIdx) -> currentWeekIdx
                metWeeks.contains(currentWeekIdx - 1) -> currentWeekIdx - 1
                else -> Long.MIN_VALUE
            }
            while (cursor != Long.MIN_VALUE && metWeeks.contains(cursor)) {
                currentStreak++
                cursor--
            }
            var run = 0
            var prev: Long? = null
            for (wk in metWeeks) {
                run = if (prev != null && wk == prev + 1L) run + 1 else 1
                if (run > bestStreak) bestStreak = run
                prev = wk
            }
        } else if (interval == HabitIntervalType.MONTHLY) {
            val metMonths = completedDaySet
                .mapNotNull { d ->
                    val y = d.substring(0, 4).toIntOrNull() ?: return@mapNotNull null
                    val m = d.substring(5, 7).toIntOrNull() ?: return@mapNotNull null
                    y * 12 + m
                }
                .groupingBy { it }
                .eachCount()
                .filterValues { it >= habit.frequencyPerWeek.coerceAtLeast(1) }
                .keys
                .toSortedSet()
            val curYm = (todayDateString.substring(0, 4).toIntOrNull() ?: 2026) * 12 +
                (todayDateString.substring(5, 7).toIntOrNull() ?: 1)
            var cursor = when {
                curYm in metMonths -> curYm
                (curYm - 1) in metMonths -> curYm - 1
                else -> Int.MIN_VALUE
            }
            while (cursor != Int.MIN_VALUE && cursor in metMonths) {
                currentStreak++
                cursor--
            }
            var run = 0
            var prev: Int? = null
            for (ym in metMonths) {
                run = if (prev != null && ym == prev + 1) run + 1 else 1
                if (run > bestStreak) bestStreak = run
                prev = ym
            }
        } else {
            // Day-level streak respecting scheduled days, vacation neutral days, and optional Second Chances
            var run = 0
            var bank = 0
            var missedYesterday = false
            val floor = minOf(anchorEpoch, completedDaySet.minOfOrNull { StreakCalculator.toEpochDay(it) ?: todayEpoch } ?: todayEpoch)
            var cur = floor
            while (cur <= todayEpoch) {
                val d = StreakCalculator.epochDayToDateString(cur)
                val paused = isPausedOn(habit, d)
                val scheduled = isScheduledOn(habit, d, completedDaySet, cutoffHour)
                if (paused || !scheduled) {
                    cur++
                    continue
                }
                if (d in completedDaySet) {
                    run++
                    if (run > bestStreak) bestStreak = run
                    if (secondChancesEnabled && run % CHANCE_MILESTONE_DAYS == 0 && bank < CHANCE_CAP) {
                        bank++
                    }
                    missedYesterday = false
                } else if (cur == todayEpoch) {
                    // Grace for today not logged yet
                } else if (secondChancesEnabled && !missedYesterday && bank > 0) {
                    bank--
                    missedYesterday = true
                    savedDates += d
                } else {
                    run = 0
                    bank = 0
                    missedYesterday = false
                }
                cur++
            }
            currentStreak = run
            chancesLeft = bank
        }

        // Exponential decay habit strength over last 90 days (0..100%)
        val strengthPct = calculateStrengthPct(habit, completions, anchorEpoch, todayEpoch, cutoffHour)
        val totalDone = completions.values.count { entry ->
            isCompletedOn(habit, mapOf(entry.dateString to entry), entry.dateString, anchorDate, todayDateString)
        }
        val totalAmount = if (kind == HabitKind.QUANTITATIVE) {
            completions.values.sumOf { it.amount }
        } else {
            totalDone.toDouble()
        }

        val todayEntry = completions[todayDateString]
        val isDoneToday = isCompletedOn(habit, completions, todayDateString, anchorDate, todayDateString)
        val isRelapseToday = kind == HabitKind.AVOID && todayEntry != null
        val isScheduledToday = isScheduledOn(habit, todayDateString, completedDaySet, cutoffHour)
        val isPausedToday = isPausedOn(habit, todayDateString)

        val cleanDays = if (kind == HabitKind.AVOID && todayEpoch >= anchorEpoch) {
            val totalSpan = (todayEpoch - anchorEpoch + 1).toInt().coerceAtLeast(0)
            val relapses = completions.keys.count { it in anchorDate..todayDateString }
            (totalSpan - relapses).coerceAtLeast(0)
        } else 0
        val moneySaved = if (kind == HabitKind.AVOID && habit.dailyCost > 0) cleanDays * habit.dailyCost else 0.0

        return HabitDetailedMetrics(
            streak = HabitStreakInfo(
                currentStreak = currentStreak,
                bestStreak = bestStreak,
                thisWeekCount = thisWeekCount,
                weeklyTarget = targetPerWeek,
                isWeeklyMode = isWeeklyMode
            ),
            isDoneOnToday = isDoneToday,
            isRelapseToday = isRelapseToday,
            isScheduledToday = isScheduledToday,
            isPausedToday = isPausedToday,
            todayAmount = todayEntry?.amount ?: 0.0,
            checkedStepsToday = todayEntry?.completedSteps ?: emptySet(),
            strengthPct = strengthPct,
            totalCompletions = if (kind == HabitKind.AVOID) cleanDays else totalDone,
            totalAmount = totalAmount,
            thisMonthCount = thisMonthCount,
            secondChancesLeft = chancesLeft,
            savedDates = savedDates,
            cleanDays = cleanDays,
            moneySaved = moneySaved
        )
    }

    private fun calculateStrengthPct(
        habit: HabitEntity,
        completions: Map<String, CompletionEntity>,
        anchorEpoch: Long,
        todayEpoch: Long,
        cutoffHour: Int = 0
    ): Int {
        if (habit.parsedKind != HabitKind.AVOID && completions.isEmpty()) return 0
        var weightedScore = 0.0
        var weightNorm = 0.0
        for (i in 0 until STRENGTH_WINDOW_DAYS) {
            val dayEpoch = todayEpoch - i
            if (dayEpoch < anchorEpoch) break
            val dateStr = StreakCalculator.epochDayToDateString(dayEpoch)
            if (isPausedOn(habit, dateStr) || !isScheduledOn(habit, dateStr, cutoffHour = cutoffHour)) continue
            val weight = 0.5.pow(i / STRENGTH_HALF_LIFE_DAYS)
            weightNorm += weight
            weightedScore += weight * dayProgressFraction(habit, completions[dateStr])
        }
        return if (weightNorm <= 0.0) 0 else ((weightedScore / weightNorm) * 100.0).toInt().coerceIn(0, 100)
    }

    fun calculatePerfectDays(
        habits: List<HabitEntity>,
        completionsByHabit: Map<String, Map<String, CompletionEntity>>,
        todayDateString: String,
        cutoffHour: Int = 0
    ): PerfectDaySummary {
        val activeHabits = habits.filter { !it.isArchived }
        if (activeHabits.isEmpty()) return PerfectDaySummary(0, 0, 0)
        val todayEpoch = StreakCalculator.toEpochDay(todayDateString) ?: return PerfectDaySummary(0, 0, 0)

        val anchorByHabit = activeHabits.associate { h ->
            h.id to anchorDateString(h, completionsByHabit[h.id].orEmpty(), cutoffHour)
        }
        val earliestEpoch = anchorByHabit.values
            .mapNotNull { StreakCalculator.toEpochDay(it) }
            .minOrNull() ?: todayEpoch

        var totalPerfect = 0
        var run = 0
        var best = 0
        val start = maxOf(earliestEpoch, todayEpoch - 365L)

        var cur = start
        while (cur <= todayEpoch) {
            val d = StreakCalculator.epochDayToDateString(cur)
            val dueHabits = activeHabits.filter { h ->
                val anchor = anchorByHabit[h.id] ?: todayDateString
                d >= anchor && !isPausedOn(h, d) && isScheduledOn(h, d, cutoffHour = cutoffHour)
            }
            if (dueHabits.isNotEmpty()) {
                val allDone = dueHabits.all { h ->
                    val map = completionsByHabit[h.id].orEmpty()
                    val anchor = anchorByHabit[h.id] ?: todayDateString
                    isCompletedOn(h, map, d, anchor, todayDateString)
                }
                if (allDone) {
                    totalPerfect++
                    run++
                    if (run > best) best = run
                } else if (cur < todayEpoch) {
                    run = 0
                }
            }
            cur++
        }
        return PerfectDaySummary(
            perfectDaysTotal = totalPerfect,
            currentPerfectStreak = run,
            bestPerfectStreak = best
        )
    }

    fun hourlyConsistencyDistribution(completions: List<CompletionEntity>): List<Int> {
        val buckets = IntArray(24)
        val cal = java.util.Calendar.getInstance()
        for (c in completions) {
            if (c.loggedAtMillis <= 0L) continue
            cal.timeInMillis = c.loggedAtMillis
            val hour = cal.get(java.util.Calendar.HOUR_OF_DAY).coerceIn(0, 23)
            buckets[hour]++
        }
        return buckets.toList()
    }
}
