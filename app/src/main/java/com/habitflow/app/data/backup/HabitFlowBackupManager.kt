package com.habitflow.app.data.backup

import android.content.Context
import android.net.Uri
import com.habitflow.app.BuildConfig
import com.habitflow.app.data.StreakCalculator
import com.habitflow.app.data.db.CompletionEntity
import com.habitflow.app.data.db.FocusSessionEntity
import com.habitflow.app.data.db.HabitEntity
import com.habitflow.app.data.db.HabitIntervalType
import com.habitflow.app.data.db.HabitKind
import com.habitflow.app.data.db.HabitNoteEntity
import com.habitflow.app.data.db.RoutineItemEntity
import com.habitflow.app.data.db.TaskEntity
import com.habitflow.app.data.db.WaterLogEntity
import com.habitflow.app.ui.theme.ThemeConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

/**
 * Offline JSON Backup & Restore engine for HabitFlow using Android Storage Access Framework (SAF).
 * Preserves formatVersion = 1 compatibility while encoding all extended Streak-parity fields cleanly.
 */
object HabitFlowBackupManager {

    const val CURRENT_FORMAT_VERSION = 1
    const val MIN_SUPPORTED_FORMAT_VERSION = 1
    const val MAX_SUPPORTED_FORMAT_VERSION = 1
    private const val MAX_BACKUP_BYTES = 10 * 1024 * 1024 // 10 MB safety ceiling

    private val VALID_ROUTINE_BLOCKS = setOf("Morning", "Afternoon", "Evening")
    private val VALID_TASK_PRIORITIES = setOf("High", "Medium", "Low")

    private val backupJson = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Serializable
    data class HabitBackupDto(
        val id: String,
        val title: String,
        val iconKey: String = "target",
        val colorArgb: Long = 0xFF006874L,
        val frequencyPerWeek: Int = 7,
        val reminderTime: String = "",
        val reminderEnabled: Boolean = false,
        val sortOrder: Int = 0,
        val createdAt: Long = 0L,
        val description: String = "",
        val habitKind: String = HabitKind.POSITIVE.name,
        val intervalType: String = HabitIntervalType.DAILY.name,
        val scheduleWeekdaysCsv: String = "",
        val scheduleEveryDays: Int = 2,
        val fromLastDone: Boolean = false,
        val perDayTarget: Double = 1.0,
        val unitLabel: String = "",
        val incrementAmount: Double = 1.0,
        val dailyCost: Double = 0.0,
        val keepReminding: Boolean = false,
        val substepsJson: String = "[]",
        val vacationsJson: String = "[]",
        val isArchived: Boolean = false,
        val archivedAt: Long = 0L,
        val plannedMinute: Int = -1,
        val durationMinutes: Int = 0,
        val snoozeMinutes: Int = 10,
        val repeatEveryMinutes: Int = 0,
        val repeatUntilMinute: Int = -1
    )

    @Serializable
    data class CompletionBackupDto(
        val habitId: String,
        val dateString: String,
        val amount: Double = 1.0,
        val completedStepsCsv: String = "",
        val loggedAtMillis: Long = 0L
    )

    @Serializable
    data class RoutineBackupDto(
        val id: Long = 0L,
        val title: String,
        val block: String = "Morning",
        val timeString: String = "07:30",
        val isCompleted: Boolean = false,
        val lastCompletedDate: String = "",
        val reminderEnabled: Boolean = false,
        val sortOrder: Int = 0
    )

    @Serializable
    data class TaskBackupDto(
        val id: Long = 0L,
        val title: String,
        val notes: String = "",
        val dueDateMillis: Long = 0L,
        val priority: String = "Medium",
        val isCompleted: Boolean = false,
        val sortOrder: Int = 0,
        val createdAt: Long = 0L,
        val repeatRule: String = "",
        val dueTimeMinutes: Int = -1,
        val tagsCsv: String = "",
        val isPinned: Boolean = false,
        val iconKey: String = ""
    )

