package com.habitflow.app.ui.theme

import android.annotation.SuppressLint
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import com.google.android.material.color.MaterialColors
import com.google.android.material.color.utilities.Hct
import com.google.android.material.color.utilities.SchemeTonalSpot
import kotlin.math.max
import kotlin.math.min

/**
 * Generates an authentic Material 3 tonal ColorScheme from ANY seed ARGB color using
 * Material Color Utilities' HCT (Hue-Chroma-Tone) engine (`SchemeTonalSpot`), with full
 * support for Standard / Medium / High contrast and Pure-Black AMOLED dark mode.
 */
@SuppressLint("RestrictedApi")
object HctSchemeGenerator {

    fun generateColorScheme(
        seedColorArgb: Long,
        darkTheme: Boolean,
        contrastLevel: ContrastLevel,
        pureBlackAmoled: Boolean
    ): ColorScheme {
        val contrastDouble = when (contrastLevel) {
            ContrastLevel.STANDARD -> 0.0
            ContrastLevel.MEDIUM -> 0.5
            ContrastLevel.HIGH -> 1.0
        }

        val scheme = SchemeTonalSpot(
            Hct.fromInt(seedColorArgb.toInt()),
            darkTheme,
            contrastDouble
        )

        val primary = Color(scheme.primary)
        val onPrimary = Color(scheme.onPrimary)
        val primaryContainer = Color(scheme.primaryContainer)
        val onPrimaryContainer = Color(scheme.onPrimaryContainer)
        val inversePrimary = Color(scheme.inversePrimary)

        val secondary = Color(scheme.secondary)
        val onSecondary = Color(scheme.onSecondary)
        val secondaryContainer = Color(scheme.secondaryContainer)
        val onSecondaryContainer = Color(scheme.onSecondaryContainer)

        val tertiary = Color(scheme.tertiary)
        val onTertiary = Color(scheme.onTertiary)
        val tertiaryContainer = Color(scheme.tertiaryContainer)
        val onTertiaryContainer = Color(scheme.onTertiaryContainer)

        val error = Color(scheme.error)
        val onError = Color(scheme.onError)
        val errorContainer = Color(scheme.errorContainer)
        val onErrorContainer = Color(scheme.onErrorContainer)

        val background = if (darkTheme && pureBlackAmoled) Color.Black else Color(scheme.background)
        val onBackground = Color(scheme.onBackground)
        val surface = if (darkTheme && pureBlackAmoled) Color.Black else Color(scheme.surface)
        val onSurface = Color(scheme.onSurface)
        val surfaceVariant = Color(scheme.surfaceVariant)
        val onSurfaceVariant = Color(scheme.onSurfaceVariant)
        val outline = Color(scheme.outline)
        val outlineVariant = Color(scheme.outlineVariant)
        val scrim = Color(scheme.scrim)
        val inverseSurface = Color(scheme.inverseSurface)
        val inverseOnSurface = Color(scheme.inverseOnSurface)

        val surfaceContainerLowest = if (darkTheme && pureBlackAmoled) Color.Black else Color(scheme.surfaceContainerLowest)
        val surfaceContainerLow = if (darkTheme && pureBlackAmoled) Color(0xFF0A0A0D) else Color(scheme.surfaceContainerLow)
        val surfaceContainer = if (darkTheme && pureBlackAmoled) Color(0xFF121216) else Color(scheme.surfaceContainer)
        val surfaceContainerHigh = if (darkTheme && pureBlackAmoled) Color(0xFF1A1A20) else Color(scheme.surfaceContainerHigh)
        val surfaceContainerHighest = if (darkTheme && pureBlackAmoled) Color(0xFF24242C) else Color(scheme.surfaceContainerHighest)

        return if (darkTheme) {
            darkColorScheme(
                primary = primary,
                onPrimary = onPrimary,
                primaryContainer = primaryContainer,
                onPrimaryContainer = onPrimaryContainer,
                inversePrimary = inversePrimary,
                secondary = secondary,
                onSecondary = onSecondary,
                secondaryContainer = secondaryContainer,
                onSecondaryContainer = onSecondaryContainer,
                tertiary = tertiary,
                onTertiary = onTertiary,
                tertiaryContainer = tertiaryContainer,
                onTertiaryContainer = onTertiaryContainer,
                background = background,
                onBackground = onBackground,
                surface = surface,
                onSurface = onSurface,
                surfaceVariant = surfaceVariant,
                onSurfaceVariant = onSurfaceVariant,
                outline = outline,
                outlineVariant = outlineVariant,
                scrim = scrim,
                inverseSurface = inverseSurface,
                inverseOnSurface = inverseOnSurface,
                error = error,
                onError = onError,
                errorContainer = errorContainer,
                onErrorContainer = onErrorContainer,
                surfaceContainerLowest = surfaceContainerLowest,
                surfaceContainerLow = surfaceContainerLow,
                surfaceContainer = surfaceContainer,
                surfaceContainerHigh = surfaceContainerHigh,
                surfaceContainerHighest = surfaceContainerHighest
            )
        } else {
            lightColorScheme(
                primary = primary,
                onPrimary = onPrimary,
                primaryContainer = primaryContainer,
                onPrimaryContainer = onPrimaryContainer,
                inversePrimary = inversePrimary,
                secondary = secondary,
                onSecondary = onSecondary,
                secondaryContainer = secondaryContainer,
                onSecondaryContainer = onSecondaryContainer,
                tertiary = tertiary,
                onTertiary = onTertiary,
                tertiaryContainer = tertiaryContainer,
                onTertiaryContainer = onTertiaryContainer,
                background = background,
                onBackground = onBackground,
                surface = surface,
                onSurface = onSurface,
                surfaceVariant = surfaceVariant,
                onSurfaceVariant = onSurfaceVariant,
                outline = outline,
                outlineVariant = outlineVariant,
                scrim = scrim,
                inverseSurface = inverseSurface,
                inverseOnSurface = inverseOnSurface,
                error = error,
                onError = onError,
                errorContainer = errorContainer,
                onErrorContainer = onErrorContainer,
                surfaceContainerLowest = surfaceContainerLowest,
                surfaceContainerLow = surfaceContainerLow,
                surfaceContainer = surfaceContainer,
                surfaceContainerHigh = surfaceContainerHigh,
                surfaceContainerHighest = surfaceContainerHighest
            )
        }
    }

