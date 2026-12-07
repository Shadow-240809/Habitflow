package com.habitflow.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habitflow.app.ui.theme.LocalHabitMotion
import kotlinx.coroutines.launch

/**
 * HabitFlow "Habit Stack" mark: two rounded panes with the overlap cut out.
 * Tap it and the panes squeeze together, then spring back.
 * Colour comes from the theme by default, so it follows dynamic and custom colours.
 */
@Composable
fun HabitFlowMark(
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
    color: Color = MaterialTheme.colorScheme.primary,
    bouncy: Boolean = true,
) {
    val motion = LocalHabitMotion.current
    val allowBounce = bouncy && !motion.isOff
    val scope = rememberCoroutineScope()
    val a = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val b = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val bounce = spring<Offset>(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium)

    Canvas(
        modifier = modifier
            .size(size)
            .pointerInput(allowBounce) {
                if (allowBounce) detectTapGestures {
                    scope.launch { a.snapTo(Offset(14f, 14f)); a.animateTo(Offset.Zero, bounce) }
                    scope.launch { b.snapTo(Offset(-14f, -14f)); b.animateTo(Offset.Zero, bounce) }
                }
            }
    ) {
        val s = this.size.minDimension / 256f
        fun pane(x: Float, y: Float, o: Offset) = RoundRect(
            Rect(Offset((x + o.x) * s, (y + o.y) * s), Size(134f * s, 134f * s)),
            CornerRadius(38f * s),
        )
        val path = Path().apply {
            fillType = PathFillType.EvenOdd // the overlap becomes the cut-out
            addRoundRect(pane(40f, 40f, a.value))
            addRoundRect(pane(82f, 82f, b.value))
        }
        drawPath(path, color)
    }
}

/**
 * Framed gradient squircle presentation of [HabitFlowMark] matching HabitFlow's launcher badge.
 */
@Composable
fun HabitFlowBrandBadge(
    modifier: Modifier = Modifier,
    size: Dp = 76.dp,
    bouncy: Boolean = true
) {
    val shape = RoundedCornerShape(size * 0.28f)
    val badgeBrush = remember {
        Brush.linearGradient(
            colors = listOf(Color(0xFF3D5AFE), Color(0xFF14C8B4))
        )
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(badgeBrush)
            .border(1.dp, Color.White.copy(alpha = 0.40f), shape),
        contentAlignment = Alignment.Center
    ) {
        HabitFlowMark(
            size = size * 0.64f,
            color = Color.White.copy(alpha = 0.94f),
            bouncy = bouncy
        )
    }
}
