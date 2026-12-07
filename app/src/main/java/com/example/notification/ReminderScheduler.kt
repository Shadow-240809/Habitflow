package com.example.notification

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.data.db.AppDatabase
import com.example.data.db.HabitEntity
import com.example.data.db.RoutineItemEntity
import com.example.data.preferences.ThemePreferencesRepository
import kotlinx.coroutines.flow.first
import java.util.Calendar
import java.util.concurrent.TimeUnit

object ReminderConstants {
    const val CHANNEL_ID = "habitflow_reminders_v1"
    const val CHANNEL_NAME = "Habit & Routine Reminders"
    const val CHANNEL_DESC = "Timely reminders for your daily habits and routine blocks"

    const val ACTION_MARK_DONE = "com.example.habitflow.ACTION_MARK_DONE"
    const val ACTION_SNOOZE = "com.example.habitflow.ACTION_SNOOZE"

    const val EXTRA_ITEM_TYPE = "extra_item_type" // "habit" or "routine"
    const val EXTRA_ITEM_ID = "extra_item_id"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_TIME = "extra_time"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
}

/**
 * WorkManager worker that delivers inexact habit & routine reminders and reschedules
 * the next day's occurrence automatically.
 */
class ReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val itemType = inputData.getString(ReminderConstants.EXTRA_ITEM_TYPE) ?: return Result.success()
        val itemId = inputData.getString(ReminderConstants.EXTRA_ITEM_ID) ?: return Result.success()
        val title = inputData.getString(ReminderConstants.EXTRA_TITLE) ?: "HabitFlow Reminder"
        val time = inputData.getString(ReminderConstants.EXTRA_TIME) ?: ""
        val isSnooze = inputData.getBoolean("is_snooze", false)

        ReminderScheduler.showReminderNotification(
            context = applicationContext,
            itemType = itemType,
            itemId = itemId,
            title = title,
            timeString = time
        )

        // Reschedule next day's occurrence if this was a recurring scheduled reminder
        if (!isSnooze && time.isNotBlank()) {
            val useExact = ThemePreferencesRepository(applicationContext).themeConfigFlow.first().useExactAlarms
            if (itemType == "habit") {
                val habit = AppDatabase.getInstance(applicationContext).habitFlowDao().getHabitById(itemId)
                if (habit != null && habit.reminderEnabled) {
                    ReminderScheduler.scheduleHabitReminder(applicationContext, habit, useExact, forceTomorrow = true)
                }
            } else if (itemType == "routine") {
                val routineId = itemId.toLongOrNull()
                if (routineId != null) {
                    val routine = AppDatabase.getInstance(applicationContext).habitFlowDao().getRoutineItemById(routineId)
                    if (routine != null && routine.reminderEnabled) {
                        ReminderScheduler.scheduleRoutineReminder(applicationContext, routine, useExact, forceTomorrow = true)
                    }
                }
            }
        }
        return Result.success()
    }
}

