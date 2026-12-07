package com.habitflow.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.habitflow.app.data.HabitDetailedMetrics
import com.habitflow.app.data.HabitScheduleEngine
import com.habitflow.app.data.HabitStreakInfo
import com.habitflow.app.data.PerfectDaySummary
import com.habitflow.app.data.StreakCalculator
import com.habitflow.app.data.backup.AutoBackupWorker
import com.habitflow.app.data.backup.HabitDataImporter
import com.habitflow.app.data.backup.HabitFlowBackupManager
import com.habitflow.app.data.db.CompletionEntity
import com.habitflow.app.data.db.FocusSessionEntity
import com.habitflow.app.data.db.HabitEntity
import com.habitflow.app.data.db.HabitKind
import com.habitflow.app.data.db.HabitNoteEntity
import com.habitflow.app.data.db.RoutineItemEntity
import com.habitflow.app.data.db.TaskEntity
import com.habitflow.app.data.db.WaterLogEntity
import com.habitflow.app.data.preferences.ThemePreferencesRepository
import com.habitflow.app.data.repository.HabitFlowRepository
import com.habitflow.app.notification.ReminderScheduler
import com.habitflow.app.widget.WidgetSyncHelper
import com.habitflow.app.ui.theme.ColorSource
import com.habitflow.app.ui.theme.HctSchemeGenerator
import com.habitflow.app.ui.theme.ThemeConfig
import com.habitflow.app.ui.theme.WallpaperConfig
import com.habitflow.app.ui.theme.WallpaperSourceType
import com.habitflow.app.ui.wallpaper.WallpaperColorExtractor
import com.habitflow.app.ui.wallpaper.WallpaperStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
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
    val streak: HabitStreakInfo,
    val detailed: HabitDetailedMetrics = HabitDetailedMetrics(
        streak = streak,
        isDoneOnToday = isDoneToday,
        isRelapseToday = false,
        isScheduledToday = true,
        isPausedToday = false,
        todayAmount = if (isDoneToday) 1.0 else 0.0,
        checkedStepsToday = emptySet(),
        strengthPct = 0,
        totalCompletions = completedDates.size,
        totalAmount = completedDates.size.toDouble(),
        thisMonthCount = 0,
        secondChancesLeft = 0,
        savedDates = emptySet(),
        cleanDays = 0,
        moneySaved = 0.0
    ),
    val completionMap: Map<String, CompletionEntity> = emptyMap()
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

    init {
        viewModelScope.launch {
            themePrefs.themeConfigFlow.collect { cfg ->
                val logical = StreakCalculator.logicalTodayDateString(cfg.dayCutoffHour)
                if (_todayDateString.value != logical) {
                    _todayDateString.value = logical
                }
            }
        }
    }

    val habits: StateFlow<List<HabitEntity>> = repository.habits
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val completions: StateFlow<List<CompletionEntity>> = repository.allCompletions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val habitNotes: StateFlow<List<HabitNoteEntity>> = repository.habitNotes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val focusSessions: StateFlow<List<FocusSessionEntity>> = repository.focusSessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val allHabitsWithStats: StateFlow<List<HabitWithStats>> = combine(
        habits,
        completions,
        todayDateString,
        themeConfig
    ) { habitList, compList, today, cfg ->
        val weekStart = cfg?.weekStartDay ?: 1
        val secondChances = cfg?.secondChancesEnabled ?: false
        val cutoff = cfg?.dayCutoffHour ?: 0
        val byHabit = compList.groupBy { it.habitId }
        habitList.map { habit ->
            val entries = byHabit[habit.id].orEmpty()
            val compMap = entries.associateBy { it.dateString }
            val metrics = HabitScheduleEngine.calculateHabitMetrics(
                habit = habit,
                completions = compMap,
                todayDateString = today,
                weekStartIso = weekStart,
                secondChancesEnabled = secondChances,
                cutoffHour = cutoff
            )
            val anchor = HabitScheduleEngine.anchorDateString(habit, compMap, cutoff)
            val effectiveDates = if (habit.parsedKind == HabitKind.AVOID) {
                val anchorEpoch = StreakCalculator.toEpochDay(anchor) ?: 0L
                val todayEpoch = StreakCalculator.toEpochDay(today) ?: 0L
                val cleanSet = HashSet<String>()
                var cursor = maxOf(anchorEpoch, todayEpoch - 365L)
                while (cursor <= todayEpoch) {
                    val d = StreakCalculator.epochDayToDateString(cursor)
                    if (!HabitScheduleEngine.isPausedOn(habit, d) && d !in compMap) {
                        cleanSet.add(d)
                    }
                    cursor++
                }
                cleanSet
            } else {
                compMap.keys.filterTo(HashSet()) { d ->
                    HabitScheduleEngine.isCompletedOn(habit, compMap, d, anchor, today)
                }
            }
            HabitWithStats(
                habit = habit,
                isDoneToday = metrics.isDoneOnToday,
                completedDates = effectiveDates,
                streak = metrics.streak,
                detailed = metrics,
                completionMap = compMap
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val habitsWithStats: StateFlow<List<HabitWithStats>> = allHabitsWithStats
        .map { list -> list.filter { !it.habit.isArchived } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val archivedHabitsWithStats: StateFlow<List<HabitWithStats>> = allHabitsWithStats
        .map { list -> list.filter { it.habit.isArchived } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val perfectDaySummary: StateFlow<PerfectDaySummary> = combine(
        habits,
        completions,
        todayDateString,
        themeConfig
    ) { habitList, compList, today, cfg ->
        val compMapByHabit = compList.groupBy { it.habitId }
            .mapValues { (_, list) -> list.associateBy { it.dateString } }
        HabitScheduleEngine.calculatePerfectDays(
            habits = habitList,
            completionsByHabit = compMapByHabit,
            todayDateString = today,
            cutoffHour = cfg?.dayCutoffHour ?: 0
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PerfectDaySummary(0, 0, 0))

    val routineItems: StateFlow<List<RoutineItemEntity>> = repository.routineItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val tasks: StateFlow<List<TaskEntity>> = repository.tasks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val waterLogs: StateFlow<List<WaterLogEntity>> = repository.waterLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /**
     * Re-evaluates the local calendar date on resume so midnight rollovers immediately
     * refresh daily habit status, streaks, routines, water totals, and monthly progress.
     */
    fun refreshDateIfChanged() {
        val cutoff = themeConfig.value?.dayCutoffHour ?: 0
        val current = StreakCalculator.logicalTodayDateString(cutoff)
        if (_todayDateString.value != current) {
            _todayDateString.value = current
            WidgetSyncHelper.notifyAllWidgets(appContext)
        }
    }

    // ─── Theme & Settings ────────────────────────────────────────────────
    fun updateTheme(transform: (ThemeConfig) -> ThemeConfig) {
        viewModelScope.launch {
            val prevCutoff = themeConfig.value?.dayCutoffHour
            themePrefs.updateThemeConfig(transform)
            refreshDateIfChanged()
            if (prevCutoff != themeConfig.value?.dayCutoffHour) {
                ReminderScheduler.rescheduleAll(appContext)
            }
            WidgetSyncHelper.notifyAllWidgets(appContext)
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
     * Saves user onboarding preferences without preinstalling any sample habits.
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
                    themeConfig = themeConfig.value,
                    habitNotes = snapshot.habitNotes,
                    focusSessions = snapshot.focusSessions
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
                            waterLogs = validated.waterLogs,
                            habitNotes = validated.habitNotes,
                            focusSessions = validated.focusSessions
                        )
                    }
                    if (restoreThemePreferences && validated.themeConfig != null) {
                        themePrefs.replaceThemeConfig(validated.themeConfig)
                    }
                    ReminderScheduler.rescheduleAll(appContext)
                    WidgetSyncHelper.notifyAllWidgets(appContext)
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

    // ─── Multi-Format Importer & Auto-Backup ─────────────────────────────
    fun importHabitsFromUri(uri: Uri) {
        if (_backupBusy.value) return
        viewModelScope.launch {
            _backupBusy.value = true
            try {
                HabitDataImporter.importFromUri(appContext, uri).fold(
                    onSuccess = { imported ->
                        kotlinx.coroutines.withContext(Dispatchers.IO) {
                            repository.mergeImportedHabits(
                                habits = imported.habits,
                                completions = imported.completions,
                                notes = imported.notes
                            )
                        }
                        WidgetSyncHelper.notifyAllWidgets(appContext)
                        val skippedNote = if (imported.skippedEntries > 0) " (${imported.skippedEntries} skipped)" else ""
                        emitMessage("Imported ${imported.habits.size} habits & ${imported.completions.size} entries from ${imported.sourceLabel}$skippedNote")
                    },
                    onFailure = { error ->
                        emitMessage("Import failed: ${error.localizedMessage ?: "Unsupported file"}")
                    }
                )
            } finally {
                _backupBusy.value = false
            }
        }
    }

    fun configureAutoBackup(frequency: String, folderUri: Uri? = null) {
        viewModelScope.launch {
            val uriString = if (folderUri != null) {
                runCatching {
                    appContext.contentResolver.takePersistableUriPermission(
                        folderUri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    )
                }
                folderUri.toString()
            } else {
                themeConfig.value?.autoBackupFolderUri.orEmpty()
            }
            themePrefs.updateThemeConfig {
                it.copy(
                    autoBackupFrequency = frequency,
                    autoBackupFolderUri = uriString
                )
            }
            AutoBackupWorker.schedule(appContext, frequency)
            val msg = if (frequency == "OFF") "Auto-backup disabled" else "Auto-backup set to ${frequency.lowercase()}"
            emitMessage(msg)
        }
    }

    private fun playDoneSoundIfEnabled(isCelebration: Boolean = false) {
        if (themeConfig.value?.playCompletionSound == true) {
            HabitSoundPlayer.playCompletionChime(appContext, isCelebration)
        }
    }

    // ─── Habits ──────────────────────────────────────────────────────────
    fun toggleHabitToday(habit: HabitEntity) {
        refreshDateIfChanged()
        val today = _todayDateString.value
        when (habit.parsedKind) {
            HabitKind.QUANTITATIVE -> {
                adjustHabitAmount(habit, habit.incrementAmount, today)
                return
            }
            HabitKind.AVOID -> {
                logAvoidRelapse(habit, today)
                return
            }
            HabitKind.POSITIVE -> Unit
        }
        viewModelScope.launch {
            val nowDone = repository.toggleHabitCompletion(habit.id, today)
            if (nowDone) playDoneSoundIfEnabled()
            WidgetSyncHelper.notifyAllWidgets(appContext)
            val msg = if (nowDone) "Completed \"${habit.title}\"" else "Unmarked \"${habit.title}\""
            emitMessage(
                message = msg,
                actionLabel = "Undo",
                onUndo = {
                    viewModelScope.launch {
                        repository.setHabitCompletion(habit.id, !nowDone, today)
                        WidgetSyncHelper.notifyAllWidgets(appContext)
                    }
                }
            )
        }
    }

    fun adjustHabitAmount(
        habit: HabitEntity,
        delta: Double,
        dateString: String = _todayDateString.value
    ) {
        viewModelScope.launch {
            val prevAmount = allHabitsWithStats.value.firstOrNull { it.habit.id == habit.id }
                ?.completionMap?.get(dateString)?.amount ?: 0.0
            val nextAmount = repository.adjustHabitAmount(habit.id, delta, dateString)
            if (delta > 0 && prevAmount < habit.perDayTarget && nextAmount >= habit.perDayTarget) {
                playDoneSoundIfEnabled(isCelebration = true)
            } else if (delta > 0) {
                playDoneSoundIfEnabled(isCelebration = false)
            }
            WidgetSyncHelper.notifyAllWidgets(appContext)
        }
    }

    fun toggleHabitSubstep(
        habit: HabitEntity,
        stepId: String,
        dateString: String = _todayDateString.value
    ) {
        viewModelScope.launch {
            val steps = repository.toggleHabitSubstep(habit, stepId, dateString)
            val totalSteps = habit.substeps.size
            if (totalSteps > 0 && steps.size >= totalSteps) {
                playDoneSoundIfEnabled(isCelebration = true)
            } else if (stepId in steps) {
                playDoneSoundIfEnabled(isCelebration = false)
            }
            WidgetSyncHelper.notifyAllWidgets(appContext)
        }
    }

    fun logAvoidRelapse(habit: HabitEntity, dateString: String = _todayDateString.value) {
        viewModelScope.launch {
            val relapsedNow = repository.toggleHabitCompletion(habit.id, dateString)
            WidgetSyncHelper.notifyAllWidgets(appContext)
            emitMessage(
                message = if (relapsedNow) "Logged relapse for \"${habit.title}\"" else "Restored clean day for \"${habit.title}\"",
                actionLabel = "Undo",
                onUndo = {
                    viewModelScope.launch {
                        repository.toggleHabitCompletion(habit.id, dateString)
                        WidgetSyncHelper.notifyAllWidgets(appContext)
                    }
                }
            )
        }
    }

    fun setHabitArchived(habit: HabitEntity, archived: Boolean) {
        viewModelScope.launch {
            repository.setHabitArchived(habit, archived)
            if (archived) {
                ReminderScheduler.cancelReminder(appContext, "habit_rem_${habit.id}", "habit", habit.id)
            } else if (habit.reminderEnabled) {
                val useExact = themeConfig.value?.useExactAlarms == true
                ReminderScheduler.scheduleHabitReminder(appContext, habit.copy(isArchived = false), useExact)
            }
            WidgetSyncHelper.notifyAllWidgets(appContext)
            emitMessage(
                message = if (archived) "Archived \"${habit.title}\"" else "Unarchived \"${habit.title}\"",
                actionLabel = "Undo",
                onUndo = {
                    viewModelScope.launch {
                        repository.setHabitArchived(habit, !archived)
                        WidgetSyncHelper.notifyAllWidgets(appContext)
                    }
                }
            )
        }
    }

    fun toggleHabitVacation(habit: HabitEntity) {
        refreshDateIfChanged()
        val today = _todayDateString.value
        val wasPaused = HabitScheduleEngine.isPausedOn(habit, today)
        viewModelScope.launch {
            repository.toggleHabitVacation(habit, today)
            WidgetSyncHelper.notifyAllWidgets(appContext)
            emitMessage(
                if (wasPaused) "Ended vacation pause for \"${habit.title}\""
                else "Paused \"${habit.title}\" on vacation — streak stays safe"
            )
        }
    }

    fun reorderHabits(ordered: List<HabitEntity>) {
        viewModelScope.launch {
            repository.reorderHabits(ordered)
            WidgetSyncHelper.notifyAllWidgets(appContext)
        }
    }

    fun saveHabitNote(habitId: String, dateString: String, text: String, type: String = "NOTE") {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repository.upsertHabitNote(
                HabitNoteEntity(
                    habitId = habitId,
                    dateString = dateString,
                    type = type,
                    text = trimmed
                )
            )
            emitMessage("Note saved for $dateString")
        }
    }

    fun deleteHabitNote(note: HabitNoteEntity) {
        viewModelScope.launch {
            repository.deleteHabitNote(note)
            emitMessage(
                message = "Note deleted",
                actionLabel = "Undo",
                onUndo = {
                    viewModelScope.launch { repository.upsertHabitNote(note) }
                }
            )
        }
    }

    fun deleteFocusSession(session: FocusSessionEntity) {
        viewModelScope.launch {
            repository.deleteFocusSession(session)
            emitMessage(
                message = "Removed focus session log",
                actionLabel = "Undo",
                onUndo = {
                    viewModelScope.launch { repository.upsertFocusSession(session) }
                }
            )
        }
    }

    fun toggleHabitOnDate(habit: HabitEntity, dateString: String) {
        viewModelScope.launch {
            val done = repository.toggleHabitCompletion(habit.id, dateString)
            if (done) playDoneSoundIfEnabled()
            WidgetSyncHelper.notifyAllWidgets(appContext)
        }
    }

    fun saveHabit(habit: HabitEntity) {
        viewModelScope.launch {
            repository.upsertHabit(habit)
            val cfg = themeConfig.value
            val useExact = cfg?.useExactAlarms == true
            val cutoff = cfg?.dayCutoffHour ?: 0
            val dates = completions.value.filter { it.habitId == habit.id }.mapTo(HashSet()) { it.dateString }
            ReminderScheduler.scheduleHabitReminder(
                context = appContext,
                habit = habit,
                useExactAlarms = useExact,
                dayCutoffHour = cutoff,
                completedDates = dates
            )
            WidgetSyncHelper.notifyAllWidgets(appContext)
        }
    }

    fun deleteHabit(habit: HabitEntity) {
        viewModelScope.launch {
            // Snapshot completions before deletion so Undo restores full streak history
            val savedCompletions = repository.getCompletionsForHabit(habit.id)
            ReminderScheduler.cancelReminder(appContext, "habit_rem_${habit.id}", "habit", habit.id)
            repository.deleteHabit(habit)
            WidgetSyncHelper.notifyAllWidgets(appContext)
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
                        WidgetSyncHelper.notifyAllWidgets(appContext)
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
            WidgetSyncHelper.notifyAllWidgets(appContext)
        }
    }

    fun toggleTaskCompleted(task: TaskEntity) {
        viewModelScope.launch {
            val nextDone = repository.toggleTaskWithRepeat(task)
            if (nextDone) playDoneSoundIfEnabled()
            WidgetSyncHelper.notifyAllWidgets(appContext)
            if (nextDone) {
                val suffix = if (task.repeatRule.isNotBlank()) " • Next repeat scheduled" else ""
                emitMessage(
                    message = "Completed \"${task.title}\"$suffix",
                    actionLabel = "Undo",
                    onUndo = {
                        viewModelScope.launch {
                            repository.upsertTask(task)
                            WidgetSyncHelper.notifyAllWidgets(appContext)
                        }
                    }
                )
            }
        }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch {
            repository.deleteTask(task)
            WidgetSyncHelper.notifyAllWidgets(appContext)
            emitMessage(
                message = "Deleted \"${task.title}\"",
                actionLabel = "Undo",
                onUndo = {
                    viewModelScope.launch {
                        repository.upsertTask(task)
                        WidgetSyncHelper.notifyAllWidgets(appContext)
                    }
                }
            )
        }
    }

    fun reorderTasks(reordered: List<TaskEntity>) {
        viewModelScope.launch {
            repository.reorderTasks(reordered)
            WidgetSyncHelper.notifyAllWidgets(appContext)
        }
    }

    // ─── Water ───────────────────────────────────────────────────────────
    fun addWater(amountMl: Int, drinkType: String = "Water") {
        refreshDateIfChanged()
        val today = _todayDateString.value
        val safeAmount = amountMl.coerceIn(10, 5000)
        viewModelScope.launch {
            val id = repository.addWater(safeAmount, drinkType, today)
            WidgetSyncHelper.notifyAllWidgets(appContext)
            emitMessage(
                message = "+$safeAmount ml $drinkType logged",
                actionLabel = "Undo",
                onUndo = {
                    viewModelScope.launch {
                        repository.deleteWaterLogById(id)
                        WidgetSyncHelper.notifyAllWidgets(appContext)
                    }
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
            WidgetSyncHelper.notifyAllWidgets(appContext)
            emitMessage(
                message = "Removed ${log.amountMl} ml entry",
                actionLabel = "Undo",
                onUndo = {
                    viewModelScope.launch {
                        repository.addWater(log.amountMl, log.drinkType, log.dateString)
                        WidgetSyncHelper.notifyAllWidgets(appContext)
                    }
                }
            )
        }
    }

    fun updateWaterGoal(goalMl: Int) {
        val clamped = goalMl.coerceIn(500, 6000)
        updateTheme { it.copy(dailyWaterGoalMl = clamped) }
        WidgetSyncHelper.notifyAllWidgets(appContext)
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
