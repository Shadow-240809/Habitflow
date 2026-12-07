package com.habitflow.app.data.repository

import com.habitflow.app.data.SmartTitleParser
import com.habitflow.app.data.StreakCalculator
import com.habitflow.app.data.db.CompletionEntity
import com.habitflow.app.data.db.FocusSessionEntity
import com.habitflow.app.data.db.HabitEntity
import com.habitflow.app.data.db.HabitFlowDao
import com.habitflow.app.data.db.HabitNoteEntity
import com.habitflow.app.data.db.RoutineItemEntity
import com.habitflow.app.data.db.TaskEntity
import com.habitflow.app.data.db.VacationPeriod
import com.habitflow.app.data.db.WaterLogEntity
import kotlinx.coroutines.flow.Flow

/**
 * Single clean repository over Room for all HabitFlow domain entities.
 */
class HabitFlowRepository(private val dao: HabitFlowDao) {

    val habits: Flow<List<HabitEntity>> = dao.getAllHabits()
    val allCompletions: Flow<List<CompletionEntity>> = dao.getAllCompletions()
    val routineItems: Flow<List<RoutineItemEntity>> = dao.getAllRoutineItems()
    val tasks: Flow<List<TaskEntity>> = dao.getAllTasks()
    val waterLogs: Flow<List<WaterLogEntity>> = dao.getAllWaterLogs()
    val habitNotes: Flow<List<HabitNoteEntity>> = dao.getAllHabitNotes()
    val focusSessions: Flow<List<FocusSessionEntity>> = dao.getAllFocusSessions()

    // ─── Habits & Completions ────────────────────────────────────────────
    suspend fun upsertHabit(habit: HabitEntity) = dao.upsertHabit(habit)
    suspend fun deleteHabit(habit: HabitEntity) = dao.deleteHabit(habit)

    suspend fun reorderHabits(ordered: List<HabitEntity>) {
        val updated = ordered.mapIndexed { idx, habit -> habit.copy(sortOrder = idx) }
        dao.updateHabits(updated)
    }

    suspend fun setHabitArchived(habit: HabitEntity, archived: Boolean) {
        dao.upsertHabit(
            habit.copy(
                isArchived = archived,
                archivedAt = if (archived) System.currentTimeMillis() else 0L
            )
        )
    }

    suspend fun toggleHabitVacation(habit: HabitEntity, todayDateString: String) {
        val current = habit.vacations.toMutableList()
        val ongoingIdx = current.indexOfFirst { it.endDate == null }
        if (ongoingIdx >= 0) {
            current[ongoingIdx] = current[ongoingIdx].copy(endDate = todayDateString)
        } else {
            current.add(VacationPeriod(startDate = todayDateString, endDate = null))
        }
        dao.upsertHabit(habit.copy(vacationsJson = HabitEntity.encodeVacations(current)))
    }

    suspend fun toggleHabitCompletion(
        habitId: String,
        dateString: String = StreakCalculator.todayDateString(),
        loggedAtMillis: Long = System.currentTimeMillis()
    ): Boolean = dao.toggleCompletion(habitId, dateString, loggedAtMillis)

    suspend fun adjustHabitAmount(
        habitId: String,
        delta: Double,
        dateString: String = StreakCalculator.todayDateString(),
        loggedAtMillis: Long = System.currentTimeMillis()
    ): Double = dao.adjustCompletionAmount(habitId, dateString, delta, loggedAtMillis)

    suspend fun toggleHabitSubstep(
        habit: HabitEntity,
        stepId: String,
        dateString: String = StreakCalculator.todayDateString(),
        loggedAtMillis: Long = System.currentTimeMillis()
    ): Set<String> = dao.toggleCompletionSubstep(
        habitId = habit.id,
        dateString = dateString,
        stepId = stepId,
        totalSteps = habit.substeps.size,
        loggedAtMillis = loggedAtMillis
    )

    suspend fun setHabitCompletion(
        habitId: String,
        completed: Boolean,
        dateString: String = StreakCalculator.todayDateString()
    ) {
        if (completed) {
            dao.insertCompletion(
                CompletionEntity(
                    habitId = habitId,
                    dateString = dateString,
                    amount = 1.0,
                    loggedAtMillis = System.currentTimeMillis()
                )
            )
        } else {
            dao.deleteCompletion(habitId, dateString)
        }
    }

    suspend fun getHabitsWithReminders(): List<HabitEntity> = dao.getHabitsWithReminders()

    // ─── Habit Notes ─────────────────────────────────────────────────────
    suspend fun upsertHabitNote(note: HabitNoteEntity) = dao.upsertHabitNote(note)
    suspend fun deleteHabitNote(note: HabitNoteEntity) = dao.deleteHabitNote(note)

    // ─── Focus Sessions ──────────────────────────────────────────────────
    suspend fun upsertFocusSession(session: FocusSessionEntity) = dao.upsertFocusSession(session)
    suspend fun deleteFocusSession(session: FocusSessionEntity) = dao.deleteFocusSession(session)

    // ─── Routine ─────────────────────────────────────────────────────────
    suspend fun upsertRoutineItem(item: RoutineItemEntity): Long = dao.upsertRoutineItem(item)
    suspend fun deleteRoutineItem(item: RoutineItemEntity) = dao.deleteRoutineItem(item)
    suspend fun getRoutinesWithReminders(): List<RoutineItemEntity> = dao.getRoutinesWithReminders()

