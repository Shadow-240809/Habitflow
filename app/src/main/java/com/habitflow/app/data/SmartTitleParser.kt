package com.habitflow.app.data

import androidx.compose.runtime.Immutable
import java.util.Calendar
import java.util.Locale

@Immutable
data class SmartTaskSuggestion(
    val cleanTitle: String,
    val dueDateMillis: Long,
    val dueTimeMinutes: Int,
    val repeatRule: String,
    val summaryLabel: String
)

/**
 * Natural-language Task parser recognizing dates ("today", "tomorrow", "in 3 days", weekdays,
 * "MM/DD", "Dec 25"), times ("at 6pm", "18:30", "7:30 am"), and repeat phrases ("daily",
 * "every monday", "every 3 days", "weekly", "monthly", "spaced review").
 */
object SmartTitleParser {

    private val WEEKDAY_MAP = mapOf(
        "monday" to Calendar.MONDAY, "mon" to Calendar.MONDAY,
        "tuesday" to Calendar.TUESDAY, "tue" to Calendar.TUESDAY,
        "wednesday" to Calendar.WEDNESDAY, "wed" to Calendar.WEDNESDAY,
        "thursday" to Calendar.THURSDAY, "thu" to Calendar.THURSDAY,
        "friday" to Calendar.FRIDAY, "fri" to Calendar.FRIDAY,
        "saturday" to Calendar.SATURDAY, "sat" to Calendar.SATURDAY,
        "sunday" to Calendar.SUNDAY, "sun" to Calendar.SUNDAY
    )

    private val MONTH_MAP = mapOf(
        "jan" to 0, "january" to 0,
        "feb" to 1, "february" to 1,
        "mar" to 2, "march" to 2,
        "apr" to 3, "april" to 3,
        "may" to 4,
        "jun" to 5, "june" to 5,
        "jul" to 6, "july" to 6,
        "aug" to 7, "august" to 7,
        "sep" to 8, "sept" to 8, "september" to 8,
        "oct" to 9, "october" to 9,
        "nov" to 10, "november" to 10,
        "dec" to 11, "december" to 11
    )

    private val MONTH_DAY_REGEX = Regex("""\b(jan(?:uary)?|feb(?:ruary)?|mar(?:ch)?|apr(?:il)?|may|june?|july?|aug(?:ust)?|sep(?:t|tember)?|oct(?:ober)?|nov(?:ember)?|dec(?:ember)?)\s+(\d{1,2})\b""")
    private val DAY_MONTH_REGEX = Regex("""\b(\d{1,2})\s+(jan(?:uary)?|feb(?:ruary)?|mar(?:ch)?|apr(?:il)?|may|june?|july?|aug(?:ust)?|sep(?:t|tember)?|oct(?:ober)?|nov(?:ember)?|dec(?:ember)?)\b""")
    private val IN_DAYS_REGEX = Regex("""\bin\s+(\d{1,3})\s+days?\b""")
    private val SLASH_DATE_REGEX = Regex("""\b(\d{1,2})/(\d{1,2})(?:/(\d{2,4}))?\b""")
    private val TIME_HM_REGEX = Regex("""(?:\bat\s+)?\b(\d{1,2}):(\d{2})\s*(am|pm)?\b""")
    private val TIME_HOUR_AMPM_REGEX = Regex("""(?:\bat\s+)?\b(\d{1,2})\s*(am|pm)\b""")
    private val TIME_AT_HOUR_REGEX = Regex("""\bat\s+(\d{1,2})\b""")
    private val EVERY_N_UNIT_REGEX = Regex("""\bevery\s+(\d{1,3})\s+(days?|weeks?|months?)\b""")
    private val EVERY_WEEKDAY_REGEX = Regex("""\bevery\s+(monday|mon|tuesday|tue|wednesday|wed|thursday|thu|friday|fri|saturday|sat|sunday|sun)\b""")

