package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitFlowDao {

    // ─── Habits ──────────────────────────────────────────────────────────
    @Query("SELECT * FROM habits ORDER BY sortOrder ASC, createdAt ASC")
    fun getAllHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits ORDER BY sortOrder ASC, createdAt ASC")
    suspend fun getAllHabitsOnce(): List<HabitEntity>

    @Query("SELECT COUNT(*) FROM habits")
    suspend fun getHabitCount(): Int

    @Query("SELECT * FROM habits WHERE id = :habitId LIMIT 1")
    suspend fun getHabitById(habitId: String): HabitEntity?

    @Query("SELECT * FROM habits WHERE reminderEnabled = 1 AND reminderTime != ''")
    suspend fun getHabitsWithReminders(): List<HabitEntity>

    /**
     * Uses Room @Upsert (SQLite INSERT ... ON CONFLICT DO UPDATE) instead of REPLACE
     * so editing an existing habit NEVER triggers FOREIGN KEY ON DELETE CASCADE on completions.
     */
    @Upsert
    suspend fun upsertHabit(habit: HabitEntity)

    @Delete
    suspend fun deleteHabit(habit: HabitEntity)

    // ─── Completions ─────────────────────────────────────────────────────
    @Query("SELECT * FROM completions ORDER BY dateString DESC")
    fun getAllCompletions(): Flow<List<CompletionEntity>>

    @Query("SELECT * FROM completions ORDER BY dateString DESC")
    suspend fun getAllCompletionsOnce(): List<CompletionEntity>

    @Query("SELECT * FROM completions WHERE habitId = :habitId ORDER BY dateString DESC")
    suspend fun getCompletionsForHabitOnce(habitId: String): List<CompletionEntity>

    @Query("SELECT * FROM completions WHERE dateString = :dateString")
    fun getCompletionsForDate(dateString: String): Flow<List<CompletionEntity>>

    @Query("SELECT habitId FROM completions WHERE dateString = :dateString")
    suspend fun getCompletedHabitIdsForDateOnce(dateString: String): List<String>

    @Query("SELECT * FROM completions WHERE dateString >= :sinceDate ORDER BY dateString DESC")
    suspend fun getCompletionsSinceOnce(sinceDate: String): List<CompletionEntity>

    @Query("SELECT * FROM completions WHERE habitId = :habitId AND dateString = :dateString LIMIT 1")
    suspend fun getCompletion(habitId: String, dateString: String): CompletionEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCompletion(completion: CompletionEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCompletions(completions: List<CompletionEntity>)

    @Query("DELETE FROM completions WHERE habitId = :habitId AND dateString = :dateString")
    suspend fun deleteCompletion(habitId: String, dateString: String)

    @Transaction
    suspend fun toggleCompletion(habitId: String, dateString: String): Boolean {
        val existing = getCompletion(habitId, dateString)
        return if (existing != null) {
            deleteCompletion(habitId, dateString)
            false
        } else {
            insertCompletion(CompletionEntity(habitId = habitId, dateString = dateString))
            true
        }
    }

    // ─── Routine Items ───────────────────────────────────────────────────
    @Query("SELECT * FROM routine_items ORDER BY sortOrder ASC, timeString ASC, id ASC")
    fun getAllRoutineItems(): Flow<List<RoutineItemEntity>>

    @Query("SELECT * FROM routine_items ORDER BY sortOrder ASC, timeString ASC, id ASC")
    suspend fun getAllRoutineItemsOnce(): List<RoutineItemEntity>

    @Query("SELECT COUNT(*) FROM routine_items")
    suspend fun getRoutineCount(): Int

    @Query("SELECT * FROM routine_items WHERE id = :id LIMIT 1")
    suspend fun getRoutineItemById(id: Long): RoutineItemEntity?

    @Query("SELECT * FROM routine_items WHERE reminderEnabled = 1 AND timeString != ''")
    suspend fun getRoutinesWithReminders(): List<RoutineItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRoutineItem(item: RoutineItemEntity): Long

    @Update
    suspend fun updateRoutineItem(item: RoutineItemEntity)

    @Delete
    suspend fun deleteRoutineItem(item: RoutineItemEntity)

    // ─── Tasks ───────────────────────────────────────────────────────────
    @Query("SELECT * FROM tasks ORDER BY isCompleted ASC, sortOrder ASC, dueDateMillis ASC, id DESC")
    fun getAllTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks ORDER BY isCompleted ASC, sortOrder ASC, dueDateMillis ASC, id DESC")
    suspend fun getAllTasksOnce(): List<TaskEntity>

    @Query("SELECT COUNT(*) FROM tasks")
    suspend fun getTaskCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTask(task: TaskEntity): Long

    @Update
    suspend fun updateTasks(tasks: List<TaskEntity>)

    @Delete
    suspend fun deleteTask(task: TaskEntity)

    // ─── Water Logs ──────────────────────────────────────────────────────
    @Query("SELECT * FROM water_logs ORDER BY timestamp DESC")
    fun getAllWaterLogs(): Flow<List<WaterLogEntity>>

    @Query("SELECT * FROM water_logs ORDER BY timestamp DESC")
    suspend fun getAllWaterLogsOnce(): List<WaterLogEntity>

    @Query("SELECT * FROM water_logs WHERE dateString = :dateString ORDER BY timestamp DESC")
    fun getWaterLogsForDate(dateString: String): Flow<List<WaterLogEntity>>

    @Query("SELECT COALESCE(SUM(amountMl), 0) FROM water_logs WHERE dateString = :dateString")
    suspend fun getWaterTotalForDateOnce(dateString: String): Int

    @Query("SELECT id FROM water_logs WHERE dateString = :dateString ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLatestWaterLogIdForDate(dateString: String): Long?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWaterLog(log: WaterLogEntity): Long

    @Delete
    suspend fun deleteWaterLog(log: WaterLogEntity)

    @Query("DELETE FROM water_logs WHERE id = :id")
    suspend fun deleteWaterLogById(id: Long)

    // ─── Atomic Backup Restoration ───────────────────────────────────────
    @Query("DELETE FROM completions")
    suspend fun clearCompletions()

    @Query("DELETE FROM habits")
    suspend fun clearHabits()

    @Query("DELETE FROM routine_items")
    suspend fun clearRoutineItems()

    @Query("DELETE FROM tasks")
    suspend fun clearTasks()

    @Query("DELETE FROM water_logs")
    suspend fun clearWaterLogs()

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertHabitsRaw(habits: List<HabitEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutineItemsRaw(items: List<RoutineItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasksRaw(tasks: List<TaskEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWaterLogsRaw(logs: List<WaterLogEntity>)

    /**
     * Atomically replaces all five HabitFlow tables inside a single Room transaction,
     * inserting parent [habits] before child [completions] to guarantee foreign-key integrity.
     * Any failure rolls back the entire transaction cleanly, leaving existing user data intact.
     */
    @Transaction
    suspend fun replaceAllDataAtomically(
        habits: List<HabitEntity>,
        completions: List<CompletionEntity>,
        routineItems: List<RoutineItemEntity>,
        tasks: List<TaskEntity>,
        waterLogs: List<WaterLogEntity>
    ) {
        clearCompletions()
        clearHabits()
        clearRoutineItems()
        clearTasks()
        clearWaterLogs()

        if (habits.isNotEmpty()) insertHabitsRaw(habits)
        if (completions.isNotEmpty()) insertCompletions(completions)
        if (routineItems.isNotEmpty()) insertRoutineItemsRaw(routineItems)
        if (tasks.isNotEmpty()) insertTasksRaw(tasks)
        if (waterLogs.isNotEmpty()) insertWaterLogsRaw(waterLogs)
    }
}
