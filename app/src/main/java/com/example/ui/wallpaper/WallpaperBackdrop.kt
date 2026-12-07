package com.example.ui.wallpaper

import android.graphics.Bitmap
import android.os.Build
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.ui.glass.GlassGradientBackground
import com.example.ui.glass.isHeadlessRobolectric
import com.example.ui.theme.LocalHabitMotion
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalThemeConfig
import com.example.ui.theme.WallpaperConfig
import com.example.ui.theme.WallpaperSourceType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full-bleed wallpaper renderer placed inside [com.example.ui.glass.HabitGlassRoot]'s background
 * backdrop capture slot. Renders curated portrait artwork, organic mesh gradients, architectural
 * geometric patterns, solid tones, or user gallery photos with cross-API blur, independent
 * Light/Dark dimming scrims, and subtle drift/parallax motion.
 */
@Composable
fun WallpaperBackdropLayer(
    wallpaper: WallpaperConfig,
    showWallpaper: Boolean,
    tiltOffsetX: Float = 0f,
    tiltOffsetY: Float = 0f,
    isPreview: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current
    val motion = LocalHabitMotion.current
    val themeConfig = LocalThemeConfig.current

    if (!showWallpaper || !wallpaper.isActive) {
        if (isPreview) {
            Box(modifier = modifier.background(colorScheme.background))
        } else {
            GlassGradientBackground(modifier = modifier)
        }
        return
    }

    val safeConfig = remember(wallpaper) { wallpaper.sanitized() }
    val allowMotion = safeConfig.enableMotion && !motion.isReducedOrOff && !isHeadlessRobolectric() && !isPreview

    val driftPhase = if (
        allowMotion &&
        (safeConfig.sourceType == WallpaperSourceType.MESH_GRADIENT ||
            safeConfig.sourceType == WallpaperSourceType.GEOMETRIC_PATTERN)
    ) {
        val transition = rememberInfiniteTransition(label = "wallpaper_drift")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = (26000 / themeConfig.animationSpeed.coerceIn(0.5f, 2f)).toInt(),
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "wallpaper_drift_phase"
        )
        p
    } else {
        0.55f
    }

    val smoothParallaxX by animateFloatAsState(
        targetValue = if (allowMotion) tiltOffsetX.coerceIn(-1f, 1f) else 0f,
        animationSpec = motion.effectsSpec(),
        label = "wallpaper_parallax_x"
    )
    val smoothParallaxY by animateFloatAsState(
        targetValue = if (allowMotion) tiltOffsetY.coerceIn(-1f, 1f) else 0f,
        animationSpec = motion.effectsSpec(),
        label = "wallpaper_parallax_y"
    )

    val blurDp = if (isPreview) (safeConfig.blurRadiusDp * 0.45f) else safeConfig.blurRadiusDp
    val hardwareBlurMod = if (blurDp > 0.5f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur(radius = blurDp.dp, edgeTreatment = BlurredEdgeTreatment.Rectangle)
    } else {
        Modifier
    }

    val parallaxMod = if (allowMotion) {
        Modifier.graphicsLayer {
            scaleX = 1.07f
            scaleY = 1.07f
            translationX = smoothParallaxX * 14.dp.toPx()
            translationY = smoothParallaxY * 14.dp.toPx()
        }
    } else {
        Modifier
    }

    val dimmingAlpha = safeConfig.effectiveDimming(isDark)
    val scrimColor = if (isDark) Color(0xFF090B10) else colorScheme.background

    Box(modifier = modifier.background(colorScheme.background)) {
        Crossfade(
            targetState = Triple(safeConfig.sourceType, safeConfig.presetId, safeConfig.customPhotoPath ?: safeConfig.solidColorArgb.toString()),
            animationSpec = tween(durationMillis = if (motion.isOff) 0 else 280),
            label = "wallpaper_source_crossfade"
        ) { (sourceType, presetId, _) ->
            val layerModifier = Modifier
                .fillMaxSize()
                .then(parallaxMod)
                .then(hardwareBlurMod)

            when (sourceType) {
                WallpaperSourceType.NONE -> {
                    Box(modifier = Modifier.fillMaxSize().background(colorScheme.background))
                }
                WallpaperSourceType.CURATED_ART -> {
                    CuratedArtWallpaperSurface(
                        preset = WallpaperCatalog.findArt(presetId),
                        blurDpCompat = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) blurDp else 0f,
                        modifier = layerModifier
                    )
                }
                WallpaperSourceType.CUSTOM_PHOTO -> {
                    CustomPhotoWallpaperSurface(
                        filePath = safeConfig.customPhotoPath,
                        blurDpCompat = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) blurDp else 0f,
                        fallbackColor = colorScheme.background,
                        modifier = layerModifier
                    )
                }
                WallpaperSourceType.MESH_GRADIENT -> {
                    MeshGradientWallpaperCanvas(
                        preset = WallpaperCatalog.findMesh(presetId),
                        isDark = isDark,
                        driftPhase = driftPhase,
                        extraSoftness = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) blurDp / 28f else 0f,
                        modifier = layerModifier
                    )
                }
                WallpaperSourceType.GEOMETRIC_PATTERN -> {
                    GeometricPatternWallpaperCanvas(
                        preset = WallpaperCatalog.findPattern(presetId),
                        isDark = isDark,
                        driftPhase = driftPhase,
                        modifier = layerModifier
                    )
                }
                WallpaperSourceType.SOLID -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(safeConfig.solidColorArgb))
                    )
                }
            }
        }

        // Per-mode adaptive dimming scrim for effortless typography & card contrast
        if (dimmingAlpha > 0.005f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(scrimColor.copy(alpha = dimmingAlpha))
            )
        }

        // Gentle top/bottom atmospheric vignette for status bar & floating dock clarity
        if (!isPreview) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to scrimColor.copy(alpha = 0.22f),
                            0.14f to Color.Transparent,
                            0.84f to Color.Transparent,
                            1.0f to scrimColor.copy(alpha = 0.24f)
                        )
                    )
            )
        }
    }
}

