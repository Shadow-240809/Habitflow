package com.habitflow.app.ui.glass

import android.app.ActivityManager
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.PowerManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Indication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt
import com.habitflow.app.ui.theme.CardStyle
import com.habitflow.app.ui.theme.DensityMode
import com.habitflow.app.ui.theme.GlassConfig
import com.habitflow.app.ui.theme.GlassStyleMode
import com.habitflow.app.ui.theme.HctSchemeGenerator
import com.habitflow.app.ui.theme.LocalHabitMotion
import com.habitflow.app.ui.theme.LocalHabitSpacing
import com.habitflow.app.ui.theme.LocalIsDarkTheme
import com.habitflow.app.ui.theme.LocalThemeConfig
import com.habitflow.app.ui.wallpaper.WallpaperBackdropLayer
import io.github.itshedimisawi.vitro.Glass
import io.github.itshedimisawi.vitro.GlassAppearance
import io.github.itshedimisawi.vitro.GlassBackdrop
import io.github.itshedimisawi.vitro.GlassEffectState
import io.github.itshedimisawi.vitro.ScrollEdgeEffectStyle
import io.github.itshedimisawi.vitro.glassBackdrop
import io.github.itshedimisawi.vitro.glassEffect
import io.github.itshedimisawi.vitro.glassEffectContainer
import io.github.itshedimisawi.vitro.rememberGlassBackdrop
import io.github.itshedimisawi.vitro.rememberGlassEffectState
import io.github.itshedimisawi.vitro.scrollEdgeEffect
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

enum class GlassTier(val label: String) {
    VITRO_AGSL("Vitro AGSL Liquid Glass (API 33+)"),
    VITRO_COMPAT("Vitro Adaptive Glass"),
    TONAL_FALLBACK("Tonal Translucent (Power Saver)"),
    SOLID("Solid Material 3")
}

enum class HabitFlowGlassStyle {
    AUTO,
    REGULAR,
    CLEAR
}

@Stable
class GlassHostState(
    val backgroundBackdrop: GlassBackdrop,
    val contentBackdrop: GlassBackdrop,
    initialTier: GlassTier,
    val isLowRamDevice: Boolean = false
) {
    var activeTier by mutableStateOf(initialTier)
    var isPowerSaveMode by mutableStateOf(false)
    var isAutoSteppedDown by mutableStateOf(false)
    var tiltAngleDegrees by mutableFloatStateOf(0f)
    var tiltOffsetX by mutableFloatStateOf(0f)
    var tiltOffsetY by mutableFloatStateOf(0f)

    val effectiveTier: GlassTier
        get() = when {
            activeTier == GlassTier.SOLID -> GlassTier.SOLID
            isLowRamDevice || isPowerSaveMode -> GlassTier.TONAL_FALLBACK
            else -> activeTier
        }

    fun restoreFullGlass() {
        isAutoSteppedDown = false
        activeTier = defaultGlassTierForApi(isLowRamDevice, isPowerSaveMode)
    }

    fun stepDownTier(): GlassTier {
        val next = when (activeTier) {
            GlassTier.VITRO_AGSL -> GlassTier.TONAL_FALLBACK
            GlassTier.VITRO_COMPAT -> GlassTier.TONAL_FALLBACK
            GlassTier.TONAL_FALLBACK -> GlassTier.SOLID
            GlassTier.SOLID -> GlassTier.SOLID
        }
        isAutoSteppedDown = next != activeTier && next != GlassTier.SOLID
        activeTier = next
        return next
    }
}

val LocalGlassHostState = compositionLocalOf<GlassHostState?> { null }
val LocalInsideModalSurface = staticCompositionLocalOf { false }

internal fun isHeadlessRobolectric(): Boolean =
    Build.FINGERPRINT.equals("robolectric", ignoreCase = true)

fun defaultGlassTierForApi(isLowRam: Boolean = false, isPowerSave: Boolean = false): GlassTier = when {
    isHeadlessRobolectric() || isLowRam || isPowerSave -> GlassTier.TONAL_FALLBACK
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> GlassTier.VITRO_AGSL
    else -> GlassTier.VITRO_COMPAT
}

internal fun Shape.asCornerBasedShape(
    fallback: CornerBasedShape = RoundedCornerShape(20.dp)
): CornerBasedShape = (this as? CornerBasedShape) ?: fallback

/**
 * Applies Vitro's `glassEffectContainer` only when Vitro shaders are active (skipping container
 * shader overhead in Solid, Reduce Transparency, Low-RAM, Power Saver, or headless test modes).
 */
