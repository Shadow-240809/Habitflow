package com.habitflow.app.notification

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.text.format.DateFormat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.habitflow.app.MainActivity
import com.habitflow.app.R
import com.habitflow.app.data.HabitScheduleEngine
import com.habitflow.app.data.HabitTimeFormatter
import com.habitflow.app.data.StreakCalculator
import com.habitflow.app.data.db.AppDatabase
import com.habitflow.app.data.db.HabitEntity
import com.habitflow.app.data.db.HabitKind
import com.habitflow.app.data.db.RoutineItemEntity
import com.habitflow.app.data.preferences.ThemePreferencesRepository
import kotlinx.coroutines.flow.first
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

object ReminderConstants {
    const val CHANNEL_ID = "habitflow_reminders_v1"
    const val CHANNEL_NAME = "Habit & Routine Reminders"
    const val CHANNEL_DESC = "Timely reminders for your daily habits and routine blocks"

    const val ACTION_MARK_DONE = "com.habitflow.app.ACTION_MARK_DONE"
    const val ACTION_ADD_ONE = "com.habitflow.app.ACTION_ADD_ONE"
    const val ACTION_SNOOZE = "com.habitflow.app.ACTION_SNOOZE"

    const val EXTRA_ITEM_TYPE = "extra_item_type" // "habit" or "routine"
    const val EXTRA_ITEM_ID = "extra_item_id"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_TIME = "extra_time"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    const val EXTRA_SNOOZE_MINUTES = "extra_snooze_minutes"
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

        ReminderScheduler.deliverReminderIfEligible(
            context = applicationContext,
            itemType = itemType,
            itemId = itemId,
            title = title,
            timeString = time
        )