@Composable
private fun CuratedArtWallpaperSurface(
    preset: CuratedArtWallpaper,
    blurDpCompat: Float,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    if (blurDpCompat > 0.5f) {
        val compatBitmap by produceState<Bitmap?>(initialValue = null, preset.drawableRes, blurDpCompat) {
            val raw = WallpaperStorage.loadDrawableBitmap(context, preset.drawableRes, maxDim = 720)
            value = if (raw != null) {
                val blurred = WallpaperStorage.blurBitmapCompat(raw, blurDpCompat)
                if (blurred !== raw) raw.recycle()
                blurred
            } else {
                null
            }
        }
        val bmp = compatBitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = modifier
            )
            return
        }
    }

    Image(
        painter = painterResource(id = preset.drawableRes),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier
    )
}

@Composable
private fun CustomPhotoWallpaperSurface(
    filePath: String?,
    blurDpCompat: Float,
    fallbackColor: Color,
    modifier: Modifier = Modifier
) {
    val bitmap by produceState<Bitmap?>(initialValue = null, filePath, blurDpCompat) {
        val raw = WallpaperStorage.loadPhotoBitmap(filePath)
        value = if (raw != null && blurDpCompat > 0.5f) {
            val blurred = WallpaperStorage.blurBitmapCompat(raw, blurDpCompat)
            if (blurred !== raw) raw.recycle()
            blurred
        } else {
            raw
        }
    }

    val loaded = bitmap
    if (loaded != null) {
        Image(
            bitmap = loaded.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Box(modifier = modifier.background(fallbackColor))
    }
}

@Composable
fun MeshGradientWallpaperCanvas(
    preset: MeshGradientWallpaper,
    isDark: Boolean,
    driftPhase: Float = 0.55f,
    extraSoftness: Float = 0f,
    modifier: Modifier = Modifier
) {
    val palette = if (isDark) preset.darkColors else preset.lightColors
    val base = palette.getOrElse(0) { Color(0xFF101522) }
    val c1Color = palette.getOrElse(1) { base }
    val c2Color = palette.getOrElse(2) { c1Color }
    val c3Color = palette.getOrElse(3) { c2Color }
    val radiusBoost = 1f + extraSoftness * 0.35f

    Canvas(modifier = modifier.background(base)) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val p1 = Offset(
            x = w * (0.20f + 0.12f * cos(driftPhase)),
            y = h * (0.18f + 0.06f * sin(driftPhase))
        )
        val p2 = Offset(
            x = w * (0.84f + 0.10f * sin(driftPhase * 0.85f)),
            y = h * (0.44f + 0.09f * cos(driftPhase * 0.9f))
        )
        val p3 = Offset(
            x = w * (0.28f + 0.12f * cos(driftPhase * 1.1f + 1.5f)),
            y = h * (0.84f + 0.06f * sin(driftPhase * 0.75f))
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(c1Color.copy(alpha = 0.92f), Color.Transparent),
                center = p1,
                radius = w * 0.92f * radiusBoost
            ),
            radius = w * 0.92f * radiusBoost,
            center = p1
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(c2Color.copy(alpha = 0.86f), Color.Transparent),
                center = p2,
                radius = w * 0.86f * radiusBoost
            ),
            radius = w * 0.86f * radiusBoost,
            center = p2
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(c3Color.copy(alpha = 0.84f), Color.Transparent),
                center = p3,
                radius = w * 0.90f * radiusBoost
            ),
            radius = w * 0.90f * radiusBoost,
            center = p3
        )
    }
}

