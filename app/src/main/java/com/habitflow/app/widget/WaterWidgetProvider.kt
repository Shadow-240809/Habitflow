package com.habitflow.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.habitflow.app.R
import com.habitflow.app.Routes
import com.habitflow.app.data.StreakCalculator
import com.habitflow.app.data.db.AppDatabase
import com.habitflow.app.data.db.WaterLogEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Interactive Home Screen Widget showing today's hydration progress with 1-tap +150 / +250 / +500 ml
 * logging, 1-tap Undo, and adaptive goal-reached celebratory visuals.
 */
class WaterWidgetProvider : AppWidgetProvider() {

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
        val action = intent.action ?: return
        if (action != ACTION_ADD_WATER && action != ACTION_UNDO_LAST_WATER) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        workerScope.launch {
            try {
                val dao = AppDatabase.getInstance(appContext).habitFlowDao()
                val cutoff = runCatching { WidgetSyncHelper.themePreferences(appContext).themeConfigFlow.first().dayCutoffHour }.getOrDefault(0)
                val today = StreakCalculator.logicalTodayDateString(cutoff)
                when (action) {
                    ACTION_ADD_WATER -> {
                        val amountMl = intent.getIntExtra(EXTRA_AMOUNT_ML, 0)
                        if (amountMl > 0) {
                            dao.insertWaterLog(
                                WaterLogEntity(
                                    amountMl = amountMl.coerceIn(10, 5000),
                                    drinkType = "Water",
                                    timestamp = System.currentTimeMillis(),
                                    dateString = today
                                )
                            )
                        }
                    }
                    ACTION_UNDO_LAST_WATER -> {
                        val latestId = dao.getLatestWaterLogIdForDate(today)
                        if (latestId != null) {
                            dao.deleteWaterLogById(latestId)
                        }
                    }
                }
                refreshAll(appContext)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_ADD_WATER = "com.habitflow.app.widget.ACTION_ADD_WATER"
        const val ACTION_UNDO_LAST_WATER = "com.habitflow.app.widget.ACTION_UNDO_LAST_WATER"
        const val EXTRA_AMOUNT_ML = "extra_amount_ml"
        private val workerScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        suspend fun refreshAll(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val ids = manager.getAppWidgetIds(ComponentName(appContext, WaterWidgetProvider::class.java))
            if (ids.isEmpty()) return
            refreshIds(appContext, manager, ids)
        }

        data class WaterWidgetSummary(
            val valueText: String,
            val statusText: String,
            val percent: Int,
            val goalReached: Boolean = false
        )

        fun summarizeHydration(consumedMl: Int, goalMl: Int): WaterWidgetSummary {
            val safeConsumed = consumedMl.coerceAtLeast(0)
            val safeGoal = goalMl.coerceAtLeast(500)
            val pct = ((safeConsumed * 100f) / safeGoal).toInt().coerceIn(0, 100)
            val goalReached = safeConsumed >= safeGoal
            val statusText = if (goalReached) "Goal reached" else "$safeConsumed / $safeGoal ml"
            return WaterWidgetSummary(
                valueText = "$safeConsumed ml",
                statusText = statusText,
                percent = pct,
                goalReached = goalReached
            )
        }

        private suspend fun refreshIds(
            context: Context,
            manager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            if (appWidgetIds.isEmpty()) return
            val dao = AppDatabase.getInstance(context).habitFlowDao()
            val prefs = runCatching { WidgetSyncHelper.themePreferences(context).themeConfigFlow.first() }.getOrNull()
            val today = StreakCalculator.logicalTodayDateString(prefs?.dayCutoffHour ?: 0)
            val consumedMl = dao.getWaterTotalForDateOnce(today)
            val hasLogsToday = dao.getLatestWaterLogIdForDate(today) != null
            val goalMl = prefs?.dailyWaterGoalMl ?: 2500

            val summary = summarizeHydration(consumedMl, goalMl)

            val openIntent = WidgetSyncHelper.openTabPendingIntent(
                context = context,
                route = Routes.WATER,
                requestCode = 4101
            )
            val add150Intent = buildAddWaterPendingIntent(context, 150, 4104)
            val add250Intent = buildAddWaterPendingIntent(context, 250, 4102)
            val add500Intent = buildAddWaterPendingIntent(context, 500, 4103)
            val undoIntent = buildUndoPendingIntent(context, 4105)

            for (appWidgetId in appWidgetIds) {
                val style = WidgetStylePrefs.load(context, appWidgetId)
                val shellBitmap = WidgetStylePrefs.renderShellForWidget(
                    context = context,
                    manager = manager,
                    appWidgetId = appWidgetId,
                    config = style,
                    defaultWidthDp = 210,
                    defaultHeightDp = 135
                )
                val palette = WidgetStylePrefs.resolveTextPalette(context, style)
                val tileRes = WidgetStylePrefs.tileDrawableRes(context, style)

                val views = RemoteViews(context.packageName, R.layout.widget_water).apply {
                    setImageViewBitmap(R.id.widget_shell_bg, shellBitmap)
                    setTextColor(R.id.widget_water_title, palette.primary)
                    setTextColor(R.id.widget_water_value, palette.primary)
                    setTextColor(R.id.widget_water_status, palette.secondary)
                    setTextColor(R.id.widget_water_add_150, palette.primary)
                    setTextColor(R.id.widget_water_add_500, palette.primary)
                    setTextColor(R.id.widget_water_undo, palette.secondary)
                    setInt(R.id.widget_water_add_150, "setBackgroundResource", tileRes)
                    setInt(R.id.widget_water_add_500, "setBackgroundResource", tileRes)
                    setInt(R.id.widget_water_undo, "setBackgroundResource", tileRes)

                    setTextViewText(R.id.widget_water_value, summary.valueText)
                    setTextViewText(R.id.widget_water_status, summary.statusText)

                    if (summary.goalReached) {
                        setViewVisibility(R.id.widget_water_pct, View.GONE)
                        setViewVisibility(R.id.widget_water_pct_done, View.VISIBLE)
                        setTextViewText(R.id.widget_water_pct_done, "${summary.percent}%")
                        setViewVisibility(R.id.widget_water_progress, View.GONE)
                        setViewVisibility(R.id.widget_water_progress_complete, View.VISIBLE)
                    } else {
                        setViewVisibility(R.id.widget_water_pct, View.VISIBLE)
                        setViewVisibility(R.id.widget_water_pct_done, View.GONE)
                        setTextViewText(R.id.widget_water_pct, "${summary.percent}%")
                        setViewVisibility(R.id.widget_water_progress, View.VISIBLE)
                        setViewVisibility(R.id.widget_water_progress_complete, View.GONE)
                        setProgressBar(R.id.widget_water_progress, 100, summary.percent, false)
                    }

                    setViewVisibility(R.id.widget_water_undo, if (hasLogsToday) View.VISIBLE else View.GONE)

                    setOnClickPendingIntent(R.id.widget_water_header, openIntent)
                    setOnClickPendingIntent(R.id.widget_water_add_150, add150Intent)
                    setOnClickPendingIntent(R.id.widget_water_add_250, add250Intent)
                    setOnClickPendingIntent(R.id.widget_water_add_500, add500Intent)
                    setOnClickPendingIntent(R.id.widget_water_undo, undoIntent)
                }
                manager.updateAppWidget(appWidgetId, views)
            }
        }

        private fun buildAddWaterPendingIntent(
            context: Context,
            amountMl: Int,
            requestCode: Int
        ): PendingIntent {
            val intent = Intent(context, WaterWidgetProvider::class.java).apply {
                action = ACTION_ADD_WATER
                putExtra(EXTRA_AMOUNT_ML, amountMl)
            }
            return PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun buildUndoPendingIntent(
            context: Context,
            requestCode: Int
        ): PendingIntent {
            val intent = Intent(context, WaterWidgetProvider::class.java).apply {
                action = ACTION_UNDO_LAST_WATER
            }
            return PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
