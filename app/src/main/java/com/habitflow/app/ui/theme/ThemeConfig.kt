package com.habitflow.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
enum class ColorSource {
    DYNAMIC,
    CUSTOM
}

@Serializable
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

@Serializable
enum class ContrastLevel {
    STANDARD,
    MEDIUM,
    HIGH
}

@Serializable
enum class TypographyStyle {
    DEFAULT,
    GEOMETRIC,
    ROUNDED
}

@Serializable
enum class DensityMode {
    COMFORTABLE,
    COMPACT
}

@Serializable
enum class CardStyle {
    FILLED,
    TONAL,
    OUTLINED,
    GLASS
}

@Serializable
enum class AnimationLevel {
    EXPRESSIVE,
    STANDARD,
    REDUCED,
    OFF
}

@Serializable
enum class Bounciness {
    SOFT,
    BALANCED,
    BOUNCY
}

@Serializable
enum class HapticStrength {
    OFF,
    LIGHT,
    STRONG
}

@Serializable
enum class GlassStyleMode(val label: String) {
    REGULAR("Regular"),
    CLEAR("Clear")
}

@Serializable
enum class GlassPreset(val label: String) {
    SUBTLE("Subtle"),
    BALANCED("Balanced"),
    LIQUID("Liquid")
}

@Immutable
@Serializable
data class GlassConfig(
    val enabled: Boolean = true,
    val styleMode: GlassStyleMode = GlassStyleMode.REGULAR,
    val tiltHighlight: Boolean = true,
    val reduceTransparency: Boolean = false,
    val autoStepDown60Fps: Boolean = true,
    val preferTonalTranslucent: Boolean = false,
    val refractionStrength: Float = 0.42f,
    val edgeThickness: Float = 0.38f,
    val dispersion: Float = 0.24f,
    val blurAmount: Float = 0.46f,
    val tintOpacity: Float = 0.30f,
    val fresnelStrength: Float = 0.40f,
    val glareStrength: Float = 0.32f,
    val glareAngle: Float = 38f
) {
    fun toJson(): String = GlassJson.encodeToString(this)

    companion object {
        private val GlassJson = Json {
            prettyPrint = true
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

        fun fromJson(raw: String): Result<GlassConfig> = runCatching {
            val parsed = GlassJson.decodeFromString<GlassConfig>(raw)
            parsed.copy(
                refractionStrength = parsed.refractionStrength.coerceIn(0f, 1f),
                edgeThickness = parsed.edgeThickness.coerceIn(0f, 1f),
                dispersion = parsed.dispersion.coerceIn(0f, 1f),
                blurAmount = parsed.blurAmount.coerceIn(0f, 1f),
                tintOpacity = parsed.tintOpacity.coerceIn(0.05f, 0.85f),
                fresnelStrength = parsed.fresnelStrength.coerceIn(0f, 1f),
                glareStrength = parsed.glareStrength.coerceIn(0f, 1f),
                glareAngle = ((parsed.glareAngle % 360f) + 360f) % 360f
            )
        }

        fun preset(preset: GlassPreset, current: GlassConfig): GlassConfig = when (preset) {
            GlassPreset.SUBTLE -> current.copy(
                refractionStrength = 0.26f,
                edgeThickness = 0.28f,
                dispersion = 0.12f,
                blurAmount = 0.36f,
                tintOpacity = 0.36f,
                fresnelStrength = 0.28f,
                glareStrength = 0.20f
            )
            GlassPreset.BALANCED -> current.copy(
                refractionStrength = 0.46f,
                edgeThickness = 0.42f,
                dispersion = 0.28f,
                blurAmount = 0.50f,
                tintOpacity = 0.26f,
                fresnelStrength = 0.45f,
                glareStrength = 0.36f
            )
            GlassPreset.LIQUID -> current.copy(
                refractionStrength = 0.84f,
                edgeThickness = 0.68f,
                dispersion = 0.62f,
                blurAmount = 0.66f,
                tintOpacity = 0.18f,
                fresnelStrength = 0.74f,
                glareStrength = 0.64f
            )
        }
    }
}

@Serializable
enum class WallpaperSourceType(val label: String) {
    NONE("Default"),
    CURATED_ART("Curated Art"),
    MESH_GRADIENT("Mesh"),
    GEOMETRIC_PATTERN("Patterns"),
    SOLID("Solids"),
    CUSTOM_PHOTO("Photo")
}

@Serializable
enum class WallpaperDisplayScope(val label: String) {
    ALL_SCREENS("All Screens"),
    MAIN_TABS_ONLY("Main Tabs"),
    HOME_ONLY("Home Only")
}

@Immutable
@Serializable
data class WallpaperConfig(
    val sourceType: WallpaperSourceType = WallpaperSourceType.NONE,
    val presetId: String = "alpine_mist",
    val customPhotoPath: String? = null,
    val solidColorArgb: Long = 0xFF1F2A3AL,
    val displayScope: WallpaperDisplayScope = WallpaperDisplayScope.ALL_SCREENS,
    val blurRadiusDp: Float = 0f,
    val lightDimming: Float = 0.18f,
    val darkDimming: Float = 0.42f,
    val enableMotion: Boolean = true,
    val autoExtractAccent: Boolean = false
) {
    val isActive: Boolean
        get() = when (sourceType) {
            WallpaperSourceType.NONE -> false
            WallpaperSourceType.CUSTOM_PHOTO -> !customPhotoPath.isNullOrBlank()
            else -> true
        }

    fun effectiveDimming(isDark: Boolean): Float =
        (if (isDark) darkDimming else lightDimming).coerceIn(0f, 0.85f)

    fun isVisibleOnRoute(route: String, isOnboarding: Boolean = false): Boolean {
        if (!isActive) return false
        return when (displayScope) {
            WallpaperDisplayScope.ALL_SCREENS -> true
            WallpaperDisplayScope.MAIN_TABS_ONLY ->
                !isOnboarding && route in MAIN_TAB_ROUTES
            WallpaperDisplayScope.HOME_ONLY ->
                !isOnboarding && route == "home"
        }
    }

    fun sanitized(): WallpaperConfig = copy(
        blurRadiusDp = blurRadiusDp.coerceIn(0f, 28f),
        lightDimming = lightDimming.coerceIn(0f, 0.85f),
        darkDimming = darkDimming.coerceIn(0f, 0.85f)
    )

    companion object {
        private val MAIN_TAB_ROUTES = setOf("home", "habits", "routine", "tasks", "water")
    }
}

const val DEFAULT_HABITFLOW_SEED_ARGB: Long = 0xFF3B4CCAL

@Immutable
@Serializable
data class ThemeConfig(
    val colorSource: ColorSource = ColorSource.CUSTOM,
    val seedColorArgb: Long = DEFAULT_HABITFLOW_SEED_ARGB,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val pureBlackAmoled: Boolean = false,
    val contrastLevel: ContrastLevel = ContrastLevel.STANDARD,
    val cornerRoundness: Float = 0.58f,
    val typographyStyle: TypographyStyle = TypographyStyle.DEFAULT,
    val densityMode: DensityMode = DensityMode.COMFORTABLE,
    val cardStyle: CardStyle = CardStyle.GLASS,
    val animationLevel: AnimationLevel = AnimationLevel.EXPRESSIVE,
    val animationSpeed: Float = 1.0f,
    val bounciness: Bounciness = Bounciness.BALANCED,
    val hapticStrength: HapticStrength = HapticStrength.LIGHT,
    val glass: GlassConfig = GlassConfig(enabled = true),
    val wallpaper: WallpaperConfig = WallpaperConfig(),
    val hasCompletedOnboarding: Boolean = false,
    val dailyWaterGoalMl: Int = 2500,
    val useExactAlarms: Boolean = false,
    val userName: String = "",
    val focusAreas: List<String> = emptyList(),
    // Streak-parity time logic, customization, focus & auto-backup preferences
    val dayCutoffHour: Int = 0, // 0 = Midnight .. 5 = 5 AM
    val weekStartDay: Int = 1, // 1 = Monday, 6 = Saturday, 7 = Sunday
    val secondChancesEnabled: Boolean = false,
    val showConfetti: Boolean = true,
    val playCompletionSound: Boolean = false,
    val showDailyQuotes: Boolean = true,
    val compactHabitCards: Boolean = false,
    val showWeekStripOnCards: Boolean = true,
    val dailyFocusGoalMinutes: Int = 60,
    val focusDefaultTargetMinutes: Int = 25, // 0 = Flowtime, 1..600 = Focus minutes
    val focusDefaultBreakMinutes: Int = 5,   // 0 = Timer only, 1..120 = Pomodoro break minutes
    val focusDefaultRounds: Int = 4,         // 1..12 rounds
    val focusSavedProfiles: List<String> = listOf("25:5:4", "50:10:2", "15:3:4", "45:0:1"),
    val widgetGlassEnabled: Boolean = true,
    val autoBackupFrequency: String = "OFF", // "OFF", "DAILY", "WEEKLY"
    val autoBackupFolderUri: String = "",
    val lastAutoBackupMillis: Long = 0L
) {
    val isGlassActive: Boolean
        get() = (glass.enabled || cardStyle == CardStyle.GLASS) && !glass.reduceTransparency
}

/**
 * 12 curated refined seed color presets spanning the full spectrum, led by Editorial Indigo.
 */
data class SeedColorPreset(
    val name: String,
    val argb: Long
) {
    val color: Color get() = Color(argb)
}

val SEED_COLOR_PRESETS: List<SeedColorPreset> = listOf(
    SeedColorPreset("Editorial Indigo", 0xFF3B4CCAL),
    SeedColorPreset("Muted Lavender", 0xFF6B4EC4L),
    SeedColorPreset("Deep Cerulean", 0xFF1F6E9CL),
    SeedColorPreset("Botanical Sage", 0xFF1E7B56L),
    SeedColorPreset("Ocean Mineral", 0xFF006874L),
    SeedColorPreset("Graphite Slate", 0xFF425263L),
    SeedColorPreset("Warm Terracotta", 0xFFA65233L),
    SeedColorPreset("Amber Ochre", 0xFFA66316L),
    SeedColorPreset("Plum Velvet", 0xFF8C3B68L),
    SeedColorPreset("Olive Grove", 0xFF566828L),
    SeedColorPreset("Cobalt Dusk", 0xFF28559AL),
    SeedColorPreset("Crimson Clay", 0xFFB03A3AL)
)
