package com.habitflow.app.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import androidx.annotation.DrawableRes
import com.habitflow.app.R

enum class WidgetThemeChoice(val label: String) {
    SYSTEM("System Glass"),
    DARK("Dark Glass"),
    LIGHT("Light Glass"),
    AMOLED("Pure Black")
}

data class WidgetVisualConfig(
    val glassEnabled: Boolean = true,
    val themeChoice: WidgetThemeChoice = WidgetThemeChoice.DARK,
    val opacityPercent: Int = 74,
    val cornerRadiusDp: Int = 24,
    val showBorder: Boolean = true,
    val targetHabitId: String = "",
    val accentArgb: Long = 0xFF5D7DF2L
) {
    fun resolvedAlphaByte(): Int = if (!glassEnabled) {
        255
    } else {
        ((opacityPercent.coerceIn(20, 100) / 100f) * 255f).toInt().coerceIn(50, 255)
    }
}

data class WidgetTextPalette(
    val primary: Int,
    val secondary: Int,
    val completed: Int
)

/**
 * Stores per-widget and global styling preferences (including optional Liquid Glass toggle)
 * and renders specular frosted-glass or clean solid shell bitmaps for all AppWidgets.
 */
object WidgetStylePrefs {
    private const val PREFS_NAME = "habitflow_widget_styles"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadGlobal(context: Context): WidgetVisualConfig = load(context, 0)

    fun load(context: Context, appWidgetId: Int): WidgetVisualConfig {
        val p = prefs(context)
        val hasOverride = appWidgetId > 0 && (p.contains("theme_$appWidgetId") || p.contains("glass_enabled_$appWidgetId"))
        val suffix = if (hasOverride) "_$appWidgetId" else "_global"
        val themeStr = p.getString("theme$suffix", p.getString("theme_global", WidgetThemeChoice.DARK.name))
            ?: WidgetThemeChoice.DARK.name
        val theme = runCatching { WidgetThemeChoice.valueOf(themeStr) }.getOrDefault(WidgetThemeChoice.DARK)
        val habitId = if (appWidgetId > 0) p.getString("habit_$appWidgetId", "") ?: "" else ""
        val accent = p.getLong("accent$suffix", p.getLong("accent_global", 0xFF5D7DF2L))
        return WidgetVisualConfig(
            glassEnabled = p.getBoolean("glass_enabled$suffix", p.getBoolean("glass_enabled_global", true)),
            themeChoice = theme,
            opacityPercent = p.getInt("opacity$suffix", p.getInt("opacity_global", 74)).coerceIn(20, 100),
            cornerRadiusDp = p.getInt("corner$suffix", p.getInt("corner_global", 24)).coerceIn(10, 32),
            showBorder = p.getBoolean("border$suffix", p.getBoolean("border_global", true)),
            targetHabitId = habitId,
            accentArgb = accent
        )
    }

    fun save(context: Context, appWidgetId: Int, config: WidgetVisualConfig) {
        val key = if (appWidgetId > 0) "_$appWidgetId" else "_global"
        prefs(context).edit().apply {
            putBoolean("glass_enabled$key", config.glassEnabled)
            putString("theme$key", config.themeChoice.name)
            putInt("opacity$key", config.opacityPercent.coerceIn(20, 100))
            putInt("corner$key", config.cornerRadiusDp.coerceIn(10, 32))
            putBoolean("border$key", config.showBorder)
            putLong("accent$key", config.accentArgb)
            if (appWidgetId > 0) {
                putString("habit_$appWidgetId", config.targetHabitId)
            }
            apply()
        }
    }