@Composable
fun Modifier.habitFlowGlassContainer(spacing: Dp = 8.dp): Modifier {
    val themeConfig = LocalThemeConfig.current
    val hostState = LocalGlassHostState.current
    val insideModal = LocalInsideModalSurface.current
    val useVitro = !insideModal &&
        themeConfig.isGlassActive &&
        !themeConfig.glass.reduceTransparency &&
        hostState != null &&
        (hostState.effectiveTier == GlassTier.VITRO_AGSL || hostState.effectiveTier == GlassTier.VITRO_COMPAT)
    return if (useVitro) this.glassEffectContainer(spacing = spacing) else this
}

/**
 * Applies Vitro's `scrollEdgeEffect` to scrollable content containers so scrolling lists blend
 * softly behind floating Liquid Glass navigation and top headers. Acts as a no-op when Liquid
 * Glass is off, Reduce Transparency is enabled, or on fallback/headless tiers.
 */
@Composable
fun Modifier.habitFlowScrollEdgeEffect(
    top: Dp = 0.dp,
    bottom: Dp = 88.dp,
    style: ScrollEdgeEffectStyle = ScrollEdgeEffectStyle.Soft,
    color: Color = Color.Unspecified
): Modifier {
    val themeConfig = LocalThemeConfig.current
    val hostState = LocalGlassHostState.current
    val insideModal = LocalInsideModalSurface.current
    val useVitro = !insideModal &&
        themeConfig.isGlassActive &&
        !themeConfig.glass.reduceTransparency &&
        hostState != null &&
        (hostState.effectiveTier == GlassTier.VITRO_AGSL || hostState.effectiveTier == GlassTier.VITRO_COMPAT)
    return if (useVitro) {
        this.scrollEdgeEffect(
            top = top,
            bottom = bottom,
            style = style,
            color = color,
            isTopHidden = top <= 0.dp,
            isBottomHidden = bottom <= 0.dp
        )
    } else {
        this
    }
}

/**
 * Builds a calibrated Vitro [Glass] material from HabitFlow's [GlassConfig], requested
 * [HabitFlowGlassStyle], adaptive theme tint, and interaction/motion preferences.
 */
@Composable
fun rememberHabitFlowVitroGlass(
    style: HabitFlowGlassStyle = HabitFlowGlassStyle.AUTO,
    tintColor: Color? = null,
    interactive: Boolean = false,
    elevated: Boolean = false,
    respondToTilt: Boolean = elevated || interactive,
    dimming: Float = 0f
): Glass {
    val themeConfig = LocalThemeConfig.current
    val motion = LocalHabitMotion.current
    val hostState = LocalGlassHostState.current
    val isDark = LocalIsDarkTheme.current
    val glassCfg = themeConfig.glass

    if (!themeConfig.isGlassActive || glassCfg.reduceTransparency) {
        return Glass.Identity
    }

    val resolvedMode = when (style) {
        HabitFlowGlassStyle.AUTO -> glassCfg.styleMode
        HabitFlowGlassStyle.REGULAR -> GlassStyleMode.REGULAR
        HabitFlowGlassStyle.CLEAR -> GlassStyleMode.CLEAR
    }

    val base = when (resolvedMode) {
        GlassStyleMode.REGULAR -> Glass.Regular
        GlassStyleMode.CLEAR -> Glass.Clear
    }

    val appearance = if (isDark) GlassAppearance.Dark else GlassAppearance.Light
    val tiltDelta = if (respondToTilt && glassCfg.tiltHighlight && !motion.isReducedOrOff && hostState != null) {
        (hostState.tiltAngleDegrees * 0.28f).roundToInt().toFloat()
    } else {
        0f
    }
    val effectiveAngle = ((glassCfg.glareAngle + tiltDelta) % 360f + 360f) % 360f

    // Calibrated around Vitro's native optical lens sweet spot (2-8dp crisp blur + strong prism rim)
    val blurDp = when (resolvedMode) {
        GlassStyleMode.REGULAR -> (1.8f + glassCfg.blurAmount * 7.2f).dp
        GlassStyleMode.CLEAR -> (0.8f + glassCfg.blurAmount * 3.2f).dp
    }
    val refractionHeightDp = (6f + glassCfg.edgeThickness * 14f).dp
    val refractionAmountDp = (10f + glassCfg.refractionStrength * 28f).dp
    val dispersionValue = (glassCfg.dispersion * 0.95f).coerceIn(0f, 1f)
    val magnificationValue = 1f + glassCfg.refractionStrength *
        if (resolvedMode == GlassStyleMode.CLEAR || elevated) 0.06f else 0.025f
    val saturationValue = (1.12f + (if (isDark) 0.16f else 0.24f) * (1f - glassCfg.tintOpacity * 0.35f))
        .coerceIn(1.06f, 1.38f)
    val brightnessValue = when (resolvedMode) {
        GlassStyleMode.REGULAR -> if (isDark) 0.08f else 0.28f
        GlassStyleMode.CLEAR -> if (isDark) 0.04f else 0.12f
    }
    val highlightValue = ((glassCfg.fresnelStrength * 0.58f) + (glassCfg.glareStrength * 0.42f))
        .coerceIn(0.20f, 1f)
    val shadowRadiusDp = if (elevated) 24.dp else 12.dp
    val shadowOffsetDp = if (elevated) 7.dp else 3.dp
    val shadowAlpha = when {
        isDark && elevated -> 0.28f
        isDark -> 0.14f
        elevated -> 0.14f
        else -> 0.06f
    }

    val resolvedTint = tintColor?.copy(
        alpha = when (resolvedMode) {
            GlassStyleMode.REGULAR -> (glassCfg.tintOpacity * if (isDark) 0.56f else 0.52f).coerceIn(0.06f, 0.38f)
            GlassStyleMode.CLEAR -> (glassCfg.tintOpacity * 0.24f).coerceIn(0.03f, 0.18f)
        }
    ) ?: Color.Unspecified

    val allowInteractive = interactive && !motion.isReducedOrOff

    return remember(
        base,
        blurDp,
        refractionHeightDp,
        refractionAmountDp,
        dispersionValue,
        magnificationValue,
        saturationValue,
        brightnessValue,
        appearance,
        effectiveAngle,
        highlightValue,
        shadowRadiusDp,
        shadowOffsetDp,
        shadowAlpha,
        resolvedTint,
        dimming,
        allowInteractive
    ) {
        var calibrated = base.copy(
            blurRadius = blurDp,
            refractionHeight = refractionHeightDp,
            refractionAmount = refractionAmountDp,
            dispersion = dispersionValue,
            magnification = magnificationValue,
            saturation = saturationValue,
            brightness = brightnessValue,
            appearance = appearance,
            lightAngle = effectiveAngle,
            highlightIntensity = highlightValue,
            shadowRadius = shadowRadiusDp,
            shadowOffset = shadowOffsetDp,
            shadowOpacity = shadowAlpha
        )
        if (resolvedTint != Color.Unspecified) {
            calibrated = calibrated.tint(resolvedTint)
        }
        if (dimming > 0f) {
            calibrated = calibrated.dimmed(dimming.coerceIn(0f, 1f))
        }
        calibrated.interactive(allowInteractive)
    }
}

