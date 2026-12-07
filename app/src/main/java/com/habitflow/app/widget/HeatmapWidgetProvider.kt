package com.habitflow.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.widget.RemoteViews
import com.habitflow.app.R
import com.habitflow.app.Routes
import com.habitflow.app.data.HabitScheduleEngine
import com.habitflow.app.data.StreakCalculator
import com.habitflow.app.data.db.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * 16-Week Activity Heatmap & Single-Habit Check-in Home Screen Widget.
 */
class HeatmapWidgetProvider : AppWidgetProvider() {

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
        if (intent.action != ACTION_TOGGLE_SINGLE_HABIT) return
        val habitId = intent.getStringExtra(EXTRA_HABIT_ID) ?: return
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        workerScope.launch {
            try {
                val dao = AppDatabase.getInstance(appContext).habitFlowDao()
                val prefs = runCatching { WidgetSyncHelper.themePreferences(appContext).themeConfigFlow.first() }.getOrNull()
                val today = StreakCalculator.logicalTodayDateString(prefs?.dayCutoffHour ?: 0)
                val habit = dao.getHabitById(habitId)
                if (habit != null) {
                    if (habit.habitKind == "QUANTITATIVE") {
                        dao.adjustCompletionAmount(habitId, today, habit.incrementAmount)
                    } else {
                        dao.toggleCompletion(habitId, today)
                    }
                    WidgetSyncHelper.notifyAllWidgets(appContext)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_TOGGLE_SINGLE_HABIT = "com.habitflow.app.widget.ACTION_TOGGLE_HEATMAP_HABIT"
        const val EXTRA_HABIT_ID = "extra_heatmap_habit_id"
        private const val WEEKS = 16
        private val workerScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        suspend fun refreshAll(context: Context) {
            val appCtx = context.applicationContext
            val manager = AppWidgetManager.getInstance(appCtx)
            val ids = manager.getAppWidgetIds(ComponentName(appCtx, HeatmapWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                refreshIds(appCtx, manager, ids)
            }
        }

        private suspend fun refreshIds(
            context: Context,
            manager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val dao = AppDatabase.getInstance(context).habitFlowDao()
            val prefs = runCatching { WidgetSyncHelper.themePreferences(context).themeConfigFlow.first() }.getOrNull()
            val today = StreakCalculator.logicalTodayDateString(prefs?.dayCutoffHour ?: 0)
            val weekStart = prefs?.weekStartDay ?: 1
            val secondChances = prefs?.secondChancesEnabled ?: false

            val habits = dao.getAllHabitsOnce().filter { !it.isArchived }
            val since = StreakCalculator.dateStringDaysAgo(130)
            val compsByHabit = dao.getCompletionsSinceOnce(since)
                .groupBy { it.habitId }
                .mapValues { (_, list) -> list.associateBy { it.dateString } }

            val openIntent = WidgetSyncHelper.openTabPendingIntent(context, Routes.HABITS, 4401)

            for (appWidgetId in appWidgetIds) {
                val style = WidgetStylePrefs.load(context, appWidgetId)
                val chosenHabit = habits.firstOrNull { it.id == style.targetHabitId } ?: habits.firstOrNull()
                val opts = manager.getAppWidgetOptions(appWidgetId)
                val density = context.resources.displayMetrics.density
                val wDp = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 260).coerceAtLeast(180)
                val hDp = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 130).coerceAtLeast(100)
                val wPx = (wDp * density).toInt().coerceIn(320, 1080)
                val hPx = (hDp * density).toInt().coerceIn(170, 720)

                val habitMap = chosenHabit?.let { compsByHabit[it.id].orEmpty() } ?: emptyMap()
                val metrics = chosenHabit?.let {
                    HabitScheduleEngine.calculateHabitMetrics(it, habitMap, today, weekStart, secondChances)
                }

                // Build 16x7 grid ratios (oldest week left -> current week right)
                val todayEpoch = StreakCalculator.toEpochDay(today) ?: 0L
                val cells = List(WEEKS * 7) { idx ->
                    val offsetBack = (WEEKS * 7 - 1) - idx
                    val dStr = StreakCalculator.epochDayToDateString(todayEpoch - offsetBack)
                    if (chosenHabit == null) 0f
                    else HabitScheduleEngine.dayProgressFraction(chosenHabit, habitMap[dStr]).toFloat()
                }

                val effectiveAccent = chosenHabit?.colorArgb ?: style.accentArgb
                val bmp = drawHeatmapBitmap(
                    context = context,
                    style = style.copy(accentArgb = effectiveAccent),
                    wPx = wPx,
                    hPx = hPx,
                    title = chosenHabit?.title ?: "No habits yet",
                    streakText = metrics?.let {
                        if (it.streak.currentStreak > 0) "${it.streak.currentStreak}${it.streak.unitLabel}" else "${it.strengthPct}%"
                    } ?: "",
                    doneToday = metrics?.isDoneOnToday == true,
                    cells = cells
                )

                val togglePending = chosenHabit?.let { h ->
                    val i = Intent(context, HeatmapWidgetProvider::class.java).apply {
                        action = ACTION_TOGGLE_SINGLE_HABIT
                        putExtra(EXTRA_HABIT_ID, h.id)
                    }
                    PendingIntent.getBroadcast(
                        context,
                        4402 + appWidgetId,
                        i,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                }

                val views = RemoteViews(context.packageName, R.layout.widget_heatmap_card).apply {
                    setImageViewBitmap(R.id.widget_heatmap_image, bmp)
                    setOnClickPendingIntent(R.id.widget_heatmap_root, openIntent)
                    if (togglePending != null) {
                        setOnClickPendingIntent(R.id.widget_heatmap_toggle_zone, togglePending)
                    }
                }
                manager.updateAppWidget(appWidgetId, views)
            }
        }

        private fun drawHeatmapBitmap(
            context: Context,
            style: WidgetVisualConfig,
            wPx: Int,
            hPx: Int,
            title: String,
            streakText: String,
            doneToday: Boolean,
            cells: List<Float>
        ): Bitmap {
            val bitmap = WidgetStylePrefs.renderGlassShellBitmap(context, style, wPx, hPx)
            val canvas = Canvas(bitmap)
            val d = wPx.toFloat() / 280f
            val isDark = WidgetStylePrefs.isDarkResolved(context, style.themeChoice)
            val textPrimary = if (isDark) Color.WHITE else Color.rgb(18, 22, 34)
            val textSecondary = if (isDark) Color.argb(185, 210, 218, 240) else Color.argb(180, 62, 72, 92)
            val rgb = (style.accentArgb and 0x00FFFFFFL).toInt()
            val accent = Color.rgb(Color.red(rgb), Color.green(rgb), Color.blue(rgb))
            val pad = 15f * d

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textPrimary
                textSize = 14.5f * d
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textSecondary
                textSize = 10.5f * d
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }

            val maxTitleW = wPx - pad * 2f - 54f * d
            var shownTitle = title
            while (shownTitle.length > 3 && titlePaint.measureText(shownTitle) > maxTitleW) {
                shownTitle = shownTitle.dropLast(1)
            }
            if (shownTitle != title && shownTitle.length > 2) shownTitle = "${shownTitle.dropLast(1)}…"

            canvas.drawText(shownTitle, pad, pad + 14f * d, titlePaint)
            if (streakText.isNotEmpty()) {
                canvas.drawText("$streakText streak", pad, pad + 29f * d, badgePaint)
            }

            // Top-right 1-tap check pill
            val checkR = 14f * d
            val cx = wPx - pad - checkR
            val cy = pad + 14f * d
            val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (doneToday) accent else Color.argb(40, Color.red(rgb), Color.green(rgb), Color.blue(rgb))
            }
            canvas.drawCircle(cx, cy, checkR, circlePaint)
            if (!doneToday) {
                val strokeP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.style = Paint.Style.STROKE
                    strokeWidth = 1.6f * d
                    color = accent
                }
                canvas.drawCircle(cx, cy, checkR - 1f, strokeP)
            } else {
                val checkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    this.style = Paint.Style.STROKE
                    strokeWidth = 2.4f * d
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                }
                canvas.drawLine(cx - 5f * d, cy, cx - 1f * d, cy + 4f * d, checkPaint)
                canvas.drawLine(cx - 1f * d, cy + 4f * d, cx + 6f * d, cy - 4f * d, checkPaint)
            }

