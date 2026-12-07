package com.habitflow.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.RemoteViews
import com.habitflow.app.R
import com.habitflow.app.Routes
import com.habitflow.app.data.db.AppDatabase
import com.habitflow.app.data.repository.HabitFlowRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Interactive Home Screen Widget displaying open Tasks with 1-tap completion toggle.
 */
class TodosWidgetProvider : AppWidgetProvider() {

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
        if (intent.action != ACTION_TOGGLE_TASK) return
        val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
        if (taskId <= 0L) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        workerScope.launch {
            try {
                val dao = AppDatabase.getInstance(appContext).habitFlowDao()
                val task = dao.getAllTasksOnce().firstOrNull { it.id == taskId }
                if (task != null) {
                    HabitFlowRepository(dao).toggleTaskWithRepeat(task)
                    WidgetSyncHelper.notifyAllWidgets(appContext)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_TOGGLE_TASK = "com.habitflow.app.widget.ACTION_TOGGLE_TASK"
        const val EXTRA_TASK_ID = "extra_task_id"
        private val workerScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        suspend fun refreshAll(context: Context) {
            val appCtx = context.applicationContext
            val manager = AppWidgetManager.getInstance(appCtx)
            val ids = manager.getAppWidgetIds(ComponentName(appCtx, TodosWidgetProvider::class.java))
            if (ids.isNotEmpty()) refreshIds(appCtx, manager, ids)
        }

        private suspend fun refreshIds(
            context: Context,
            manager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val dao = AppDatabase.getInstance(context).habitFlowDao()
            val openCount = dao.getAllTasksOnce().count { !it.isCompleted }
            val openIntent = WidgetSyncHelper.openTabPendingIntent(context, Routes.TASKS, 4501)
            val mutableFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
            val toggleTemplate = PendingIntent.getBroadcast(
                context,
                4502,
                Intent(context, TodosWidgetProvider::class.java).apply { action = ACTION_TOGGLE_TASK },
                PendingIntent.FLAG_UPDATE_CURRENT or mutableFlag
            )

            for (appWidgetId in appWidgetIds) {
                val style = WidgetStylePrefs.load(context, appWidgetId)
                val shellBitmap = WidgetStylePrefs.renderShellForWidget(
                    context = context,
                    manager = manager,
                    appWidgetId = appWidgetId,
                    config = style,
                    defaultWidthDp = 250,
                    defaultHeightDp = 150
                )
                val palette = WidgetStylePrefs.resolveTextPalette(context, style)
                val tileRes = WidgetStylePrefs.tileDrawableRes(context, style)

                val serviceIntent = Intent(context, TodosWidgetService::class.java).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                    data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
                }
                val views = RemoteViews(context.packageName, R.layout.widget_todos).apply {
                    setImageViewBitmap(R.id.widget_shell_bg, shellBitmap)
                    setTextColor(R.id.widget_todos_title, palette.primary)
                    setTextColor(R.id.widget_todos_empty, palette.secondary)
                    setInt(R.id.widget_todos_empty, "setBackgroundResource", tileRes)
                    setTextViewText(R.id.widget_todos_summary, "$openCount open")
                    setOnClickPendingIntent(R.id.widget_todos_header, openIntent)
                    setOnClickPendingIntent(R.id.widget_todos_empty, openIntent)
                    @Suppress("DEPRECATION")
                    setRemoteAdapter(R.id.widget_todos_list, serviceIntent)
                    setEmptyView(R.id.widget_todos_list, R.id.widget_todos_empty)
                    setPendingIntentTemplate(R.id.widget_todos_list, toggleTemplate)
                }
                manager.updateAppWidget(appWidgetId, views)
                @Suppress("DEPRECATION")
                manager.notifyAppWidgetViewDataChanged(appWidgetId, R.id.widget_todos_list)
            }
        }
    }
}
