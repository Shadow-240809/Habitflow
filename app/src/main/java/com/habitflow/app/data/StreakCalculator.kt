package com.habitflow.app.data

import androidx.compose.runtime.Immutable
import java.util.Calendar
import java.util.Locale

@Immutable
data class HabitStreakInfo(
    val currentStreak: Int,
    val bestStreak: Int,
    val thisWeekCount: Int,
    val weeklyTarget: Int,
    val isWeeklyMode: Boolean
) {
    val unitLabel: String get() = if (isWeeklyMode) "wk" else "d"
    val fullUnitLabel: String
        get() = if (isWeeklyMode) {
            if (currentStreak == 1) "week" else "weeks"
        } else {
            if (currentStreak == 1) "day" else "days"
        }
}

/**
 * Timezone-safe local calendar date utilities and streak calculator.
 * Uses local Calendar (year, month, day) with zero UTC drift or DST boundary bugs,
 * handling both daily habits (7x/week) and weekly-frequency habits (1..6x/week).
 */
object StreakCalculator {

    fun todayDateString(): String = logicalTodayDateString(0)

    /**
     * Returns logical today string shifted backwards by [cutoffHour] (0..5 AM) so
     * post-midnight check-ins before cutoff count toward the previous day.
     */
    fun logicalTodayDateString(cutoffHour: Int = 0): String {
        val cal = Calendar.getInstance()
        val shift = cutoffHour.coerceIn(0, 6)
        if (shift > 0) cal.add(Calendar.HOUR_OF_DAY, -shift)
        return formatDate(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
    }

    /**
     * Converts civil [epochDay] (days since 1970-01-01) back into YYYY-MM-DD (Howard Hinnant algorithm).
     */
    fun epochDayToDateString(epochDay: Long): String {
        val z = epochDay + 719468L
        val era = (if (z >= 0) z else z - 146096L) / 146097L
        val doe = z - era * 146097L
        val yoe = (doe - doe / 1460L + doe / 36524L - doe / 146096L) / 365L
        val y = yoe + era * 400L
        val doy = doe - (365L * yoe + yoe / 4L - yoe / 100L)
        val mp = (5L * doy + 2L) / 153L
        val d = (doy - (153L * mp + 2L) / 5L + 1L).toInt()
        val m = (mp + (if (mp < 10L) 3L else -9L)).toInt()
        val year = (y + (if (m <= 2) 1L else 0L)).toInt()
        return formatDate(year, m, d)
    }

    /**
     * Returns ISO day of week: 1 = Monday .. 7 = Sunday (epochDay 0 = Thu 1970-01-01 = 4).
     */
    fun isoWeekday(epochDay: Long): Int = ((Math.floorMod(epochDay + 3L, 7L)) + 1).toInt()

    fun isoWeekday(dateString: String): Int =
        toEpochDay(dateString)?.let { isoWeekday(it) } ?: 1

    fun addDays(dateString: String, days: Int): String {
        val epoch = toEpochDay(dateString) ?: return dateString
        return epochDayToDateString(epoch + days)
    }

    fun weekIndexForEpochDay(epochDay: Long, weekStartIso: Int = 1): Long {
        val startOffset = when (weekStartIso) {
            6 -> 5L // Saturday anchored
            7 -> 4L // Sunday anchored
            else -> 3L // Monday anchored (1970-01-01 was Thursday)
        }
        return Math.floorDiv(epochDay + startOffset, 7L)
    }

    fun dateStringFromMillis(millis: Long, cutoffHour: Int = 0): String {
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
            val shift = cutoffHour.coerceIn(0, 6)
            if (shift > 0) add(Calendar.HOUR_OF_DAY, -shift)
        }
        return formatDate(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
    }

    fun dateStringDaysAgo(daysAgo: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
        return formatDate(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
    }

    fun formatDate(year: Int, month1Based: Int, day: Int): String {
        return String.format(Locale.US, "%04d-%02d-%02d", year, month1Based, day)
    }

    fun parseDateToCalendar(dateString: String): Calendar? {
        val parts = dateString.split("-")
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        return Calendar.getInstance().apply {
            clear()
            set(y, m - 1, d, 12, 0, 0) // Noon local time avoids DST midnight jumps
        }
    }

    /**
     * Converts a local YYYY-MM-DD into a monotonic integer day index (days since 1970-01-01 local).
     */
    fun toEpochDay(dateString: String): Long? {
        val cal = parseDateToCalendar(dateString) ?: return null
        val y = cal.get(Calendar.YEAR).toLong()
        val m = (cal.get(Calendar.MONTH) + 1).toLong()
        val d = cal.get(Calendar.DAY_OF_MONTH).toLong()
        // Howard Hinnant's timezone-free civil-to-days algorithm
        val yr = if (m <= 2) y - 1 else y
        val era = (if (yr >= 0) yr else yr - 399) / 400
        val yoe = yr - era * 400
        val doy = (153 * (m + (if (m > 2) -3 else 9)) + 2) / 5 + d - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        return era * 146097 + doe - 719468
    }

    /**
     * Returns Monday-anchored week index for any epochDay (Jan 1, 1970 was Thursday -> offset +3).
     */
    private fun weekIndexForEpochDay(epochDay: Long): Long {
        return Math.floorDiv(epochDay + 3L, 7L)
    }

    fun calculateStreak(
        completedDates: Set<String>,
        frequencyPerWeek: Int,
        referenceDate: String = todayDateString()
    ): HabitStreakInfo {
        val target = frequencyPerWeek.coerceIn(1, 7)
        val todayDay = toEpochDay(referenceDate) ?: return HabitStreakInfo(0, 0, 0, target, target < 7)
        val currentWeek = weekIndexForEpochDay(todayDay)

        val validDays = completedDates.mapNotNull { toEpochDay(it) }.toSortedSet()
        val thisWeekCount = validDays.count { weekIndexForEpochDay(it) == currentWeek }

        if (target >= 7) {
            // Daily streak: consecutive local days (with grace if today isn't logged yet)
            val currentStreak = run {
                var cursor = when {
                    validDays.contains(todayDay) -> todayDay
                    validDays.contains(todayDay - 1) -> todayDay - 1
                    else -> return@run 0
                }
                var count = 0
                while (validDays.contains(cursor)) {
                    count++
                    cursor--
                }
                count
            }

            // Best daily streak across full history
            var best = 0
            var run = 0
            var prev: Long? = null
            for (day in validDays) {
                run = if (prev != null && day == prev + 1L) run + 1 else 1
                if (run > best) best = run
                prev = day
            }

            return HabitStreakInfo(
                currentStreak = currentStreak,
                bestStreak = best,
                thisWeekCount = thisWeekCount,
                weeklyTarget = 7,
                isWeeklyMode = false
            )
        } else {
            // Weekly-frequency streak (e.g. 3x/week): consecutive Monday..Sunday weeks meeting target
            val countsByWeek = validDays.groupingBy { weekIndexForEpochDay(it) }.eachCount()
            val metWeeks = countsByWeek.filterValues { it >= target }.keys.toSortedSet()

            val currentStreak = run {
                var cursor = when {
                    metWeeks.contains(currentWeek) -> currentWeek
                    metWeeks.contains(currentWeek - 1L) -> currentWeek - 1L
                    else -> return@run 0
                }
                var count = 0
                while (metWeeks.contains(cursor)) {
                    count++
                    cursor--
                }
                count
            }

            var best = 0
            var run = 0
            var prev: Long? = null
            for (wk in metWeeks) {
                run = if (prev != null && wk == prev + 1L) run + 1 else 1
                if (run > best) best = run
                prev = wk
            }

            return HabitStreakInfo(
                currentStreak = currentStreak,
                bestStreak = best,
                thisWeekCount = thisWeekCount,
                weeklyTarget = target,
                isWeeklyMode = true
            )
        }
    }

    /**
     * Returns the last 7 local dates ending on [referenceDate] (oldest first -> referenceDate last)
     * with short day labels.
     */
    fun lastSevenDays(referenceDate: String = todayDateString()): List<Pair<String, String>> {
        val dayLabels = arrayOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
        val base = parseDateToCalendar(referenceDate) ?: Calendar.getInstance()
        return (6 downTo 0).map { ago ->
            val cal = (base.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -ago) }
            val dateStr = formatDate(
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH)
            )
            val label = dayLabels[cal.get(Calendar.DAY_OF_WEEK) - 1]
            dateStr to label
        }
    }