    fun parse(rawInput: String, nowMillis: Long = System.currentTimeMillis()): SmartTaskSuggestion? {
        val text = rawInput.trim()
        if (text.length < 3) return null
        val lower = text.lowercase(Locale.US)

        val taken = mutableListOf<IntRange>()
        fun overlaps(r: IntRange) = taken.any { r.first <= it.last && it.first <= r.last }
        fun claim(match: MatchResult): Boolean {
            if (overlaps(match.range)) return false
            taken.add(match.range)
            return true
        }

        val calNow = Calendar.getInstance().apply { timeInMillis = nowMillis }
        var targetCal: Calendar? = null
        var timeMinutes = -1
        var repeatRule = ""

        // 1. Repeat expressions
        EVERY_N_UNIT_REGEX.find(lower)?.let { m ->
            if (claim(m)) {
                val n = m.groupValues[1].toIntOrNull()?.coerceIn(1, 365) ?: 1
                val unit = when {
                    m.groupValues[2].startsWith("week") -> "WEEKS"
                    m.groupValues[2].startsWith("month") -> "MONTHS"
                    else -> "DAYS"
                }
                repeatRule = "EVERY:$n:$unit"
            }
        }
        if (repeatRule.isEmpty()) {
            EVERY_WEEKDAY_REGEX.find(lower)?.let { m ->
                val dow = WEEKDAY_MAP[m.groupValues[1]]
                if (dow != null && claim(m)) {
                    val iso = if (dow == Calendar.SUNDAY) 7 else dow - 1
                    repeatRule = "WEEKLY:$iso"
                    targetCal = nextWeekdayCal(calNow, dow)
                }
            }
        }
        if (repeatRule.isEmpty()) {
            when {
                lower.contains("spaced review") -> {
                    Regex("""\bspaced\s+review\b""").find(lower)?.let { if (claim(it)) repeatRule = "SPACED:1" }
                }
                Regex("""\b(every\s+day|daily)\b""").find(lower)?.let { m ->
                    if (claim(m)) repeatRule = "DAILY"
                } != null -> Unit
                Regex("""\b(every\s+week|weekly)\b""").find(lower)?.let { m ->
                    if (claim(m)) repeatRule = "WEEKLY:${isoWeekdayFromCal(calNow)}"
                } != null -> Unit
                Regex("""\b(every\s+month|monthly)\b""").find(lower)?.let { m ->
                    if (claim(m)) repeatRule = "MONTHLY"
                } != null -> Unit
            }
        }

        // 2. Date expressions
        Regex("""\btomorrow\b""").find(lower)?.let { m ->
            if (claim(m)) {
                targetCal = (calNow.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
            }
        }
        if (targetCal == null) {
            Regex("""\btoday\b""").find(lower)?.let { m ->
                if (claim(m)) targetCal = (calNow.clone() as Calendar)
            }
        }
        if (targetCal == null) {
            IN_DAYS_REGEX.find(lower)?.let { m ->
                val days = m.groupValues[1].toIntOrNull()
                if (days != null && claim(m)) {
                    targetCal = (calNow.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, days) }
                }
            }
        }
        if (targetCal == null) {
            MONTH_DAY_REGEX.find(lower)?.let { m ->
                val month = MONTH_MAP[m.groupValues[1]]
                val day = m.groupValues[2].toIntOrNull()
                if (month != null && day != null && day in 1..31 && claim(m)) {
                    targetCal = upcomingDate(calNow, month, day)
                }
            }
        }
        if (targetCal == null) {
            DAY_MONTH_REGEX.find(lower)?.let { m ->
                val day = m.groupValues[1].toIntOrNull()
                val month = MONTH_MAP[m.groupValues[2]]
                if (month != null && day != null && day in 1..31 && claim(m)) {
                    targetCal = upcomingDate(calNow, month, day)
                }
            }
        }
        if (targetCal == null) {
            SLASH_DATE_REGEX.find(lower)?.let { m ->
                val first = m.groupValues[1].toIntOrNull() ?: 0
                val second = m.groupValues[2].toIntOrNull() ?: 0
                val yearRaw = m.groupValues[3].toIntOrNull()
                val month = (first - 1).coerceIn(0, 11)
                val day = second.coerceIn(1, 31)
                if (first in 1..12 && second in 1..31 && claim(m)) {
                    targetCal = if (yearRaw != null) {
                        (calNow.clone() as Calendar).apply {
                            val y = if (yearRaw < 100) 2000 + yearRaw else yearRaw
                            set(y, month, day)
                        }
                    } else {
                        upcomingDate(calNow, month, day)
                    }
                }
            }
        }
        if (targetCal == null && repeatRule.isEmpty()) {
            Regex("""\b(next\s+)?(monday|mon|tuesday|tue|wednesday|wed|thursday|thu|friday|fri|saturday|sat|sunday|sun)\b""")
                .find(lower)?.let { m ->
                    val dow = WEEKDAY_MAP[m.groupValues[2]]
                    if (dow != null && claim(m)) {
                        targetCal = nextWeekdayCal(calNow, dow)
                    }
                }
        }

        // 3. Time expressions
        TIME_HM_REGEX.find(lower)?.let { m ->
            val rawH = m.groupValues[1].toIntOrNull() ?: -1
            val min = m.groupValues[2].toIntOrNull() ?: -1
            val ampm = m.groupValues[3]
            val parsedMin = resolveClockMinutes(rawH, min, ampm)
            if (parsedMin >= 0 && claim(m)) timeMinutes = parsedMin
        }
        if (timeMinutes < 0) {
            TIME_HOUR_AMPM_REGEX.find(lower)?.let { m ->
                val rawH = m.groupValues[1].toIntOrNull() ?: -1
                val ampm = m.groupValues[2]
                val parsedMin = resolveClockMinutes(rawH, 0, ampm)
                if (parsedMin >= 0 && claim(m)) timeMinutes = parsedMin
            }
        }
        if (timeMinutes < 0) {
            TIME_AT_HOUR_REGEX.find(lower)?.let { m ->
                val rawH = m.groupValues[1].toIntOrNull() ?: -1
                if (rawH in 0..23 && claim(m)) timeMinutes = rawH * 60
            }
        }

        if (taken.isEmpty()) return null

        val resolvedCal = (targetCal ?: (calNow.clone() as Calendar)).apply {
            val h = if (timeMinutes >= 0) timeMinutes / 60 else 18
            val min = if (timeMinutes >= 0) timeMinutes % 60 else 0
            set(Calendar.HOUR_OF_DAY, h)
            set(Calendar.MINUTE, min)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (targetCal == null && timeMinutes >= 0 && resolvedCal.timeInMillis <= nowMillis) {
            resolvedCal.add(Calendar.DAY_OF_YEAR, 1)
        }

        val cleanedBuilder = StringBuilder(text)
        taken.sortedByDescending { it.first }.forEach { range ->
            cleanedBuilder.replace(range.first, (range.last + 1).coerceAtMost(cleanedBuilder.length), " ")
        }
        val cleanTitle = cleanedBuilder.toString()
            .replace(Regex("""\s+"""), " ")
            .trim(' ', ',', ';', ':', '-', '•')
        if (cleanTitle.isEmpty()) return null

        val parts = mutableListOf<String>()
        val dayFmt = java.text.SimpleDateFormat("MMM d", Locale.getDefault()).format(resolvedCal.time)
        parts.add(dayFmt)
        if (timeMinutes >= 0) {
            parts.add(String.format(Locale.US, "%02d:%02d", timeMinutes / 60, timeMinutes % 60))
        }
        if (repeatRule.isNotEmpty()) {
            parts.add(formatRepeatLabel(repeatRule))
        }

        return SmartTaskSuggestion(
            cleanTitle = cleanTitle,
            dueDateMillis = resolvedCal.timeInMillis,
            dueTimeMinutes = timeMinutes,
            repeatRule = repeatRule,
            summaryLabel = parts.joinToString(" • ")
        )
    }

    fun nextDueMillisAfter(currentDueMillis: Long, repeatRule: String, nowMillis: Long = System.currentTimeMillis()): Long? {
        if (repeatRule.isBlank()) return null
        val cal = Calendar.getInstance().apply {
            timeInMillis = if (currentDueMillis > 0L) maxOf(currentDueMillis, nowMillis) else nowMillis
        }
        when {
            repeatRule == "DAILY" -> cal.add(Calendar.DAY_OF_YEAR, 1)
            repeatRule.startsWith("WEEKLY") -> cal.add(Calendar.WEEK_OF_YEAR, 1)
            repeatRule == "MONTHLY" -> cal.add(Calendar.MONTH, 1)
            repeatRule.startsWith("EVERY:") -> {
                val parts = repeatRule.split(":")
                val count = parts.getOrNull(1)?.toIntOrNull()?.coerceAtLeast(1) ?: 1
                when (parts.getOrNull(2)) {
                    "WEEKS" -> cal.add(Calendar.WEEK_OF_YEAR, count)
                    "MONTHS" -> cal.add(Calendar.MONTH, count)
                    else -> cal.add(Calendar.DAY_OF_YEAR, count)
                }
            }
            repeatRule.startsWith("SPACED:") -> {
                val stage = repeatRule.substringAfter(":").toIntOrNull()?.coerceIn(1, 6) ?: 1
                val intervals = intArrayOf(1, 3, 7, 14, 30, 60)
                cal.add(Calendar.DAY_OF_YEAR, intervals[(stage - 1).coerceIn(0, intervals.lastIndex)])
            }
            else -> cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    fun advanceRepeatRule(repeatRule: String): String {
        if (!repeatRule.startsWith("SPACED:")) return repeatRule
        val stage = (repeatRule.substringAfter(":").toIntOrNull() ?: 1) + 1
        return "SPACED:${stage.coerceAtMost(6)}"
    }

    fun formatRepeatLabel(repeatRule: String): String = when {
        repeatRule == "DAILY" -> "Daily"
        repeatRule.startsWith("WEEKLY") -> "Weekly"
        repeatRule == "MONTHLY" -> "Monthly"
        repeatRule.startsWith("EVERY:") -> {
            val parts = repeatRule.split(":")
            val count = parts.getOrNull(1) ?: "1"
            val unit = parts.getOrNull(2)?.lowercase()?.removeSuffix("s") ?: "day"
            "Every $count $unit${if (count == "1") "" else "s"}"
        }
        repeatRule.startsWith("SPACED:") -> "Spaced review"
        else -> ""
    }

    private fun resolveClockMinutes(hour: Int, minute: Int, ampm: String): Int {
        if (minute !in 0..59) return -1
        val normalizedHour = when (ampm) {
            "am" -> if (hour in 1..12) hour % 12 else return -1
            "pm" -> if (hour in 1..12) (hour % 12) + 12 else return -1
            else -> if (hour in 0..23) hour else return -1
        }
        return normalizedHour * 60 + minute
    }

    private fun nextWeekdayCal(from: Calendar, targetCalendarDow: Int): Calendar {
        val out = (from.clone() as Calendar)
        val curDow = out.get(Calendar.DAY_OF_WEEK)
        val delta = ((targetCalendarDow - curDow) + 7) % 7
        out.add(Calendar.DAY_OF_YEAR, if (delta == 0) 7 else delta)
        return out
    }

    private fun isoWeekdayFromCal(cal: Calendar): Int {
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        return if (dow == Calendar.SUNDAY) 7 else dow - 1
    }

    private fun upcomingDate(from: Calendar, monthZeroBased: Int, day: Int): Calendar {
        val out = (from.clone() as Calendar).apply {
            set(Calendar.MONTH, monthZeroBased)
            val maxDay = getActualMaximum(Calendar.DAY_OF_MONTH)
            set(Calendar.DAY_OF_MONTH, day.coerceIn(1, maxDay))
        }
        if (out.before(from)) {
            out.add(Calendar.YEAR, 1)
        }
        return out
    }
}