    fun isDarkResolved(context: Context, choice: WidgetThemeChoice): Boolean = when (choice) {
        WidgetThemeChoice.DARK, WidgetThemeChoice.AMOLED -> true
        WidgetThemeChoice.LIGHT -> false
        WidgetThemeChoice.SYSTEM -> (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
    }

    fun resolveTextPalette(context: Context, config: WidgetVisualConfig): WidgetTextPalette {
        val isDark = isDarkResolved(context, config.themeChoice)
        return if (isDark) {
            WidgetTextPalette(
                primary = Color.WHITE,
                secondary = Color.argb(196, 212, 222, 245),
                completed = Color.argb(148, 180, 194, 220)
            )
        } else {
            WidgetTextPalette(
                primary = Color.rgb(17, 24, 39),
                secondary = Color.argb(190, 58, 70, 94),
                completed = Color.argb(145, 75, 85, 104)
            )
        }
    }

    @DrawableRes
    fun tileDrawableRes(context: Context, config: WidgetVisualConfig): Int {
        val isDark = isDarkResolved(context, config.themeChoice)
        return when {
            config.glassEnabled && isDark -> R.drawable.bg_widget_tile_glass_dark
            config.glassEnabled -> R.drawable.bg_widget_tile_glass_light
            isDark -> R.drawable.bg_widget_tile_solid_dark
            else -> R.drawable.bg_widget_tile_solid_light
        }
    }

    fun renderShellForWidget(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        config: WidgetVisualConfig,
        defaultWidthDp: Int = 260,
        defaultHeightDp: Int = 140
    ): Bitmap {
        val opts = manager.getAppWidgetOptions(appWidgetId)
        val density = context.resources.displayMetrics.density
        val wDp = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, defaultWidthDp).coerceAtLeast(160)
        val hDp = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, defaultHeightDp).coerceAtLeast(100)
        val wPx = (wDp * density).toInt().coerceIn(320, 1080)
        val hPx = (hDp * density).toInt().coerceIn(180, 960)
        return renderGlassShellBitmap(context, config, wPx, hPx)
    }

    fun renderGlassShellBitmap(
        context: Context,
        config: WidgetVisualConfig,
        widthPx: Int,
        heightPx: Int
    ): Bitmap {
        val w = widthPx.coerceIn(120, 1200)
        val h = heightPx.coerceIn(80, 1200)
        val density = context.resources.displayMetrics.density
        val radiusPx = config.cornerRadiusDp * density
        val isDark = isDarkResolved(context, config.themeChoice)
        val alphaInt = config.resolvedAlphaByte()
        val accentRgb = (config.accentArgb and 0x00FFFFFFL).toInt()

        val baseColor = when (config.themeChoice) {
            WidgetThemeChoice.AMOLED -> Color.argb(alphaInt, 0, 0, 0)
            WidgetThemeChoice.LIGHT -> Color.argb(alphaInt, 246, 248, 253)
            WidgetThemeChoice.DARK -> Color.argb(alphaInt, 18, 23, 36)
            WidgetThemeChoice.SYSTEM -> if (isDark) Color.argb(alphaInt, 18, 23, 36) else Color.argb(alphaInt, 246, 248, 253)
        }
        val secondColor = when (config.themeChoice) {
            WidgetThemeChoice.AMOLED -> Color.argb(alphaInt, 8, 10, 16)
            WidgetThemeChoice.LIGHT -> Color.argb(
                if (config.glassEnabled) (alphaInt * 0.88f).toInt() else alphaInt,
                232, 239, 252
            )
            else -> if (isDark) {
                Color.argb(if (config.glassEnabled) (alphaInt * 0.88f).toInt() else alphaInt, 29, 37, 58)
            } else {
                Color.argb(if (config.glassEnabled) (alphaInt * 0.88f).toInt() else alphaInt, 232, 239, 252)
            }
        }

        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val rect = RectF(1.5f, 1.5f, w - 1.5f, h - 1.5f)

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), baseColor, secondColor, Shader.TileMode.CLAMP)
        }
        canvas.drawRoundRect(rect, radiusPx, radiusPx, fillPaint)

        if (config.glassEnabled) {
            // 1. Subtle chromatic accent catch near upper-left corner
            val accentTint = Color.argb(
                if (isDark) 42 else 28,
                Color.red(accentRgb),
                Color.green(accentRgb),
                Color.blue(accentRgb)
            )
            val tintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(0f, 0f, w * 0.65f, h * 0.65f, accentTint, Color.TRANSPARENT, Shader.TileMode.CLAMP)
            }
            canvas.drawRoundRect(rect, radiusPx, radiusPx, tintPaint)

            // 2. Top-edge specular Liquid Glass sheen fade
            val topHighlight = Color.argb(if (isDark) 28 else 108, 255, 255, 255)
            val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(0f, 0f, 0f, h * 0.38f, topHighlight, Color.TRANSPARENT, Shader.TileMode.CLAMP)
            }
            canvas.drawRoundRect(rect, radiusPx, radiusPx, sheenPaint)

            if (config.showBorder) {
                val rimStart = Color.argb(if (isDark) 118 else 224, 255, 255, 255)
                val rimMid = Color.argb(82, Color.red(accentRgb), Color.green(accentRgb), Color.blue(accentRgb))
                val rimEnd = Color.argb(if (isDark) 42 else 128, 255, 255, 255)
                val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 1.35f * density
                    shader = LinearGradient(
                        0f, 0f, w.toFloat(), h.toFloat(),
                        intArrayOf(rimStart, rimMid, rimEnd),
                        floatArrayOf(0f, 0.48f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRoundRect(rect, radiusPx, radiusPx, strokePaint)
            }
        } else if (config.showBorder) {
            // Crisp non-glass solid card border
            val solidStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.dpStroke(density)
                color = if (isDark) Color.argb(46, 255, 255, 255) else Color.argb(32, 15, 23, 42)
            }
            canvas.drawRoundRect(rect, radiusPx, radiusPx, solidStroke)
        }

        return bitmap
    }

    private fun Int.dpStroke(density: Float): Float = this * density
}