/**
 * Provides the single shared screen-level Vitro [GlassHostState] with two sibling backdrops:
 * - [GlassHostState.backgroundBackdrop]: captures the subtle drifting ambient backdrop behind screens.
 * - [GlassHostState.contentBackdrop]: captures the live screen content (`NavHost`) so floating
 *   chrome (floating navigation bar, toolbars, quick action pills) refracts live scrolling content
 *   without self-capture loops.
 *
 * Also enforces Low-RAM, Battery Saver, Reduce Transparency, Tilt sensor lifecycle, and 60 FPS
 * frame-drop step-down guardrails.
 */
@Composable
fun HabitFlowGlassRoot(
    showWallpaper: Boolean = false,
    onTierSteppedDown: (GlassTier) -> Unit,
    overlay: @Composable BoxScope.() -> Unit = {},
    content: @Composable (contentBackdropModifier: Modifier) -> Unit
) {
    val themeConfig = LocalThemeConfig.current
    val motion = LocalHabitMotion.current
    val context = LocalContext.current

    val isLowRam = remember(context) {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        am?.isLowRamDevice == true
    }
    val initialPowerSave = remember(context) {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        pm?.isPowerSaveMode == true
    }

    val backgroundBackdrop = rememberGlassBackdrop()
    val contentBackdrop = rememberGlassBackdrop()

    val hostState = remember(backgroundBackdrop, contentBackdrop, isLowRam) {
        GlassHostState(
            backgroundBackdrop = backgroundBackdrop,
            contentBackdrop = contentBackdrop,
            initialTier = defaultGlassTierForApi(isLowRam, initialPowerSave),
            isLowRamDevice = isLowRam
        ).also { it.isPowerSaveMode = initialPowerSave }
    }

    val glassActive = themeConfig.isGlassActive
    val glassConfig = themeConfig.glass

    // Re-check Battery Saver & sync tier whenever glass mode, Reduce Transparency, manual Tonal mode, or auto-stepdown changes
    DisposableEffect(
        glassActive,
        glassConfig.reduceTransparency,
        glassConfig.preferTonalTranslucent,
        glassConfig.autoStepDown60Fps,
        context
    ) {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        hostState.isPowerSaveMode = pm?.isPowerSaveMode == true

        when {
            glassConfig.reduceTransparency || !glassActive -> {
                hostState.isAutoSteppedDown = false
                hostState.activeTier = GlassTier.SOLID
            }
            glassConfig.preferTonalTranslucent -> {
                hostState.isAutoSteppedDown = false
                hostState.activeTier = GlassTier.TONAL_FALLBACK
            }
            !glassConfig.autoStepDown60Fps || !hostState.isAutoSteppedDown -> {
                hostState.restoreFullGlass()
            }
        }
        onDispose {}
    }

    // Low-pass filtered gravity sensor for specular glass tilt highlight and/or subtle wallpaper parallax
    val needsTiltSensor = !isHeadlessRobolectric() && !motion.isReducedOrOff && (
        (glassActive && glassConfig.tiltHighlight) ||
            (showWallpaper && themeConfig.wallpaper.isActive && themeConfig.wallpaper.enableMotion)
        )
    DisposableEffect(needsTiltSensor) {
        if (!needsTiltSensor) {
            hostState.tiltAngleDegrees = 0f
            hostState.tiltOffsetX = 0f
            hostState.tiltOffsetY = 0f
            return@DisposableEffect onDispose {}
        }

        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)

        if (sensorManager == null || sensor == null) {
            return@DisposableEffect onDispose {}
        }

        var smoothX = 0f
        var smoothY = 0f
        var lastEmitNs = 0L
        val alpha = 0.14f

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val nowNs = event.timestamp
                if (lastEmitNs != 0L && (nowNs - lastEmitNs) < 60_000_000L) return // ~16 Hz max
                val rawX = event.values.getOrElse(0) { 0f }
                val rawY = event.values.getOrElse(1) { 0f }
                smoothX += alpha * (rawX - smoothX)
                smoothY += alpha * (rawY - smoothY)
                val nextOx = (smoothX / 9.81f).coerceIn(-1f, 1f)
                val nextOy = (smoothY / 9.81f).coerceIn(-1f, 1f)
                val nextAngle = (atan2(smoothY.toDouble(), smoothX.toDouble()) * 180.0 / PI).toFloat()

                // Deadband prevents micro-jitter recompositions when device is resting
                if (abs(nextOx - hostState.tiltOffsetX) >= 0.02f ||
                    abs(nextOy - hostState.tiltOffsetY) >= 0.02f ||
                    abs(nextAngle - hostState.tiltAngleDegrees) >= 3.0f
                ) {
                    lastEmitNs = nowNs
                    hostState.tiltOffsetX = nextOx
                    hostState.tiltOffsetY = nextOy
                    hostState.tiltAngleDegrees = nextAngle
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL)
        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }

    // Sustained frame-drop auto-stepdown guard (active only while real Vitro shaders are active and enabled)
    LaunchedEffect(glassActive, hostState.effectiveTier, glassConfig.autoStepDown60Fps, glassConfig.preferTonalTranslucent) {
        val tier = hostState.effectiveTier
        if (!glassActive || !glassConfig.autoStepDown60Fps || glassConfig.preferTonalTranslucent || tier == GlassTier.SOLID || tier == GlassTier.TONAL_FALLBACK) {
            return@LaunchedEffect
        }
        // Let startup/navigation settle before measuring sustained frame pacing
        delay(1500L)
        var lastFrameNs = 0L
        var dropped = 0
        var total = 0
        val sampleFrames = 120
        while (total < sampleFrames) {
            withFrameNanos { frameNs ->
                if (lastFrameNs != 0L) {
                    val deltaMs = (frameNs - lastFrameNs) / 1_000_000f
                    if (deltaMs > 35f && deltaMs < 200f) {
                        dropped++
                    }
                    total++
                }
                lastFrameNs = frameNs
            }
        }
        val dropRatio = dropped.toFloat() / total.coerceAtLeast(1)
        if (dropRatio > 0.60f) {
            val newTier = hostState.stepDownTier()
            onTierSteppedDown(newTier)
        }
    }

    val useVitroCapture = glassActive &&
        (hostState.effectiveTier == GlassTier.VITRO_AGSL || hostState.effectiveTier == GlassTier.VITRO_COMPAT)

    val backgroundCaptureModifier = if (useVitroCapture) {
        Modifier.glassBackdrop(hostState.backgroundBackdrop)
    } else {
        Modifier
    }

    val contentCaptureModifier = if (useVitroCapture) {
        Modifier.glassBackdrop(hostState.contentBackdrop)
    } else {
        Modifier
    }

    CompositionLocalProvider(LocalGlassHostState provides hostState) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Capture both wallpaper and main content inside `contentBackdrop` so floating
            // navigation chrome in `overlay` reflects the wallpaper AND live scrolling cards.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(contentCaptureModifier)
            ) {
                WallpaperBackdropLayer(
                    wallpaper = themeConfig.wallpaper,
                    showWallpaper = showWallpaper,
                    tiltProvider = { hostState.tiltOffsetX to hostState.tiltOffsetY },
                    modifier = Modifier
                        .fillMaxSize()
                        .then(backgroundCaptureModifier)
                )
                content(Modifier)
            }
            overlay()
        }
    }
}