            // 16 x 7 grid
            val gridTop = pad + 38f * d
            val gridBottom = hPx - pad
            if (gridBottom > gridTop + 20f * d) {
                val gap = 3.2f * d
                val colW = (wPx - pad * 2f - gap * (WEEKS - 1)) / WEEKS
                val rowH = (gridBottom - gridTop - gap * 6f) / 7f
                val cellSize = minOf(colW, rowH).coerceAtLeast(3f)
                val gridActualW = WEEKS * cellSize + (WEEKS - 1) * gap
                val startX = pad + ((wPx - pad * 2f - gridActualW) / 2f).coerceAtLeast(0f)

                val emptyColor = when {
                    style.glassEnabled && isDark -> Color.argb(44, 255, 255, 255)
                    style.glassEnabled -> Color.argb(48, 255, 255, 255)
                    isDark -> Color.argb(255, 36, 44, 62)
                    else -> Color.argb(255, 224, 232, 242)
                }
                val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG)
                val todayStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.style = Paint.Style.STROKE
                    strokeWidth = 1.2f * d
                    color = textPrimary
                }
                val corner = (cellSize * 0.28f).coerceIn(2f, 8f)

                for (col in 0 until WEEKS) {
                    for (row in 0 until 7) {
                        val idx = col * 7 + row
                        val ratio = cells.getOrElse(idx) { 0f }
                        cellPaint.color = when {
                            ratio <= 0f -> emptyColor
                            ratio < 0.4f -> Color.argb(95, Color.red(rgb), Color.green(rgb), Color.blue(rgb))
                            ratio < 0.85f -> Color.argb(175, Color.red(rgb), Color.green(rgb), Color.blue(rgb))
                            else -> accent
                        }
                        val x = startX + col * (cellSize + gap)
                        val y = gridTop + row * (cellSize + gap)
                        val cellRect = RectF(x, y, x + cellSize, y + cellSize)
                        canvas.drawRoundRect(cellRect, corner, corner, cellPaint)
                        if (col == WEEKS - 1 && row == 6) {
                            canvas.drawRoundRect(cellRect, corner, corner, todayStrokePaint)
                        }
                    }
                }
            }

            return bitmap
        }
    }
}