    @Serializable
    data class WaterLogBackupDto(
        val id: Long = 0L,
        val amountMl: Int,
        val drinkType: String = "Water",
        val timestamp: Long = 0L,
        val dateString: String
    )

    @Serializable
    data class HabitNoteBackupDto(
        val id: String = "",
        val habitId: String,
        val dateString: String,
        val type: String = "NOTE",
        val text: String,
        val createdAt: Long = 0L
    )

    @Serializable
    data class FocusSessionBackupDto(
        val id: String = "",
        val habitId: String = "",
        val label: String = "",
        val targetMinutes: Int = 25,
        val elapsedSeconds: Int = 0,
        val completed: Boolean = false,
        val startedAtMillis: Long = 0L,
        val dateString: String
    )

    @Serializable
    data class HabitFlowBackupPayload(
        val app: String = "HabitFlow",
        val formatVersion: Int = CURRENT_FORMAT_VERSION,
        val appVersion: String = BuildConfig.VERSION_NAME,
        val createdAtMillis: Long,
        val createdAtIso: String,
        val habits: List<HabitBackupDto> = emptyList(),
        val completions: List<CompletionBackupDto> = emptyList(),
        val routineItems: List<RoutineBackupDto> = emptyList(),
        val tasks: List<TaskBackupDto> = emptyList(),
        val waterLogs: List<WaterLogBackupDto> = emptyList(),
        val habitNotes: List<HabitNoteBackupDto> = emptyList(),
        val focusSessions: List<FocusSessionBackupDto> = emptyList(),
        val themeConfig: ThemeConfig? = null
    )

    data class BackupPreviewSummary(
        val formatVersion: Int,
        val createdAtIso: String,
        val habitCount: Int,
        val completionCount: Int,
        val routineCount: Int,
        val taskCount: Int,
        val waterLogCount: Int,
        val includesThemeConfig: Boolean,
        val habitNoteCount: Int = 0,
        val focusSessionCount: Int = 0
    )

    data class ValidatedBackup(
        val payload: HabitFlowBackupPayload,
        val habits: List<HabitEntity>,
        val completions: List<CompletionEntity>,
        val routineItems: List<RoutineItemEntity>,
        val tasks: List<TaskEntity>,
        val waterLogs: List<WaterLogEntity>,
        val habitNotes: List<HabitNoteEntity>,
        val focusSessions: List<FocusSessionEntity>,
        val themeConfig: ThemeConfig?,
        val summary: BackupPreviewSummary
    )

