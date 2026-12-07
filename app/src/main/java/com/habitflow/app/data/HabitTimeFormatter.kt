package com.habitflow.app.data

import com.habitflow.app.data.db.HabitEntity
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

/**
 * Pure Kotlin Streak-parity clock formatting, duration formatting, and schedule-aware
 * reminder trigger calculator (supports 12h/24h display, day cutoff hours, weekday/interval
 * habit schedules, and hourly repeating reminder windows).
 */
object HabitTimeFormatter {

    const val DAY_MINUTES = 24 * 60

    fun parseClockMinutes(timeString: String): Int? {
        val parts = timeString.trim().split(":")
        if (parts.size != 2) return null
        val hour = parts[0].toIntOrNull()?.takeIf { it in 0..23 } ?: return null
        val minute = parts[1].toIntOrNull()?.takeIf { it in 0..59 } ?: return null
        return hour * 60 + minute
    }

    fun formatStorageClock(minuteOfDay: Int): String {
        val normalized = ((minuteOfDay % DAY_MINUTES) + DAY_MINUTES) % DAY_MINUTES
        return String.format(Locale.US, "%02d:%02d", normalized / 60, normalized % 60)
    }

    fun formatClockDisplay(minuteOfDay: Int, is24Hour: Boolean): String {
        val normalized = ((minuteOfDay % DAY_MINUTES) + DAY_MINUTES) % DAY_MINUTES
        val h24 = normalized / 60
        val min = normalized % 60
        return if (is24Hour) {
            String.format(Locale.US, "%02d:%02d", h24, min)
        } else {
            val amPm = if (h24 < 12) "AM" else "PM"
            val h12 = when (h24 % 12) {
                0 -> 12
                else -> h24 % 12
            }
            String.format(Locale.US, "%d:%02d %s", h12, min, amPm)
        }
    }

    fun formatClockDisplay(timeString: String, is24Hour: Boolean): String {
        val mins = parseClockMinutes(timeString) ?: return timeString.trim()
        return formatClockDisplay(mins, is24Hour)
    }

    fun formatDuration(minutes: Int): String {
        if (minutes <= 0) return "None"
        val h = minutes / 60
        val m = minutes % 60
        return when {
            h == 0 -> "${m}m"
            m == 0 -> "${h}h"
            else -> "${h}h ${m}m"
        }
    }

    fun formatTimeRange(startMinute: Int, durationMinutes: Int, is24Hour: Boolean): String {
        val startText = formatClockDisplay(startMinute, is24Hour)
        if (durationMinutes <= 0) return startText
        val endMinute = (startMinute + durationMinutes).coerceAtMost(DAY_MINUTES - 1)
        return "$startText – ${formatClockDisplay(endMinute, is24Hour)}"
    }

    fun formatCutoffLabel(cutoffHour: Int): String {
        val h = cutoffHour.coerceIn(0, 6)
        return if (h == 0) "Midnight" else "${h}:00 AM"
    }

    fun formatHabitTimeBadge(
        plannedMinute: Int,
        durationMinutes: Int,
        reminderTime: String,
        reminderEnabled: Boolean,
        is24Hour: Boolean
    ): String {
        return when {
            plannedMinute >= 0 && durationMinutes > 0 ->
                "${formatClockDisplay(plannedMinute, is24Hour)} • ${formatDuration(durationMinutes)}"
            plannedMinute >= 0 ->
                formatClockDisplay(plannedMinute, is24Hour)
            reminderEnabled && reminderTime.isNotBlank() ->
                formatClockDisplay(reminderTime, is24Hour)
            else -> ""
        }
    }

    /**
     * Computes the next valid alarm/WorkManager trigger timestamp in epoch millis.
     *
     * Mirrors Streak's reminder engine:
     * - If [habit] defines [HabitEntity.repeatEveryMinutes] > 0, searches repeating slots inside
     *   today's active window (`startMinute..repeatUntilMinute`) before advancing to the next
     *   scheduled, non-paused logical day.
     * - Respects weekday filters, every-N-days cadence, ongoing vacation pauses, and [dayCutoffHour].
     */
    fun nextScheduledTriggerMillis(
        nowMillis: Long,
        startMinute: Int,
        habit: HabitEntity? = null,
        dayCutoffHour: Int = 0,
        completedDates: Set<String> = emptySet(),
        forceTomorrow: Boolean = false
    ): Long? {
        if (startMinute !in 0 until DAY_MINUTES) return null

        val minTrigger = nowMillis + 5_000L
        val todayLogical = StreakCalculator.dateStringFromMillis(nowMillis, dayCutoffHour)
        val todayLogicalEpoch = StreakCalculator.toEpochDay(todayLogical) ?: return null

        val repeatEvery = habit?.repeatEveryMinutes?.takeIf { it >= 5 } ?: 0
        val untilMin = habit?.repeatUntilMinute?.takeIf { it in startMinute until DAY_MINUTES }
            ?: (DAY_MINUTES - 1)

        val daySearchStart = if (forceTomorrow) 1 else 0
        for (offset in daySearchStart..90) {
            val logicalEpoch = todayLogicalEpoch + offset
            val logicalDate = StreakCalculator.epochDayToDateString(logicalEpoch)
            if (habit != null) {
                if (HabitScheduleEngine.isPausedOn(habit, logicalDate)) continue
                if (!HabitScheduleEngine.isScheduledOn(habit, logicalDate, completedDates, dayCutoffHour)) continue
            }

            if (repeatEvery > 0) {
                var slot = startMinute
                while (slot <= untilMin) {
                    val candidate = logicalSlotToMillis(logicalDate, slot, dayCutoffHour)
                    if (candidate > minTrigger) return candidate
                    slot += repeatEvery
                }
            } else {
                val candidate = logicalSlotToMillis(logicalDate, startMinute, dayCutoffHour)
                if (candidate > minTrigger) return candidate
            }
        }

        // Fallback for e.g. long vacation pause: schedule tomorrow at startMinute
        val nextDate = StreakCalculator.epochDayToDateString(todayLogicalEpoch + 1)
        return logicalSlotToMillis(nextDate, startMinute, dayCutoffHour)
    }

