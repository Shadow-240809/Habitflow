package com.habitflow.app.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Binder
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.habitflow.app.R
import com.habitflow.app.data.db.AppDatabase
import com.habitflow.app.data.db.TaskEntity
import com.habitflow.app.ui.components.HabitIconCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

class TodosWidgetService : RemoteViewsService() {

    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        val appWidgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        return TodosFactory(applicationContext, appWidgetId)
    }

    private class TodosFactory(
        private val context: Context,
        private val appWidgetId: Int
    ) : RemoteViewsFactory {
        @Volatile
        private var rows: List<TaskEntity> = emptyList()
        @Volatile
        private var currentStyle: WidgetVisualConfig = WidgetVisualConfig()

        override fun onCreate() = Unit

        override fun onDataSetChanged() {
            val token = Binder.clearCallingIdentity()
            try {
                currentStyle = WidgetStylePrefs.load(context, appWidgetId)
                rows = runBlocking(Dispatchers.IO) {
                    AppDatabase.getInstance(context).habitFlowDao()
                        .getAllTasksOnce()
                        .filter { !it.isCompleted }
                        .take(15)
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
            val task = rows.getOrNull(position) ?: return null
            val palette = WidgetStylePrefs.resolveTextPalette(context, currentStyle)
            val tileRes = WidgetStylePrefs.tileDrawableRes(context, currentStyle)
            return RemoteViews(context.packageName, R.layout.widget_todo_row).apply {
                setInt(R.id.widget_todo_row_root, "setBackgroundResource", tileRes)
                setImageViewResource(R.id.widget_todo_check_icon, R.drawable.ic_widget_check_off)
                val displayTitle = if (HabitIconCatalog.isEmojiIconKey(task.iconKey)) {
                    "${task.iconKey.trim()} ${task.title}"
                } else {
                    task.title
                }
                setTextViewText(R.id.widget_todo_title, displayTitle)
                setTextColor(R.id.widget_todo_title, palette.primary)
                if (task.priority.isNotBlank()) {
                    setViewVisibility(R.id.widget_todo_badge, View.VISIBLE)
                    setTextViewText(R.id.widget_todo_badge, task.priority)
                } else {
                    setViewVisibility(R.id.widget_todo_badge, View.GONE)
                }
                val fillIn = Intent().apply {
                    putExtra(TodosWidgetProvider.EXTRA_TASK_ID, task.id)
                }
                setOnClickFillInIntent(R.id.widget_todo_row_root, fillIn)
            }
        }

        override fun getLoadingView(): RemoteViews? = null
        override fun getViewTypeCount(): Int = 1
        override fun getItemId(position: Int): Long = rows.getOrNull(position)?.id ?: position.toLong()
        override fun hasStableIds(): Boolean = true
    }
}
