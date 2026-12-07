@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.habitflow.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonColors
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.habitflow.app.ui.theme.HctSchemeGenerator
import com.habitflow.app.ui.theme.LocalHabitMotion

@Composable
fun rememberHarmonizedColor(
    color: Color,
    primary: Color = MaterialTheme.colorScheme.primary
): Color = remember(color, primary) {
    HctSchemeGenerator.harmonize(color, primary)
}

@Composable
fun ExpressiveWavyLinearProgressIndicator(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    strokeWidth: Dp = 4.dp,
    wavelength: Dp = 24.dp
) {
    val motion = LocalHabitMotion.current
    val clamped = progress.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = clamped,
        animationSpec = motion.spatialSpec(),
        label = "m3_wavy_linear_progress"
    )
    val density = LocalDensity.current
    val strokePx = with(density) { strokeWidth.toPx() }
    val strokeSpec = remember(strokePx) { Stroke(width = strokePx, cap = StrokeCap.Round) }

    LinearWavyProgressIndicator(
        progress = { animatedProgress.coerceIn(0f, 1f) },
        modifier = modifier.fillMaxWidth(),
        color = color,
        trackColor = trackColor,
        stroke = strokeSpec,
        trackStroke = strokeSpec,
        wavelength = wavelength
    )
}

@Composable
fun ExpressiveWavyCircularProgressIndicator(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    strokeWidth: Dp = 5.dp,
    wavelength: Dp = 18.dp
) {
    val motion = LocalHabitMotion.current
    val clamped = progress.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = clamped,
        animationSpec = motion.spatialSpec(),
        label = "m3_wavy_circular_progress"
    )
    val density = LocalDensity.current
    val strokePx = with(density) { strokeWidth.toPx() }
    val strokeSpec = remember(strokePx) { Stroke(width = strokePx, cap = StrokeCap.Round) }

    CircularWavyProgressIndicator(
        progress = { animatedProgress.coerceIn(0f, 1f) },
        modifier = modifier,
        color = color,
        trackColor = trackColor,
        stroke = strokeSpec,
        trackStroke = strokeSpec,
        wavelength = wavelength
    )
}

@Composable
fun ExpressiveLoadingIndicator(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    containerColor: Color = Color.Transparent,
    size: Dp = 44.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .then(
                if (containerColor != Color.Transparent) {
                    Modifier.clip(CircleShape).background(containerColor)
                } else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        LoadingIndicator(
            modifier = Modifier.size(size),
            color = color
        )
    }
}

@Immutable
data class ExpressiveSegmentItem(
    val id: String,
    val label: String,
    val icon: ImageVector? = null
)

@Composable
fun ExpressiveButtonGroup(
    items: List<ExpressiveSegmentItem>,
    selectedId: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val motion = LocalHabitMotion.current
    val view = LocalView.current
    val colorScheme = MaterialTheme.colorScheme

    Row(
        modifier = modifier.testTag("expressive_m3_button_group"),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEachIndexed { index, item ->
            val isSelected = item.id == selectedId
            val shapes = when {
                items.size == 1 -> ToggleButtonDefaults.shapesFor(40.dp)
                index == 0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                index == items.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
            }

            ToggleButton(
                checked = isSelected,
                onCheckedChange = { checked ->
                    if (checked) {
                        motion.performHaptic(view)
                        onSelect(item.id)
                    }
                },
                shapes = shapes,
                colors = ToggleButtonColors(
                    containerColor = colorScheme.surfaceContainerHigh,
                    contentColor = colorScheme.onSurfaceVariant,
                    disabledContainerColor = colorScheme.surfaceContainer,
                    disabledContentColor = colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    checkedContainerColor = colorScheme.secondaryContainer,
                    checkedContentColor = colorScheme.onSecondaryContainer
                ),
                border = if (isSelected) null else BorderStroke(1.dp, colorScheme.outlineVariant),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .testTag("expressive_segment_${item.id}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (item.icon != null) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun ExpressiveMorphingChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    val motion = LocalHabitMotion.current
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val colorScheme = MaterialTheme.colorScheme

    val cornerRadius by animateDpAsState(
        targetValue = when {
            isPressed && !motion.isOff -> 10.dp
            selected -> 20.dp
            else -> 12.dp
        },
        animationSpec = motion.fastSpatialSpec(),
        label = "chip_corner"
    )
    val scale by animateFloatAsState(
        targetValue = if (isPressed && !motion.isOff) 0.95f else 1f,
        animationSpec = motion.fastSpatialSpec(),
        label = "chip_scale"
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) colorScheme.secondaryContainer else colorScheme.surfaceContainerLow,
        animationSpec = motion.fastEffectsSpec(),
        label = "chip_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) Color.Transparent else colorScheme.outlineVariant,
        animationSpec = motion.fastEffectsSpec(),
        label = "chip_border"
    )
    val fgColor by animateColorAsState(
        targetValue = if (selected) colorScheme.onSecondaryContainer else colorScheme.onSurfaceVariant,
        animationSpec = motion.fastEffectsSpec(),
        label = "chip_fg"
    )

    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .heightIn(min = 42.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(bgColor)
            .border(1.dp, borderColor, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = accentColor)
            ) {
                motion.performHaptic(view)
                onClick()
            }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.5.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                ),
                color = fgColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