    suspend fun toggleRoutineItem(item: RoutineItemEntity, today: String = StreakCalculator.todayDateString()) {
        val currentlyDoneToday = item.isCompleted && item.lastCompletedDate == today
        dao.updateRoutineItem(
            item.copy(
                isCompleted = !currentlyDoneToday,
                lastCompletedDate = if (!currentlyDoneToday) today else ""
            )
        )
    }

    suspend fun markRoutineDoneById(id: Long, today: String = StreakCalculator.todayDateString()) {
        val item = dao.getRoutineItemById(id) ?: return
        dao.updateRoutineItem(item.copy(isCompleted = true, lastCompletedDate = today))
    }

    suspend fun reorderRoutineItems(orderedItems: List<RoutineItemEntity>) {
        orderedItems.forEachIndexed { idx, item ->
            if (item.sortOrder != idx) {
                dao.updateRoutineItem(item.copy(sortOrder = idx))
            }
        }
    }

    // ─── Tasks (including recurring task rescheduling) ────────────────────
    suspend fun upsertTask(task: TaskEntity): Long = dao.upsertTask(task)
    suspend fun deleteTask(task: TaskEntity) = dao.deleteTask(task)

    suspend fun toggleTaskWithRepeat(task: TaskEntity): Boolean {
        val nextDone = !task.isCompleted
        dao.upsertTask(task.copy(isCompleted = nextDone))
        if (nextDone && task.repeatRule.isNotBlank()) {
            val nextDue = SmartTitleParser.nextDueMillisAfter(task.dueDateMillis, task.repeatRule)
            val nextRule = SmartTitleParser.advanceRepeatRule(task.repeatRule)
            if (nextDue != null) {
                dao.upsertTask(
                    task.copy(
                        id = 0L,
                        isCompleted = false,
                        dueDateMillis = nextDue,
                        repeatRule = nextRule,
                        createdAt = System.currentTimeMillis()
                    )
                )
            }
        }
        return nextDone
    }

    suspend fun reorderTasks(orderedTasks: List<TaskEntity>) {
        val updated = orderedTasks.mapIndexed { idx, task -> task.copy(sortOrder = idx) }
        dao.updateTasks(updated)
    }

    // ─── Backup & Import ─────────────────────────────────────────────────
    data class BackupDataSnapshot(
        val habits: List<HabitEntity>,
        val completions: List<CompletionEntity>,
        val routineItems: List<RoutineItemEntity>,
        val tasks: List<TaskEntity>,
        val waterLogs: List<WaterLogEntity>,
        val habitNotes: List<HabitNoteEntity> = emptyList(),
        val focusSessions: List<FocusSessionEntity> = emptyList()
    )

    suspend fun captureBackupSnapshot(): BackupDataSnapshot = BackupDataSnapshot(
        habits = dao.getAllHabitsOnce(),
        completions = dao.getAllCompletionsOnce(),
        routineItems = dao.getAllRoutineItemsOnce(),
        tasks = dao.getAllTasksOnce(),
        waterLogs = dao.getAllWaterLogsOnce(),
        habitNotes = dao.getAllHabitNotesOnce(),
        focusSessions = dao.getAllFocusSessionsOnce()
    )

    suspend fun restoreBackupAtomically(
        habits: List<HabitEntity>,
        completions: List<CompletionEntity>,
        routineItems: List<RoutineItemEntity>,
        tasks: List<TaskEntity>,
        waterLogs: List<WaterLogEntity>,
        habitNotes: List<HabitNoteEntity> = emptyList(),
        focusSessions: List<FocusSessionEntity> = emptyList()
    ) {
        dao.replaceAllDataAtomically(
            habits = habits,
            completions = completions,
            routineItems = routineItems,
            tasks = tasks,
            waterLogs = waterLogs,
            habitNotes = habitNotes,
            focusSessions = focusSessions
        )
    }

    suspend fun mergeImportedHabits(
        habits: List<HabitEntity>,
        completions: List<CompletionEntity>,
        notes: List<HabitNoteEntity> = emptyList()
    ) {
        val existingCount = dao.getAllHabitsOnce().size
        habits.forEachIndexed { index, habit ->
            dao.upsertHabit(habit.copy(sortOrder = existingCount + index))
        }
        if (completions.isNotEmpty()) {
            dao.insertCompletions(completions)
        }
        if (notes.isNotEmpty()) {
            dao.insertHabitNotesRaw(notes)
        }
    }

    suspend fun getCompletionsForHabit(habitId: String): List<CompletionEntity> {
        return dao.getAllCompletionsOnce().filter { it.habitId == habitId }
    }

    suspend fun restoreHabitWithCompletions(
        habit: HabitEntity,
        completions: List<CompletionEntity>
    ) {
        dao.upsertHabit(habit)
        if (completions.isNotEmpty()) {
            dao.insertCompletions(completions.map { it.copy(id = 0L) })
        }
    }

    // ─── Water ───────────────────────────────────────────────────────────
    suspend fun addWater(
        amountMl: Int,
        drinkType: String = "Water",
        dateString: String = StreakCalculator.todayDateString()
    ): Long {
        val safeAmount = amountMl.coerceIn(10, 5000)
        return dao.insertWaterLog(
            WaterLogEntity(
                amountMl = safeAmount,
                drinkType = drinkType.ifBlank { "Water" },
                timestamp = System.currentTimeMillis(),
                dateString = dateString
            )
        )
    }

    suspend fun deleteWaterLog(log: WaterLogEntity) = dao.deleteWaterLog(log)
    suspend fun deleteWaterLogById(id: Long) = dao.deleteWaterLogById(id)

    suspend fun seedInitialDataIfNeeded() {
        // Intentionally left empty so new installs start with a clean slate.
    }
}