    /**
     * Harmonizes a habit or domain accent color toward the active theme primary using HCT.
     */
    fun harmonize(accent: Color, themePrimary: Color): Color {
        return Color(MaterialColors.harmonize(accent.toArgb(), themePrimary.toArgb()))
    }

    /**
     * Computes WCAG 2.1 contrast ratio between two opaque colors.
     */
    fun contrastRatio(foreground: Color, background: Color): Float {
        val l1 = foreground.luminance()
        val l2 = background.luminance()
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    /**
     * Converts HSL (H: 0..360, S: 0..1, L: 0..1) into an opaque ARGB Long.
     */
    fun hslToArgb(h: Float, s: Float, l: Float): Long {
        val color = Color.hsl(
            hue = ((h % 360f) + 360f) % 360f,
            saturation = s.coerceIn(0f, 1f),
            lightness = l.coerceIn(0.08f, 0.92f)
        )
        return (color.toArgb().toLong() and 0xFFFFFFFFL)
    }

    /**
     * Extracts HSL triple (H: 0..360, S: 0..1, L: 0..1) from an ARGB Long.
     */
    fun argbToHsl(argb: Long): Triple<Float, Float, Float> {
        val c = Color(argb)
        val r = c.red
        val g = c.green
        val b = c.blue
        val maxC = maxOf(r, g, b)
        val minC = minOf(r, g, b)
        val l = (maxC + minC) / 2f
        val d = maxC - minC
        if (d < 0.0001f) return Triple(0f, 0f, l)
        val s = if (l > 0.5f) d / (2f - maxC - minC) else d / (maxC + minC)
        val h = when (maxC) {
            r -> ((g - b) / d + (if (g < b) 6f else 0f)) * 60f
            g -> ((b - r) / d + 2f) * 60f
            else -> ((r - g) / d + 4f) * 60f
        }
        return Triple(h.coerceIn(0f, 360f), s.coerceIn(0f, 1f), l.coerceIn(0f, 1f))
    }

    fun argbToHex(argb: Long): String = String.format("#%06X", argb.toInt() and 0xFFFFFF)

    fun parseHexToArgb(hex: String): Long? {
        val clean = hex.trim().removePrefix("#")
        if (clean.length != 6) return null
        val rgb = clean.toLongOrNull(16) ?: return null
        return 0xFF000000L or rgb
    }
}

/**
 * Memoizes HCT color harmonization against the active theme primary so Compose
 * avoids recomputing MaterialColors.harmonize on every recomposition frame.
 */
@androidx.compose.runtime.Composable
fun rememberHarmonizedColor(
    accent: Color,
    themePrimary: Color = androidx.compose.material3.MaterialTheme.colorScheme.primary
): Color {
    return androidx.compose.runtime.remember(accent, themePrimary) {
        HctSchemeGenerator.harmonize(accent, themePrimary)
    }
}

