package com.example.ui.glass

import android.app.ActivityManager
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.PowerManager
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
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
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CardStyle
import com.example.ui.theme.DensityMode
import com.example.ui.theme.GlassConfig
import com.example.ui.theme.GlassStyleMode
import com.example.ui.theme.HctSchemeGenerator
import com.example.ui.theme.LocalHabitMotion
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalThemeConfig
import com.example.ui.wallpaper.WallpaperBackdropLayer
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
    var tiltAngleDegrees by mutableFloatStateOf(0f)
    var tiltOffsetX by mutableFloatStateOf(0f)
    var tiltOffsetY by mutableFloatStateOf(0f)

    val effectiveTier: GlassTier
        get() = when {
            activeTier == GlassTier.SOLID -> GlassTier.SOLID
            isLowRamDevice || isPowerSaveMode -> GlassTier.TONAL_FALLBACK
            else -> activeTier
        }

    fun stepDownTier(): GlassTier {
        val next = when (activeTier) {
            GlassTier.VITRO_AGSL -> GlassTier.TONAL_FALLBACK
            GlassTier.VITRO_COMPAT -> GlassTier.TONAL_FALLBACK
            GlassTier.TONAL_FALLBACK -> GlassTier.SOLID
            GlassTier.SOLID -> GlassTier.SOLID
        }
        activeTier = next
        return next
    }
}