@Composable
fun GeometricPatternWallpaperCanvas(
    preset: GeometricPatternWallpaper,
    isDark: Boolean,
    driftPhase: Float = 0.55f,
    modifier: Modifier = Modifier
) {
    val base = if (isDark) preset.darkBase else preset.lightBase
    val accent = if (isDark) preset.darkAccent else preset.lightAccent

    Canvas(modifier = modifier.background(base)) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        // Soft tonal ambient glow beneath geometric geometry
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accent.copy(alpha = if (isDark) 0.18f else 0.14f), Color.Transparent),
                center = Offset(w * (0.72f + 0.06f * cos(driftPhase)), h * 0.24f),
                radius = w * 0.85f
            ),
            radius = w * 0.85f,
            center = Offset(w * (0.72f + 0.06f * cos(driftPhase)), h * 0.24f)
        )

        val strokeAlpha = if (isDark) 0.20f else 0.18f
        val lineStroke = Stroke(width = 1.25.dp.toPx())

        when (preset.id) {
            "pattern_topo" -> {
                val shift = sin(driftPhase) * 10.dp.toPx()
                val ringCount = 9
                val centerA = Offset(w * 0.20f, h * 0.25f + shift)
                val centerB = Offset(w * 0.85f, h * 0.74f - shift)
                for (i in 1..ringCount) {
                    val r = w * (0.14f * i)
                    drawCircle(
                        color = accent.copy(alpha = strokeAlpha * (1f - i * 0.07f).coerceAtLeast(0.2f)),
                        radius = r,
                        center = centerA,
                        style = lineStroke
                    )
                    drawCircle(
                        color = accent.copy(alpha = strokeAlpha * (1f - i * 0.07f).coerceAtLeast(0.2f)),
                        radius = r * 0.92f,
                        center = centerB,
                        style = lineStroke
                    )
                }
            }
            "pattern_dots" -> {
                val spacing = 26.dp.toPx()
                val dotRadius = 1.9.dp.toPx()
                val offsetShift = cos(driftPhase) * 4.dp.toPx()
                var y = spacing * 0.5f + offsetShift
                var row = 0
                while (y < h + spacing) {
                    var x = if (row % 2 == 0) spacing * 0.5f else spacing
                    while (x < w + spacing) {
                        drawCircle(
                            color = accent.copy(alpha = strokeAlpha * 1.15f),
                            radius = dotRadius,
                            center = Offset(x, y)
                        )
                        x += spacing
                    }
                    y += spacing
                    row++
                }
            }
            "pattern_iso" -> {
                val step = 42.dp.toPx()
                val drift = sin(driftPhase) * 6.dp.toPx()
                var x = -h + drift
                while (x < w + h) {
                    drawLine(
                        color = accent.copy(alpha = strokeAlpha * 0.85f),
                        start = Offset(x, 0f),
                        end = Offset(x + h * 0.58f, h),
                        strokeWidth = 1.dp.toPx()
                    )
                    drawLine(
                        color = accent.copy(alpha = strokeAlpha * 0.85f),
                        start = Offset(x + h * 0.58f, 0f),
                        end = Offset(x, h),
                        strokeWidth = 1.dp.toPx()
                    )
                    x += step
                }
            }
            "pattern_ripples" -> {
                val center = Offset(w * 0.5f, h * (0.42f + 0.03f * sin(driftPhase)))
                val maxR = maxOf(w, h) * 0.95f
                val step = 34.dp.toPx()
                var r = step
                while (r < maxR) {
                    drawCircle(
                        color = accent.copy(alpha = strokeAlpha * (1f - (r / maxR) * 0.65f)),
                        radius = r,
                        center = center,
                        style = lineStroke
                    )
                    r += step
                }
            }
            else -> { // pattern_ribbons
                val waves = 7
                val drift = sin(driftPhase) * 14.dp.toPx()
                for (i in 0 until waves) {
                    val yBase = h * (0.14f + i * 0.13f)
                    val path = Path().apply {
                        moveTo(-20f, yBase)
                        cubicTo(
                            w * 0.30f, yBase - 48.dp.toPx() + drift,
                            w * 0.70f, yBase + 48.dp.toPx() - drift,
                            w + 20f, yBase - 16.dp.toPx()
                        )
                    }
                    drawPath(
                        path = path,
                        color = accent.copy(alpha = strokeAlpha * (1.1f - i * 0.08f).coerceAtLeast(0.35f)),
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                }
            }
        }
    }
}
