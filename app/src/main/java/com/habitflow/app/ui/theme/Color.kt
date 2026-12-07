package com.habitflow.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Semantic domain colors for HabitFlow 3.0 features that adapt cleanly to Light & Dark modes.
 */
@Immutable
data class DomainColors(
    val hydration: Color,
    val hydrationContainer: Color,
    val onHydrationContainer: Color,
    val focus: Color,
    val focusContainer: Color,
    val onFocusContainer: Color,
    val streakFire: Color,
    val streakFireContainer: Color,
    val onStreakFireContainer: Color,
    val success: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val subtleBorder: Color
) {
    val waterAccent: Color get() = hydration
}

val LightDomainColors = DomainColors(
    hydration = Color(0xFF1F6E9C),
    hydrationContainer = Color(0xFFDCEFF9),
    onHydrationContainer = Color(0xFF0B2F45),
    focus = Color(0xFF6B4EC4),
    focusContainer = Color(0xFFECE6FF),
    onFocusContainer = Color(0xFF23115A),
    streakFire = Color(0xFFAD5A1C),
    streakFireContainer = Color(0xFFFCE9DA),
    onStreakFireContainer = Color(0xFF431E04),
    success = Color(0xFF1E7B56),
    successContainer = Color(0xFFD8F3E6),
    onSuccessContainer = Color(0xFF0A3322),
    warning = Color(0xFFA66316),
    warningContainer = Color(0xFFFDF0D5),
    onWarningContainer = Color(0xFF3E2202),
    subtleBorder = Color(0xFFE4E2DC)
)

val DarkDomainColors = DomainColors(
    hydration = Color(0xFF7CC8F2),
    hydrationContainer = Color(0xFF163A50),
    onHydrationContainer = Color(0xFFDCEFF9),
    focus = Color(0xFFCBB8FF),
    focusContainer = Color(0xFF342466),
    onFocusContainer = Color(0xFFECE6FF),
    streakFire = Color(0xFFF3B282),
    streakFireContainer = Color(0xFF4C2810),
    onStreakFireContainer = Color(0xFFFCE9DA),
    success = Color(0xFF6ED5A8),
    successContainer = Color(0xFF143C2C),
    onSuccessContainer = Color(0xFFD8F3E6),
    warning = Color(0xFFF4C172),
    warningContainer = Color(0xFF47300E),
    onWarningContainer = Color(0xFFFDF0D5),
    subtleBorder = Color(0xFF272D3B)
)

val LocalDomainColors = compositionLocalOf { LightDomainColors }

// =========================================================================
// HABITFLOW 3.0 FLAGSHIP SEMANTIC PALETTES (LIGHT & DARK)
// Warm Editorial Off-White + Deep Indigo Light / Deep Charcoal + Soft Indigo Dark
// =========================================================================

val HabitFlowLightColorScheme = lightColorScheme(
    primary = Color(0xFF3B4CCA),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE3E7FF),
    onPrimaryContainer = Color(0xFF101C66),
    inversePrimary = Color(0xFFB3C0FF),
    secondary = Color(0xFF665E8A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEAE6FA),
    onSecondaryContainer = Color(0xFF201A3C),
    tertiary = Color(0xFF6D4CC9),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFEDE6FF),
    onTertiaryContainer = Color(0xFF240F61),
    error = Color(0xFFB83A3A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFCE3E3),
    onErrorContainer = Color(0xFF4A0D0D),
    background = Color(0xFFFAF9F6),
    onBackground = Color(0xFF181A20),
    surface = Color(0xFFFAF9F6),
    onSurface = Color(0xFF181A20),
    surfaceVariant = Color(0xFFEBEAE4),
    onSurfaceVariant = Color(0xFF535763),
    outline = Color(0xFF8A8E99),
    outlineVariant = Color(0xFFE2E0D9),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFF222530),
    inverseOnSurface = Color(0xFFF4F3EE),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFF4F3EE),
    surfaceContainerHigh = Color(0xFFECEBE5),
    surfaceContainerHighest = Color(0xFFE4E3DC)
)

val HabitFlowDarkColorScheme = darkColorScheme(
    primary = Color(0xFFA9B8FF),
    onPrimary = Color(0xFF14216B),
    primaryContainer = Color(0xFF28388C),
    onPrimaryContainer = Color(0xFFE3E7FF),
    inversePrimary = Color(0xFF3B4CCA),
    secondary = Color(0xFFC8C1E8),
    onSecondary = Color(0xFF2E284D),
    secondaryContainer = Color(0xFF3D375E),
    onSecondaryContainer = Color(0xFFEAE6FA),
    tertiary = Color(0xFF9C87FF),
    onTertiary = Color(0xFF1F0C5E),
    tertiaryContainer = Color(0xFF432B8A),
    onTertiaryContainer = Color(0xFFEDE6FF),
    error = Color(0xFFF29B9B),
    onError = Color(0xFF5C1414),
    errorContainer = Color(0xFF7D2222),
    onErrorContainer = Color(0xFFFCE3E3),
    background = Color(0xFF0F1117),
    onBackground = Color(0xFFECEEF5),
    surface = Color(0xFF0F1117),
    onSurface = Color(0xFFECEEF5),
    surfaceVariant = Color(0xFF252A38),
    onSurfaceVariant = Color(0xFFAAB0C0),
    outline = Color(0xFF6B7285),
    outlineVariant = Color(0xFF262B38),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFFECEEF5),
    inverseOnSurface = Color(0xFF181A20),
    surfaceContainerLowest = Color(0xFF0A0C11),
    surfaceContainerLow = Color(0xFF191C25),
    surfaceContainer = Color(0xFF1F2330),
    surfaceContainerHigh = Color(0xFF262B3A),
    surfaceContainerHighest = Color(0xFF2F3547)
)

// Default aliases preserved for backwards compatibility
val LightColorScheme: ColorScheme = HabitFlowLightColorScheme
val DarkColorScheme: ColorScheme = HabitFlowDarkColorScheme

// Legacy compatibility constants for non-UI callers if any
val CyanPrimary = Color(0xFF3B4CCA)
val PurplePrimary = Color(0xFF6B4EC4)
val SuccessGreen = Color(0xFF1E7B56)
val WarningAmber = Color(0xFFA66316)
val ErrorRed = Color(0xFFB83A3A)