    /**
     * Maps a logical [dateString] + wall-clock [minuteOfDay] (accounting for early-AM cutoff hours
     * e.g. 01:30 AM belonging to previous logical day when [dayCutoffHour] = 4) into epoch millis.
     */
    fun logicalSlotToMillis(
        dateString: String,
        minuteOfDay: Int,
        dayCutoffHour: Int = 0
    ): Long {
        val cal = StreakCalculator.parseDateToCalendar(dateString) ?: Calendar.getInstance()
        val hour = (minuteOfDay / 60).coerceIn(0, 23)
        val minute = (minuteOfDay % 60).coerceIn(0, 59)
        if (dayCutoffHour > 0 && hour < dayCutoffHour.coerceIn(0, 6)) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        cal.set(Calendar.HOUR_OF_DAY, hour)
        cal.set(Calendar.MINUTE, minute)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    /**
     * Suggested clock minute when user selects a routine block or quick preset.
     */
    fun defaultMinuteForRoutineBlock(block: String): Int = when (block.lowercase(Locale.US)) {
        "morning" -> 7 * 60 + 30
        "afternoon" -> 13 * 60 + 30
        "evening" -> 20 * 60
        else -> 9 * 60
    }

    fun closestPresetOrNull(minutes: Int, presets: List<Int>): Int? =
        presets.minByOrNull { abs(it - minutes) }?.takeIf { it == minutes }

    // -------------------------------------------------------------------------
    // Streak-parity Focus & Pomodoro timing helpers
    // -------------------------------------------------------------------------

    data class FocusProfile(
        val targetMinutes: Int,
        val breakMinutes: Int,
        val rounds: Int = 4
    ) {
        val safeTarget: Int get() = targetMinutes.coerceIn(0, 600)
        val safeBreak: Int get() = if (safeTarget == 0) 0 else breakMinutes.coerceIn(0, 120)
        val safeRounds: Int get() = if (safeTarget == 0) 1 else rounds.coerceIn(1, 12)
        val storageKey: String get() = "$safeTarget:$safeBreak:$safeRounds"

        companion object {
            val DEFAULT_PROFILES = listOf(
                FocusProfile(25, 5, 4),
                FocusProfile(50, 10, 2),
                FocusProfile(15, 3, 4),
                FocusProfile(45, 0, 1)
            )

            fun parse(raw: String): FocusProfile? {
                val parts = raw.trim().split(":")
                if (parts.size !in 2..3) return null
                val focus = parts[0].toIntOrNull()?.coerceIn(0, 600) ?: return null
                val brk = parts[1].toIntOrNull()?.coerceIn(0, 120) ?: return null
                val rounds = if (parts.size == 3) {
                    parts[2].toIntOrNull()?.coerceIn(1, 12) ?: 4
                } else {
                    if (brk > 0) 4 else 1
                }
                return FocusProfile(
                    targetMinutes = focus,
                    breakMinutes = if (focus == 0) 0 else brk,
                    rounds = if (focus == 0) 1 else rounds
                )
            }
        }
    }

    fun formatCountdown(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val hours = safe / 3600
        val mins = (safe % 3600) / 60
        val secs = safe % 60
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, mins, secs)
        } else {
            String.format(Locale.US, "%02d:%02d", mins, secs)
        }
    }

    fun formatFocusEndAt(
        nowMillis: Long,
        remainingSeconds: Int,
        is24Hour: Boolean
    ): String {
        if (remainingSeconds <= 0) return ""
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis + remainingSeconds * 1000L
        }
        val minuteOfDay = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        return "Ends ${formatClockDisplay(minuteOfDay, is24Hour)}"
    }

    fun formatFocusProfileLabel(profile: FocusProfile): String {
        val target = profile.safeTarget
        val brk = profile.safeBreak
        val rounds = profile.safeRounds
        return when {
            target == 0 -> "Flowtime"
            brk > 0 -> "${target}/${brk}m • ${rounds}x"
            else -> formatDuration(target)
        }
    }

    /**
     * Streak-parity circular dial angle-to-minutes mapper with 12 o'clock anti-wrap guard.
     * [angleRadians] measures clockwise from 12 o'clock in `[0, 2*PI)`.
     */
    fun snapFocusDialMinutes(
        angleRadians: Double,
        currentMinutes: Int,
        maxMinutes: Int = 120,
        stepMinutes: Int = 5
    ): Int {
        val twoPi = 2.0 * Math.PI
        val normalizedAngle = ((angleRadians % twoPi) + twoPi) % twoPi
        val rawSteps = kotlin.math.round((normalizedAngle / twoPi) * (maxMinutes.toDouble() / stepMinutes)).toInt()
        var picked = rawSteps * stepMinutes
        val edgeZone = (stepMinutes * 4).coerceAtMost(maxMinutes / 3)
        if (currentMinutes >= maxMinutes - edgeZone && picked <= edgeZone) {
            picked = maxMinutes
        } else if (currentMinutes <= edgeZone && picked >= maxMinutes - edgeZone) {
            picked = stepMinutes
        }
        return picked.coerceIn(stepMinutes, maxMinutes)
    }
}
