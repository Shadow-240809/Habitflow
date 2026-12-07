package com.habitflow.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habitflow.app.ui.theme.LocalDomainColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class OnboardingArtType {
    WELCOME_RHYTHM,
    PERSONAL_HORIZON,
    HABIT_MATRIX,
    APPEARANCE_PRISM,
    QUIET_REMINDERS,
    READY_COMPASS
}

enum class EmptyStateArtType {
    HABITS,
    ROUTINE,
    TASKS,
    HYDRATION,
    ANALYTICS
}

/**
 * Clean geometric vector Canvas artwork for HabitFlow 3.0 Onboarding steps.
 * Crisp at every density, automatically harmonized to the user's live theme palette.
 */
@Composable
fun GeometricOnboardingArtwork(
    type: OnboardingArtType,
    modifier: Modifier = Modifier,
    size: Dp = 156.dp
) {
    val cs = MaterialTheme.colorScheme
    val domain = LocalDomainColors.current

    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "Geometric illustration for ${type.name.lowercase().replace('_', ' ')}" }
    ) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val r = minOf(w, h) * 0.42f

        when (type) {
            OnboardingArtType.WELCOME_RHYTHM -> {
                // Architectural concentric rhythm rings + aligned center cadence nodes
                drawCircle(
                    color = cs.primaryContainer.copy(alpha = 0.55f),
                    radius = r,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = cs.primary.copy(alpha = 0.22f),
                    radius = r * 0.72f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.6.dp.toPx())
                )
                drawArc(
                    color = cs.primary,
                    startAngle = -110f,
                    sweepAngle = 225f,
                    useCenter = false,
                    topLeft = Offset(cx - r * 0.72f, cy - r * 0.72f),
                    size = Size(r * 1.44f, r * 1.44f),
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = cs.tertiary,
                    startAngle = 140f,
                    sweepAngle = 72f,
                    useCenter = false,
                    topLeft = Offset(cx - r * 0.45f, cy - r * 0.45f),
                    size = Size(r * 0.90f, r * 0.90f),
                    style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                )
                drawCircle(
                    color = cs.primary,
                    radius = r * 0.14f,
                    center = Offset(cx, cy)
                )
                // Three subtle orbital markers
                for (i in 0..2) {
                    val angle = (-60f + i * 120f) * (PI / 180.0)
                    val px = cx + (cos(angle) * r * 0.96f).toFloat()
                    val py = cy + (sin(angle) * r * 0.96f).toFloat()
                    drawCircle(
                        color = if (i == 0) cs.primary else cs.secondary.copy(alpha = 0.55f),
                        radius = 4.dp.toPx(),
                        center = Offset(px, py)
                    )
                }
            }

            OnboardingArtType.PERSONAL_HORIZON -> {
                // Minimalist sunrise horizon arc over calm layered lines
                drawCircle(
                    color = cs.secondaryContainer.copy(alpha = 0.55f),
                    radius = r * 0.92f,
                    center = Offset(cx, cy)
                )
                drawArc(
                    color = cs.primary,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(cx - r * 0.46f, cy - r * 0.34f),
                    size = Size(r * 0.92f, r * 0.92f)
                )
                drawArc(
                    color = cs.tertiary.copy(alpha = 0.45f),
                    startAngle = 195f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(cx - r * 0.68f, cy - r * 0.56f),
                    size = Size(r * 1.36f, r * 1.36f),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
                val horizonY = cy + r * 0.16f
                drawLine(
                    color = cs.onSurface.copy(alpha = 0.65f),
                    start = Offset(cx - r * 0.78f, horizonY),
                    end = Offset(cx + r * 0.78f, horizonY),
                    strokeWidth = 2.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = cs.outline.copy(alpha = 0.45f),
                    start = Offset(cx - r * 0.52f, horizonY + r * 0.22f),
                    end = Offset(cx + r * 0.52f, horizonY + r * 0.22f),
                    strokeWidth = 1.8.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = cs.outline.copy(alpha = 0.28f),
                    start = Offset(cx - r * 0.30f, horizonY + r * 0.40f),
                    end = Offset(cx + r * 0.30f, horizonY + r * 0.40f),
                    strokeWidth = 1.6.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            OnboardingArtType.HABIT_MATRIX -> {
                // Clean 3x3 geometric cadence grid showing consistency rhythm
                val gridSize = r * 1.56f
                val gap = gridSize * 0.10f
                val cell = (gridSize - gap * 2f) / 3f
                val startX = cx - gridSize / 2f
                val startY = cy - gridSize / 2f
                val intensities = listOf(
                    0.95f, 0.45f, 0.90f,
                    0.85f, 0.95f, 0.25f,
                    0.35f, 0.88f, 1.0f
                )
                for (row in 0..2) {
                    for (col in 0..2) {
                        val idx = row * 3 + col
                        val intensity = intensities[idx]
                        val fill = when {
                            intensity >= 0.95f -> cs.primary
                            intensity >= 0.80f -> cs.primary.copy(alpha = 0.65f)
                            intensity >= 0.40f -> cs.tertiaryContainer
                            else -> cs.surfaceContainerHighest
                        }
                        drawRoundRect(
                            color = fill,
                            topLeft = Offset(startX + col * (cell + gap), startY + row * (cell + gap)),
                            size = Size(cell, cell),
                            cornerRadius = CornerRadius(cell * 0.28f, cell * 0.28f)
                        )
                    }
                }
            }

            OnboardingArtType.APPEARANCE_PRISM -> {
                // Overlapping geometric tonal swatches representing full theme customization
                val cardW = r * 0.95f
                val cardH = r * 1.28f
                drawRoundRect(
                    color = cs.tertiaryContainer,
                    topLeft = Offset(cx - cardW * 0.82f, cy - cardH * 0.42f),
                    size = Size(cardW, cardH),
                    cornerRadius = CornerRadius(16.dp.toPx())
                )
                drawRoundRect(
                    color = cs.secondaryContainer,
                    topLeft = Offset(cx - cardW * 0.18f, cy - cardH * 0.56f),
                    size = Size(cardW, cardH),
                    cornerRadius = CornerRadius(16.dp.toPx())
                )
                drawRoundRect(
                    color = cs.primary,
                    topLeft = Offset(cx - cardW * 0.50f, cy - cardH * 0.36f),
                    size = Size(cardW, cardH * 0.92f),
                    cornerRadius = CornerRadius(16.dp.toPx())
                )
                // Clean inner line accents on center swatch
                drawCircle(
                    color = cs.onPrimary.copy(alpha = 0.92f),
                    radius = r * 0.16f,
                    center = Offset(cx, cy - r * 0.08f)
                )
                drawLine(
                    color = cs.onPrimary.copy(alpha = 0.72f),
                    start = Offset(cx - r * 0.24f, cy + r * 0.24f),
                    end = Offset(cx + r * 0.24f, cy + r * 0.24f),
                    strokeWidth = 2.4.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            OnboardingArtType.QUIET_REMINDERS -> {
                // Calm ripple waves around a minimalist chime node
                drawCircle(
                    color = cs.primaryContainer.copy(alpha = 0.35f),
                    radius = r * 0.98f,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = cs.primary.copy(alpha = 0.26f),
                    radius = r * 0.72f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.6.dp.toPx())
                )
                drawCircle(
                    color = cs.primary.copy(alpha = 0.48f),
                    radius = r * 0.46f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.dp.toPx())
                )
                drawCircle(
                    color = cs.primary,
                    radius = r * 0.22f,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = domain.success,
                    radius = 5.5.dp.toPx(),
                    center = Offset(cx + r * 0.52f, cy - r * 0.52f)
                )
            }

            OnboardingArtType.READY_COMPASS -> {
                // Crisp geometric checkmark emblem inside an architectural ring
                drawCircle(
                    color = domain.successContainer.copy(alpha = 0.78f),
                    radius = r * 0.92f,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = domain.success.copy(alpha = 0.35f),
                    radius = r * 0.68f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.dp.toPx())
                )
                val checkPath = Path().apply {
                    moveTo(cx - r * 0.30f, cy + r * 0.02f)
                    lineTo(cx - r * 0.07f, cy + r * 0.25f)
                    lineTo(cx + r * 0.34f, cy - r * 0.22f)
                }
                drawPath(
                    path = checkPath,
                    color = domain.success,
                    style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
    }
}

/**
 * Minimal, crisp geometric vector empty state without distracting infinite animations.
 */
@Composable
fun GeometricEmptyState(
    artType: EmptyStateArtType,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    val cs = MaterialTheme.colorScheme
    val domain = LocalDomainColors.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Canvas(
            modifier = Modifier
                .size(88.dp)
                .semantics { contentDescription = "$title illustration" }
        ) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val r = minOf(w, h) * 0.42f

            drawCircle(
                color = cs.surfaceContainerHigh,
                radius = r,
                center = Offset(cx, cy)
            )
            when (artType) {
                EmptyStateArtType.HABITS -> {
                    drawArc(
                        color = cs.primary,
                        startAngle = -90f,
                        sweepAngle = 240f,
                        useCenter = false,
                        topLeft = Offset(cx - r * 0.62f, cy - r * 0.62f),
                        size = Size(r * 1.24f, r * 1.24f),
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawCircle(color = cs.primary, radius = 5.dp.toPx(), center = Offset(cx, cy))
                }
                EmptyStateArtType.ROUTINE -> {
                    drawLine(
                        color = cs.outline.copy(alpha = 0.55f),
                        start = Offset(cx, cy - r * 0.55f),
                        end = Offset(cx, cy + r * 0.55f),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawCircle(color = cs.primary, radius = 4.5.dp.toPx(), center = Offset(cx, cy - r * 0.35f))
                    drawCircle(color = cs.tertiary, radius = 4.5.dp.toPx(), center = Offset(cx, cy))
                    drawCircle(color = cs.secondary, radius = 4.5.dp.toPx(), center = Offset(cx, cy + r * 0.35f))
                }
                EmptyStateArtType.TASKS -> {
                    val p = Path().apply {
                        moveTo(cx - r * 0.34f, cy)
                        lineTo(cx - r * 0.08f, cy + r * 0.26f)
                        lineTo(cx + r * 0.38f, cy - r * 0.24f)
                    }
                    drawPath(p, color = domain.success, style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round))
                }
                EmptyStateArtType.HYDRATION -> {
                    drawArc(
                        color = domain.hydration,
                        startAngle = 15f,
                        sweepAngle = 150f,
                        useCenter = true,
                        topLeft = Offset(cx - r * 0.55f, cy - r * 0.55f),
                        size = Size(r * 1.1f, r * 1.1f)
                    )
                    drawCircle(
                        color = domain.hydration,
                        radius = r * 0.55f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
                EmptyStateArtType.ANALYTICS -> {
                    val barW = r * 0.22f
                    val heights = listOf(0.45f, 0.80f, 0.62f)
                    heights.forEachIndexed { idx, frac ->
                        val bx = cx - r * 0.45f + idx * (barW + r * 0.14f)
                        val bh = r * frac
                        drawRoundRect(
                            color = if (idx == 1) cs.primary else cs.primary.copy(alpha = 0.45f),
                            topLeft = Offset(bx, cy + r * 0.42f - bh),
                            size = Size(barW, bh),
                            cornerRadius = CornerRadius(4.dp.toPx())
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = cs.onSurface,
            textAlign = TextAlign.Center
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = cs.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (action != null) {
            Spacer(modifier = Modifier.height(6.dp))
            action()
        }
    }
}