/**
 * Compatibility delegate for [HabitFlowGlassRoot].
 */
@Composable
fun HabitGlassRoot(
    showWallpaper: Boolean = false,
    onTierSteppedDown: (GlassTier) -> Unit,
    content: @Composable (contentBackdropModifier: Modifier) -> Unit
) {
    HabitFlowGlassRoot(
        showWallpaper = showWallpaper,
        onTierSteppedDown = onTierSteppedDown,
        content = content
    )
}

/**
 * Subtle botanical ambient canvas behind every screen. Solid mode uses a low-contrast wash;
 * Liquid Glass mode raises color depth slightly so translucent surfaces remain legible.
 */
@Composable
fun GlassGradientBackground(modifier: Modifier = Modifier) {
    val themeConfig = LocalThemeConfig.current
    val colorScheme = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current

    val bg = colorScheme.background
    val glassAlpha = themeConfig.isGlassActive
    val blob1 = colorScheme.primaryContainer.copy(alpha = if (glassAlpha) {
        if (isDark) 0.44f else 0.54f
    } else if (isDark) 0.07f else 0.13f)
    val blob2 = colorScheme.tertiaryContainer.copy(alpha = if (glassAlpha) {
        if (isDark) 0.32f else 0.42f
    } else if (isDark) 0.05f else 0.09f)
    val blob3 = colorScheme.secondaryContainer.copy(alpha = if (glassAlpha) {
        if (isDark) 0.30f else 0.38f
    } else if (isDark) 0.05f else 0.08f)
    val blob4 = colorScheme.primary.copy(alpha = if (glassAlpha) {
        if (isDark) 0.20f else 0.22f
    } else if (isDark) 0.025f else 0.04f)
    val focalOrb = colorScheme.tertiary.copy(alpha = if (glassAlpha) {
        if (isDark) 0.16f else 0.18f
    } else 0f)

    // Cached static spatial ambient mesh gives Liquid Glass rich chromatic pools to refract
    // without idle backdrop re-captures.
    Box(
        modifier = modifier
            .background(bg)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val phase = 0.65f
                val c1 = Offset(w * (0.18f + 0.10f * cos(phase)), h * (0.12f + 0.05f * sin(phase)))
                val c2 = Offset(w * (0.85f + 0.06f * sin(phase * 0.8f)), h * (0.38f + 0.08f * cos(phase * 0.9f)))
                val c3 = Offset(w * (0.28f + 0.10f * cos(phase * 1.1f + 1.4f)), h * (0.78f + 0.05f * sin(phase * 0.7f)))
                val c4 = Offset(w * (0.78f + 0.06f * cos(phase * 0.65f)), h * (0.90f + 0.04f * sin(phase * 0.85f)))
                val c5 = Offset(w * 0.52f, h * 0.46f)

                val r1 = (w * 0.76f).coerceAtLeast(1f)
                val r2 = (w * 0.68f).coerceAtLeast(1f)
                val r3 = (w * 0.72f).coerceAtLeast(1f)
                val r4 = (w * 0.58f).coerceAtLeast(1f)
                val r5 = (w * 0.46f).coerceAtLeast(1f)

                val b1 = Brush.radialGradient(colors = listOf(blob1, Color.Transparent), center = c1, radius = r1)
                val b2 = Brush.radialGradient(colors = listOf(blob2, Color.Transparent), center = c2, radius = r2)
                val b3 = Brush.radialGradient(colors = listOf(blob3, Color.Transparent), center = c3, radius = r3)
                val b4 = Brush.radialGradient(colors = listOf(blob4, Color.Transparent), center = c4, radius = r4)
                val b5 = Brush.radialGradient(colors = listOf(focalOrb, Color.Transparent), center = c5, radius = r5)

                onDrawBehind {
                    if (w > 0f && h > 0f) {
                        drawCircle(brush = b1, radius = r1, center = c1)
                        drawCircle(brush = b2, radius = r2, center = c2)
                        drawCircle(brush = b3, radius = r3, center = c3)
                        drawCircle(brush = b4, radius = r4, center = c4)
                        if (focalOrb.alpha > 0f) {
                            drawCircle(brush = b5, radius = r5, center = c5)
                        }
                    }
                }
            }
    )
}

