package com.habitflow.app.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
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
 * Liquid Glass Stats Dashboard home-screen widget displaying Today's completion %,
 * top active streak, best streak, perfect days, and 7-day consistency bars.
 */
class StatsWidgetProvider : AppWidgetProvider() {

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

    companion object {
        private val workerScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        suspend fun refreshAll(context: Context) {
            val appCtx = context.applicationContext
            val manager = AppWidgetManager.getInstance(appCtx)
            val ids = manager.getAppWidgetIds(ComponentName(appCtx, StatsWidgetProvider::class.java))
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
            val since = StreakCalculator.dateStringDaysAgo(370)
            val compsByHabit = dao.getCompletionsSinceOnce(since)
                .groupBy { it.habitId }
                .mapValues { (_, list) -> list.associateBy { it.dateString } }

            val metrics = habits.map { h ->
                h to HabitScheduleEngine.calculateHabitMetrics(
                    habit = h,
                    completions = compsByHabit[h.id].orEmpty(),
                    todayDateString = today,
                    weekStartIso = weekStart,
                    secondChancesEnabled = secondChances
                )
            }
            val doneToday = metrics.count { it.second.isDoneOnToday }
            val totalHabits = metrics.size
            val topStreak = metrics.maxOfOrNull { it.second.streak.currentStreak } ?: 0
            val bestStreak = metrics.maxOfOrNull { it.second.streak.bestStreak } ?: 0
            val perfectSummary = HabitScheduleEngine.calculatePerfectDays(habits, compsByHabit, today)

            val last7 = StreakCalculator.lastSevenDays(today)
            val weekBars = last7.map { (dateStr, _) ->
                if (habits.isEmpty()) 0f
                else {
                    val c = metrics.count { (h, _) ->
                        val map = compsByHabit[h.id].orEmpty()
                        val anchor = HabitScheduleEngine.anchorDateString(h, map)
                        HabitScheduleEngine.isCompletedOn(h, map, dateStr, anchor, today)
                    }
                    (c.toFloat() / habits.size).coerceIn(0f, 1f)
                }
            }

            val openIntent = WidgetSyncHelper.openTabPendingIntent(context, Routes.HOME, 4301)

            for (appWidgetId in appWidgetIds) {
                val style = WidgetStylePrefs.load(context, appWidgetId)
                val opts = manager.getAppWidgetOptions(appWidgetId)
                val density = context.resources.displayMetrics.density
                val wDp = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 260).coerceAtLeast(180)
                val hDp = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 130).coerceAtLeast(110)
                val wPx = (wDp * density).toInt().coerceIn(320, 1080)
                val hPx = (hDp * density).toInt().coerceIn(180, 720)

                val bmp = drawStatsBitmap(
                    context = context,
                    style = style,
                    wPx = wPx,
                    hPx = hPx,
                    doneToday = doneToday,
                    totalHabits = totalHabits,
                    topStreak = topStreak,
                    bestStreak = bestStreak,
                    perfectDays = perfectSummary.perfectDaysTotal,
                    weekBars = weekBars
                )
                val views = RemoteViews(context.packageName, R.layout.widget_canvas_card).apply {
                    setImageViewBitmap(R.id.widget_canvas_image, bmp)
                    setOnClickPendingIntent(R.id.widget_canvas_root, openIntent)
                }
                manager.updateAppWidget(appWidgetId, views)
            }
        }

        private fun drawStatsBitmap(
            context: Context,
            style: WidgetVisualConfig,
            wPx: Int,
            hPx: Int,
            doneToday: Int,
            totalHabits: Int,
            topStreak: Int,
            bestStreak: Int,
            perfectDays: Int,
            weekBars: List<Float>
        ): Bitmap {
            val bitmap = WidgetStylePrefs.renderGlassShellBitmap(context, style, wPx, hPx)
            val canvas = Canvas(bitmap)
            val d = wPx.toFloat() / 280f
            val isDark = WidgetStylePrefs.isDarkResolved(context, style.themeChoice)
            val textPrimary = if (isDark) Color.WHITE else Color.rgb(18, 22, 34)
            val textSecondary = if (isDark) Color.argb(185, 210, 218, 240) else Color.argb(180, 62, 72, 92)
            val accentRgb = (style.accentArgb and 0x00FFFFFFL).toInt()
            val accentColor = Color.rgb(Color.red(accentRgb), Color.green(accentRgb), Color.blue(accentRgb))
            val pad = 16f * d

            val pct = if (totalHabits > 0) ((doneToday * 100f) / totalHabits).toInt().coerceIn(0, 100) else 0

            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textSecondary
                textSize = 11f * d
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(46, Color.red(accentRgb), Color.green(accentRgb), Color.blue(accentRgb))
            }
            val accentTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentColor
                textSize = 11.5f * d
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }

            // Top row: Eyebrow + Done/Total badge
            canvas.drawText("HABITFLOW STATS", pad, pad + 12f * d, labelPaint)

            val pillText = "$doneToday / $totalHabits today"
            val pillW = accentTextPaint.measureText(pillText) + 18f * d
            val pillRect = RectF(wPx - pad - pillW, pad - 2f * d, wPx - pad, pad + 20f * d)
            canvas.drawRoundRect(pillRect, 11f * d, 11f * d, pillPaint)
            canvas.drawText(pillText, pillRect.left + 9f * d, pillRect.top + 14.5f * d, accentTextPaint)

            // Radial completion ring on the left side
            val ringCenterX = pad + 31f * d
            val ringCenterY = pad + 39f * d
            val ringR = 22f * d
            val ringStroke = 5.2f * d
            val ringRect = RectF(
                ringCenterX - ringR,
                ringCenterY - ringR,
                ringCenterX + ringR,
                ringCenterY + ringR
            )
            val ringTrackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.STROKE
                strokeWidth = ringStroke
                color = if (isDark) Color.argb(46, 255, 255, 255) else Color.argb(36, 20, 28, 44)
            }
            canvas.drawArc(ringRect, 0f, 360f, false, ringTrackPaint)
            val sweepDeg = 360f * (pct / 100f).coerceIn(0f, 1f)
            if (sweepDeg > 1f) {
                val ringArcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.style = Paint.Style.STROKE
                    strokeWidth = ringStroke
                    strokeCap = Paint.Cap.ROUND
                    color = accentColor
                }
                canvas.drawArc(ringRect, -90f, sweepDeg, false, ringArcPaint)
                if (pct in 5..99) {
                    val tipRad = Math.toRadians((-90f + sweepDeg).toDouble())
                    val dotP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
                    canvas.drawCircle(
                        ringCenterX + (ringR * kotlin.math.cos(tipRad)).toFloat(),
                        ringCenterY + (ringR * kotlin.math.sin(tipRad)).toFloat(),
                        ringStroke * 0.28f,
                        dotP
                    )
                }
            }
            val pctInRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textPrimary
                textSize = 12.5f * d
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val fm = pctInRingPaint.fontMetrics
            canvas.drawText(
                "$pct%",
                ringCenterX,
                ringCenterY - (fm.ascent + fm.descent) / 2f,
                pctInRingPaint
            )

            // Metrics row: Streak | Best | Perfect
            val statPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textPrimary
                textSize = 14f * d
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textSecondary
                textSize = 9.5f * d
            }
            val statCols = listOf(
                Triple("${topStreak}d", "STREAK", Color.rgb(255, 138, 76)),
                Triple("${bestStreak}d", "BEST", Color.rgb(245, 185, 66)),
                Triple("$perfectDays", "PERFECT", Color.rgb(74, 212, 147))
            )
            val metricStartX = pad + 82f * d
            val colSpan = (wPx - pad - metricStartX) / 3f
            statCols.forEachIndexed { idx, (value, lbl, dotColor) ->
                val x = metricStartX + idx * colSpan
                val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = dotColor }
                canvas.drawCircle(x + 4f * d, pad + 32f * d, 3.2f * d, dotPaint)
                canvas.drawText(value, x + 11f * d, pad + 36f * d, statPaint)
                canvas.drawText(lbl, x, pad + 49f * d, subPaint)
            }

            // Bottom 7-day consistency bar strip
            val stripTop = hPx - pad - 24f * d
            val stripBottom = hPx - pad
            if (stripTop > pad + 56f * d) {
                val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (isDark) Color.argb(38, 255, 255, 255) else Color.argb(28, 20, 28, 44)
                }
                val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
                val barGap = 6f * d
                val barW = (wPx - pad * 2f - barGap * 6f) / 7f
                weekBars.forEachIndexed { idx, ratio ->
                    val left = pad + idx * (barW + barGap)
                    val trackRect = RectF(left, stripTop, left + barW, stripBottom)
                    canvas.drawRoundRect(trackRect, 4f * d, 4f * d, trackPaint)
                    if (ratio > 0.01f) {
                        val barH = (stripBottom - stripTop) * ratio.coerceAtLeast(0.18f)
                        val fillRect = RectF(left, stripBottom - barH, left + barW, stripBottom)
                        canvas.drawRoundRect(fillRect, 4f * d, 4f * d, fillPaint)
                    }
                }
            }

            return bitmap
        }
    }
}
