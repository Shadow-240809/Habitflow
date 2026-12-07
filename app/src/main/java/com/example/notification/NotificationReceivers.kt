package com.example.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.example.data.StreakCalculator
import com.example.data.db.AppDatabase
import com.example.data.db.CompletionEntity
import com.example.widget.WidgetSyncHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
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

        ReminderScheduler.showReminderNotification(
            context = context,
            itemType = itemType,
            itemId = itemId,
            title = title,
            timeString = time
        )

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
        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (action) {
                    ReminderConstants.ACTION_MARK_DONE -> {
                        val dao = AppDatabase.getInstance(context.applicationContext).habitFlowDao()
                        val today = StreakCalculator.todayDateString()
                        if (itemType == "habit") {
                            dao.insertCompletion(CompletionEntity(habitId = itemId, dateString = today))
                            WidgetSyncHelper.notifyAllWidgets(context.applicationContext)
                        } else if (itemType == "routine") {
                            val routineId = itemId.toLongOrNull()
                            if (routineId != null) {
                                val item = dao.getRoutineItemById(routineId)
                                if (item != null) {
                                    dao.updateRoutineItem(item.copy(isCompleted = true, lastCompletedDate = today))
                                }
                            }
                        }
                    }
                    ReminderConstants.ACTION_SNOOZE -> {
                        ReminderScheduler.scheduleSnooze10Min(
                            context = context.applicationContext,
                            itemType = itemType,
                            itemId = itemId,
                            title = title,
                            timeString = time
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
