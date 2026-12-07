package com.example.data.backup

import android.content.Context
import android.net.Uri
import com.example.BuildConfig
import com.example.data.StreakCalculator
import com.example.data.db.CompletionEntity
import com.example.data.db.HabitEntity
import com.example.data.db.RoutineItemEntity
import com.example.data.db.TaskEntity
import com.example.data.db.WaterLogEntity
import com.example.ui.theme.ThemeConfig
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

/**
 * Offline JSON Backup & Restore engine for HabitFlow using Android Storage Access Framework (SAF).
 *
 * Security & data integrity guarantees:
 * - Strictly offline: reads/writes only user-selected SAF [Uri]s, never transmits to any server.
 * - Never includes API keys, credentials, or secrets.
 * - Exports all five Room entity tables plus optional [ThemeConfig] preferences.
 * - Validates JSON schema, format version, required fields, and foreign-key integrity
 *   (`completions.habitId -> habits.id`) BEFORE any database write occurs.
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
        val createdAt: Long = 0L
    )

    @Serializable
    data class CompletionBackupDto(
        val habitId: String,
        val dateString: String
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
        val createdAt: Long = 0L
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
        val includesThemeConfig: Boolean
    )

    data class ValidatedBackup(
        val payload: HabitFlowBackupPayload,
        val habits: List<HabitEntity>,
        val completions: List<CompletionEntity>,
        val routineItems: List<RoutineItemEntity>,
        val tasks: List<TaskEntity>,
        val waterLogs: List<WaterLogEntity>,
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
                    createdAt = it.createdAt
                )
            },
            completions = completions.map {
                CompletionBackupDto(
                    habitId = it.habitId,
                    dateString = it.dateString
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
                    createdAt = it.createdAt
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
            themeConfig = themeConfig
        )
        return backupJson.encodeToString(payload)
    }

    /**
     * Parses and strictly validates an imported JSON backup string without touching the database.
     */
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
            throw IllegalArgumentException(
                "Invalid backup format version (${payload.formatVersion})."
            )
        }
        if (payload.formatVersion > MAX_SUPPORTED_FORMAT_VERSION) {
            throw IllegalArgumentException(
                "Backup format v${payload.formatVersion} requires a newer version of HabitFlow (supported: v$MAX_SUPPORTED_FORMAT_VERSION)."
            )
        }

        // 1. Validate Habits & collect primary keys for FK check
        val seenHabitIds = HashSet<String>()
        val habits = payload.habits.mapIndexed { idx, dto ->
            val trimmedId = dto.id.trim()
            val trimmedTitle = dto.title.trim()
            if (trimmedId.isEmpty()) {
                throw IllegalArgumentException("Habit at index $idx is missing an ID.")
            }
            if (!seenHabitIds.add(trimmedId)) {
                throw IllegalArgumentException("Duplicate habit ID found in backup: $trimmedId")
            }
            if (trimmedTitle.isEmpty()) {
                throw IllegalArgumentException("Habit '$trimmedId' is missing a title.")
            }
            HabitEntity(
                id = trimmedId,
                title = trimmedTitle,
                iconKey = dto.iconKey.ifBlank { "target" },
                colorArgb = dto.colorArgb,
                frequencyPerWeek = dto.frequencyPerWeek.coerceIn(1, 7),
                reminderTime = dto.reminderTime.trim(),
                reminderEnabled = dto.reminderEnabled,
                sortOrder = dto.sortOrder.coerceAtLeast(0),
                createdAt = if (dto.createdAt > 0L) dto.createdAt else System.currentTimeMillis()
            )
        }

        // 2. Validate Completions & enforce foreign-key referential integrity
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
                    add(CompletionEntity(id = 0L, habitId = habitId, dateString = date))
                }
            }
        }

        // 3. Validate Routine items
        val routineItems = payload.routineItems.mapIndexed { idx, dto ->
            val title = dto.title.trim()
            if (title.isEmpty()) {
                throw IllegalArgumentException("Routine item at index $idx is missing a title.")
            }
            val block = if (dto.block in VALID_ROUTINE_BLOCKS) dto.block else "Morning"
            RoutineItemEntity(
                id = 0L, // Re-generate cleanly on restore to avoid primary-key collisions
                title = title,
                block = block,
                timeString = dto.timeString.trim().ifBlank { "07:30" },
                isCompleted = dto.isCompleted,
                lastCompletedDate = dto.lastCompletedDate.trim(),
                reminderEnabled = dto.reminderEnabled,
                sortOrder = dto.sortOrder.coerceAtLeast(0)
            )
        }

        // 4. Validate Tasks
        val tasks = payload.tasks.mapIndexed { idx, dto ->
            val title = dto.title.trim()
            if (title.isEmpty()) {
                throw IllegalArgumentException("Task at index $idx is missing a title.")
            }
            val priority = if (dto.priority in VALID_TASK_PRIORITIES) dto.priority else "Medium"
            TaskEntity(
                id = 0L,
                title = title,
                notes = dto.notes,
                dueDateMillis = dto.dueDateMillis.coerceAtLeast(0L),
                priority = priority,
                isCompleted = dto.isCompleted,
                sortOrder = dto.sortOrder.coerceAtLeast(0),
                createdAt = if (dto.createdAt > 0L) dto.createdAt else System.currentTimeMillis()
            )
        }

        // 5. Validate Water logs
        val waterLogs = payload.waterLogs.mapIndexed { idx, dto ->
            if (dto.amountMl <= 0 || dto.amountMl > 10_000) {
                throw IllegalArgumentException(
                    "Water log at index $idx has an invalid amount (${dto.amountMl} ml)."
                )
            }
            val date = dto.dateString.trim()
            if (StreakCalculator.toEpochDay(date) == null) {
                throw IllegalArgumentException(
                    "Water log at index $idx has an invalid date '$date'."
                )
            }
            WaterLogEntity(
                id = 0L,
                amountMl = dto.amountMl,
                drinkType = dto.drinkType.trim().ifBlank { "Water" },
                timestamp = if (dto.timestamp > 0L) dto.timestamp else System.currentTimeMillis(),
                dateString = date
            )
        }

        // 6. Sanitize optional ThemeConfig
        val sanitizedTheme = payload.themeConfig?.let { tc ->
            tc.copy(
                cornerRoundness = tc.cornerRoundness.coerceIn(0f, 1f),
                animationSpeed = tc.animationSpeed.coerceIn(0.5f, 2.0f),
                dailyWaterGoalMl = tc.dailyWaterGoalMl.coerceIn(500, 6000),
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
            includesThemeConfig = sanitizedTheme != null
        )

        ValidatedBackup(
            payload = payload,
            habits = habits,
            completions = completions,
            routineItems = routineItems,
            tasks = tasks,
            waterLogs = waterLogs,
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