        // Reschedule next occurrence (including same-day hourly intervals or next scheduled day)
        if (!isSnooze && time.isNotBlank()) {
            val prefs = ThemePreferencesRepository(applicationContext).themeConfigFlow.first()
            val useExact = prefs.useExactAlarms
            val dao = AppDatabase.getInstance(applicationContext).habitFlowDao()
            if (itemType == "habit") {
                val habit = dao.getHabitById(itemId)
                if (habit != null && habit.reminderEnabled) {
                    val dates = dao.getCompletionsForHabitOnce(itemId).mapTo(HashSet()) { it.dateString }
                    val forceNextDay = habit.repeatEveryMinutes <= 0
                    ReminderScheduler.scheduleHabitReminder(
                        context = applicationContext,
                        habit = habit,
                        useExactAlarms = useExact,
                        forceTomorrow = forceNextDay,
                        dayCutoffHour = prefs.dayCutoffHour,
                        completedDates = dates
                    )
                }
            } else if (itemType == "routine") {
                val routineId = itemId.toLongOrNull()
                if (routineId != null) {
                    val routine = dao.getRoutineItemById(routineId)
                    if (routine != null && routine.reminderEnabled) {
                        ReminderScheduler.scheduleRoutineReminder(
                            context = applicationContext,
                            item = routine,
                            useExactAlarms = useExact,
                            forceTomorrow = true,
                            dayCutoffHour = prefs.dayCutoffHour
                        )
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
        forceTomorrow: Boolean = false,
        dayCutoffHour: Int = 0,
        completedDates: Set<String> = emptySet()
    ) {
        val uniqueWorkName = "habit_rem_${habit.id}"
        val effectiveTime = habit.reminderTime.ifBlank {
            habit.plannedMinute.takeIf { it >= 0 }?.let { HabitTimeFormatter.formatStorageClock(it) }.orEmpty()
        }
        val startMinute = habit.effectiveReminderMinute
        if (!habit.reminderEnabled || habit.isArchived || effectiveTime.isBlank() || startMinute == null) {
            cancelReminder(context, uniqueWorkName, "habit", habit.id)
            return
        }
        val triggerMillis = HabitTimeFormatter.nextScheduledTriggerMillis(
            nowMillis = System.currentTimeMillis(),
            startMinute = startMinute,
            habit = habit,
            dayCutoffHour = dayCutoffHour,
            completedDates = completedDates,
            forceTomorrow = forceTomorrow
        ) ?: return
        scheduleReminderInternal(
            context = context,
            uniqueWorkName = uniqueWorkName,
            itemType = "habit",
            itemId = habit.id,
            title = habit.title,
            timeString = effectiveTime,
            triggerMillis = triggerMillis,
            useExactAlarms = useExactAlarms
        )
    }

    fun scheduleRoutineReminder(
        context: Context,
        item: RoutineItemEntity,
        useExactAlarms: Boolean,
        forceTomorrow: Boolean = false,
        dayCutoffHour: Int = 0
    ) {
        val uniqueWorkName = "routine_rem_${item.id}"
        val startMinute = HabitTimeFormatter.parseClockMinutes(item.timeString)
        if (!item.reminderEnabled || item.timeString.isBlank() || startMinute == null) {
            cancelReminder(context, uniqueWorkName, "routine", item.id.toString())
            return
        }
        val triggerMillis = HabitTimeFormatter.nextScheduledTriggerMillis(
            nowMillis = System.currentTimeMillis(),
            startMinute = startMinute,
            habit = null,
            dayCutoffHour = dayCutoffHour,
            forceTomorrow = forceTomorrow
        ) ?: return
        scheduleReminderInternal(
            context = context,
            uniqueWorkName = uniqueWorkName,
            itemType = "routine",
            itemId = item.id.toString(),
            title = "${item.block}: ${item.title}",
            timeString = item.timeString,
            triggerMillis = triggerMillis,
            useExactAlarms = useExactAlarms
        )
    }

    fun scheduleSnooze(
        context: Context,
        itemType: String,
        itemId: String,
        title: String,
        timeString: String,
        snoozeMinutes: Int = 10
    ) {
        val delayMin = snoozeMinutes.coerceIn(1, 720).toLong()
        val data = Data.Builder()
            .putString(ReminderConstants.EXTRA_ITEM_TYPE, itemType)
            .putString(ReminderConstants.EXTRA_ITEM_ID, itemId)
            .putString(ReminderConstants.EXTRA_TITLE, title)
            .putString(ReminderConstants.EXTRA_TIME, timeString)
            .putBoolean("is_snooze", true)
            .build()

        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delayMin, TimeUnit.MINUTES)
            .setInputData(data)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            "snooze_${itemType}_${itemId}",
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun scheduleSnooze10Min(
        context: Context,
        itemType: String,
        itemId: String,
        title: String,
        timeString: String
    ) = scheduleSnooze(context, itemType, itemId, title, timeString, snoozeMinutes = 10)

    fun cancelReminder(context: Context, uniqueWorkName: String, itemType: String, itemId: String) {
        WorkManager.getInstance(context).cancelUniqueWork(uniqueWorkName)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pi = createExactAlarmPendingIntent(context, itemType, itemId, "", "")
        alarmManager.cancel(pi)
    }

    suspend fun rescheduleAll(context: Context) {
        val dao = AppDatabase.getInstance(context).habitFlowDao()
        val prefs = ThemePreferencesRepository(context).themeConfigFlow.first()
        val compsByHabit = dao.getAllCompletionsOnce().groupBy { it.habitId }
            .mapValues { (_, list) -> list.mapTo(HashSet()) { it.dateString } }
        dao.getHabitsWithReminders().forEach { habit ->
            scheduleHabitReminder(
                context = context,
                habit = habit,
                useExactAlarms = prefs.useExactAlarms,
                dayCutoffHour = prefs.dayCutoffHour,
                completedDates = compsByHabit[habit.id].orEmpty()
            )
        }
        dao.getRoutinesWithReminders().forEach { item ->
            scheduleRoutineReminder(
                context = context,
                item = item,
                useExactAlarms = prefs.useExactAlarms,
                dayCutoffHour = prefs.dayCutoffHour
            )
        }
    }

    private fun scheduleReminderInternal(
        context: Context,
        uniqueWorkName: String,
        itemType: String,
        itemId: String,
        title: String,
        timeString: String,
        triggerMillis: Long,
        useExactAlarms: Boolean
    ) {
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

    suspend fun deliverReminderIfEligible(
        context: Context,
        itemType: String,
        itemId: String,
        title: String,
        timeString: String
    ) {
        val dao = AppDatabase.getInstance(context).habitFlowDao()
        val prefs = ThemePreferencesRepository(context).themeConfigFlow.first()
        val cutoff = prefs.dayCutoffHour
        val today = StreakCalculator.logicalTodayDateString(cutoff)

        if (itemType == "habit") {
            val habit = dao.getHabitById(itemId) ?: return
            if (habit.isArchived || !habit.reminderEnabled) return
            if (HabitScheduleEngine.isPausedOn(habit, today)) return
            val comps = dao.getCompletionsForHabitOnce(itemId).associateBy { it.dateString }
            if (!HabitScheduleEngine.isScheduledOn(habit, today, comps.keys, cutoff)) return
            val anchor = HabitScheduleEngine.anchorDateString(habit, comps, cutoff)
            val alreadyDone = HabitScheduleEngine.isCompletedOn(habit, comps, today, anchor, today)
            if (alreadyDone && !habit.keepReminding) return

            val isQuant = habit.parsedKind == HabitKind.QUANTITATIVE
            val incText = if (habit.incrementAmount % 1.0 == 0.0) {
                habit.incrementAmount.toInt().toString()
            } else {
                String.format(Locale.US, "%.1f", habit.incrementAmount)
            }
            val unitSuffix = if (habit.unitLabel.isNotBlank()) " ${habit.unitLabel}" else ""
            showReminderNotification(
                context = context,
                itemType = itemType,
                itemId = itemId,
                title = habit.title,
                timeString = habit.reminderTime.ifBlank { timeString },
                isQuantitative = isQuant,
                incrementLabel = "+$incText$unitSuffix",
                snoozeMinutes = habit.snoozeMinutes.coerceIn(1, 720)
            )
        } else {
            val routineId = itemId.toLongOrNull()
            val item = routineId?.let { dao.getRoutineItemById(it) }
            if (item != null && item.isCompleted && item.lastCompletedDate == today) return
            showReminderNotification(
                context = context,
                itemType = itemType,
                itemId = itemId,
                title = title,
                timeString = timeString,
                snoozeMinutes = 10
            )
        }
    }

    fun showReminderNotification(
        context: Context,
        itemType: String,
        itemId: String,
        title: String,
        timeString: String,
        isQuantitative: Boolean = false,
        incrementLabel: String = "+1",
        snoozeMinutes: Int = 10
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

        val safeSnooze = snoozeMinutes.coerceIn(1, 720)
        val snoozeIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = ReminderConstants.ACTION_SNOOZE
            putExtra(ReminderConstants.EXTRA_ITEM_TYPE, itemType)
            putExtra(ReminderConstants.EXTRA_ITEM_ID, itemId)
            putExtra(ReminderConstants.EXTRA_TITLE, title)
            putExtra(ReminderConstants.EXTRA_TIME, timeString)
            putExtra(ReminderConstants.EXTRA_NOTIFICATION_ID, notifId)
            putExtra(ReminderConstants.EXTRA_SNOOZE_MINUTES, safeSnooze)
        }
        val snoozePending = PendingIntent.getBroadcast(
            context,
            notifId + 2,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val formattedTime = if (timeString.isNotBlank()) {
            HabitTimeFormatter.formatClockDisplay(timeString, DateFormat.is24HourFormat(context))
        } else ""
        val bodyText = if (formattedTime.isNotBlank()) {
            "Scheduled for $formattedTime • Keep your flow going!"
        } else {
            "Time to check in and keep your streak alive."
        }

        val builder = NotificationCompat.Builder(context, ReminderConstants.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(title)
            .setContentText(bodyText)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .addAction(0, "Mark done", markDonePending)
            .addAction(0, "Snooze ${safeSnooze}m", snoozePending)

        if (isQuantitative && itemType == "habit") {
            val addOneIntent = Intent(context, NotificationActionReceiver::class.java).apply {
                action = ReminderConstants.ACTION_ADD_ONE
                putExtra(ReminderConstants.EXTRA_ITEM_TYPE, itemType)
                putExtra(ReminderConstants.EXTRA_ITEM_ID, itemId)
                putExtra(ReminderConstants.EXTRA_TITLE, title)
                putExtra(ReminderConstants.EXTRA_NOTIFICATION_ID, notifId)
            }
            val addOnePending = PendingIntent.getBroadcast(
                context,
                notifId + 3,
                addOneIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, incrementLabel, addOnePending)
        }

        try {
            NotificationManagerCompat.from(context).notify(notifId, builder.build())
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
}
