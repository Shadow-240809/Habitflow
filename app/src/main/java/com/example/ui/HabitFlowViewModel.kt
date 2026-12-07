package com.example.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.HabitStreakInfo
import com.example.data.StreakCalculator
import com.example.data.backup.HabitFlowBackupManager
import com.example.data.db.CompletionEntity
import com.example.data.db.HabitEntity
import com.example.data.db.RoutineItemEntity
import com.example.data.db.TaskEntity
import com.example.data.db.WaterLogEntity
import com.example.data.preferences.ThemePreferencesRepository
import com.example.data.repository.HabitFlowRepository
import com.example.notification.ReminderScheduler
import com.example.ui.theme.ColorSource
import com.example.ui.theme.HctSchemeGenerator
import com.example.ui.theme.ThemeConfig
import com.example.ui.theme.WallpaperConfig
import com.example.ui.theme.WallpaperSourceType
import com.example.ui.wallpaper.WallpaperColorExtractor
import com.example.ui.wallpaper.WallpaperStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SnackbarUndoEvent(
    val message: String,
    val actionLabel: String? = null,
    val onUndo: (() -> Unit)? = null
)

data class HabitWithStats(
    val habit: HabitEntity,
    val isDoneToday: Boolean,
    val completedDates: Set<String>,
    val streak: HabitStreakInfo
)

