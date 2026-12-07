@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.habitflow.app.ui.theme

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import io.github.itshedimisawi.vitro.LocalGlassDarkTheme

val LocalThemeConfig = compositionLocalOf { ThemeConfig() }
val LocalHapticsEnabled = compositionLocalOf { true }
val LocalIsDarkTheme = compositionLocalOf { false }

fun shapesForRoundness(roundness: Float): Shapes {
    val r = roundness.coerceIn(0f, 1f)
    return Shapes(
        extraSmall = RoundedCornerShape((4f + 6f * r).dp),
        small = RoundedCornerShape((6f + 8f * r).dp),
        medium = RoundedCornerShape((8f + 10f * r).dp),
        large = RoundedCornerShape((10f + 14f * r).dp),
        extraLarge = RoundedCornerShape((14f + 18f * r).dp)
    )
}

private fun ColorScheme.withPureBlackAmoled(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0A0B0F),
    surfaceContainer = Color(0xFF111319),
    surfaceContainerHigh = Color(0xFF191C24),
    surfaceContainerHighest = Color(0xFF222631),
    outlineVariant = Color(0xFF20242F)
)

@Composable
private fun animateColorScheme(
    target: ColorScheme,
    motion: HabitMotion
): ColorScheme {
    val spec = motion.effectsSpec<Color>()
    val primary by animateColorAsState(target.primary, spec, label = "cs_primary")
    val onPrimary by animateColorAsState(target.onPrimary, spec, label = "cs_onPrimary")
    val primaryContainer by animateColorAsState(target.primaryContainer, spec, label = "cs_primaryContainer")
    val onPrimaryContainer by animateColorAsState(target.onPrimaryContainer, spec, label = "cs_onPrimaryContainer")
    val secondary by animateColorAsState(target.secondary, spec, label = "cs_secondary")
    val onSecondary by animateColorAsState(target.onSecondary, spec, label = "cs_onSecondary")
    val secondaryContainer by animateColorAsState(target.secondaryContainer, spec, label = "cs_secondaryContainer")
    val onSecondaryContainer by animateColorAsState(target.onSecondaryContainer, spec, label = "cs_onSecondaryContainer")
    val tertiary by animateColorAsState(target.tertiary, spec, label = "cs_tertiary")
    val onTertiary by animateColorAsState(target.onTertiary, spec, label = "cs_onTertiary")
    val tertiaryContainer by animateColorAsState(target.tertiaryContainer, spec, label = "cs_tertiaryContainer")
    val onTertiaryContainer by animateColorAsState(target.onTertiaryContainer, spec, label = "cs_onTertiaryContainer")
    val background by animateColorAsState(target.background, spec, label = "cs_background")
    val onBackground by animateColorAsState(target.onBackground, spec, label = "cs_onBackground")
    val surface by animateColorAsState(target.surface, spec, label = "cs_surface")
    val onSurface by animateColorAsState(target.onSurface, spec, label = "cs_onSurface")
    val surfaceVariant by animateColorAsState(target.surfaceVariant, spec, label = "cs_surfaceVariant")
    val onSurfaceVariant by animateColorAsState(target.onSurfaceVariant, spec, label = "cs_onSurfaceVariant")
    val surfaceContainerLowest by animateColorAsState(target.surfaceContainerLowest, spec, label = "cs_scLowest")
    val surfaceContainerLow by animateColorAsState(target.surfaceContainerLow, spec, label = "cs_scLow")
    val surfaceContainer by animateColorAsState(target.surfaceContainer, spec, label = "cs_sc")
    val surfaceContainerHigh by animateColorAsState(target.surfaceContainerHigh, spec, label = "cs_scHigh")
    val surfaceContainerHighest by animateColorAsState(target.surfaceContainerHighest, spec, label = "cs_scHighest")
    val outline by animateColorAsState(target.outline, spec, label = "cs_outline")
    val outlineVariant by animateColorAsState(target.outlineVariant, spec, label = "cs_outlineVariant")

    return target.copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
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
        surfaceContainerLowest = surfaceContainerLowest,
        surfaceContainerLow = surfaceContainerLow,
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = surfaceContainerHigh,
        surfaceContainerHighest = surfaceContainerHighest,
        outline = outline,
        outlineVariant = outlineVariant
    )
}

@Composable
fun HabitFlowTheme(
    config: ThemeConfig,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (config.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val motion = remember(config.animationLevel, config.animationSpeed, config.bounciness, config.hapticStrength) {
        HabitMotion.fromConfig(config)
    }

    val rawScheme = remember(
        config.colorSource,
        config.seedColorArgb,
        darkTheme,
        config.contrastLevel,
        config.pureBlackAmoled
    ) {
        val baseScheme = when {
            config.colorSource == ColorSource.DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                runCatching {
                    if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
                }.getOrElse {
                    if (darkTheme) HabitFlowDarkColorScheme else HabitFlowLightColorScheme
                }
            }
            config.seedColorArgb == DEFAULT_HABITFLOW_SEED_ARGB && config.contrastLevel == ContrastLevel.STANDARD -> {
                if (darkTheme) HabitFlowDarkColorScheme else HabitFlowLightColorScheme
            }
            else -> {
                HctSchemeGenerator.generateColorScheme(
                    seedColorArgb = config.seedColorArgb,
                    darkTheme = darkTheme,
                    contrastLevel = config.contrastLevel,
                    pureBlackAmoled = config.pureBlackAmoled
                )
            }
        }
        if (darkTheme && config.pureBlackAmoled) baseScheme.withPureBlackAmoled() else baseScheme
    }

    val animatedScheme = animateColorScheme(rawScheme, motion)
    val shapes = remember(config.cornerRoundness) { shapesForRoundness(config.cornerRoundness) }
    val typography = remember(config.typographyStyle) { typographyFor(config.typographyStyle) }
    val domainColors = if (darkTheme) DarkDomainColors else LightDomainColors
    val spacing = remember(config.densityMode) {
        if (config.densityMode == DensityMode.COMPACT) HabitSpacing.Compact else HabitSpacing.Comfortable
    }

    CompositionLocalProvider(
        LocalThemeConfig provides config,
        LocalHabitMotion provides motion,
        LocalDomainColors provides domainColors,
        LocalHabitSpacing provides spacing,
        LocalHapticsEnabled provides (config.hapticStrength != HapticStrength.OFF),
        LocalIsDarkTheme provides darkTheme,
        LocalGlassDarkTheme provides darkTheme
    ) {
        MaterialExpressiveTheme(
            colorScheme = animatedScheme,
            motionScheme = MotionScheme.expressive(),
            typography = typography,
            shapes = shapes,
            content = content
        )
    }
}