    fun suggestedFileName(nowMillis: Long = System.currentTimeMillis()): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd_HHmm", Locale.US)
        return "habitflow-backup-${formatter.format(Date(nowMillis))}.json"
    }

    fun exportToJson(
        habits: List<HabitEntity>,
        completions: List<CompletionEntity>,
        routineItems: List<RoutineItemEntity>,
        tasks: List<TaskEntity>,
        waterLogs: List<WaterLogEntity>,
        themeConfig: ThemeConfig?,
        habitNotes: List<HabitNoteEntity> = emptyList(),
        focusSessions: List<FocusSessionEntity> = emptyList(),
        createdAtMillis: Long = System.currentTimeMillis()
    ): String {
        val isoFormatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val payload = HabitFlowBackupPayload(
            formatVersion = CURRENT_FORMAT_VERSION,
            appVersion = BuildConfig.VERSION_NAME,
            createdAtMillis = createdAtMillis,
            createdAtIso = isoFormatter.format(Date(createdAtMillis)),
            habits = habits.map {
                HabitBackupDto(
                    id = it.id,
                    title = it.title,
                    iconKey = it.iconKey,
                    colorArgb = it.colorArgb,
                    frequencyPerWeek = it.frequencyPerWeek,
                    reminderTime = it.reminderTime,
                    reminderEnabled = it.reminderEnabled,
                    sortOrder = it.sortOrder,
                    createdAt = it.createdAt,
                    description = it.description,
                    habitKind = it.habitKind,
                    intervalType = it.intervalType,
                    scheduleWeekdaysCsv = it.scheduleWeekdaysCsv,
                    scheduleEveryDays = it.scheduleEveryDays,
                    fromLastDone = it.fromLastDone,
                    perDayTarget = it.perDayTarget,
                    unitLabel = it.unitLabel,
                    incrementAmount = it.incrementAmount,
                    dailyCost = it.dailyCost,
                    keepReminding = it.keepReminding,
                    substepsJson = it.substepsJson,
                    vacationsJson = it.vacationsJson,
                    isArchived = it.isArchived,
                    archivedAt = it.archivedAt,
                    plannedMinute = it.plannedMinute,
                    durationMinutes = it.durationMinutes,
                    snoozeMinutes = it.snoozeMinutes,
                    repeatEveryMinutes = it.repeatEveryMinutes,
                    repeatUntilMinute = it.repeatUntilMinute
                )
            },
            completions = completions.map {
                CompletionBackupDto(
                    habitId = it.habitId,
                    dateString = it.dateString,
                    amount = it.amount,
                    completedStepsCsv = it.completedStepsCsv,
                    loggedAtMillis = it.loggedAtMillis
                )
            },
            routineItems = routineItems.map {
                RoutineBackupDto(
                    id = it.id,
                    title = it.title,
                    block = it.block,
                    timeString = it.timeString,
                    isCompleted = it.isCompleted,
                    lastCompletedDate = it.lastCompletedDate,
                    reminderEnabled = it.reminderEnabled,
                    sortOrder = it.sortOrder
                )
            },
            tasks = tasks.map {
                TaskBackupDto(
                    id = it.id,
                    title = it.title,
                    notes = it.notes,
                    dueDateMillis = it.dueDateMillis,
                    priority = it.priority,
                    isCompleted = it.isCompleted,
                    sortOrder = it.sortOrder,
                    createdAt = it.createdAt,
                    repeatRule = it.repeatRule,
                    dueTimeMinutes = it.dueTimeMinutes,
                    tagsCsv = it.tagsCsv,
                    isPinned = it.isPinned,
                    iconKey = it.iconKey
                )
            },
            waterLogs = waterLogs.map {
                WaterLogBackupDto(
                    id = it.id,
                    amountMl = it.amountMl,
                    drinkType = it.drinkType,
                    timestamp = it.timestamp,
                    dateString = it.dateString
                )
            },
            habitNotes = habitNotes.map {
                HabitNoteBackupDto(
                    id = it.id,
                    habitId = it.habitId,
                    dateString = it.dateString,
                    type = it.type,
                    text = it.text,
                    createdAt = it.createdAt
                )
            },
            focusSessions = focusSessions.map {
                FocusSessionBackupDto(
                    id = it.id,
                    habitId = it.habitId,
                    label = it.label,
                    targetMinutes = it.targetMinutes,
                    elapsedSeconds = it.elapsedSeconds,
                    completed = it.completed,
                    startedAtMillis = it.startedAtMillis,
                    dateString = it.dateString
                )
            },
            themeConfig = themeConfig
        )
        return backupJson.encodeToString(payload)
    }

    fun parseAndValidate(rawJson: String): Result<ValidatedBackup> = runCatching {
        if (rawJson.isBlank()) {
            throw IllegalArgumentException("Selected backup file is empty.")
        }
        if (rawJson.length > MAX_BACKUP_BYTES) {
            throw IllegalArgumentException("Backup file exceeds the 10 MB safety limit.")
        }

        val payload = try {
            backupJson.decodeFromString<HabitFlowBackupPayload>(rawJson)
        } catch (e: Exception) {
            throw IllegalArgumentException("Invalid HabitFlow JSON backup format.", e)
        }

        if (payload.app.isNotBlank() && payload.app != "HabitFlow") {
            throw IllegalArgumentException("This file is not a HabitFlow backup (${payload.app}).")
        }
        if (payload.formatVersion < MIN_SUPPORTED_FORMAT_VERSION) {
            throw IllegalArgumentException("Invalid backup format version (${payload.formatVersion}).")
        }
        if (payload.formatVersion > MAX_SUPPORTED_FORMAT_VERSION) {
            throw IllegalArgumentException(
                "Backup format v${payload.formatVersion} requires a newer version of HabitFlow (supported: v$MAX_SUPPORTED_FORMAT_VERSION)."
            )
        }

        val seenHabitIds = HashSet<String>()
        val habits = payload.habits.mapIndexed { idx, dto ->
            val trimmedId = dto.id.trim()
            val trimmedTitle = dto.title.trim()
            if (trimmedId.isEmpty()) throw IllegalArgumentException("Habit at index $idx is missing an ID.")
            if (!seenHabitIds.add(trimmedId)) throw IllegalArgumentException("Duplicate habit ID found in backup: $trimmedId")
            if (trimmedTitle.isEmpty()) throw IllegalArgumentException("Habit '$trimmedId' is missing a title.")
            HabitEntity(
                id = trimmedId,
                title = trimmedTitle,
                iconKey = dto.iconKey.ifBlank { "target" },
                colorArgb = dto.colorArgb,
                frequencyPerWeek = dto.frequencyPerWeek.coerceIn(1, 31),
                reminderTime = dto.reminderTime.trim(),
                reminderEnabled = dto.reminderEnabled,
                sortOrder = dto.sortOrder.coerceAtLeast(0),
                createdAt = if (dto.createdAt > 0L) dto.createdAt else System.currentTimeMillis(),
                description = dto.description,
                habitKind = dto.habitKind.ifBlank { HabitKind.POSITIVE.name },
                intervalType = dto.intervalType.ifBlank { HabitIntervalType.DAILY.name },
                scheduleWeekdaysCsv = dto.scheduleWeekdaysCsv,
                scheduleEveryDays = dto.scheduleEveryDays.coerceIn(1, 365),
                fromLastDone = dto.fromLastDone,
                perDayTarget = dto.perDayTarget.coerceAtLeast(0.01),
                unitLabel = dto.unitLabel,
                incrementAmount = dto.incrementAmount.coerceAtLeast(0.01),
                dailyCost = dto.dailyCost.coerceAtLeast(0.0),
                keepReminding = dto.keepReminding,
                substepsJson = dto.substepsJson.ifBlank { "[]" },
                vacationsJson = dto.vacationsJson.ifBlank { "[]" },
                isArchived = dto.isArchived,
                archivedAt = dto.archivedAt,
                plannedMinute = dto.plannedMinute.coerceIn(-1, 1439),
                durationMinutes = dto.durationMinutes.coerceIn(0, 1439),
                snoozeMinutes = dto.snoozeMinutes.coerceIn(1, 720),
                repeatEveryMinutes = dto.repeatEveryMinutes.coerceIn(0, 1439),
                repeatUntilMinute = dto.repeatUntilMinute.coerceIn(-1, 1439)
            )
        }

        val seenCompletionKeys = HashSet<Pair<String, String>>()
        val completions = buildList {
            payload.completions.forEachIndexed { idx, dto ->
                val habitId = dto.habitId.trim()
                val date = dto.dateString.trim()
                if (habitId !in seenHabitIds) {
                    throw IllegalArgumentException(
                        "Completion at index $idx references unknown habit ID '$habitId' (foreign-key violation)."
                    )
                }
                if (StreakCalculator.toEpochDay(date) == null) {
                    throw IllegalArgumentException(
                        "Completion at index $idx has an invalid date '$date' (expected YYYY-MM-DD)."
                    )
                }
                if (seenCompletionKeys.add(habitId to date)) {
                    add(
                        CompletionEntity(
                            id = 0L,
                            habitId = habitId,
                            dateString = date,
                            amount = dto.amount.coerceAtLeast(0.0),
                            completedStepsCsv = dto.completedStepsCsv,
                            loggedAtMillis = dto.loggedAtMillis.coerceAtLeast(0L)
                        )
                    )
                }
            }
        }

        val routineItems = payload.routineItems.mapIndexed { idx, dto ->
            val title = dto.title.trim()
            if (title.isEmpty()) throw IllegalArgumentException("Routine item at index $idx is missing a title.")
            val block = if (dto.block in VALID_ROUTINE_BLOCKS) dto.block else "Morning"
            RoutineItemEntity(
                id = 0L,
                title = title,
                block = block,
                timeString = dto.timeString.trim().ifBlank { "07:30" },
                isCompleted = dto.isCompleted,
                lastCompletedDate = dto.lastCompletedDate.trim(),
                reminderEnabled = dto.reminderEnabled,
                sortOrder = dto.sortOrder.coerceAtLeast(0)
            )
        }

        val tasks = payload.tasks.mapIndexed { idx, dto ->
            val title = dto.title.trim()
            if (title.isEmpty()) throw IllegalArgumentException("Task at index $idx is missing a title.")
            val priority = if (dto.priority in VALID_TASK_PRIORITIES) dto.priority else "Medium"
            TaskEntity(
                id = 0L,
                title = title,
                notes = dto.notes,
                dueDateMillis = dto.dueDateMillis.coerceAtLeast(0L),
                priority = priority,
                isCompleted = dto.isCompleted,
                sortOrder = dto.sortOrder.coerceAtLeast(0),
                createdAt = if (dto.createdAt > 0L) dto.createdAt else System.currentTimeMillis(),
                repeatRule = dto.repeatRule,
                dueTimeMinutes = dto.dueTimeMinutes,
                tagsCsv = dto.tagsCsv,
                isPinned = dto.isPinned,
                iconKey = dto.iconKey.trim().take(32)
            )
        }

        val waterLogs = payload.waterLogs.mapIndexed { idx, dto ->
            if (dto.amountMl <= 0 || dto.amountMl > 10_000) {
                throw IllegalArgumentException("Water log at index $idx has an invalid amount (${dto.amountMl} ml).")
            }
            val date = dto.dateString.trim()
            if (StreakCalculator.toEpochDay(date) == null) {
                throw IllegalArgumentException("Water log at index $idx has an invalid date '$date'.")
            }
            WaterLogEntity(
                id = 0L,
                amountMl = dto.amountMl,
                drinkType = dto.drinkType.trim().ifBlank { "Water" },
                timestamp = if (dto.timestamp > 0L) dto.timestamp else System.currentTimeMillis(),
                dateString = date
            )
        }

        val habitNotes = payload.habitNotes.mapNotNull { dto ->
            val habitId = dto.habitId.trim()
            val date = dto.dateString.trim()
            val text = dto.text.trim()
            if (habitId !in seenHabitIds || text.isEmpty() || StreakCalculator.toEpochDay(date) == null) {
                null
            } else {
                HabitNoteEntity(
                    id = dto.id.ifBlank { UUID.randomUUID().toString() },
                    habitId = habitId,
                    dateString = date,
                    type = dto.type.ifBlank { "NOTE" },
                    text = text,
                    createdAt = if (dto.createdAt > 0L) dto.createdAt else System.currentTimeMillis()
                )
            }
        }

        val focusSessions = payload.focusSessions.mapNotNull { dto ->
            val date = dto.dateString.trim()
            if (StreakCalculator.toEpochDay(date) == null) {
                null
            } else {
                FocusSessionEntity(
                    id = dto.id.ifBlank { UUID.randomUUID().toString() },
                    habitId = dto.habitId,
                    label = dto.label,
                    targetMinutes = dto.targetMinutes.coerceIn(0, 600),
                    elapsedSeconds = dto.elapsedSeconds.coerceAtLeast(0),
                    completed = dto.completed,
                    startedAtMillis = if (dto.startedAtMillis > 0L) dto.startedAtMillis else System.currentTimeMillis(),
                    dateString = date
                )
            }
        }

        val sanitizedTheme = payload.themeConfig?.let { tc ->
            tc.copy(
                cornerRoundness = tc.cornerRoundness.coerceIn(0f, 1f),
                animationSpeed = tc.animationSpeed.coerceIn(0.5f, 2.0f),
                dailyWaterGoalMl = tc.dailyWaterGoalMl.coerceIn(500, 6000),
                dayCutoffHour = tc.dayCutoffHour.coerceIn(0, 6),
                weekStartDay = if (tc.weekStartDay in setOf(1, 6, 7)) tc.weekStartDay else 1,
                dailyFocusGoalMinutes = tc.dailyFocusGoalMinutes.coerceIn(5, 480),
                focusDefaultTargetMinutes = tc.focusDefaultTargetMinutes.coerceIn(0, 600),
                focusDefaultBreakMinutes = if (tc.focusDefaultTargetMinutes <= 0) 0 else tc.focusDefaultBreakMinutes.coerceIn(0, 120),
                focusDefaultRounds = tc.focusDefaultRounds.coerceIn(1, 12),
                focusSavedProfiles = tc.focusSavedProfiles
                    .mapNotNull { com.habitflow.app.data.HabitTimeFormatter.FocusProfile.parse(it)?.storageKey }
                    .distinct()
                    .take(8)
                    .ifEmpty { com.habitflow.app.data.HabitTimeFormatter.FocusProfile.DEFAULT_PROFILES.map { it.storageKey } },
                hasCompletedOnboarding = true,
                glass = tc.glass.copy(
                    refractionStrength = tc.glass.refractionStrength.coerceIn(0f, 1f),
                    edgeThickness = tc.glass.edgeThickness.coerceIn(0f, 1f),
                    dispersion = tc.glass.dispersion.coerceIn(0f, 1f),
                    blurAmount = tc.glass.blurAmount.coerceIn(0f, 1f),
                    tintOpacity = tc.glass.tintOpacity.coerceIn(0.05f, 0.85f),
                    fresnelStrength = tc.glass.fresnelStrength.coerceIn(0f, 1f),
                    glareStrength = tc.glass.glareStrength.coerceIn(0f, 1f),
                    glareAngle = ((tc.glass.glareAngle % 360f) + 360f) % 360f
                )
            )
        }

        val summary = BackupPreviewSummary(
            formatVersion = payload.formatVersion,
            createdAtIso = payload.createdAtIso.ifBlank { "Unknown date" },
            habitCount = habits.size,
            completionCount = completions.size,
            routineCount = routineItems.size,
            taskCount = tasks.size,
            waterLogCount = waterLogs.size,
            includesThemeConfig = sanitizedTheme != null,
            habitNoteCount = habitNotes.size,
            focusSessionCount = focusSessions.size
        )

        ValidatedBackup(
            payload = payload,
            habits = habits,
            completions = completions,
            routineItems = routineItems,
            tasks = tasks,
            waterLogs = waterLogs,
            habitNotes = habitNotes,
            focusSessions = focusSessions,
            themeConfig = sanitizedTheme,
            summary = summary
        )
    }

    suspend fun writeBackupToUri(
        context: Context,
        uri: Uri,
        jsonContent: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val stream = context.contentResolver.openOutputStream(uri, "wt")
                ?: throw IOException("Unable to open destination file for writing.")
            stream.bufferedWriter(Charsets.UTF_8).use { writer ->
                writer.write(jsonContent)
            }
        }
    }

    suspend fun readBackupFromUri(
        context: Context,
        uri: Uri
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val stream = context.contentResolver.openInputStream(uri)
                ?: throw IOException("Unable to open selected backup file.")
            stream.bufferedReader(Charsets.UTF_8).use { reader ->
                val buffer = StringBuilder()
                val chunk = CharArray(8192)
                var total = 0
                while (true) {
                    val read = reader.read(chunk)
                    if (read == -1) break
                    total += read
                    if (total > MAX_BACKUP_BYTES) {
                        throw IllegalArgumentException("Backup file exceeds the 10 MB safety limit.")
                    }
                    buffer.append(chunk, 0, read)
                }
                buffer.toString()
            }
        }
    }
}
