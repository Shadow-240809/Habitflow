package com.habitflow.app.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.os.Binder
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.habitflow.app.R
import com.habitflow.app.data.HabitScheduleEngine
import com.habitflow.app.data.StreakCalculator
import com.habitflow.app.data.db.AppDatabase
import com.habitflow.app.data.db.HabitKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

/**
 * Provides scrollable checklist rows for [HabitsWidgetProvider] bound to indexed Room queries.
 */
class HabitsWidgetService : RemoteViewsService() {

    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        val appWidgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        return HabitsWidgetFactory(applicationContext, appWidgetId)
    }

    private class HabitsWidgetFactory(
        private val context: Context,
        private val appWidgetId: Int
    ) : RemoteViewsFactory {

        private data class WidgetHabitRow(
            val id: String,
            val title: String,
            val isCompletedToday: Boolean,
            val streakBadge: String
        )

        @Volatile
        private var rows: List<WidgetHabitRow> = emptyList()
        @Volatile
        private var currentStyle: WidgetVisualConfig = WidgetVisualConfig()

        override fun onCreate() = Unit

        override fun onDataSetChanged() {
            val token = Binder.clearCallingIdentity()
            try {
                currentStyle = WidgetStylePrefs.load(context, appWidgetId)
                rows = runBlocking(Dispatchers.IO) {
                    val dao = AppDatabase.getInstance(context).habitFlowDao()
                    val prefs = runCatching { WidgetSyncHelper.themePreferences(context).themeConfigFlow.first() }.getOrNull()
                    val cutoff = prefs?.dayCutoffHour ?: 0
                    val weekStart = prefs?.weekStartDay ?: 1
                    val secondChances = prefs?.secondChancesEnabled ?: false
                    val today = StreakCalculator.logicalTodayDateString(cutoff)
                    val sinceDate = StreakCalculator.dateStringDaysAgo(400)
                    val habits = dao.getAllHabitsOnce().filter { !it.isArchived }
                    val completionsByHabit = dao.getCompletionsSinceOnce(sinceDate)
                        .groupBy { it.habitId }
                        .mapValues { (_, list) -> list.associateBy { it.dateString } }

                    habits.map { habit ->
                        val compMap = completionsByHabit[habit.id].orEmpty()
                        val metrics = HabitScheduleEngine.calculateHabitMetrics(
                            habit = habit,
                            completions = compMap,
                            todayDateString = today,
                            weekStartIso = weekStart,
                            secondChancesEnabled = secondChances
                        )
                        val info = metrics.streak
                        val badge = when {
                            habit.parsedKind == HabitKind.QUANTITATIVE -> {
                                val amt = formatWidgetNumber(metrics.todayAmount)
                                val tgt = formatWidgetNumber(habit.perDayTarget)
                                val unit = if (habit.unitLabel.isNotBlank()) " ${habit.unitLabel}" else ""
                                "$amt/$tgt$unit"
                            }
                            metrics.isPausedToday -> "Paused"
                            info.currentStreak > 0 -> "${info.currentStreak}${info.unitLabel}"
                            info.isWeeklyMode -> "${info.thisWeekCount}/${info.weeklyTarget}w"
                            else -> ""
                        }
                        WidgetHabitRow(
                            id = habit.id,
                            title = habit.title,
                            isCompletedToday = metrics.isDoneOnToday,
                            streakBadge = badge
                        )
                    }
                }
            } finally {
                Binder.restoreCallingIdentity(token)
            }
        }

        override fun onDestroy() {
            rows = emptyList()
        }

        override fun getCount(): Int = rows.size

        override fun getViewAt(position: Int): RemoteViews? {
            val item = rows.getOrNull(position) ?: return null
            val palette = WidgetStylePrefs.resolveTextPalette(context, currentStyle)
            val tileRes = WidgetStylePrefs.tileDrawableRes(context, currentStyle)
            return RemoteViews(context.packageName, R.layout.widget_habit_row).apply {
                setInt(R.id.widget_habit_row_root, "setBackgroundResource", tileRes)
                setImageViewResource(
                    R.id.widget_habit_check_icon,
                    if (item.isCompletedToday) R.drawable.ic_widget_check_on else R.drawable.ic_widget_check_off
                )
                if (item.isCompletedToday) {
                    setViewVisibility(R.id.widget_habit_title_pending, View.GONE)
                    setViewVisibility(R.id.widget_habit_title_done, View.VISIBLE)
                    setTextViewText(R.id.widget_habit_title_done, item.title)
                    setTextColor(R.id.widget_habit_title_done, palette.completed)
                    setInt(
                        R.id.widget_habit_title_done,
                        "setPaintFlags",
                        Paint.ANTI_ALIAS_FLAG or Paint.STRIKE_THRU_TEXT_FLAG
                    )
                } else {
                    setViewVisibility(R.id.widget_habit_title_pending, View.VISIBLE)
                    setViewVisibility(R.id.widget_habit_title_done, View.GONE)
                    setTextViewText(R.id.widget_habit_title_pending, item.title)
                    setTextColor(R.id.widget_habit_title_pending, palette.primary)
                }

                if (item.streakBadge.isNotEmpty()) {
                    setViewVisibility(R.id.widget_habit_streak, View.VISIBLE)
                    setTextViewText(R.id.widget_habit_streak, item.streakBadge)
                } else {
                    setViewVisibility(R.id.widget_habit_streak, View.GONE)
                }

                val fillIn = Intent().apply {
                    putExtra(HabitsWidgetProvider.EXTRA_HABIT_ID, item.id)
                }
                setOnClickFillInIntent(R.id.widget_habit_row_root, fillIn)
            }
        }

        override fun getLoadingView(): RemoteViews? = null

        override fun getViewTypeCount(): Int = 1

        override fun getItemId(position: Int): Long {
            val id = rows.getOrNull(position)?.id ?: return position.toLong()
            return id.hashCode().toLong()
        }

        override fun hasStableIds(): Boolean = true

        private fun formatWidgetNumber(value: Double): String {
            return if (value % 1.0 == 0.0) value.toInt().toString()
            else String.format(java.util.Locale.US, "%.1f", value)
        }
    }
}