    /**
     * Returns the number of days in the given month (month1Based: 1..12) and the Monday-first
     * starting offset (0 = Mon .. 6 = Sun).
     */
    /**
     * Returns current 7-day window anchored cleanly to [weekStartIso] (1=Mon, 6=Sat, 7=Sun).
     */
    fun weekDatesAnchored(referenceDate: String = todayDateString(), weekStartIso: Int = 1): List<Pair<String, String>> {
        val refEpoch = toEpochDay(referenceDate) ?: return lastSevenDays(referenceDate)
        val dow = isoWeekday(refEpoch)
        val diff = ((dow - weekStartIso) + 7) % 7
        val startEpoch = refEpoch - diff
        val dayLabels = arrayOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        return (0..6).map { offset ->
            val e = startEpoch + offset
            val label = dayLabels[isoWeekday(e) - 1]
            epochDayToDateString(e) to label
        }
    }

    fun monthLayout(year: Int, month1Based: Int): Pair<Int, Int> =
        monthLayout(year, month1Based, weekStartIso = 1)

    /**
     * Returns days in month and starting column offset for arbitrary [weekStartIso] (1=Mon, 6=Sat, 7=Sun).
     */
    fun monthLayout(year: Int, month1Based: Int, weekStartIso: Int): Pair<Int, Int> {
        val cal = Calendar.getInstance().apply {
            clear()
            set(year, month1Based - 1, 1, 12, 0, 0)
        }
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val calDow = cal.get(Calendar.DAY_OF_WEEK) // Sun=1, Mon=2..Sat=7
        val isoDow = if (calDow == Calendar.SUNDAY) 7 else calDow - 1
        val startOffset = ((isoDow - weekStartIso) + 7) % 7
        return daysInMonth to startOffset
    }