/**
 * Primary reusable Vitro Liquid Glass container for HabitFlow 3.0.
 *
 * - Uses Vitro's `Modifier.glassEffect(...)` with `Glass.Regular` or `Glass.Clear` when Glass is enabled
 *   and device guardrails allow shaders.
 * - Uses lightweight tonal translucent fallback on Low-RAM / Power Saver devices.
 * - Falls back cleanly to a solid Material 3 `Surface` when Glass is disabled or Reduce Transparency is ON.
 * - Guarantees crisp legibility with an adaptive contrast scrim whenever [ensureReadableScrim] is true.
 */
@Composable
fun HabitFlowGlassSurface(
    modifier: Modifier = Modifier,
    shape: CornerBasedShape = RoundedCornerShape(20.dp),
    style: HabitFlowGlassStyle = HabitFlowGlassStyle.AUTO,
    tintColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    interactive: Boolean = false,
    ensureReadableScrim: Boolean = true,
    sampleContent: Boolean = false,
    elevated: Boolean = false,
    glassState: GlassEffectState? = null,
    interactionSource: InteractionSource? = null,
    backdropOverride: GlassBackdrop? = null,
    showBorder: Boolean = true,
    onClick: (() -> Unit)? = null,
    clickEnabled: Boolean = true,
    clickRole: Role? = null,
    clickInteractionSource: MutableInteractionSource? = null,
    clickIndication: Indication? = null,
    contentAlignment: Alignment = Alignment.TopStart,
    propagateMinConstraints: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val themeConfig = LocalThemeConfig.current
    val glassCfg = themeConfig.glass
    val hostState = LocalGlassHostState.current
    val insideModal = LocalInsideModalSurface.current
    val colorScheme = MaterialTheme.colorScheme

    val rawTier = when {
        !themeConfig.isGlassActive || glassCfg.reduceTransparency -> GlassTier.SOLID
        backdropOverride != null -> hostState?.effectiveTier ?: defaultGlassTierForApi()
        hostState == null -> GlassTier.SOLID
        else -> hostState.effectiveTier
    }
    // Dialog / ModalBottomSheet renders in a separate Window; avoid cross-window Vitro layer sampling
    val effectiveTier = if (insideModal && (rawTier == GlassTier.VITRO_AGSL || rawTier == GlassTier.VITRO_COMPAT)) {
        GlassTier.TONAL_FALLBACK
    } else {
        rawTier
    }

    val resolvedMutableInteraction = clickInteractionSource ?: (interactionSource as? MutableInteractionSource)
    val clickMod = if (onClick != null) {
        Modifier.clickable(
            enabled = clickEnabled,
            interactionSource = resolvedMutableInteraction,
            indication = clickIndication,
            role = clickRole,
            onClick = onClick
        )
    } else {
        Modifier
    }

    if (effectiveTier == GlassTier.SOLID) {
        Surface(
            modifier = modifier,
            shape = shape,
            color = tintColor,
            border = if (showBorder) BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.65f)) else null,
            tonalElevation = 1.dp
        ) {
            Box(
                modifier = clickMod,
                contentAlignment = contentAlignment,
                propagateMinConstraints = propagateMinConstraints,
                content = content
            )
        }
        return
    }

    // Adaptive legibility scrim preserving WCAG >= 4.5:1 contrast over bright/dark scrolling content
    val baseTintAlpha = glassCfg.tintOpacity.coerceIn(0.08f, 0.72f)
    val scrimAlpha = remember(ensureReadableScrim, colorScheme.onSurface, tintColor, baseTintAlpha) {
        if (ensureReadableScrim) {
            val ratio = HctSchemeGenerator.contrastRatio(colorScheme.onSurface, tintColor)
            if (ratio < 4.5f) (baseTintAlpha + 0.34f).coerceAtMost(0.78f) else (baseTintAlpha + 0.14f).coerceAtMost(0.58f)
        } else {
            baseTintAlpha * 0.45f
        }
    }

    val isDark = LocalIsDarkTheme.current
    val specularRimBrush = remember(isDark, elevated, colorScheme.outlineVariant, colorScheme.primary) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(
                    alpha = when {
                        elevated && isDark -> 0.44f
                        elevated -> 0.92f
                        isDark -> 0.34f
                        else -> 0.82f
                    }
                ),
                colorScheme.primary.copy(alpha = if (elevated) 0.34f else if (isDark) 0.22f else 0.28f),
                colorScheme.outlineVariant.copy(alpha = if (isDark) 0.32f else 0.42f),
                Color.White.copy(alpha = if (isDark) 0.14f else 0.38f)
            )
        )
    }
    val topSheenMod = if (elevated) {
        Modifier.drawWithCache {
            val sheen = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (isDark) 0.09f else 0.34f),
                    Color.Transparent
                ),
                startY = 0f,
                endY = (size.height * 0.42f).coerceAtLeast(1f)
            )
            onDrawBehind { drawRect(brush = sheen) }
        }
    } else {
        Modifier
    }

    if (effectiveTier == GlassTier.TONAL_FALLBACK) {
        val fallbackAlpha = (scrimAlpha + if (elevated) 0.28f else 0.24f).coerceAtMost(0.92f)
        val fallbackFill = Brush.verticalGradient(
            listOf(
                tintColor.copy(alpha = (fallbackAlpha + 0.04f).coerceAtMost(0.94f)),
                tintColor.copy(alpha = (fallbackAlpha - 0.05f).coerceAtLeast(0.35f))
            )
        )
        Box(
            modifier = modifier
                .clip(shape)
                .background(fallbackFill)
                .then(topSheenMod)
                .then(
                    if (showBorder) Modifier.border(
                        width = if (elevated) 1.15.dp else 1.dp,
                        brush = specularRimBrush,
                        shape = shape
                    ) else Modifier
                )
                .then(clickMod),
            contentAlignment = contentAlignment,
            propagateMinConstraints = propagateMinConstraints,
            content = content
        )
        return
    }

    val chosenBackdrop = backdropOverride
        ?: if (sampleContent) hostState!!.contentBackdrop else hostState!!.backgroundBackdrop

    val resolvedInteraction = interactionSource ?: clickInteractionSource
    val resolvedState = glassState ?: if (interactive) rememberGlassEffectState() else null

    val contrastDimming = remember(ensureReadableScrim, colorScheme.onSurface, tintColor, isDark) {
        if (!ensureReadableScrim) 0f
        else {
            val ratio = HctSchemeGenerator.contrastRatio(colorScheme.onSurface, tintColor)
            if (ratio < 4.5f) {
                if (isDark) 0.14f else 0.05f
            } else 0f
        }
    }

    val vitroGlass = rememberHabitFlowVitroGlass(
        style = style,
        tintColor = tintColor,
        interactive = interactive,
        elevated = elevated,
        respondToTilt = elevated || interactive || sampleContent,
        dimming = contrastDimming
    )

    Box(
        modifier = modifier
            .glassEffect(
                backdrop = chosenBackdrop,
                glass = vitroGlass,
                shape = shape,
                state = resolvedState,
                interactionSource = resolvedInteraction
            )
            .clip(shape)
            .then(topSheenMod)
            .then(
                if (showBorder) Modifier.border(
                    width = if (elevated) 1.05.dp else 0.85.dp,
                    brush = specularRimBrush,
                    shape = shape
                )
                else Modifier
            )
            .then(clickMod),
        contentAlignment = contentAlignment,
        propagateMinConstraints = propagateMinConstraints,
        content = content
    )
}

