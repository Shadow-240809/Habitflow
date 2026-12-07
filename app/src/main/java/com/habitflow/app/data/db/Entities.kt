package com.habitflow.app.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

enum class HabitKind(val label: String) {
    POSITIVE("Regular"),
    QUANTITATIVE("Counter / Goal"),
    AVOID("Avoid / Quit")
}

enum class HabitIntervalType(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    WEEKDAYS("Weekdays"),
    EVERY_X_DAYS("Interval")
}

@Serializable
data class HabitSubstep(
    val id: String = UUID.randomUUID().toString(),
    val title: String
)

@Serializable
data class VacationPeriod(
    val startDate: String, // YYYY-MM-DD
    val endDate: String? = null // null = ongoing
)

private val EntityJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val iconKey: String = "target",
    val colorArgb: Long = 0xFF006874L,
    val frequencyPerWeek: Int = 7,
    val reminderTime: String = "",
    val reminderEnabled: Boolean = false,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    // Extended Streak-parity v31 fields (non-destructive defaults)
    @ColumnInfo(defaultValue = "''") val description: String = "",
    @ColumnInfo(defaultValue = "'POSITIVE'") val habitKind: String = HabitKind.POSITIVE.name,
    @ColumnInfo(defaultValue = "'DAILY'") val intervalType: String = HabitIntervalType.DAILY.name,
    @ColumnInfo(defaultValue = "''") val scheduleWeekdaysCsv: String = "",
    @ColumnInfo(defaultValue = "2") val scheduleEveryDays: Int = 2,
    @ColumnInfo(defaultValue = "0") val fromLastDone: Boolean = false,
    @ColumnInfo(defaultValue = "1.0") val perDayTarget: Double = 1.0,
    @ColumnInfo(defaultValue = "''") val unitLabel: String = "",
    @ColumnInfo(defaultValue = "1.0") val incrementAmount: Double = 1.0,
    @ColumnInfo(defaultValue = "0.0") val dailyCost: Double = 0.0,
    @ColumnInfo(defaultValue = "0") val keepReminding: Boolean = false,
    @ColumnInfo(defaultValue = "'[]'") val substepsJson: String = "[]",
    @ColumnInfo(defaultValue = "'[]'") val vacationsJson: String = "[]",
    @ColumnInfo(defaultValue = "0") val isArchived: Boolean = false,
    @ColumnInfo(defaultValue = "0") val archivedAt: Long = 0L,
    // Streak-parity planned time, duration, snooze, and hourly repeat columns (v32)
    @ColumnInfo(defaultValue = "-1") val plannedMinute: Int = -1,
    @ColumnInfo(defaultValue = "0") val durationMinutes: Int = 0,
    @ColumnInfo(defaultValue = "10") val snoozeMinutes: Int = 10,
    @ColumnInfo(defaultValue = "0") val repeatEveryMinutes: Int = 0,
    @ColumnInfo(defaultValue = "-1") val repeatUntilMinute: Int = -1
) {
    val parsedKind: HabitKind
        get() = runCatching { HabitKind.valueOf(habitKind) }.getOrDefault(HabitKind.POSITIVE)

    val parsedInterval: HabitIntervalType
        get() = runCatching {
            HabitIntervalType.valueOf(intervalType)
        }.getOrElse {
            if (frequencyPerWeek in 1..6) HabitIntervalType.WEEKLY else HabitIntervalType.DAILY
        }

    val scheduledWeekdays: Set<Int>
        get() = scheduleWeekdaysCsv
            .split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 1..7 }
            .toSet()

    val substeps: List<HabitSubstep>
        get() = if (substepsJson.isBlank() || substepsJson == "[]") {
            emptyList()
        } else {
            runCatching { EntityJson.decodeFromString<List<HabitSubstep>>(substepsJson) }.getOrDefault(emptyList())
        }

    val vacations: List<VacationPeriod>
        get() = if (vacationsJson.isBlank() || vacationsJson == "[]") {
            emptyList()
        } else {
            runCatching { EntityJson.decodeFromString<List<VacationPeriod>>(vacationsJson) }.getOrDefault(emptyList())
        }

    val isOnVacation: Boolean
        get() = vacations.any { it.endDate == null }

    val isTimePlanned: Boolean
        get() = plannedMinute >= 0

    val effectiveReminderMinute: Int?
        get() = com.habitflow.app.data.HabitTimeFormatter.parseClockMinutes(reminderTime)
            ?: plannedMinute.takeIf { it >= 0 }

    companion object {
        fun encodeSubsteps(items: List<HabitSubstep>): String =
            if (items.isEmpty()) "[]" else EntityJson.encodeToString(items)

        fun encodeVacations(items: List<VacationPeriod>): String =
            if (items.isEmpty()) "[]" else EntityJson.encodeToString(items)
    }
}

@Entity(
    tableName = "completions",
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["habitId", "dateString"], unique = true),
        Index(value = ["dateString"])
    ]
)
data class CompletionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val habitId: String,
    val dateString: String, // Local YYYY-MM-DD
    @ColumnInfo(defaultValue = "1.0") val amount: Double = 1.0,
    @ColumnInfo(defaultValue = "''") val completedStepsCsv: String = "",
    @ColumnInfo(defaultValue = "0") val loggedAtMillis: Long = 0L
) {
    val completedSteps: Set<String>
        get() = if (completedStepsCsv.isBlank()) {
            emptySet()
        } else {
            completedStepsCsv.split(",").mapNotNull { it.trim().takeIf(String::isNotEmpty) }.toSet()
        }
}

@Entity(tableName = "routine_items")
data class RoutineItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val block: String = "Morning", // "Morning", "Afternoon", "Evening"
    val timeString: String = "07:30", // "HH:mm"
    val isCompleted: Boolean = false,
    val lastCompletedDate: String = "",
    val reminderEnabled: Boolean = false,
    val sortOrder: Int = 0
)

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val notes: String = "",
    val dueDateMillis: Long = 0L,
    val priority: String = "Medium", // "High", "Medium", "Low"
    val isCompleted: Boolean = false,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "''") val repeatRule: String = "", // "", "DAILY", "WEEKLY:1", "MONTHLY", "EVERY:3:DAYS", "SPACED:1"
    @ColumnInfo(defaultValue = "-1") val dueTimeMinutes: Int = -1,
    @ColumnInfo(defaultValue = "''") val tagsCsv: String = "",
    @ColumnInfo(defaultValue = "0") val isPinned: Boolean = false,
    @ColumnInfo(defaultValue = "''") val iconKey: String = ""
)

@Entity(
    tableName = "water_logs",
    indices = [Index(value = ["dateString"])]
)
data class WaterLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amountMl: Int,
    val drinkType: String = "Water",
    val timestamp: Long = System.currentTimeMillis(),
    val dateString: String // Local YYYY-MM-DD
)

@Entity(
    tableName = "habit_notes",
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["habitId", "dateString"]),
        Index(value = ["dateString"])
    ]
)
data class HabitNoteEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val habitId: String,
    val dateString: String,
    val type: String = "NOTE", // "NOTE", "PLANNED", "COMPLETED"
    val text: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "focus_sessions",
    indices = [Index(value = ["dateString"])]
)
data class FocusSessionEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val habitId: String = "",
    val label: String = "",
    val targetMinutes: Int = 25,
    val elapsedSeconds: Int = 0,
    val completed: Boolean = false,
    val startedAtMillis: Long = System.currentTimeMillis(),
    val dateString: String
)
