package com.example.data.repository

import com.example.data.StreakCalculator
import com.example.data.db.CompletionEntity
import com.example.data.db.HabitEntity
import com.example.data.db.HabitFlowDao
import com.example.data.db.RoutineItemEntity
import com.example.data.db.TaskEntity
import com.example.data.db.WaterLogEntity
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

    // ─── Habits & Completions ────────────────────────────────────────────
    suspend fun upsertHabit(habit: HabitEntity) = dao.upsertHabit(habit)
    suspend fun deleteHabit(habit: HabitEntity) = dao.deleteHabit(habit)

    suspend fun toggleHabitCompletion(
        habitId: String,
        dateString: String = StreakCalculator.todayDateString()
    ): Boolean = dao.toggleCompletion(habitId, dateString)

    suspend fun setHabitCompletion(
        habitId: String,
        completed: Boolean,
        dateString: String = StreakCalculator.todayDateString()
    ) {
        if (completed) {
            dao.insertCompletion(CompletionEntity(habitId = habitId, dateString = dateString))
        } else {
            dao.deleteCompletion(habitId, dateString)
        }
    }

    suspend fun getHabitsWithReminders(): List<HabitEntity> = dao.getHabitsWithReminders()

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

    // ─── Tasks ───────────────────────────────────────────────────────────
    suspend fun upsertTask(task: TaskEntity): Long = dao.upsertTask(task)
    suspend fun deleteTask(task: TaskEntity) = dao.deleteTask(task)

    suspend fun reorderTasks(orderedTasks: List<TaskEntity>) {
        val updated = orderedTasks.mapIndexed { idx, task -> task.copy(sortOrder = idx) }
        dao.updateTasks(updated)
    }

    data class BackupDataSnapshot(
        val habits: List<HabitEntity>,
        val completions: List<CompletionEntity>,
        val routineItems: List<RoutineItemEntity>,
        val tasks: List<TaskEntity>,
        val waterLogs: List<WaterLogEntity>
    )

    suspend fun captureBackupSnapshot(): BackupDataSnapshot = BackupDataSnapshot(
        habits = dao.getAllHabitsOnce(),
        completions = dao.getAllCompletionsOnce(),
        routineItems = dao.getAllRoutineItemsOnce(),
        tasks = dao.getAllTasksOnce(),
        waterLogs = dao.getAllWaterLogsOnce()
    )

    suspend fun restoreBackupAtomically(
        habits: List<HabitEntity>,
        completions: List<CompletionEntity>,
        routineItems: List<RoutineItemEntity>,
        tasks: List<TaskEntity>,
        waterLogs: List<WaterLogEntity>
    ) {
        dao.replaceAllDataAtomically(
            habits = habits,
            completions = completions,
            routineItems = routineItems,
            tasks = tasks,
            waterLogs = waterLogs
        )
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

    // ─── Clean Empty-State Startup (no preinstalled sample data) ──────────
    suspend fun seedInitialDataIfNeeded() {
        // Intentionally left empty so new installs start with a clean slate.
    }
}
