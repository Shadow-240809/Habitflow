package com.habitflow.app.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.habitflow.app.data.StreakCalculator
import com.habitflow.app.data.db.AppDatabase
import com.habitflow.app.data.db.CompletionEntity
import com.habitflow.app.data.db.HabitKind
import com.habitflow.app.data.preferences.ThemePreferencesRepository
import com.habitflow.app.widget.WidgetSyncHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Receives optional exact-alarm deliveries when the user has opted into exact reminders.
 */
class NotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val itemType = intent.getStringExtra(ReminderConstants.EXTRA_ITEM_TYPE) ?: return
        val itemId = intent.getStringExtra(ReminderConstants.EXTRA_ITEM_ID) ?: return
        val title = intent.getStringExtra(ReminderConstants.EXTRA_TITLE) ?: "HabitFlow Reminder"
        val time = intent.getStringExtra(ReminderConstants.EXTRA_TIME) ?: ""

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                ReminderScheduler.deliverReminderIfEligible(
                    context = appContext,
                    itemType = itemType,
                    itemId = itemId,
                    title = title,
                    timeString = time
                )
                ReminderScheduler.rescheduleAll(appContext)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

/**
 * Handles interactive notification actions ("Mark done" and "Snooze 10 min") directly from
 * the shade and updates Room cleanly without opening the app.
 */
class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val itemType = intent.getStringExtra(ReminderConstants.EXTRA_ITEM_TYPE) ?: return
        val itemId = intent.getStringExtra(ReminderConstants.EXTRA_ITEM_ID) ?: return
        val title = intent.getStringExtra(ReminderConstants.EXTRA_TITLE) ?: "HabitFlow"
        val time = intent.getStringExtra(ReminderConstants.EXTRA_TIME) ?: ""
        val notifId = intent.getIntExtra(ReminderConstants.EXTRA_NOTIFICATION_ID, 0)

        if (notifId != 0) {
            NotificationManagerCompat.from(context).cancel(notifId)
        }

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = AppDatabase.getInstance(appContext).habitFlowDao()
                val cutoff = runCatching {
                    ThemePreferencesRepository(appContext).themeConfigFlow.first().dayCutoffHour
                }.getOrDefault(0)
                val today = StreakCalculator.logicalTodayDateString(cutoff)
                when (action) {
                    ReminderConstants.ACTION_MARK_DONE -> {
                        if (itemType == "habit") {
                            val habit = dao.getHabitById(itemId)
                            val targetAmount = if (habit?.parsedKind == HabitKind.QUANTITATIVE) {
                                habit.perDayTarget.coerceAtLeast(1.0)
                            } else {
                                1.0
                            }
                            val existing = dao.getCompletion(itemId, today)
                            dao.upsertCompletion(
                                CompletionEntity(
                                    id = existing?.id ?: 0L,
                                    habitId = itemId,
                                    dateString = today,
                                    amount = targetAmount,
                                    completedStepsCsv = existing?.completedStepsCsv.orEmpty(),
                                    loggedAtMillis = System.currentTimeMillis()
                                )
                            )
                            WidgetSyncHelper.notifyAllWidgets(appContext)
                        } else if (itemType == "routine") {
                            val routineId = itemId.toLongOrNull()
                            if (routineId != null) {
                                val item = dao.getRoutineItemById(routineId)
                                if (item != null) {
                                    dao.updateRoutineItem(item.copy(isCompleted = true, lastCompletedDate = today))
                                    WidgetSyncHelper.notifyAllWidgets(appContext)
                                }
                            }
                        }
                    }
                    ReminderConstants.ACTION_ADD_ONE -> {
                        if (itemType == "habit") {
                            val habit = dao.getHabitById(itemId)
                            val delta = if (habit?.parsedKind == HabitKind.QUANTITATIVE) habit.incrementAmount else 1.0
                            dao.adjustCompletionAmount(itemId, today, delta)
                            WidgetSyncHelper.notifyAllWidgets(appContext)
                        }
                    }
                    ReminderConstants.ACTION_SNOOZE -> {
                        val snoozeMins = intent.getIntExtra(ReminderConstants.EXTRA_SNOOZE_MINUTES, 10)
                        ReminderScheduler.scheduleSnooze(
                            context = appContext,
                            itemType = itemType,
                            itemId = itemId,
                            title = title,
                            timeString = time,
                            snoozeMinutes = snoozeMins
                        )
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

/**
 * Reschedules all enabled habit and routine reminders after device reboot or app update.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val validActions = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            "android.intent.action.QUICKBOOT_POWERON",
            Intent.ACTION_MY_PACKAGE_REPLACED
        )
        if (intent.action !in validActions) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                ReminderScheduler.rescheduleAll(context.applicationContext)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