/**
 * Compatibility delegate preserving the existing `GlassSurface` signature while routing all rendering
 * through Vitro's [HabitFlowGlassSurface].
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.large,
    tintColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    ensureReadableScrim: Boolean = true,
    sampleContent: Boolean = false,
    interactive: Boolean = false,
    style: HabitFlowGlassStyle = HabitFlowGlassStyle.AUTO,
    content: @Composable BoxScope.() -> Unit
) {
    HabitFlowGlassSurface(
        modifier = modifier,
        shape = shape.asCornerBasedShape(),
        style = style,
        tintColor = tintColor,
        interactive = interactive,
        ensureReadableScrim = ensureReadableScrim,
        sampleContent = sampleContent,
        content = content
    )
}

/**
 * Lightweight frosted glass fill + 3D specular border for nested pills, tiles, and badges
 * inside glass cards without triggering redundant nested shader passes.
 */
@Composable
fun Modifier.habitFrostedSurface(
    shape: CornerBasedShape = RoundedCornerShape(14.dp),
    tintColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    accentRim: Color = MaterialTheme.colorScheme.primary
): Modifier {
    val themeConfig = LocalThemeConfig.current
    val isDark = LocalIsDarkTheme.current
    val cs = MaterialTheme.colorScheme
    if (!themeConfig.isGlassActive) {
        return this
            .clip(shape)
            .background(tintColor.copy(alpha = 0.82f))
            .border(0.75.dp, cs.outlineVariant.copy(alpha = 0.35f), shape)
    }
    val rim = Brush.linearGradient(
        listOf(
            Color.White.copy(alpha = if (isDark) 0.30f else 0.78f),
            accentRim.copy(alpha = if (isDark) 0.20f else 0.25f),
            Color.White.copy(alpha = if (isDark) 0.10f else 0.32f)
        )
    )
    val frostedFill = Brush.verticalGradient(
        listOf(
            tintColor.copy(alpha = if (isDark) 0.50f else 0.68f),
            tintColor.copy(alpha = if (isDark) 0.36f else 0.50f)
        )
    )
    return this
        .clip(shape)
        .background(frostedFill)
        .border(0.85.dp, rim, shape)
}

