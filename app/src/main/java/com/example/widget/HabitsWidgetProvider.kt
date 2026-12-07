package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import com.example.R
import com.example.Routes
import com.example.data.StreakCalculator
import com.example.data.db.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Interactive Today's Habits checklist Home Screen Widget synced with Room via [HabitsWidgetService].
 */
class HabitsWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        workerScope.launch {
            try {
                refreshIds(appContext, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action != ACTION_TOGGLE_HABIT) return
        val habitId = intent.getStringExtra(EXTRA_HABIT_ID)
        if (habitId.isNullOrBlank()) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        workerScope.launch {
            try {
                val dao = AppDatabase.getInstance(appContext).habitFlowDao()
                val today = StreakCalculator.todayDateString()
                dao.toggleCompletion(habitId, today)
                refreshAll(appContext)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_TOGGLE_HABIT = "com.example.habitflow.widget.ACTION_TOGGLE_HABIT"
        const val EXTRA_HABIT_ID = "extra_habit_id"
        private val workerScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        suspend fun refreshAll(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val ids = manager.getAppWidgetIds(ComponentName(appContext, HabitsWidgetProvider::class.java))
            if (ids.isEmpty()) return
            refreshIds(appContext, manager, ids)
        }

        private suspend fun refreshIds(
            context: Context,
            manager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            if (appWidgetIds.isEmpty()) return
            val dao = AppDatabase.getInstance(context).habitFlowDao()
            val today = StreakCalculator.todayDateString()
            val habits = dao.getAllHabitsOnce()
            val doneIds = dao.getCompletedHabitIdsForDateOnce(today).toHashSet()
            val totalCount = habits.size
            val doneCount = habits.count { it.id in doneIds }
            val allDone = totalCount > 0 && doneCount >= totalCount
            val pct = if (totalCount > 0) ((doneCount * 100f) / totalCount).toInt().coerceIn(0, 100) else 0

            val openIntent = WidgetSyncHelper.openTabPendingIntent(
                context = context,
                route = Routes.HABITS,
                requestCode = 4201
            )

            val mutableFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PendingIntent.FLAG_MUTABLE
            } else {
                0
            }
            val toggleTemplateIntent = Intent(context, HabitsWidgetProvider::class.java).apply {
                action = ACTION_TOGGLE_HABIT
            }
            val toggleTemplatePending = PendingIntent.getBroadcast(
                context,
                4202,
                toggleTemplateIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or mutableFlag
            )

            for (appWidgetId in appWidgetIds) {
                val serviceIntent = Intent(context, HabitsWidgetService::class.java).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                    data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
                }
                val views = RemoteViews(context.packageName, R.layout.widget_habits).apply {
                    if (allDone) {
                        setViewVisibility(R.id.widget_habits_summary, View.GONE)
                        setViewVisibility(R.id.widget_habits_summary_done, View.VISIBLE)
                        setViewVisibility(R.id.widget_habits_progress, View.GONE)
                        setViewVisibility(R.id.widget_habits_progress_complete, View.VISIBLE)
                    } else {
                        setViewVisibility(R.id.widget_habits_summary, View.VISIBLE)
                        setViewVisibility(R.id.widget_habits_summary_done, View.GONE)
                        setTextViewText(R.id.widget_habits_summary, "$doneCount / $totalCount")
                        setViewVisibility(R.id.widget_habits_progress, View.VISIBLE)
                        setViewVisibility(R.id.widget_habits_progress_complete, View.GONE)
                        setProgressBar(R.id.widget_habits_progress, 100, pct, false)
                    }

                    setOnClickPendingIntent(R.id.widget_habits_header, openIntent)
                    setOnClickPendingIntent(R.id.widget_habits_empty, openIntent)
                    @Suppress("DEPRECATION")
                    setRemoteAdapter(R.id.widget_habits_list, serviceIntent)
                    setEmptyView(R.id.widget_habits_list, R.id.widget_habits_empty)
                    setPendingIntentTemplate(R.id.widget_habits_list, toggleTemplatePending)
                }
                manager.updateAppWidget(appWidgetId, views)
                @Suppress("DEPRECATION")
                manager.notifyAppWidgetViewDataChanged(appWidgetId, R.id.widget_habits_list)
            }
        }
    }
}