class HabitFlowViewModel(
    private val appContext: Context,
    private val repository: HabitFlowRepository,
    private val themePrefs: ThemePreferencesRepository
) : ViewModel() {

    private val _snackbarEvents = Channel<SnackbarUndoEvent>(Channel.BUFFERED)
    val snackbarEvents = _snackbarEvents.receiveAsFlow()

    private val _todayDateString = MutableStateFlow(StreakCalculator.todayDateString())
    val todayDateString: StateFlow<String> = _todayDateString.asStateFlow()

    private val _pendingRestorePreview = MutableStateFlow<HabitFlowBackupManager.ValidatedBackup?>(null)
    val pendingRestorePreview: StateFlow<HabitFlowBackupManager.ValidatedBackup?> = _pendingRestorePreview.asStateFlow()

    private val _backupBusy = MutableStateFlow(false)
    val backupBusy: StateFlow<Boolean> = _backupBusy.asStateFlow()

    private val _wallpaperBusy = MutableStateFlow(false)
    val wallpaperBusy: StateFlow<Boolean> = _wallpaperBusy.asStateFlow()

    val themeConfig: StateFlow<ThemeConfig?> = themePrefs.themeConfigFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val habits: StateFlow<List<HabitEntity>> = repository.habits
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val completions: StateFlow<List<CompletionEntity>> = repository.allCompletions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val habitsWithStats: StateFlow<List<HabitWithStats>> = combine(
        habits,
        completions,
        todayDateString
    ) { habitList, compList, today ->
        val byHabit = compList.groupBy { it.habitId }
        habitList.map { habit ->
            val dates = byHabit[habit.id]?.mapTo(HashSet()) { it.dateString } ?: emptySet()
            HabitWithStats(
                habit = habit,
                isDoneToday = dates.contains(today),
                completedDates = dates,
                streak = StreakCalculator.calculateStreak(dates, habit.frequencyPerWeek, today)
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val routineItems: StateFlow<List<RoutineItemEntity>> = repository.routineItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val tasks: StateFlow<List<TaskEntity>> = repository.tasks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val waterLogs: StateFlow<List<WaterLogEntity>> = repository.waterLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repository.seedInitialDataIfNeeded()
            }
        }
    }

    /**
     * Re-evaluates the local calendar date on resume so midnight rollovers immediately
     * refresh daily habit status, streaks, routines, water totals, and monthly progress.
     */
    fun refreshDateIfChanged() {
        val current = StreakCalculator.todayDateString()
        if (_todayDateString.value != current) {
            _todayDateString.value = current
        }
    }

    // ─── Theme & Settings ────────────────────────────────────────────────
    fun updateTheme(transform: (ThemeConfig) -> ThemeConfig) {
        viewModelScope.launch {
            themePrefs.updateThemeConfig(transform)
        }
    }

    fun setUseExactAlarms(enabled: Boolean) {
        viewModelScope.launch {
            themePrefs.updateThemeConfig { it.copy(useExactAlarms = enabled) }
            ReminderScheduler.rescheduleAll(appContext)
        }
    }

    // ─── Wallpaper Customization ─────────────────────────────────────────
    fun selectWallpaper(wallpaper: WallpaperConfig) {
        val sanitized = wallpaper.sanitized()
        viewModelScope.launch {
            val extractedSeed = if (sanitized.autoExtractAccent && sanitized.isActive) {
                WallpaperColorExtractor.extractAccentForConfig(appContext, sanitized)
            } else {
                null
            }
            themePrefs.updateThemeConfig { current ->
                current.copy(
                    wallpaper = sanitized,
                    colorSource = if (extractedSeed != null) ColorSource.CUSTOM else current.colorSource,
                    seedColorArgb = extractedSeed ?: current.seedColorArgb
                )
            }
        }
    }

    fun importGalleryWallpaper(uri: Uri) {
        if (_wallpaperBusy.value) return
        viewModelScope.launch {
            _wallpaperBusy.value = true
            try {
                val result = WallpaperStorage.importPhotoFromUri(appContext, uri)
                result.fold(
                    onSuccess = { imported ->
                        themePrefs.updateThemeConfig { current ->
                            val nextWallpaper = current.wallpaper.copy(
                                sourceType = WallpaperSourceType.CUSTOM_PHOTO,
                                customPhotoPath = imported.filePath
                            ).sanitized()
                            val applyAccent = nextWallpaper.autoExtractAccent
                            current.copy(
                                wallpaper = nextWallpaper,
                                colorSource = if (applyAccent) ColorSource.CUSTOM else current.colorSource,
                                seedColorArgb = if (applyAccent) imported.extractedSeedArgb else current.seedColorArgb
                            )
                        }
                        emitMessage("Custom photo wallpaper applied")
                    },
                    onFailure = { error ->
                        emitMessage("Could not load photo: ${error.localizedMessage ?: "Unsupported image"}")
                    }
                )
            } finally {
                _wallpaperBusy.value = false
            }
        }
    }

    fun clearCustomWallpaperPhoto() {
        viewModelScope.launch(Dispatchers.IO) {
            val oldPath = themeConfig.value?.wallpaper?.customPhotoPath
            WallpaperStorage.deleteCustomPhoto(appContext, oldPath)
            themePrefs.updateThemeConfig { current ->
                current.copy(
                    wallpaper = current.wallpaper.copy(
                        sourceType = if (current.wallpaper.sourceType == WallpaperSourceType.CUSTOM_PHOTO) {
                            WallpaperSourceType.NONE
                        } else {
                            current.wallpaper.sourceType
                        },
                        customPhotoPath = null
                    )
                )
            }
            emitMessage("Custom wallpaper photo removed")
        }
    }

    fun extractAndApplyWallpaperAccent() {
        val currentWallpaper = themeConfig.value?.wallpaper ?: return
        if (!currentWallpaper.isActive) return
        viewModelScope.launch {
            val extracted = WallpaperColorExtractor.extractAccentForConfig(appContext, currentWallpaper)
            if (extracted != null) {
                themePrefs.updateThemeConfig { current ->
                    current.copy(
                        colorSource = ColorSource.CUSTOM,
                        seedColorArgb = extracted
                    )
                }
                val hex = HctSchemeGenerator.argbToHex(extracted)
                emitMessage("Theme accent matched to wallpaper ($hex)")
            } else {
                emitMessage("Could not extract accent color from current wallpaper")
            }
        }
    }

    fun emitMessage(message: String, actionLabel: String? = null, onUndo: (() -> Unit)? = null) {
        _snackbarEvents.trySend(SnackbarUndoEvent(message, actionLabel, onUndo))
    }

    /**
     * Non-destructively saves user focus preferences and ensures matching starter habits
     * exist without removing or modifying any existing user habits.
     */
    fun applyOnboardingPreferences(userName: String, focusAreas: List<String>) {
        viewModelScope.launch {
            themePrefs.updateThemeConfig {
                it.copy(
                    userName = userName.trim(),
                    focusAreas = focusAreas,
                    hasCompletedOnboarding = true
                )
            }
            if (focusAreas.isEmpty()) return@launch
            val existingTitles = habits.value.map { it.title.lowercase() }.toSet()
            val starterCatalog = mapOf(
                "Mindfulness" to HabitEntity(
                    id = "habit_mindful",
                    title = "Morning Meditation",
                    iconKey = "meditate",
                    colorArgb = 0xFF6B4EC4L,
                    frequencyPerWeek = 7,
                    reminderTime = "07:30"
                ),
                "Movement" to HabitEntity(
                    id = "habit_move",
                    title = "Strength & Mobility",
                    iconKey = "fitness",
                    colorArgb = 0xFF1E7B56L,
                    frequencyPerWeek = 4,
                    reminderTime = "17:30"
                ),
                "Reading" to HabitEntity(
                    id = "habit_read",
                    title = "Read 20 Pages",
                    iconKey = "book",
                    colorArgb = 0xFF3B4CCAL,
                    frequencyPerWeek = 7,
                    reminderTime = "21:00"
                ),
                "Deep Work" to HabitEntity(
                    id = "habit_focus_deep",
                    title = "60 min Deep Focus",
                    iconKey = "spark",
                    colorArgb = 0xFF28559AL,
                    frequencyPerWeek = 5,
                    reminderTime = "09:30"
                ),
                "Sleep" to HabitEntity(
                    id = "habit_sleep_winddown",
                    title = "Evening Wind-Down",
                    iconKey = "sleep",
                    colorArgb = 0xFF635D85L,
                    frequencyPerWeek = 7,
                    reminderTime = "22:15"
                )
            )
            var nextOrder = (habits.value.maxOfOrNull { it.sortOrder } ?: 0) + 1
            focusAreas.forEach { area ->
                val template = starterCatalog[area] ?: return@forEach
                if (template.title.lowercase() !in existingTitles) {
                    repository.upsertHabit(template.copy(sortOrder = nextOrder++))
                }
            }
        }
    }

    // ─── Offline JSON Backup & Restore (SAF) ─────────────────────────────
    fun exportBackupToUri(uri: Uri) {
        if (_backupBusy.value) return
        viewModelScope.launch {
            _backupBusy.value = true
            try {
                val snapshot = kotlinx.coroutines.withContext(Dispatchers.IO) {
                    repository.captureBackupSnapshot()
                }
                val jsonContent = HabitFlowBackupManager.exportToJson(
                    habits = snapshot.habits,
                    completions = snapshot.completions,
                    routineItems = snapshot.routineItems,
                    tasks = snapshot.tasks,
                    waterLogs = snapshot.waterLogs,
                    themeConfig = themeConfig.value
                )
                val result = HabitFlowBackupManager.writeBackupToUri(appContext, uri, jsonContent)
                result.fold(
                    onSuccess = {
                        val totalItems = snapshot.habits.size + snapshot.routineItems.size +
                            snapshot.tasks.size + snapshot.waterLogs.size
                        emitMessage("Backup exported ($totalItems items + ${snapshot.completions.size} check-ins)")
                    },
                    onFailure = { error ->
                        emitMessage("Export failed: ${error.localizedMessage ?: "Unable to write file"}")
                    }
                )
            } finally {
                _backupBusy.value = false
            }
        }
    }

    fun inspectBackupFromUri(uri: Uri) {
        if (_backupBusy.value) return
        viewModelScope.launch {
            _backupBusy.value = true
            try {
                val readResult = HabitFlowBackupManager.readBackupFromUri(appContext, uri)
                readResult.fold(
                    onSuccess = { rawJson ->
                        HabitFlowBackupManager.parseAndValidate(rawJson).fold(
                            onSuccess = { validated ->
                                _pendingRestorePreview.value = validated
                            },
                            onFailure = { error ->
                                emitMessage("Invalid backup: ${error.message ?: "Unsupported file"}")
                            }
                        )
                    },
                    onFailure = { error ->
                        emitMessage("Could not read file: ${error.localizedMessage ?: "Access denied"}")
                    }
                )
            } finally {
                _backupBusy.value = false
            }
        }
    }

    fun confirmRestoreBackup(restoreThemePreferences: Boolean) {
        val validated = _pendingRestorePreview.value ?: return
        if (_backupBusy.value) return
        viewModelScope.launch {
            _backupBusy.value = true
            try {
                val result = runCatching {
                    kotlinx.coroutines.withContext(Dispatchers.IO) {
                        repository.restoreBackupAtomically(
                            habits = validated.habits,
                            completions = validated.completions,
                            routineItems = validated.routineItems,
                            tasks = validated.tasks,
                            waterLogs = validated.waterLogs
                        )
                    }
                    if (restoreThemePreferences && validated.themeConfig != null) {
                        themePrefs.replaceThemeConfig(validated.themeConfig)
                    }
                    ReminderScheduler.rescheduleAll(appContext)
                }
                _pendingRestorePreview.value = null
                result.fold(
                    onSuccess = {
                        val s = validated.summary
                        emitMessage(
                            "Restored ${s.habitCount} habits, ${s.routineCount} routines, ${s.taskCount} tasks, ${s.waterLogCount} water logs"
                        )
                    },
                    onFailure = { error ->
                        emitMessage("Restore failed: ${error.localizedMessage ?: "Database error"}")
                    }
                )
            } finally {
                _backupBusy.value = false
            }
        }
    }

    fun dismissRestorePreview() {
        _pendingRestorePreview.value = null
    }

    // ─── Habits ──────────────────────────────────────────────────────────
    fun toggleHabitToday(habit: HabitEntity) {
        refreshDateIfChanged()
        val today = _todayDateString.value
        viewModelScope.launch {
            val nowDone = repository.toggleHabitCompletion(habit.id, today)
            val msg = if (nowDone) "Completed \"${habit.title}\"" else "Unmarked \"${habit.title}\""
            emitMessage(
                message = msg,
                actionLabel = "Undo",
                onUndo = {
                    viewModelScope.launch {
                        repository.setHabitCompletion(habit.id, !nowDone, today)
                    }
                }
            )
        }
    }

    fun toggleHabitOnDate(habit: HabitEntity, dateString: String) {
        viewModelScope.launch {
            repository.toggleHabitCompletion(habit.id, dateString)
        }
    }

    fun saveHabit(habit: HabitEntity) {
        viewModelScope.launch {
            repository.upsertHabit(habit)
            val useExact = themeConfig.value?.useExactAlarms == true
            ReminderScheduler.scheduleHabitReminder(appContext, habit, useExact)
        }
    }

    fun deleteHabit(habit: HabitEntity) {
        viewModelScope.launch {
            // Snapshot completions before deletion so Undo restores full streak history
            val savedCompletions = repository.getCompletionsForHabit(habit.id)
            ReminderScheduler.cancelReminder(appContext, "habit_rem_${habit.id}", "habit", habit.id)
            repository.deleteHabit(habit)
            emitMessage(
                message = "Deleted \"${habit.title}\"",
                actionLabel = "Undo",
                onUndo = {
                    viewModelScope.launch {
                        repository.restoreHabitWithCompletions(habit, savedCompletions)
                        if (habit.reminderEnabled) {
                            val useExact = themeConfig.value?.useExactAlarms == true
                            ReminderScheduler.scheduleHabitReminder(appContext, habit, useExact)
                        }
                    }
                }
            )
        }
    }

    // ─── Routine ─────────────────────────────────────────────────────────
    fun toggleRoutineItem(item: RoutineItemEntity) {
        refreshDateIfChanged()
        val today = _todayDateString.value
        viewModelScope.launch {
            repository.toggleRoutineItem(item, today)
        }
    }

    fun saveRoutineItem(item: RoutineItemEntity) {
        viewModelScope.launch {
            val insertedId = repository.upsertRoutineItem(item)
            val saved = if (item.id == 0L) item.copy(id = insertedId) else item
            val useExact = themeConfig.value?.useExactAlarms == true
            ReminderScheduler.scheduleRoutineReminder(appContext, saved, useExact)
        }
    }

    fun toggleRoutineReminder(item: RoutineItemEntity, enabled: Boolean) {
        saveRoutineItem(item.copy(reminderEnabled = enabled))
    }

    fun deleteRoutineItem(item: RoutineItemEntity) {
        viewModelScope.launch {
            ReminderScheduler.cancelReminder(appContext, "routine_rem_${item.id}", "routine", item.id.toString())
            repository.deleteRoutineItem(item)
            emitMessage(
                message = "Removed \"${item.title}\"",
                actionLabel = "Undo",
                onUndo = {
                    viewModelScope.launch {
                        val restoredId = repository.upsertRoutineItem(item)
                        if (item.reminderEnabled) {
                            val restored = if (item.id == 0L) item.copy(id = restoredId) else item
                            val useExact = themeConfig.value?.useExactAlarms == true
                            ReminderScheduler.scheduleRoutineReminder(appContext, restored, useExact)
                        }
                    }
                }
            )
        }
    }

    fun reorderRoutineItems(ordered: List<RoutineItemEntity>) {
        viewModelScope.launch {
            repository.reorderRoutineItems(ordered)
        }
    }

    // ─── Tasks ───────────────────────────────────────────────────────────
    fun saveTask(task: TaskEntity) {
        viewModelScope.launch {
            repository.upsertTask(task)
        }
    }

    fun toggleTaskCompleted(task: TaskEntity) {
        viewModelScope.launch {
            val next = task.copy(isCompleted = !task.isCompleted)
            repository.upsertTask(next)
            if (next.isCompleted) {
                emitMessage(
                    message = "Completed \"${task.title}\"",
                    actionLabel = "Undo",
                    onUndo = {
                        viewModelScope.launch { repository.upsertTask(task) }
                    }
                )
            }
        }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch {
            repository.deleteTask(task)
            emitMessage(
                message = "Deleted \"${task.title}\"",
                actionLabel = "Undo",
                onUndo = {
                    viewModelScope.launch { repository.upsertTask(task) }
                }
            )
        }
    }

    fun reorderTasks(reordered: List<TaskEntity>) {
        viewModelScope.launch {
            repository.reorderTasks(reordered)
        }
    }

    // ─── Water ───────────────────────────────────────────────────────────
    fun addWater(amountMl: Int, drinkType: String = "Water") {
        refreshDateIfChanged()
        val today = _todayDateString.value
        val safeAmount = amountMl.coerceIn(10, 5000)
        viewModelScope.launch {
            val id = repository.addWater(safeAmount, drinkType, today)
            emitMessage(
                message = "+$safeAmount ml $drinkType logged",
                actionLabel = "Undo",
                onUndo = {
                    viewModelScope.launch { repository.deleteWaterLogById(id) }
                }
            )
        }
    }

    fun undoLastWaterLog() {
        refreshDateIfChanged()
        val today = _todayDateString.value
        val latestToday = waterLogs.value
            .filter { it.dateString == today }
            .maxByOrNull { it.timestamp }
            ?: return
        deleteWaterLog(latestToday)
    }

    fun deleteWaterLog(log: WaterLogEntity) {
        viewModelScope.launch {
            repository.deleteWaterLog(log)
            emitMessage(
                message = "Removed ${log.amountMl} ml entry",
                actionLabel = "Undo",
                onUndo = {
                    viewModelScope.launch {
                        repository.addWater(log.amountMl, log.drinkType, log.dateString)
                    }
                }
            )
        }
    }

    fun updateWaterGoal(goalMl: Int) {
        val clamped = goalMl.coerceIn(500, 6000)
        updateTheme { it.copy(dailyWaterGoalMl = clamped) }
        emitMessage("Daily hydration goal set to $clamped ml")
    }

    class Factory(
        private val appContext: Context,
        private val repository: HabitFlowRepository,
        private val themePrefs: ThemePreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HabitFlowViewModel(appContext, repository, themePrefs) as T
        }
    }
}