/**
 * Shared 90ms press-down / ~260ms elastic-release scale helper unified across HabitFlow buttons,
 * chips, navigation pills, and interactive cards.
 */
@Composable
fun rememberHabitPressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.94f,
    restingScale: Float = 1f,
    label: String = "habit_press_scale"
): Float {
    val motion = LocalHabitMotion.current
    val isPressed by interactionSource.collectIsPressedAsState()
    val target = if (isPressed && !motion.isOff) pressedScale else restingScale
    val scale by animateFloatAsState(
        targetValue = target,
        animationSpec = motion.pressSpec(isPressed),
        label = label
    )
    return scale
}

/**
 * Adaptive HabitFlow Card honoring [CardStyle] (Filled / Tonal / Outlined / Glass),
 * [DensityMode], and selective Liquid Glass opt-in ([useGlassWhenEnabled]).
 */
@Composable
fun HabitCard(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.large,
    containerColor: Color? = null,
    useGlassWhenEnabled: Boolean = false,
    elevated: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val themeConfig = LocalThemeConfig.current
    val colorScheme = MaterialTheme.colorScheme
    val pad = LocalHabitSpacing.current.cardPadding
    val showGlass = themeConfig.isGlassActive &&
        (useGlassWhenEnabled || themeConfig.cardStyle == CardStyle.GLASS)

    if (showGlass) {
        val cardInteraction = remember { MutableInteractionSource() }
        val cardScale = if (onClick != null) {
            rememberHabitPressScale(cardInteraction, pressedScale = 0.98f, label = "card_press_scale")
        } else {
            1f
        }
        HabitFlowGlassSurface(
            modifier = modifier.then(
                if (onClick != null) Modifier.graphicsLayer {
                    scaleX = cardScale
                    scaleY = cardScale
                } else Modifier
            ),
            shape = shape.asCornerBasedShape(),
            tintColor = containerColor ?: colorScheme.surfaceContainerLow,
            elevated = elevated,
            // Avoid expensive shader touch-stretch on large scrollable cards during LazyColumn drags
            interactive = false,
            interactionSource = if (onClick != null) cardInteraction else null,
            onClick = onClick,
            clickRole = if (onClick != null) Role.Button else null,
            clickInteractionSource = if (onClick != null) cardInteraction else null,
            clickIndication = if (onClick != null) ripple(color = colorScheme.primary) else null,
            ensureReadableScrim = true
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(pad),
                content = content
            )
        }
        return
    }

    when (themeConfig.cardStyle) {
        CardStyle.OUTLINED -> {
            if (onClick != null) {
                OutlinedCard(
                    onClick = onClick,
                    shape = shape,
                    colors = CardDefaults.outlinedCardColors(
                        containerColor = containerColor ?: colorScheme.surface
                    ),
                    border = BorderStroke(1.dp, colorScheme.outlineVariant),
                    modifier = modifier
                ) {
                    Column(modifier = Modifier.padding(pad), content = content)
                }
            } else {
                OutlinedCard(
                    shape = shape,
                    colors = CardDefaults.outlinedCardColors(
                        containerColor = containerColor ?: colorScheme.surface
                    ),
                    border = BorderStroke(1.dp, colorScheme.outlineVariant),
                    modifier = modifier
                ) {
                    Column(modifier = Modifier.padding(pad), content = content)
                }
            }
        }
        CardStyle.FILLED -> {
            if (onClick != null) {
                Card(
                    onClick = onClick,
                    shape = shape,
                    colors = CardDefaults.cardColors(
                        containerColor = containerColor ?: colorScheme.surfaceContainerHigh
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    modifier = modifier
                ) {
                    Column(modifier = Modifier.padding(pad), content = content)
                }
            } else {
                Card(
                    shape = shape,
                    colors = CardDefaults.cardColors(
                        containerColor = containerColor ?: colorScheme.surfaceContainerHigh
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    modifier = modifier
                ) {
                    Column(modifier = Modifier.padding(pad), content = content)
                }
            }
        }
        CardStyle.TONAL, CardStyle.GLASS -> {
            val resolvedContainer = containerColor ?: if (elevated) colorScheme.surfaceContainer else colorScheme.surfaceContainerLow
            val borderColor = when {
                elevated -> colorScheme.primary.copy(alpha = 0.28f)
                containerColor == null -> colorScheme.outlineVariant.copy(alpha = 0.65f)
                else -> containerColor.copy(alpha = 0.78f)
            }
            val hairline = BorderStroke(if (elevated) 1.2.dp else 1.dp, borderColor)
            if (onClick != null) {
                Card(
                    onClick = onClick,
                    shape = shape,
                    colors = CardDefaults.cardColors(
                        containerColor = resolvedContainer
                    ),
                    border = hairline,
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    modifier = modifier
                ) {
                    Column(modifier = Modifier.padding(pad), content = content)
                }
            } else {
                Card(
                    shape = shape,
                    colors = CardDefaults.cardColors(
                        containerColor = resolvedContainer
                    ),
                    border = hairline,
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    modifier = modifier
                ) {
                    Column(modifier = Modifier.padding(pad), content = content)
                }
            }
        }
    }
}
