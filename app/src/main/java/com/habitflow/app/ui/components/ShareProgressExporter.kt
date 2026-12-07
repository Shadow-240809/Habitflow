package com.habitflow.app.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.habitflow.app.BuildConfig
import com.habitflow.app.data.PerfectDaySummary
import com.habitflow.app.data.StreakCalculator
import com.habitflow.app.data.db.HabitKind
import com.habitflow.app.ui.HabitWithStats
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

/**
 * Generates crisp offscreen PNG share cards styled to match HabitFlow's Cosmic Glass aesthetic
 * and shares them through Android's system share sheet via FileProvider.
 */
object ShareProgressExporter {

    private const val CARD_W = 1080
    private const val CARD_H = 1350

    fun shareHabitCard(
        context: Context,
        item: HabitWithStats,
        todayDateString: String
    ) {
        val bitmap = renderHabitBitmap(item, todayDateString)
        shareBitmap(
            context = context,
            bitmap = bitmap,
            filePrefix = "habitflow_habit",
            chooserTitle = "Share ${item.habit.title} Progress"
        )
    }

    fun shareOverviewCard(
        context: Context,
        habits: List<HabitWithStats>,
        perfectDays: PerfectDaySummary,
        todayDateString: String
    ) {
        val bitmap = renderOverviewBitmap(habits, perfectDays, todayDateString)
        shareBitmap(
            context = context,
            bitmap = bitmap,
            filePrefix = "habitflow_overview",
            chooserTitle = "Share HabitFlow Overview"
        )
    }

