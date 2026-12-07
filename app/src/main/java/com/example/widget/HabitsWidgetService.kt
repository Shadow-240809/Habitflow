package com.example.widget

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.os.Binder
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.example.R
import com.example.data.StreakCalculator
import com.example.data.db.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

/**
 * Provides scrollable checklist rows for [HabitsWidgetProvider] bound to indexed Room queries.
 */
class HabitsWidgetService : RemoteViewsService() {

    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        return HabitsWidgetFactory(applicationContext)
    }

    private class HabitsWidgetFactory(
        private val context: Context
    ) : RemoteViewsFactory {

        private data class WidgetHabitRow(
            val id: String,
            val title: String,
            val isCompletedToday: Boolean,
            val streakBadge: String
        )

        @Volatile
        private var rows: List<WidgetHabitRow> = emptyList()

        override fun onCreate() = Unit

        override fun onDataSetChanged() {
            val token = Binder.clearCallingIdentity()
            try {
                rows = runBlocking(Dispatchers.IO) {
                    val dao = AppDatabase.getInstance(context).habitFlowDao()
                    val today = StreakCalculator.todayDateString()
                    val sinceDate = StreakCalculator.dateStringDaysAgo(365)
                    val habits = dao.getAllHabitsOnce()
                    val completionsByHabit = dao.getCompletionsSinceOnce(sinceDate).groupBy { it.habitId }
                    habits.map { habit ->
                        val dates = completionsByHabit[habit.id].orEmpty().mapTo(HashSet()) { it.dateString }
                        val info = StreakCalculator.calculateStreak(
                            completedDates = dates,
                            frequencyPerWeek = habit.frequencyPerWeek,
                            referenceDate = today
                        )
                        val badge = when {
                            info.currentStreak > 0 -> "${info.currentStreak}${info.unitLabel}"
                            habit.frequencyPerWeek < 7 -> "${info.thisWeekCount}/${habit.frequencyPerWeek}w"
                            else -> ""
                        }
                        WidgetHabitRow(
                            id = habit.id,
                            title = habit.title,
                            isCompletedToday = today in dates,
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
            return RemoteViews(context.packageName, R.layout.widget_habit_row).apply {
                setImageViewResource(
                    R.id.widget_habit_check_icon,
                    if (item.isCompletedToday) R.drawable.ic_widget_check_on else R.drawable.ic_widget_check_off
                )
                if (item.isCompletedToday) {
                    setViewVisibility(R.id.widget_habit_title_pending, View.GONE)
                    setViewVisibility(R.id.widget_habit_title_done, View.VISIBLE)
                    setTextViewText(R.id.widget_habit_title_done, item.title)
                    setInt(
                        R.id.widget_habit_title_done,
                        "setPaintFlags",
                        Paint.ANTI_ALIAS_FLAG or Paint.STRIKE_THRU_TEXT_FLAG
                    )
                } else {
                    setViewVisibility(R.id.widget_habit_title_pending, View.VISIBLE)
                    setViewVisibility(R.id.widget_habit_title_done, View.GONE)
                    setTextViewText(R.id.widget_habit_title_pending, item.title)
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
    }
}
