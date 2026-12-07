package com.habitflow.app.focus

import android.content.Context
import android.content.Intent
import android.os.Build
import com.habitflow.app.data.HabitTimeFormatter
import com.habitflow.app.data.StreakCalculator
import com.habitflow.app.data.db.AppDatabase
import com.habitflow.app.data.db.FocusSessionEntity
import com.habitflow.app.data.preferences.ThemePreferencesRepository
import com.habitflow.app.data.repository.HabitFlowRepository
import com.habitflow.app.widget.WidgetSyncHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.UUID

enum class FocusTimerMode(val label: String) {
    TIMER("Timer"),
    POMODORO("Pomodoro"),
    FLOW("Flowtime")
}

enum class FocusPhase(val label: String) {
    IDLE("Ready"),
    FOCUS("Focusing"),
    BREAK("Short Break")
}

data class FocusTimerUiState(
    val phase: FocusPhase = FocusPhase.IDLE,
    val isRunning: Boolean = false,
    val linkedHabitId: String = "",
    val linkedTitle: String = "Deep Focus",
    val targetMinutes: Int = 25,
    val lastTimedMinutes: Int = 25,
    val breakMinutes: Int = 5,
    val lastPomodoroBreakMinutes: Int = 5,
    val totalRounds: Int = 4,
    val lastPomodoroRounds: Int = 4,
    val currentRound: Int = 1,
    val remainingSeconds: Int = 25 * 60,
    val totalPhaseSeconds: Int = 25 * 60,
    val elapsedFocusSeconds: Int = 0,
    val keepScreenAwake: Boolean = true,
    val startedAtMillis: Long = 0L
) {
    val isActiveSession: Boolean get() = phase != FocusPhase.IDLE
    val isFlowMode: Boolean get() = targetMinutes <= 0
    val mode: FocusTimerMode
        get() = when {
            targetMinutes <= 0 -> FocusTimerMode.FLOW
            breakMinutes > 0 -> FocusTimerMode.POMODORO
            else -> FocusTimerMode.TIMER
        }
    val displaySeconds: Int
        get() = if (isActiveSession && isFlowMode) elapsedFocusSeconds else remainingSeconds
    val progressFraction: Float
        get() = if (isFlowMode) {
            ((elapsedFocusSeconds % 60) / 60f).coerceIn(0f, 1f)
        } else if (totalPhaseSeconds <= 0) {
            0f
        } else {
            (1f - remainingSeconds.toFloat() / totalPhaseSeconds).coerceIn(0f, 1f)
        }
}

/**
 * Process-scoped coroutine timer controller synced with [FocusTimerService] foreground notification
 * so Pomodoro, countdown & Flowtime sessions keep ticking smoothly across tabs or backgrounding.
 */
object FocusTimerManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _state = MutableStateFlow(FocusTimerUiState())
    val state: StateFlow<FocusTimerUiState> = _state.asStateFlow()

    @Volatile
    private var tickJob: Job? = null

    fun configure(
        habitId: String = _state.value.linkedHabitId,
        title: String = _state.value.linkedTitle,
        targetMinutes: Int = _state.value.targetMinutes,
        breakMinutes: Int = _state.value.breakMinutes,
        totalRounds: Int = _state.value.totalRounds,
        keepScreenAwake: Boolean = _state.value.keepScreenAwake
    ) {
        val current = _state.value
        if (current.isActiveSession) return
        val safeTarget = targetMinutes.coerceIn(0, 600)
        val safeBreak = if (safeTarget == 0) 0 else breakMinutes.coerceIn(0, 120)
        val safeRounds = if (safeTarget == 0) 1 else totalRounds.coerceIn(1, 12)
        val secs = safeTarget * 60
        _state.value = current.copy(
            linkedHabitId = habitId,
            linkedTitle = title.ifBlank { "Deep Focus" },
            targetMinutes = safeTarget,
            lastTimedMinutes = if (safeTarget > 0) safeTarget else current.lastTimedMinutes,
            breakMinutes = safeBreak,
            lastPomodoroBreakMinutes = if (safeBreak > 0) safeBreak else current.lastPomodoroBreakMinutes,
            totalRounds = safeRounds,
            lastPomodoroRounds = if (safeBreak > 0) safeRounds else current.lastPomodoroRounds,
            remainingSeconds = secs,
            totalPhaseSeconds = if (secs > 0) secs else 60,
            keepScreenAwake = keepScreenAwake
        )
    }

    /**
     * Adjusts focus / break / rounds either while idle or live during an active session (Streak Retime).
     */
    fun retime(
        context: Context,
        targetMinutes: Int,
        breakMinutes: Int = _state.value.breakMinutes,
        totalRounds: Int = _state.value.totalRounds
    ) {
        val cur = _state.value
        if (!cur.isActiveSession) {
            configure(
                targetMinutes = targetMinutes,
                breakMinutes = breakMinutes,
                totalRounds = totalRounds
            )
            return
        }
        val appCtx = context.applicationContext
        val safeTarget = targetMinutes.coerceIn(0, 600)
        val safeBreak = if (safeTarget == 0) 0 else breakMinutes.coerceIn(0, 120)
        val safeRounds = if (safeTarget == 0) 1 else totalRounds.coerceIn(cur.currentRound, 12)
        val nextLast = if (safeTarget > 0) safeTarget else cur.lastTimedMinutes

        if (cur.phase == FocusPhase.FOCUS) {
            if (safeTarget == 0) {
                _state.value = cur.copy(
                    targetMinutes = 0,
                    lastTimedMinutes = nextLast,
                    breakMinutes = 0,
                    totalRounds = 1,
                    remainingSeconds = 0,
                    totalPhaseSeconds = 60
                )
            } else {
                val totalSecs = safeTarget * 60
                val remaining = (totalSecs - cur.elapsedFocusSeconds).coerceAtLeast(1)
                _state.value = cur.copy(
                    targetMinutes = safeTarget,
                    lastTimedMinutes = nextLast,
                    breakMinutes = safeBreak,
                    totalRounds = safeRounds,
                    remainingSeconds = remaining,
                    totalPhaseSeconds = totalSecs
                )
            }
        } else if (cur.phase == FocusPhase.BREAK) {
            val effTarget = safeTarget.coerceAtLeast(1)
            val oldBreakSecs = cur.totalPhaseSeconds.coerceAtLeast(1)
            val elapsedBreak = (oldBreakSecs - cur.remainingSeconds).coerceAtLeast(0)
            val newBreakSecs = safeBreak.coerceAtLeast(1) * 60
            _state.value = cur.copy(
                targetMinutes = effTarget,
                lastTimedMinutes = effTarget,
                breakMinutes = safeBreak.coerceAtLeast(1),
                totalRounds = safeRounds,
                remainingSeconds = (newBreakSecs - elapsedBreak).coerceAtLeast(1),
                totalPhaseSeconds = newBreakSecs
            )
        }
        if (_state.value.isRunning) startTicker(appCtx)
        syncService(appCtx, startForegroundIfNeeded = false)
        FocusTimerService.refreshNotificationIfRunning(appCtx, _state.value)
    }

    fun start(context: Context) {
        val cur = _state.value
        val appCtx = context.applicationContext
        if (cur.phase == FocusPhase.IDLE) {
            val isFlow = cur.isFlowMode
            val secs = if (isFlow) 0 else cur.targetMinutes.coerceIn(1, 600) * 60
            _state.value = cur.copy(
                phase = FocusPhase.FOCUS,
                isRunning = true,
                currentRound = 1,
                totalRounds = if (isFlow) 1 else cur.totalRounds.coerceIn(1, 12),
                remainingSeconds = secs,
                totalPhaseSeconds = if (isFlow) 60 else secs,
                elapsedFocusSeconds = 0,
                startedAtMillis = System.currentTimeMillis()
            )
        } else {
            _state.value = cur.copy(isRunning = true)
        }
        startTicker(appCtx)
        syncService(appCtx, startForegroundIfNeeded = true)
    }

    fun pause(context: Context) {
        tickJob?.cancel()
        _state.value = _state.value.copy(isRunning = false)
        syncService(context.applicationContext, startForegroundIfNeeded = false)
    }

    fun resume(context: Context) {
        if (!_state.value.isActiveSession) return
        _state.value = _state.value.copy(isRunning = true)
        startTicker(context.applicationContext)
        syncService(context.applicationContext, startForegroundIfNeeded = false)
    }

    fun skipBreak(context: Context) {
        val cur = _state.value
        if (cur.phase != FocusPhase.BREAK) return
        val nextRound = (cur.currentRound + 1).coerceAtMost(cur.totalRounds)
        val secs = cur.targetMinutes.coerceIn(1, 600) * 60
        _state.value = cur.copy(
            phase = FocusPhase.FOCUS,
            currentRound = nextRound,
            remainingSeconds = secs,
            totalPhaseSeconds = secs,
            isRunning = true
        )
        startTicker(context.applicationContext)
        syncService(context.applicationContext, startForegroundIfNeeded = false)
    }

    fun addOneMinute(context: Context) {
        val cur = _state.value
        if (!cur.isActiveSession || cur.isFlowMode) return
        _state.value = cur.copy(
            remainingSeconds = cur.remainingSeconds + 60,
            totalPhaseSeconds = cur.totalPhaseSeconds + 60
        )
        syncService(context.applicationContext, startForegroundIfNeeded = false)
        FocusTimerService.refreshNotificationIfRunning(context.applicationContext, _state.value)
    }

    fun finishAndSave(context: Context, markComplete: Boolean = true) {
        val appCtx = context.applicationContext
        val cur = _state.value
        tickJob?.cancel()
        val elapsed = cur.elapsedFocusSeconds
        val habitId = cur.linkedHabitId
        val label = cur.linkedTitle
        val savedTargetMin = if (cur.isFlowMode) {
            (elapsed / 60).coerceAtLeast(1)
        } else {
            cur.targetMinutes.coerceIn(1, 600)
        }
        val started = if (cur.startedAtMillis > 0L) cur.startedAtMillis else System.currentTimeMillis()
        val shouldLog = elapsed >= 5 || markComplete

        val resetSecs = cur.targetMinutes.coerceIn(0, 600) * 60
        _state.value = cur.copy(
            phase = FocusPhase.IDLE,
            isRunning = false,
            currentRound = 1,
            remainingSeconds = resetSecs,
            totalPhaseSeconds = if (resetSecs > 0) resetSecs else 60,
            elapsedFocusSeconds = 0,
            startedAtMillis = 0L
        )
        stopService(appCtx)

        if (shouldLog) {
            scope.launch(Dispatchers.IO) {
                val repo = HabitFlowRepository(AppDatabase.getInstance(appCtx).habitFlowDao())
                val cutoff = runCatching {
                    ThemePreferencesRepository(appCtx).themeConfigFlow.first().dayCutoffHour
                }.getOrDefault(0)
                val today = StreakCalculator.logicalTodayDateString(cutoff)
                repo.upsertFocusSession(
                    FocusSessionEntity(
                        id = UUID.randomUUID().toString(),
                        habitId = habitId,
                        label = label,
                        targetMinutes = savedTargetMin,
                        elapsedSeconds = elapsed.coerceAtLeast(if (markComplete) 60 else 0),
                        completed = markComplete,
                        startedAtMillis = started,
                        dateString = today
                    )
                )
                if (markComplete && habitId.isNotBlank()) {
                    val habit = AppDatabase.getInstance(appCtx).habitFlowDao().getHabitById(habitId)
                    if (habit != null) {
                        if (habit.habitKind == "QUANTITATIVE") {
                            val addAmt = if (habit.unitLabel.contains("min", ignoreCase = true)) {
                                maxOf(1.0, (elapsed / 60).toDouble())
                            } else {
                                habit.incrementAmount
                            }
                            repo.adjustHabitAmount(habitId, addAmt, today)
                        } else {
                            repo.setHabitCompletion(habitId, true, today)
                        }
                    }
                    WidgetSyncHelper.notifyAllWidgets(appCtx)
                }
            }
        }
    }

    private fun startTicker(appCtx: Context) {
        tickJob?.cancel()
        tickJob = scope.launch {
            while (_state.value.isRunning && _state.value.isActiveSession) {
                delay(1_000L)
                val cur = _state.value
                if (!cur.isRunning || !cur.isActiveSession) break
                val nextElapsed = if (cur.phase == FocusPhase.FOCUS) cur.elapsedFocusSeconds + 1 else cur.elapsedFocusSeconds
                if (cur.isFlowMode) {
                    _state.value = cur.copy(
                        remainingSeconds = 0,
                        elapsedFocusSeconds = nextElapsed
                    )
                    FocusTimerService.refreshNotificationIfRunning(appCtx, _state.value)
                } else {
                    val nextRemaining = (cur.remainingSeconds - 1).coerceAtLeast(0)
                    if (nextRemaining > 0) {
                        _state.value = cur.copy(
                            remainingSeconds = nextRemaining,
                            elapsedFocusSeconds = nextElapsed
                        )
                        FocusTimerService.refreshNotificationIfRunning(appCtx, _state.value)
                    } else {
                        handlePhaseFinished(appCtx, cur.copy(elapsedFocusSeconds = nextElapsed))
                        break
                    }
                }
            }
        }
    }

    private fun handlePhaseFinished(appCtx: Context, cur: FocusTimerUiState) {
        when (cur.phase) {
            FocusPhase.FOCUS -> {
                if (cur.breakMinutes > 0 && cur.currentRound < cur.totalRounds) {
                    val breakSecs = cur.breakMinutes * 60
                    _state.value = cur.copy(
                        phase = FocusPhase.BREAK,
                        remainingSeconds = breakSecs,
                        totalPhaseSeconds = breakSecs,
                        isRunning = true
                    )
                    startTicker(appCtx)
                    FocusTimerService.refreshNotificationIfRunning(appCtx, _state.value)
                } else {
                    finishAndSave(appCtx, markComplete = true)
                }
            }
            FocusPhase.BREAK -> {
                val nextRound = (cur.currentRound + 1).coerceAtMost(cur.totalRounds)
                val focusSecs = cur.targetMinutes.coerceIn(1, 600) * 60
                _state.value = cur.copy(
                    phase = FocusPhase.FOCUS,
                    currentRound = nextRound,
                    remainingSeconds = focusSecs,
                    totalPhaseSeconds = focusSecs,
                    isRunning = true
                )
                startTicker(appCtx)
                FocusTimerService.refreshNotificationIfRunning(appCtx, _state.value)
            }
            FocusPhase.IDLE -> Unit
        }
    }

    private fun syncService(appCtx: Context, startForegroundIfNeeded: Boolean) {
        val cur = _state.value
        if (!cur.isActiveSession) {
            stopService(appCtx)
            return
        }
        val intent = Intent(appCtx, FocusTimerService::class.java).apply {
            action = FocusTimerService.ACTION_SYNC
        }
        runCatching {
            if (startForegroundIfNeeded && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                appCtx.startForegroundService(intent)
            } else {
                appCtx.startService(intent)
            }
        }
    }

    private fun stopService(appCtx: Context) {
        runCatching {
            appCtx.stopService(Intent(appCtx, FocusTimerService::class.java))
        }
    }
}