    private fun shareBitmap(
        context: Context,
        bitmap: Bitmap,
        filePrefix: String,
        chooserTitle: String
    ) {
        val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
        // Clean up older temporary share PNGs so cache stays compact
        dir.listFiles()?.filter { System.currentTimeMillis() - it.lastModified() > 86_400_000L }
            ?.forEach { it.delete() }

        val outFile = File(dir, "${filePrefix}_${System.currentTimeMillis()}.png")
        FileOutputStream(outFile).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, stream)
        }
        bitmap.recycle()

        val uri = FileProvider.getUriForFile(
            context,
            "${BuildConfig.APPLICATION_ID}.fileprovider",
            outFile
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "Tracked on HabitFlow — Consistency, rhythm, and daily flow.")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, chooserTitle))
    }

    private fun renderHabitBitmap(item: HabitWithStats, todayDateString: String): Bitmap {
        val accent = item.habit.colorArgb.toInt()
        val bitmap = Bitmap.createBitmap(CARD_W, CARD_H, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawCosmicShell(canvas, accent)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(175, 220, 226, 240)
            textSize = 32f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 66f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(185, 210, 220, 238)
            textSize = 34f
        }

        canvas.drawText("HABITFLOW PROGRESS • $todayDateString", 110f, 165f, labelPaint)
        canvas.drawText(item.habit.title.take(26), 110f, 250f, titlePaint)
        val kindSub = when (item.habit.parsedKind) {
            HabitKind.AVOID -> "Clean Streak • ${item.detailed.cleanDays} clean days"
            HabitKind.QUANTITATIVE -> "Target ${formatNum(item.habit.perDayTarget)} ${item.habit.unitLabel}".trim()
            HabitKind.POSITIVE -> if (item.streak.isWeeklyMode) "${item.streak.weeklyTarget}x / week cadence" else "Daily commitment"
        }
        canvas.drawText(kindSub, 110f, 305f, subtitlePaint)

        // Three glass stat tiles
        drawStatBox(
            canvas, RectF(108f, 370f, 386f, 550f),
            value = "${item.streak.currentStreak}${item.streak.unitLabel}",
            label = "ACTIVE STREAK",
            accent = accent
        )
        drawStatBox(
            canvas, RectF(406f, 370f, 684f, 550f),
            value = "${item.detailed.strengthPct}%",
            label = "STRENGTH",
            accent = accent
        )
        drawStatBox(
            canvas, RectF(704f, 370f, 972f, 550f),
            value = "${item.streak.bestStreak}${item.streak.unitLabel}",
            label = "BEST RUN",
            accent = accent
        )

        // 16-week activity heatmap
        canvas.drawText("16-WEEK CONSISTENCY", 110f, 645f, labelPaint)
        val todayEpoch = StreakCalculator.toEpochDay(todayDateString) ?: 0L
        val weeks = 16
        val rows = 7
        val cell = 42f
        val gap = 12f
        val gridLeft = 110f
        val gridTop = 685f

        val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        for (w in 0 until weeks) {
            for (r in 0 until rows) {
                val daysBack = (weeks - 1 - w) * 7 + (rows - 1 - r)
                val epoch = todayEpoch - daysBack
                val dStr = StreakCalculator.epochDayToDateString(epoch)
                val done = dStr in item.completedDates
                val saved = dStr in item.detailed.savedDates
                cellPaint.color = when {
                    done -> accent
                    saved -> Color.argb(180, 245, 196, 81)
                    else -> Color.argb(38, 255, 255, 255)
                }
                val x = gridLeft + w * (cell + gap)
                val y = gridTop + r * (cell + gap)
                canvas.drawRoundRect(RectF(x, y, x + cell, y + cell), 10f, 10f, cellPaint)
            }
        }

        drawFooter(canvas, "${item.detailed.totalCompletions} total check-ins recorded")
        return bitmap
    }

    private fun renderOverviewBitmap(
        habits: List<HabitWithStats>,
        perfectDays: PerfectDaySummary,
        todayDateString: String
    ): Bitmap {
        val accent = habits.firstOrNull()?.habit?.colorArgb?.toInt() ?: 0xFF3B82F6.toInt()
        val bitmap = Bitmap.createBitmap(CARD_W, CARD_H, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawCosmicShell(canvas, accent)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(175, 220, 226, 240)
            textSize = 32f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 66f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val doneToday = habits.count { it.isDoneToday }
        val pctToday = if (habits.isEmpty()) 0 else ((doneToday * 100f) / habits.size).toInt()
        val avgStrength = if (habits.isEmpty()) 0 else habits.sumOf { it.detailed.strengthPct } / habits.size

        canvas.drawText("HABITFLOW SNAPSHOT • $todayDateString", 110f, 165f, labelPaint)
        canvas.drawText("Consistency Overview", 110f, 250f, titlePaint)

        drawStatBox(
            canvas, RectF(108f, 320f, 386f, 500f),
            value = "$pctToday%",
            label = "TODAY ($doneToday/${habits.size})",
            accent = accent
        )
        drawStatBox(
            canvas, RectF(406f, 320f, 684f, 500f),
            value = "${perfectDays.perfectDaysTotal}",
            label = "PERFECT DAYS",
            accent = accent
        )
        drawStatBox(
            canvas, RectF(704f, 320f, 972f, 500f),
            value = "$avgStrength%",
            label = "AVG STRENGTH",
            accent = accent
        )

        canvas.drawText("90-DAY ACTIVITY INTENSITY", 110f, 595f, labelPaint)
        val todayEpoch = StreakCalculator.toEpochDay(todayDateString) ?: 0L
        val weeks = 15
        val rows = 6
        val cell = 44f
        val gap = 14f
        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        for (w in 0 until weeks) {
            for (r in 0 until rows) {
                val daysBack = (weeks - 1 - w) * rows + (rows - 1 - r)
                val d = StreakCalculator.epochDayToDateString(todayEpoch - daysBack)
                val ratio = if (habits.isEmpty()) 0f else habits.count { d in it.completedDates }.toFloat() / habits.size
                gridPaint.color = when {
                    ratio <= 0f -> Color.argb(34, 255, 255, 255)
                    ratio < 0.35f -> Color.argb(95, Color.red(accent), Color.green(accent), Color.blue(accent))
                    ratio < 0.7f -> Color.argb(175, Color.red(accent), Color.green(accent), Color.blue(accent))
                    else -> accent
                }
                val x = 110f + w * (cell + gap)
                val y = 635f + r * (cell + gap)
                canvas.drawRoundRect(RectF(x, y, x + cell, y + cell), 12f, 12f, gridPaint)
            }
        }

        drawFooter(canvas, "Best Perfect Streak: ${perfectDays.bestPerfectStreak}d • Offline & Private")
        return bitmap
    }

    private fun drawCosmicShell(canvas: Canvas, accent: Int) {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, CARD_W.toFloat(), CARD_H.toFloat(),
                intArrayOf(0xFF0A0F1F.toInt(), 0xFF10192D.toInt(), 0xFF080C17.toInt()),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, CARD_W.toFloat(), CARD_H.toFloat(), bgPaint)

        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(55, Color.red(accent), Color.green(accent), Color.blue(accent))
        }
        canvas.drawCircle(240f, 220f, 340f, glowPaint)

        val cardRect = RectF(64f, 64f, CARD_W - 64f, CARD_H - 64f)
        val glassFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(145, 18, 25, 42)
        }
        val glassBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = Color.argb(72, 255, 255, 255)
        }
        canvas.drawRoundRect(cardRect, 54f, 54f, glassFill)
        canvas.drawRoundRect(cardRect, 54f, 54f, glassBorder)
    }

    private fun drawStatBox(
        canvas: Canvas,
        rect: RectF,
        value: String,
        label: String,
        accent: Int
    ) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(36, 255, 255, 255) }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = Color.argb(65, Color.red(accent), Color.green(accent), Color.blue(accent))
        }
        canvas.drawRoundRect(rect, 30f, 30f, fill)
        canvas.drawRoundRect(rect, 30f, 30f, stroke)

        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 56f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val lblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(180, 210, 220, 236)
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val cx = rect.centerX()
        canvas.drawText(value, cx, rect.centerY() - 2f, valPaint)
        canvas.drawText(label, cx, rect.centerY() + 44f, lblPaint)
    }

    private fun drawFooter(canvas: Canvas, summaryText: String) {
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(195, 200, 212, 232)
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(summaryText, 110f, CARD_H - 125f, footerPaint)
    }

    private fun formatNum(v: Double): String {
        return if (v % 1.0 == 0.0) v.toInt().toString()
        else String.format(Locale.US, "%.1f", v)
    }
}