object ReminderScheduler {

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (nm.getNotificationChannel(ReminderConstants.CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                ReminderConstants.CHANNEL_ID,
                ReminderConstants.CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = ReminderConstants.CHANNEL_DESC
                enableVibration(true)
            }
            nm.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            am?.canScheduleExactAlarms() == true
        } else {
            true
        }
    }

    fun scheduleHabitReminder(
        context: Context,
        habit: HabitEntity,
        useExactAlarms: Boolean,
        forceTomorrow: Boolean = false
    ) {
        val uniqueWorkName = "habit_rem_${habit.id}"
        if (!habit.reminderEnabled || habit.reminderTime.isBlank()) {
            cancelReminder(context, uniqueWorkName, "habit", habit.id)
            return
        }
        scheduleReminderInternal(
            context = context,
            uniqueWorkName = uniqueWorkName,
            itemType = "habit",
            itemId = habit.id,
            title = habit.title,
            timeString = habit.reminderTime,
            useExactAlarms = useExactAlarms,
            forceTomorrow = forceTomorrow
        )
    }

    fun scheduleRoutineReminder(
        context: Context,
        item: RoutineItemEntity,
        useExactAlarms: Boolean,
        forceTomorrow: Boolean = false
    ) {
        val uniqueWorkName = "routine_rem_${item.id}"
        if (!item.reminderEnabled || item.timeString.isBlank()) {
            cancelReminder(context, uniqueWorkName, "routine", item.id.toString())
            return
        }
        scheduleReminderInternal(
            context = context,
            uniqueWorkName = uniqueWorkName,
            itemType = "routine",
            itemId = item.id.toString(),
            title = "${item.block}: ${item.title}",
            timeString = item.timeString,
            useExactAlarms = useExactAlarms,
            forceTomorrow = forceTomorrow
        )
    }

    fun scheduleSnooze10Min(
        context: Context,
        itemType: String,
        itemId: String,
        title: String,
        timeString: String
    ) {
        val data = Data.Builder()
            .putString(ReminderConstants.EXTRA_ITEM_TYPE, itemType)
            .putString(ReminderConstants.EXTRA_ITEM_ID, itemId)
            .putString(ReminderConstants.EXTRA_TITLE, title)
            .putString(ReminderConstants.EXTRA_TIME, timeString)
            .putBoolean("is_snooze", true)
            .build()

        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(10, TimeUnit.MINUTES)
            .setInputData(data)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            "snooze_${itemType}_${itemId}",
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancelReminder(context: Context, uniqueWorkName: String, itemType: String, itemId: String) {
        WorkManager.getInstance(context).cancelUniqueWork(uniqueWorkName)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pi = createExactAlarmPendingIntent(context, itemType, itemId, "", "")
        alarmManager.cancel(pi)
    }

    suspend fun rescheduleAll(context: Context) {
        val dao = AppDatabase.getInstance(context).habitFlowDao()
        val useExact = ThemePreferencesRepository(context).themeConfigFlow.first().useExactAlarms
        dao.getHabitsWithReminders().forEach { habit ->
            scheduleHabitReminder(context, habit, useExact)
        }
        dao.getRoutinesWithReminders().forEach { item ->
            scheduleRoutineReminder(context, item, useExact)
        }
    }

    private fun scheduleReminderInternal(
        context: Context,
        uniqueWorkName: String,
        itemType: String,
        itemId: String,
        title: String,
        timeString: String,
        useExactAlarms: Boolean,
        forceTomorrow: Boolean
    ) {
        val triggerMillis = nextTriggerMillis(timeString, forceTomorrow) ?: return
        val delayMillis = (triggerMillis - System.currentTimeMillis()).coerceAtLeast(1_000L)

        // Always cancel previous exact alarm before switching strategy
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        val exactPi = createExactAlarmPendingIntent(context, itemType, itemId, title, timeString)

        if (useExactAlarms && alarmManager != null && canScheduleExactAlarms(context)) {
            WorkManager.getInstance(context).cancelUniqueWork(uniqueWorkName)
            try {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, exactPi)
                return
            } catch (_: SecurityException) {
                // Fall back gracefully to WorkManager inexact scheduling
            }
        } else {
            alarmManager?.cancel(exactPi)
        }

        // Default battery-friendly WorkManager inexact scheduling
        val input = Data.Builder()
            .putString(ReminderConstants.EXTRA_ITEM_TYPE, itemType)
            .putString(ReminderConstants.EXTRA_ITEM_ID, itemId)
            .putString(ReminderConstants.EXTRA_TITLE, title)
            .putString(ReminderConstants.EXTRA_TIME, timeString)
            .putBoolean("is_snooze", false)
            .build()

        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .setInputData(input)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            uniqueWorkName,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun showReminderNotification(
        context: Context,
        itemType: String,
        itemId: String,
        title: String,
        timeString: String
    ) {
        if (!hasNotificationPermission(context)) return
        ensureNotificationChannel(context)

        val notifId = ("$itemType:$itemId").hashCode()

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            context,
            notifId,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val markDoneIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = ReminderConstants.ACTION_MARK_DONE
            putExtra(ReminderConstants.EXTRA_ITEM_TYPE, itemType)
            putExtra(ReminderConstants.EXTRA_ITEM_ID, itemId)
            putExtra(ReminderConstants.EXTRA_TITLE, title)
            putExtra(ReminderConstants.EXTRA_NOTIFICATION_ID, notifId)
        }
        val markDonePending = PendingIntent.getBroadcast(
            context,
            notifId + 1,
            markDoneIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = ReminderConstants.ACTION_SNOOZE
            putExtra(ReminderConstants.EXTRA_ITEM_TYPE, itemType)
            putExtra(ReminderConstants.EXTRA_ITEM_ID, itemId)
            putExtra(ReminderConstants.EXTRA_TITLE, title)
            putExtra(ReminderConstants.EXTRA_TIME, timeString)
            putExtra(ReminderConstants.EXTRA_NOTIFICATION_ID, notifId)
        }
        val snoozePending = PendingIntent.getBroadcast(
            context,
            notifId + 2,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val bodyText = if (timeString.isNotBlank()) {
            "Scheduled for $timeString • Keep your flow going!"
        } else {
            "Time to check in and keep your streak alive."
        }

        val notification = NotificationCompat.Builder(context, ReminderConstants.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(title)
            .setContentText(bodyText)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .addAction(0, "Mark done", markDonePending)
            .addAction(0, "Snooze 10 min", snoozePending)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notifId, notification)
        } catch (_: SecurityException) {
            // Permission revoked right before delivery
        }
    }

    private fun createExactAlarmPendingIntent(
        context: Context,
        itemType: String,
        itemId: String,
        title: String,
        timeString: String
    ): PendingIntent {
        val reqCode = ("exact:$itemType:$itemId").hashCode()
        val intent = Intent(context, NotificationReceiver::class.java).apply {
            putExtra(ReminderConstants.EXTRA_ITEM_TYPE, itemType)
            putExtra(ReminderConstants.EXTRA_ITEM_ID, itemId)
            putExtra(ReminderConstants.EXTRA_TITLE, title)
            putExtra(ReminderConstants.EXTRA_TIME, timeString)
        }
        return PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun nextTriggerMillis(timeString: String, forceTomorrow: Boolean): Long? {
        val parts = timeString.trim().split(":")
        if (parts.size != 2) return null
        val hour = parts[0].toIntOrNull()?.coerceIn(0, 23) ?: return null
        val minute = parts[1].toIntOrNull()?.coerceIn(0, 59) ?: return null

        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (forceTomorrow || timeInMillis <= now + 5_000L) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        return cal.timeInMillis
    }
}