    /**
     * Computes the number of elapsed days in `(year, month1Based)` relative to [referenceDate]:
     * - Future month: 0
     * - Current month: day-of-month of [referenceDate]
     * - Past month: full `daysInMonth`
     */
    fun elapsedDaysInMonth(
        year: Int,
        month1Based: Int,
        referenceDate: String = todayDateString()
    ): Int {
        val (daysInMonth, _) = monthLayout(year, month1Based)
        val refCal = parseDateToCalendar(referenceDate) ?: return daysInMonth
        val refYear = refCal.get(Calendar.YEAR)
        val refMonth = refCal.get(Calendar.MONTH) + 1
        val refDay = refCal.get(Calendar.DAY_OF_MONTH)
        return when {
            year > refYear || (year == refYear && month1Based > refMonth) -> 0
            year == refYear && month1Based == refMonth -> refDay.coerceIn(1, daysInMonth)
            else -> daysInMonth
        }
    }

    /**
     * Computes an accurate completion percentage (0..100) for a single habit in a given month.
     * Uses elapsed days for the current in-progress month, full days for past months, 0% for
     * future months, and scales the target proportionally for weekly-frequency habits (1..6x/wk).
     */
    fun monthCompletionPercentage(
        completedDates: Set<String>,
        year: Int,
        month1Based: Int,
        frequencyPerWeek: Int = 7,
        referenceDate: String = todayDateString()
    ): Int {
        val elapsedDays = elapsedDaysInMonth(year, month1Based, referenceDate)
        if (elapsedDays <= 0) return 0

        val prefix = String.format(Locale.US, "%04d-%02d-", year, month1Based)
        val completedInMonth = completedDates.count { it.startsWith(prefix) }
        if (completedInMonth <= 0) return 0

        val freq = frequencyPerWeek.coerceIn(1, 7)
        val expected = if (freq >= 7) {
            elapsedDays.toFloat()
        } else {
            (elapsedDays * (freq / 7f)).coerceAtLeast(1f)
        }
        return kotlin.math.round((completedInMonth / expected) * 100f).toInt().coerceIn(0, 100)
    }

    /**
     * Aggregates consistent monthly completion percentage across multiple habits
     * where each entry is `(completedDates, frequencyPerWeek)`.
     */
    fun overallMonthCompletionPercentage(
        habitsData: List<Pair<Set<String>, Int>>,
        year: Int,
        month1Based: Int,
        referenceDate: String = todayDateString()
    ): Int {
        if (habitsData.isEmpty()) return 0
        val elapsedDays = elapsedDaysInMonth(year, month1Based, referenceDate)
        if (elapsedDays <= 0) return 0

        val totalPct = habitsData.sumOf { (dates, freq) ->
            monthCompletionPercentage(dates, year, month1Based, freq, referenceDate)
        }
        return (totalPct / habitsData.size).coerceIn(0, 100)
    }

    fun isSameLocalDay(
        millis: Long,
        referenceDate: String = todayDateString(),
        cutoffHour: Int = 0
    ): Boolean {
        if (millis <= 0L) return false
        return dateStringFromMillis(millis, cutoffHour) == referenceDate
    }

    fun logicalDayBoundsMillis(dateString: String, cutoffHour: Int = 0): Pair<Long, Long> {
        val start = parseDateToCalendar(dateString) ?: Calendar.getInstance()
        start.set(Calendar.HOUR_OF_DAY, cutoffHour.coerceIn(0, 6))
        start.set(Calendar.MINUTE, 0)
        start.set(Calendar.SECOND, 0)
        start.set(Calendar.MILLISECOND, 0)
        val end = (start.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
        return start.timeInMillis to end.timeInMillis
    }

    fun todayEndOfDayMillis(): Long {
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 18)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun daysFromNowMillis(days: Int): Long {
        return Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, days)
            set(Calendar.HOUR_OF_DAY, 18)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
}
