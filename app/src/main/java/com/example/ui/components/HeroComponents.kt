package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalHabitMotion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Curated per-habit icon registry for HabitFlow.
 */
data class HabitIconSpec(val key: String, val label: String, val icon: ImageVector)

val HABIT_ICONS: List<HabitIconSpec> = listOf(
    HabitIconSpec("meditate", "Mindfulness", Icons.Rounded.SelfImprovement),
    HabitIconSpec("book", "Reading", Icons.Rounded.Book),
    HabitIconSpec("fitness", "Workout", Icons.Rounded.FitnessCenter),
    HabitIconSpec("run", "Walk / Run", Icons.Rounded.DirectionsRun),
    HabitIconSpec("water", "Hydration", Icons.Rounded.WaterDrop),
    HabitIconSpec("code", "Study / Code", Icons.Rounded.Code),
    HabitIconSpec("sleep", "Sleep", Icons.Rounded.Bedtime),
    HabitIconSpec("sun", "Morning", Icons.Rounded.WbSunny),
    HabitIconSpec("spa", "Wellness", Icons.Rounded.Spa),
    HabitIconSpec("music", "Creative", Icons.Rounded.MusicNote),
    HabitIconSpec("spark", "Focus", Icons.Rounded.AutoAwesome),
    HabitIconSpec("target", "Goal", Icons.Rounded.TrackChanges)
)

fun habitIconForKey(key: String): ImageVector =
    HABIT_ICONS.find { it.key.equals(key, ignoreCase = true) }?.icon ?: Icons.Rounded.TrackChanges

/**
 * Hero Habit Completion Check Button (< 600ms):
 * Morphs from a circle to a rounded square, fills smoothly, fires a haptic,
 * and emits a crisp burst of particles radiating outward on completion.
 */
@Composable
fun HeroHabitCheckButton(
    checked: Boolean,
    accentColor: Color,
    habitTitle: String,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp
) {
    val motion = LocalHabitMotion.current
    val view = LocalView.current
    val colorScheme = MaterialTheme.colorScheme

    var burstKey by remember { mutableIntStateOf(0) }
    val burstProgress = remember { Animatable(1f) }

    LaunchedEffect(burstKey) {
        if (burstKey > 0 && !motion.isReducedOrOff) {
            burstProgress.snapTo(0f)
            burstProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = motion.durationMs(480).coerceIn(120, 560),
                    easing = LinearEasing
                )
            )
        }
    }

    // Morph circle (50% radius) -> rounded square (14.dp)
    val cornerRadius by animateDpAsState(
        targetValue = if (checked) 14.dp else size / 2f,
        animationSpec = motion.fastSpatialSpec(),
        label = "hero_check_morph"
    )
    val scale by animateFloatAsState(
        targetValue = if (checked) 1.0f else 0.96f,
        animationSpec = motion.fastSpatialSpec(),
        label = "hero_check_scale"
    )
    val fillColor by animateColorAsState(
        targetValue = if (checked) accentColor else colorScheme.surfaceContainerHigh,
        animationSpec = motion.fastEffectsSpec(),
        label = "hero_check_fill"
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) accentColor else colorScheme.outline,
        animationSpec = motion.fastEffectsSpec(),
        label = "hero_check_border"
    )

    val particleColors = listOf(
        accentColor,
        colorScheme.primary,
        colorScheme.tertiary,
        colorScheme.secondary
    )

    Box(
        modifier = modifier.size(size + 14.dp),
        contentAlignment = Alignment.Center
    ) {
        // Particle burst layer (plays < 550ms on completion)
        if (burstProgress.value < 0.99f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val p = burstProgress.value
                val alpha = (1f - p).coerceIn(0f, 1f)
                val center = Offset(this.size.width / 2f, this.size.height / 2f)
                val maxR = this.size.minDimension * 0.48f
                val count = 10
                for (i in 0 until count) {
                    val angle = (2.0 * PI * i / count) + 0.25
                    val dist = (size.toPx() * 0.36f) + maxR * p
                    val cx = center.x + (cos(angle) * dist).toFloat()
                    val cy = center.y + (sin(angle) * dist).toFloat()
                    val r = (4.5f * (1f - p * 0.65f)).dp.toPx()
                    drawCircle(
                        color = particleColors[i % particleColors.size].copy(alpha = alpha),
                        radius = r,
                        center = Offset(cx, cy)
                    )
                }
            }
        }

        val shape = RoundedCornerShape(cornerRadius)
        Surface(
            shape = shape,
            color = fillColor,
            border = BorderStroke(if (checked) 0.dp else 2.dp, borderColor),
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(shape)
                .semantics {
                    contentDescription = if (checked) "Mark $habitTitle incomplete" else "Complete $habitTitle"
                    stateDescription = if (checked) "Completed" else "Not completed"
                }
                .clickable(role = Role.Checkbox) {
                    if (!checked) {
                        burstKey++
                        motion.performHaptic(view, isHeroConfirmation = true)
                    } else {
                        motion.performHaptic(view, isHeroConfirmation = false)
                    }
                    onToggle()
                }
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (checked) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(size * 0.50f)
                    )
                }
            }
        }
    }
}

/**
 * Rolling odometer-style animated counter for streaks & daily totals.
 */
@Composable
fun OdometerCounter(
    count: Int,
    suffix: String = "",
    style: TextStyle = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
    color: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier
) {
    val motion = LocalHabitMotion.current
    val digits = count.toString()

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        digits.forEachIndexed { index, ch ->
            AnimatedContent(
                targetState = ch,
                transitionSpec = {
                    if (motion.isOff) {
                        fadeIn(motion.fastEffectsSpec()) togetherWith fadeOut(motion.fastEffectsSpec())
                    } else {
                        val up = targetState >= initialState
                        (slideInVertically(motion.fastSpatialSpec()) { if (up) it else -it } + fadeIn(motion.fastEffectsSpec())) togetherWith
                            (slideOutVertically(motion.fastSpatialSpec()) { if (up) -it else it } + fadeOut(motion.fastEffectsSpec()))
                    }
                },
                label = "odometer_digit_$index"
            ) { digit ->
                Text(text = digit.toString(), style = style, color = color)
            }
        }
        if (suffix.isNotEmpty()) {
            Text(text = suffix, style = style, color = color)
        }
    }
}

/**
 * Gentle looping empty state illustration that pauses cleanly when Motion is Reduced or Off.
 */
@Composable
fun GentleEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    val motion = LocalHabitMotion.current
    val colorScheme = MaterialTheme.colorScheme

    val floatOffsetY = if (!motion.isReducedOrOff) {
        val transition = rememberInfiniteTransition(label = "empty_float")
        val y by transition.animateFloat(
            initialValue = -5f,
            targetValue = 5f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = motion.durationMs(2400).coerceAtLeast(600), easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "empty_float_y"
        )
        y
    } else {
        0f
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = colorScheme.primaryContainer,
            modifier = Modifier
                .size(68.dp)
                .graphicsLayer { translationY = floatOffsetY }
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(34.dp)
                )
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (action != null) {
            Spacer(modifier = Modifier.height(4.dp))
            action()
        }
    }
}