val LocalGlassHostState = compositionLocalOf<GlassHostState?> { null }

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
    val useVitro = themeConfig.isGlassActive &&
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
    val useVitro = themeConfig.isGlassActive &&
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
    val tiltDelta = if (glassCfg.tiltHighlight && !motion.isReducedOrOff && hostState != null) {
        hostState.tiltAngleDegrees * 0.30f
    } else {
        0f
    }
    val effectiveAngle = ((glassCfg.glareAngle + tiltDelta) % 360f + 360f) % 360f

    val blurDp = when (resolvedMode) {
        GlassStyleMode.REGULAR -> (8f + glassCfg.blurAmount * 18f).dp
        GlassStyleMode.CLEAR -> (3f + glassCfg.blurAmount * 10f).dp
    }
    val refractionHeightDp = (6f + glassCfg.edgeThickness * 14f).dp
    val refractionAmountDp = (8f + glassCfg.refractionStrength * 26f).dp
    val dispersionValue = (glassCfg.dispersion * 0.85f).coerceIn(0f, 1f)
    val highlightValue = ((glassCfg.fresnelStrength * 0.55f) + (glassCfg.glareStrength * 0.45f))
        .coerceIn(0.15f, 1f)

    val resolvedTint = tintColor?.copy(
        alpha = when (resolvedMode) {
            GlassStyleMode.REGULAR -> (glassCfg.tintOpacity * 0.55f).coerceIn(0.06f, 0.36f)
            GlassStyleMode.CLEAR -> (glassCfg.tintOpacity * 0.28f).coerceIn(0.03f, 0.22f)
        }
    ) ?: Color.Unspecified

    val allowInteractive = interactive && !motion.isReducedOrOff

    var calibrated = base.copy(
        blurRadius = blurDp,
        refractionHeight = refractionHeightDp,
        refractionAmount = refractionAmountDp,
        dispersion = dispersionValue,
        appearance = appearance,
        lightAngle = effectiveAngle,
        highlightIntensity = highlightValue
    )
    if (resolvedTint != Color.Unspecified) {
        calibrated = calibrated.tint(resolvedTint)
    }
    if (dimming > 0f) {
        calibrated = calibrated.dimmed(dimming.coerceIn(0f, 1f))
    }
    return calibrated.interactive(allowInteractive)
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

    // Re-check Battery Saver & sync tier whenever glass mode or Reduce Transparency changes
    DisposableEffect(glassActive, glassConfig.reduceTransparency, context) {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        hostState.isPowerSaveMode = pm?.isPowerSaveMode == true

        if (glassConfig.reduceTransparency || !glassActive) {
            hostState.activeTier = GlassTier.SOLID
        } else if (hostState.activeTier == GlassTier.SOLID) {
            hostState.activeTier = defaultGlassTierForApi(isLowRam, hostState.isPowerSaveMode)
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
        val alpha = 0.12f

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val rawX = event.values.getOrElse(0) { 0f }
                val rawY = event.values.getOrElse(1) { 0f }
                smoothX += alpha * (rawX - smoothX)
                smoothY += alpha * (rawY - smoothY)
                hostState.tiltOffsetX = (smoothX / 9.81f).coerceIn(-1f, 1f)
                hostState.tiltOffsetY = (smoothY / 9.81f).coerceIn(-1f, 1f)
                hostState.tiltAngleDegrees =
                    (atan2(smoothY.toDouble(), smoothX.toDouble()) * 180.0 / PI).toFloat()
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }

    // Sustained frame-drop auto-stepdown guard (active only while real Vitro shaders are active)
    LaunchedEffect(glassActive, hostState.effectiveTier) {
        val tier = hostState.effectiveTier
        if (!glassActive || tier == GlassTier.SOLID || tier == GlassTier.TONAL_FALLBACK) {
            return@LaunchedEffect
        }
        var lastFrameNs = 0L
        var dropped = 0
        var total = 0
        val sampleFrames = 90
        while (total < sampleFrames) {
            withFrameNanos { frameNs ->
                if (lastFrameNs != 0L) {
                    val deltaMs = (frameNs - lastFrameNs) / 1_000_000f
                    if (deltaMs > 28f && deltaMs < 250f) {
                        dropped++
                    }
                    total++
                }
                lastFrameNs = frameNs
            }
        }
        val dropRatio = dropped.toFloat() / total.coerceAtLeast(1)
        if (dropRatio > 0.50f) {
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
            WallpaperBackdropLayer(
                wallpaper = themeConfig.wallpaper,
                showWallpaper = showWallpaper,
                tiltOffsetX = hostState.tiltOffsetX,
                tiltOffsetY = hostState.tiltOffsetY,
                modifier = Modifier
                    .fillMaxSize()
                    .then(backgroundCaptureModifier)
            )
            content(contentCaptureModifier)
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
 * Subtle organic theme-colored ambient canvas behind screens when Liquid Glass is active,
 * giving Vitro surfaces clean tonal depth to refract. Renders a crisp flat M3 background when off.
 */
@Composable
fun GlassGradientBackground(modifier: Modifier = Modifier) {
    val themeConfig = LocalThemeConfig.current
    val motion = LocalHabitMotion.current
    val colorScheme = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current

    val bg = colorScheme.background
    if (!themeConfig.isGlassActive) {
        Box(modifier = modifier.background(bg))
        return
    }

    val animateDrift = !motion.isReducedOrOff && !isHeadlessRobolectric()
    val driftPhase = if (animateDrift) {
        val transition = rememberInfiniteTransition(label = "glass_bg_drift")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = (20000 / themeConfig.animationSpeed.coerceIn(0.5f, 2f)).toInt(),
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "drift_angle"
        )
        p
    } else {
        0.7f
    }

    val blob1 = colorScheme.primaryContainer.copy(alpha = if (isDark) 0.34f else 0.46f)
    val blob2 = colorScheme.tertiaryContainer.copy(alpha = if (isDark) 0.28f else 0.38f)
    val blob3 = colorScheme.secondaryContainer.copy(alpha = if (isDark) 0.26f else 0.34f)

    Canvas(modifier = modifier.background(bg)) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val c1 = Offset(
            x = w * (0.22f + 0.10f * cos(driftPhase)),
            y = h * (0.16f + 0.05f * sin(driftPhase))
        )
        val c2 = Offset(
            x = w * (0.80f + 0.08f * sin(driftPhase * 0.8f)),
            y = h * (0.44f + 0.08f * cos(driftPhase * 0.9f))
        )
        val c3 = Offset(
            x = w * (0.35f + 0.10f * cos(driftPhase * 1.1f + 1.4f)),
            y = h * (0.84f + 0.05f * sin(driftPhase * 0.7f))
        )

        drawCircle(
            brush = Brush.radialGradient(colors = listOf(blob1, Color.Transparent), center = c1, radius = w * 0.78f),
            radius = w * 0.78f,
            center = c1
        )
        drawCircle(
            brush = Brush.radialGradient(colors = listOf(blob2, Color.Transparent), center = c2, radius = w * 0.70f),
            radius = w * 0.70f,
            center = c2
        )
        drawCircle(
            brush = Brush.radialGradient(colors = listOf(blob3, Color.Transparent), center = c3, radius = w * 0.74f),
            radius = w * 0.74f,
            center = c3
        )
    }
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
    glassState: GlassEffectState? = null,
    interactionSource: InteractionSource? = null,
    backdropOverride: GlassBackdrop? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val themeConfig = LocalThemeConfig.current
    val glassCfg = themeConfig.glass
    val hostState = LocalGlassHostState.current
    val colorScheme = MaterialTheme.colorScheme

    val effectiveTier = when {
        !themeConfig.isGlassActive || glassCfg.reduceTransparency -> GlassTier.SOLID
        backdropOverride != null -> hostState?.effectiveTier ?: defaultGlassTierForApi()
        hostState == null -> GlassTier.SOLID
        else -> hostState.effectiveTier
    }

    if (effectiveTier == GlassTier.SOLID) {
        Surface(
            modifier = modifier,
            shape = shape,
            color = tintColor,
            border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.65f)),
            tonalElevation = 1.dp
        ) {
            Box(content = content)
        }
        return
    }

    // Adaptive legibility scrim preserving WCAG >= 4.5:1 contrast over bright/dark scrolling content
    val baseTintAlpha = glassCfg.tintOpacity.coerceIn(0.08f, 0.72f)
    val scrimAlpha = if (ensureReadableScrim) {
        val ratio = HctSchemeGenerator.contrastRatio(colorScheme.onSurface, tintColor)
        if (ratio < 4.5f) (baseTintAlpha + 0.34f).coerceAtMost(0.78f) else (baseTintAlpha + 0.14f).coerceAtMost(0.58f)
    } else {
        baseTintAlpha * 0.45f
    }

    if (effectiveTier == GlassTier.TONAL_FALLBACK) {
        val fallbackAlpha = (scrimAlpha + 0.24f).coerceAtMost(0.90f)
        Box(
            modifier = modifier
                .clip(shape)
                .background(tintColor.copy(alpha = fallbackAlpha))
                .border(
                    width = 1.dp,
                    color = colorScheme.outlineVariant.copy(alpha = 0.55f),
                    shape = shape
                ),
            content = content
        )
        return
    }

    val chosenBackdrop = backdropOverride
        ?: if (sampleContent) hostState!!.contentBackdrop else hostState!!.backgroundBackdrop

    val resolvedState = glassState ?: if (interactive) rememberGlassEffectState() else null

    val vitroGlass = rememberHabitFlowVitroGlass(
        style = style,
        tintColor = tintColor,
        interactive = interactive
    )

    val subtleScrim = if (ensureReadableScrim) {
        tintColor.copy(alpha = (scrimAlpha * 0.52f).coerceIn(0.08f, 0.42f))
    } else {
        Color.Transparent
    }

    Box(
        modifier = modifier
            .glassEffect(
                backdrop = chosenBackdrop,
                glass = vitroGlass,
                shape = shape,
                state = resolvedState,
                interactionSource = interactionSource
            )
            .clip(shape)
            .then(
                if (subtleScrim != Color.Transparent) Modifier.background(subtleScrim) else Modifier
            ),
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
 * Adaptive HabitFlow Card honoring [CardStyle] (Filled / Tonal / Outlined / Glass),
 * [DensityMode], and selective Liquid Glass opt-in ([useGlassWhenEnabled]).
 */
@Composable
fun HabitCard(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.large,
    containerColor: Color? = null,
    useGlassWhenEnabled: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val themeConfig = LocalThemeConfig.current
    val colorScheme = MaterialTheme.colorScheme
    val pad = if (themeConfig.densityMode == DensityMode.COMPACT) 14.dp else 18.dp
    val showGlass = themeConfig.isGlassActive &&
        (useGlassWhenEnabled || themeConfig.cardStyle == CardStyle.GLASS)

    if (showGlass) {
        val clickMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
        HabitFlowGlassSurface(
            modifier = modifier,
            shape = shape.asCornerBasedShape(),
            tintColor = containerColor ?: colorScheme.surfaceContainerLow,
            interactive = onClick != null,
            ensureReadableScrim = true
        ) {
            Column(
                modifier = clickMod.padding(pad),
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
            val hairline = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.65f))
            if (onClick != null) {
                Card(
                    onClick = onClick,
                    shape = shape,
                    colors = CardDefaults.cardColors(
                        containerColor = containerColor ?: colorScheme.surfaceContainerLow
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
                        containerColor = containerColor ?: colorScheme.surfaceContainerLow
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
