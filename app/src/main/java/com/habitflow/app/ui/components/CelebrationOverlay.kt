package com.habitflow.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class ConfettiPiece(
    val originXFrac: Float,
    val originYFrac: Float,
    val vx: Float,
    val vy: Float,
    val sizePx: Float,
    val rotationDeg: Float,
    val spinSpeed: Float,
    val color: Color,
    val isCircle: Boolean
)

/**
 * High-FPS non-blocking Canvas confetti burst overlay triggered on milestone or all-done check-ins.
 */
@Composable
fun CelebrationOverlay(
    triggerKey: Int,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    if (triggerKey <= 0) return

    var active by remember { mutableStateOf(false) }
    val progress = remember { Animatable(0f) }

    val particles = remember(triggerKey, accentColor) {
        val rng = Random(triggerKey * 9973 + 31)
        val palette = listOf(
            accentColor,
            Color(0xFF4ADE80),
            Color(0xFF60A5FA),
            Color(0xFFFBBF24),
            Color(0xFFF472B6),
            Color(0xFFA78BFA)
        )
        List(58) {
            val angle = rng.nextDouble(-PI * 0.88, -PI * 0.12)
            val speed = 420f + rng.nextFloat() * 760f
            ConfettiPiece(
                originXFrac = 0.25f + rng.nextFloat() * 0.5f,
                originYFrac = 0.34f + rng.nextFloat() * 0.14f,
                vx = (cos(angle) * speed).toFloat(),
                vy = (sin(angle) * speed).toFloat(),
                sizePx = 10f + rng.nextFloat() * 14f,
                rotationDeg = rng.nextFloat() * 360f,
                spinSpeed = (rng.nextFloat() - 0.5f) * 540f,
                color = palette[it % palette.size],
                isCircle = it % 4 == 0
            )
        }
    }

    LaunchedEffect(triggerKey) {
        active = true
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1600, easing = LinearOutSlowInEasing)
        )
        active = false
    }

    if (!active) return

    val t = progress.value
    val fade = if (t < 0.72f) 1f else ((1f - t) / 0.28f).coerceIn(0f, 1f)

    Canvas(modifier = modifier.fillMaxSize()) {
        val gravity = 1550f
        val sec = t * 1.6f
        for (p in particles) {
            val x = p.originXFrac * size.width + p.vx * sec
            val y = p.originYFrac * size.height + p.vy * sec + 0.5f * gravity * sec * sec
            if (y > size.height + 40f || x < -40f || x > size.width + 40f) continue
            val col = p.color.copy(alpha = fade * 0.92f)
            if (p.isCircle) {
                drawCircle(
                    color = col,
                    radius = p.sizePx * 0.45f,
                    center = Offset(x, y)
                )
            } else {
                rotate(degrees = p.rotationDeg + p.spinSpeed * sec, pivot = Offset(x, y)) {
                    drawRect(
                        color = col,
                        topLeft = Offset(x - p.sizePx * 0.5f, y - p.sizePx * 0.32f),
                        size = Size(p.sizePx, p.sizePx * 0.62f)
                    )
                }
            }
        }
    }
}
