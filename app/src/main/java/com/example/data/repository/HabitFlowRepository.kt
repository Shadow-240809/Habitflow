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

    // ─── First-Run Seeder ────────────────────────────────────────────────
    suspend fun seedInitialDataIfNeeded() {
        if (dao.getHabitCount() > 0 || dao.getRoutineCount() > 0 || dao.getTaskCount() > 0) {
            return
        }

        val h1 = HabitEntity(
            id = "habit_mindful",
            title = "Morning Meditation",
            iconKey = "meditate",
            colorArgb = 0xFF006874L,
            frequencyPerWeek = 7,
            reminderTime = "07:30",
            reminderEnabled = false,
            sortOrder = 0
        )
        val h2 = HabitEntity(
            id = "habit_read",
            title = "Read 20 Pages",
            iconKey = "book",
            colorArgb = 0xFF6750A4L,
            frequencyPerWeek = 7,
            reminderTime = "21:00",
            reminderEnabled = false,
            sortOrder = 1
        )
        val h3 = HabitEntity(
            id = "habit_move",
            title = "Strength & Mobility",
            iconKey = "fitness",
            colorArgb = 0xFFC84B31L,
            frequencyPerWeek = 4,
            reminderTime = "17:30",
            reminderEnabled = false,
            sortOrder = 2
        )
        val h4 = HabitEntity(
            id = "habit_walk",
            title = "Outdoor Walk",
            iconKey = "run",
            colorArgb = 0xFF1B6B4FL,
            frequencyPerWeek = 5,
            reminderTime = "13:00",
            reminderEnabled = false,
            sortOrder = 3
        )
        listOf(h1, h2, h3, h4).forEach { dao.upsertHabit(it) }

        // Seed realistic recent history so Monthly heatmap & streaks feel alive immediately
        listOf(1, 2, 3, 4, 5, 7, 8, 9).forEach { ago ->
            dao.insertCompletion(CompletionEntity(habitId = h1.id, dateString = StreakCalculator.dateStringDaysAgo(ago)))
        }
        listOf(1, 2, 3, 5, 6, 8).forEach { ago ->
            dao.insertCompletion(CompletionEntity(habitId = h2.id, dateString = StreakCalculator.dateStringDaysAgo(ago)))
        }
        listOf(1, 3, 5, 8, 10).forEach { ago ->
            dao.insertCompletion(CompletionEntity(habitId = h3.id, dateString = StreakCalculator.dateStringDaysAgo(ago)))
        }
        listOf(1, 2, 4, 6, 7).forEach { ago ->
            dao.insertCompletion(CompletionEntity(habitId = h4.id, dateString = StreakCalculator.dateStringDaysAgo(ago)))
        }

        // Seed Morning / Afternoon / Evening routines
        val routines = listOf(
            RoutineItemEntity(title = "Sunlight & Glass of Water", block = "Morning", timeString = "07:00", sortOrder = 0),
            RoutineItemEntity(title = "10 min Breathwork", block = "Morning", timeString = "07:30", sortOrder = 1),
            RoutineItemEntity(title = "Deep Focus Block", block = "Afternoon", timeString = "13:30", sortOrder = 2),
            RoutineItemEntity(title = "Posture & Stretch Reset", block = "Afternoon", timeString = "16:00", sortOrder = 3),
            RoutineItemEntity(title = "Screen Sunset & Reading", block = "Evening", timeString = "21:15", sortOrder = 4),
            RoutineItemEntity(title = "Tomorrow's 3 Priorities", block = "Evening", timeString = "22:00", sortOrder = 5)
        )
        routines.forEach { dao.upsertRoutineItem(it) }

        // Seed Tasks
        val todayMillis = StreakCalculator.todayEndOfDayMillis()
        val tasks = listOf(
            TaskEntity(
                title = "Review weekly habit goals",
                notes = "Check completion rate and adjust frequencies",
                dueDateMillis = todayMillis,
                priority = "High",
                sortOrder = 0
            ),
            TaskEntity(
                title = "Prep water bottle for tomorrow",
                notes = "Keep 750 ml flask on desk",
                dueDateMillis = todayMillis,
                priority = "Medium",
                sortOrder = 1
            ),
            TaskEntity(
                title = "Plan weekend trail walk",
                notes = "Invite a friend for a 5 km loop",
                dueDateMillis = StreakCalculator.daysFromNowMillis(2),
                priority = "Low",
                sortOrder = 2
            )
        )
        tasks.forEach { dao.upsertTask(it) }

        // Seed 6 days of prior hydration history + 1 starter cup today
        val pastWater = listOf(
            1 to 2400,
            2 to 2650,
            3 to 1950,
            4 to 2500,
            5 to 2200,
            6 to 2700
        )
        pastWater.forEach { (ago, ml) ->
            dao.insertWaterLog(
                WaterLogEntity(
                    amountMl = ml,
                    drinkType = "Water",
                    timestamp = System.currentTimeMillis() - ago * 86_400_000L,
                    dateString = StreakCalculator.dateStringDaysAgo(ago)
                )
            )
        }
        dao.insertWaterLog(
            WaterLogEntity(
                amountMl = 250,
                drinkType = "Water",
                timestamp = System.currentTimeMillis(),
                dateString = StreakCalculator.todayDateString()
            )
        )
    }
}
