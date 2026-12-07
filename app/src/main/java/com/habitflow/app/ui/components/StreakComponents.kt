@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.habitflow.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import com.habitflow.app.data.db.HabitKind
import com.habitflow.app.ui.HabitWithStats
import java.util.Locale
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.habitflow.app.ui.glass.HabitFlowGlassSurface
import com.habitflow.app.ui.glass.habitFrostedSurface
import com.habitflow.app.ui.glass.rememberHabitPressScale
import com.habitflow.app.ui.theme.LocalDomainColors
import com.habitflow.app.ui.theme.LocalHabitMotion
import com.habitflow.app.ui.theme.LocalIsDarkTheme
import com.habitflow.app.ui.theme.LocalThemeConfig
import com.habitflow.app.ui.theme.tabular

/**
 * Sleek circular-thumb pill slider replacing the tall vertical Material 1.5 default thumb.
 */
@Composable
fun HabitFlowSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    val cs = MaterialTheme.colorScheme
    val motion = LocalHabitMotion.current
    val clamped = value.coerceIn(valueRange.start, valueRange.endInclusive)
    val state = rememberSliderState(
        value = clamped,
        steps = steps,
        trackRange = valueRange
    )
    LaunchedEffect(clamped) {
        if (!state.isDragging && state.value != clamped) {
            state.value = clamped
        }
    }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val thumbScale by animateFloatAsState(
        targetValue = if ((isPressed || state.isDragging) && !motion.isOff) 1.22f else 1f,
        animationSpec = motion.pressSpec(isPressed || state.isDragging),
        label = "habit_slider_thumb"
    )

    Slider(
        state = state,
        onValueChange = { updated ->
            state.value = updated
            onValueChange(updated)
        },
        interactionSource = interactionSource,
        modifier = modifier.fillMaxWidth(),
        thumb = {
            Box(
                modifier = Modifier.size(28.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .graphicsLayer {
                            scaleX = thumbScale
                            scaleY = thumbScale
                        }
                        .shadow(4.dp, CircleShape)
                        .clip(CircleShape)
                        .background(cs.surfaceContainerLowest)
                        .border(2.5.dp, accentColor, CircleShape)
                )
            }
        },
        track = { sliderState ->
            val themeConfig = LocalThemeConfig.current
            val isDark = LocalIsDarkTheme.current
            val fraction = sliderState.coercedValueAsFraction.coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(9.dp)
                    .clip(CircleShape)
                    .background(
                        cs.surfaceContainerHighest.copy(
                            alpha = if (themeConfig.isGlassActive) (if (isDark) 0.48f else 0.65f) else 0.88f
                        )
                    )
                    .then(
                        if (themeConfig.isGlassActive) {
                            Modifier.border(
                                0.75.dp,
                                Color.White.copy(alpha = if (isDark) 0.22f else 0.65f),
                                CircleShape
                            )
                        } else Modifier
                    )
            ) {
                if (fraction > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(accentColor.copy(alpha = 0.85f), accentColor)
                                )
                            )
                    )
                }
            }
        }
    )
}

@Immutable
data class OptionStripItem(
    val id: String,
    val label: String,
    val tag: String? = null
)

/**
 * Streak-inspired high-contrast segmented pill bar for settings and view filters.
 */
@Composable
fun HabitFlowOptionStrip(
    items: List<OptionStripItem>,
    selectedId: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val motion = LocalHabitMotion.current
    val view = LocalView.current
    val themeConfig = LocalThemeConfig.current
    val isDark = LocalIsDarkTheme.current

    HabitFlowGlassSurface(
        shape = RoundedCornerShape(16.dp),
        tintColor = cs.surfaceContainerLow,
        ensureReadableScrim = true,
        propagateMinConstraints = false,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val isSelected = item.id == selectedId
                val interaction = remember { MutableInteractionSource() }
                val pressScale = rememberHabitPressScale(
                    interactionSource = interaction,
                    pressedScale = 0.95f,
                    label = "opt_strip_${item.id}"
                )
                val pillBg by animateColorAsState(
                    targetValue = when {
                        isSelected && themeConfig.isGlassActive -> cs.primaryContainer.copy(alpha = if (isDark) 0.72f else 0.88f)
                        isSelected -> cs.primaryContainer
                        else -> Color.Transparent
                    },
                    animationSpec = motion.fastEffectsSpec(),
                    label = "opt_bg_${item.id}"
                )
                val fgColor by animateColorAsState(
                    targetValue = if (isSelected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                    animationSpec = motion.fastEffectsSpec(),
                    label = "opt_fg_${item.id}"
                )

                val chipModifier = Modifier
                    .weight(1f)
                    .heightIn(min = 42.dp)
                    .graphicsLayer {
                        scaleX = pressScale
                        scaleY = pressScale
                    }
                    .clip(RoundedCornerShape(12.dp))
                    .background(pillBg)
                    .then(
                        if (isSelected) {
                            Modifier.border(
                                0.85.dp,
                                Brush.linearGradient(
                                    listOf(
                                        Color.White.copy(alpha = if (isDark) 0.34f else 0.75f),
                                        cs.primary.copy(alpha = 0.38f)
                                    )
                                ),
                                RoundedCornerShape(12.dp)
                            )
                        } else Modifier
                    )
                    .clickable(
                        interactionSource = interaction,
                        indication = null,
                        role = Role.Tab
                    ) {
                        if (!isSelected) motion.performHaptic(view)
                        onSelect(item.id)
                    }
                    .semantics { selected = isSelected }
                    .let { if (item.tag != null) it.testTag(item.tag) else it }

                Box(
                    modifier = chipModifier.padding(horizontal = 6.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = fgColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Immutable
data class WeekStripDay(
    val dateString: String,
    val shortDayLabel: String,
    val dayOfMonth: String,
    val completedCount: Int,
    val totalCount: Int
)

/**
 * Interactive 7-day cadence strip inspired by Streak's header calendar row.
 * Tapping any day highlights it for inspection or backfilling.
 */
@Composable
fun InteractiveWeekStrip(
    days: List<WeekStripDay>,
    todayDateString: String,
    selectedDateString: String,
    onSelectDate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val domain = LocalDomainColors.current
    val motion = LocalHabitMotion.current
    val view = LocalView.current

    HabitFlowGlassSurface(
        shape = RoundedCornerShape(22.dp),
        tintColor = cs.surfaceContainerLow,
        ensureReadableScrim = true,
        propagateMinConstraints = false,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            days.forEach { day ->
                val isToday = day.dateString == todayDateString
                val isSelected = day.dateString == selectedDateString
                val isFuture = day.dateString > todayDateString
                val isComplete = day.totalCount > 0 && day.completedCount >= day.totalCount
                val ratio = if (day.totalCount > 0) {
                    (day.completedCount.toFloat() / day.totalCount).coerceIn(0f, 1f)
                } else 0f
                val animatedRatio by animateFloatAsState(
                    targetValue = ratio,
                    animationSpec = motion.spatialSpec(),
                    label = "week_strip_arc_${day.dateString}"
                )
                val accent = if (isComplete) domain.success else cs.primary
                val interaction = remember { MutableInteractionSource() }
                val pressScale = rememberHabitPressScale(
                    interactionSource = interaction,
                    pressedScale = 0.91f,
                    label = "week_day_press_${day.dateString}"
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer {
                            scaleX = pressScale
                            scaleY = pressScale
                            alpha = if (isFuture) 0.42f else 1f
                        }
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (isSelected) accent.copy(alpha = 0.14f) else Color.Transparent
                        )
                        .clickable(
                            enabled = !isFuture,
                            interactionSource = interaction,
                            indication = null
                        ) {
                            motion.performHaptic(view)
                            onSelectDate(day.dateString)
                        }
                        .padding(vertical = 5.dp)
                ) {
                    Text(
                        text = day.shortDayLabel.take(1).uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (isSelected || isToday) accent else cs.onSurfaceVariant
                    )

                    Box(
                        modifier = Modifier.size(34.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isComplete) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(accent),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = day.dayOfMonth,
                                    style = MaterialTheme.typography.labelMedium.tabular().copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color.White
                                )
                            }
                        } else {
                            Canvas(modifier = Modifier.matchParentSize()) {
                                val stroke = 2.6.dp.toPx()
                                val inset = stroke / 2f
                                val arcSize = Size(size.width - stroke, size.height - stroke)
                                val topLeft = Offset(inset, inset)
                                drawArc(
                                    color = if (isToday || isSelected) {
                                        accent.copy(alpha = 0.22f)
                                    } else {
                                        cs.outlineVariant.copy(alpha = 0.35f)
                                    },
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                                )
                                if (animatedRatio > 0.01f) {
                                    drawArc(
                                        color = accent,
                                        startAngle = -90f,
                                        sweepAngle = 360f * animatedRatio,
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = arcSize,
                                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                                    )
                                }
                            }
                            Text(
                                text = day.dayOfMonth,
                                style = MaterialTheme.typography.labelMedium.tabular().copy(
                                    fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.SemiBold
                                ),
                                color = if (isSelected || isToday) accent else cs.onSurface
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(if (isToday) accent else Color.Transparent)
                    )
                }
            }
        }
    }
}

/**
 * Interactive 7-day completion dot row rendered inside habit cards.
 * Tapping any day pill directly toggles completion for that date.
 */
@Composable
fun InteractiveHabitWeekPills(
    last7Days: List<Pair<String, String>>,
    completedDates: Set<String>,
    todayDateString: String,
    accentColor: Color,
    onToggleDate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val motion = LocalHabitMotion.current
    val view = LocalView.current
    val themeConfig = LocalThemeConfig.current
    val isDark = LocalIsDarkTheme.current

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        last7Days.forEach { (dateStr, dayLabel) ->
            val dayDone = dateStr in completedDates
            val isToday = dateStr == todayDateString
            val isFuture = dateStr > todayDateString
            val interaction = remember { MutableInteractionSource() }
            val pressScale = rememberHabitPressScale(
                interactionSource = interaction,
                pressedScale = 0.86f,
                label = "habit_week_dot_$dateStr"
            )
            val pillFill by animateColorAsState(
                targetValue = when {
                    dayDone -> accentColor
                    isToday -> accentColor.copy(alpha = if (themeConfig.isGlassActive) 0.20f else 0.14f)
                    themeConfig.isGlassActive -> cs.surfaceContainerHigh.copy(alpha = if (isDark) 0.44f else 0.62f)
                    else -> cs.surfaceContainerHigh.copy(alpha = 0.85f)
                },
                animationSpec = motion.fastEffectsSpec(),
                label = "habit_week_fill_$dateStr"
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .weight(1f)
                    .graphicsLayer {
                        scaleX = pressScale
                        scaleY = pressScale
                        alpha = if (isFuture) 0.42f else 1f
                    }
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(
                        enabled = !isFuture,
                        interactionSource = interaction,
                        indication = null,
                        role = Role.Checkbox
                    ) {
                        motion.performHaptic(view, isHeroConfirmation = !dayDone)
                        onToggleDate(dateStr)
                    }
                    .padding(vertical = 3.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(pillFill)
                        .border(
                            width = if (isToday && !dayDone) 1.3.dp else if (!dayDone) 0.85.dp else if (themeConfig.isGlassActive) 0.8.dp else 0.dp,
                            color = when {
                                dayDone && themeConfig.isGlassActive -> Color.White.copy(alpha = 0.32f)
                                dayDone -> Color.Transparent
                                isToday -> accentColor.copy(alpha = 0.82f)
                                themeConfig.isGlassActive -> Color.White.copy(alpha = if (isDark) 0.18f else 0.55f)
                                else -> cs.outlineVariant.copy(alpha = 0.42f)
                            },
                            shape = RoundedCornerShape(9.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (dayDone) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "$dayLabel completed",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    } else if (isToday) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(accentColor)
                        )
                    }
                }
                Text(
                    text = dayLabel.take(1).uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = if (isToday || dayDone) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = if (isToday) accentColor else cs.onSurfaceVariant
                )
            }
        }
    }
}

@Immutable
data class StreakStatItem(
    val icon: ImageVector,
    val value: String,
    val label: String,
    val tint: Color
)

/**
 * 3-column mini metric strip inspired by Streak's hero stats row.
 */
@Composable
fun StreakStatPillRow(
    items: List<StreakStatItem>,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { stat ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .habitFrostedSurface(
                        shape = RoundedCornerShape(14.dp),
                        tintColor = cs.surfaceContainerHigh,
                        accentRim = stat.tint
                    )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(stat.tint.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = stat.icon,
                            contentDescription = null,
                            tint = stat.tint,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stat.value,
                            style = MaterialTheme.typography.titleSmall.tabular().copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stat.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = cs.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Slim capsule search pill replacing heavy OutlinedTextField frames across Habits & Tasks.
 */
@Composable
fun CompactSearchPill(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    tag: String,
    modifier: Modifier = Modifier,
    trailingSlot: (@Composable () -> Unit)? = null
) {
    val cs = MaterialTheme.colorScheme

    HabitFlowGlassSurface(
        shape = CircleShape,
        tintColor = cs.surfaceContainerLow,
        ensureReadableScrim = true,
        propagateMinConstraints = false,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 46.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = cs.onSurfaceVariant,
                modifier = Modifier.size(19.dp)
            )
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = cs.onSurface),
                    cursorBrush = SolidColor(cs.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions.Default,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(tag)
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                        tint = cs.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            if (trailingSlot != null) {
                trailingSlot()
            }
        }
    }
}

/**
 * Compact single-row glance tile replacing tall 2x2 Bento squares on Home.
 */
@Composable
fun QuickGlanceDockTile(
    label: String,
    value: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    actionTag: String? = null
) {
    val cs = MaterialTheme.colorScheme
    val motion = LocalHabitMotion.current
    val view = LocalView.current
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberHabitPressScale(interaction, pressedScale = 0.96f, label = "glance_$label")

    HabitFlowGlassSurface(
        shape = RoundedCornerShape(18.dp),
        tintColor = cs.surfaceContainerLow,
        interactive = false,
        ensureReadableScrim = true,
        onClick = {
            motion.performHaptic(view)
            onClick()
        },
        clickRole = Role.Button,
        clickInteractionSource = interaction,
        propagateMinConstraints = false,
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(accentColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
                if (actionLabel != null && onAction != null) {
                    Box(
                        modifier = Modifier
                            .then(if (actionTag != null) Modifier.testTag(actionTag) else Modifier)
                            .habitFrostedSurface(
                                shape = CircleShape,
                                tintColor = accentColor.copy(alpha = 0.24f),
                                accentRim = accentColor
                            )
                            .clickable(role = Role.Button) {
                                motion.performHaptic(view)
                                onAction()
                            }
                    ) {
                        Text(
                            text = actionLabel,
                            style = MaterialTheme.typography.labelSmall.tabular().copy(fontWeight = FontWeight.Bold),
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.tabular().copy(fontWeight = FontWeight.Bold),
                color = cs.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Shared Streak-parity inline controls rendered inside habit cards on Home, Habits, and Detail:
 * quantitative -/+ progress steppers, avoid clean-day/savings readouts, and tappable sub-steps.
 */
@Composable
fun HabitMetricsExtraRow(
    item: HabitWithStats,
    dateString: String,
    accentColor: Color,
    onAdjustAmount: (Double) -> Unit,
    onToggleSubstep: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val domain = LocalDomainColors.current
    val entry = item.completionMap[dateString]

    when (item.habit.parsedKind) {
        HabitKind.QUANTITATIVE -> {
            val currentAmt = entry?.amount ?: 0.0
            val target = item.habit.perDayTarget.coerceAtLeast(1.0)
            val pct = (currentAmt / target).toFloat().coerceIn(0f, 1f)
            val unitSuffix = if (item.habit.unitLabel.isNotBlank()) " ${item.habit.unitLabel}" else ""
            Column(
                modifier = modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${formatMetricDouble(currentAmt)} / ${formatMetricDouble(target)}$unitSuffix",
                        style = MaterialTheme.typography.labelMedium.tabular().copy(fontWeight = FontWeight.SemiBold),
                        color = if (pct >= 1f) domain.success else cs.onSurface
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .habitFrostedSurface(
                                    shape = CircleShape,
                                    tintColor = cs.surfaceContainerHigh,
                                    accentRim = accentColor
                                )
                                .clickable { onAdjustAmount(-item.habit.incrementAmount) }
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease", tint = cs.onSurface, modifier = Modifier.size(14.dp))
                        }
                        Box(
                            modifier = Modifier
                                .habitFrostedSurface(
                                    shape = CircleShape,
                                    tintColor = accentColor.copy(alpha = 0.22f),
                                    accentRim = accentColor
                                )
                                .clickable { onAdjustAmount(item.habit.incrementAmount) }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Add", tint = accentColor, modifier = Modifier.size(14.dp))
                                Text(
                                    text = formatMetricDouble(item.habit.incrementAmount),
                                    style = MaterialTheme.typography.labelSmall.tabular().copy(fontWeight = FontWeight.Bold),
                                    color = accentColor
                                )
                            }
                        }
                    }
                }
                RefinedLinearProgress(progress = pct, height = 4.dp, fillColor = if (pct >= 1f) domain.success else accentColor)
            }
        }
        HabitKind.AVOID -> {
            val relapsedOnDate = entry != null
            FlowRow(
                modifier = modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                MetricBadge(
                    label = if (relapsedOnDate) "Relapsed" else "${item.detailed.cleanDays}d clean",
                    containerColor = if (relapsedOnDate) cs.errorContainer else domain.successContainer,
                    contentColor = if (relapsedOnDate) cs.onErrorContainer else domain.onSuccessContainer
                )
                if (item.detailed.moneySaved > 0.0) {
                    MetricBadge(
                        label = String.format(Locale.US, "%.0f saved", item.detailed.moneySaved),
                        containerColor = accentColor.copy(alpha = 0.16f),
                        contentColor = accentColor
                    )
                }
            }
        }
        HabitKind.POSITIVE -> {
            val steps = item.habit.substeps
            if (steps.isNotEmpty()) {
                val checkedIds = entry?.completedSteps ?: emptySet()
                FlowRow(
                    modifier = modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    steps.forEach { step ->
                        val checked = step.id in checkedIds
                        Box(
                            modifier = Modifier
                                .habitFrostedSurface(
                                    shape = CircleShape,
                                    tintColor = if (checked) accentColor.copy(alpha = 0.22f) else cs.surfaceContainer,
                                    accentRim = if (checked) accentColor else Color.Transparent
                                )
                                .clickable { onToggleSubstep(step.id) }
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (checked) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = accentColor, modifier = Modifier.size(12.dp))
                                }
                                Text(
                                    text = step.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (checked) accentColor else cs.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatMetricDouble(v: Double): String {
    return if (v % 1.0 == 0.0) v.toInt().toString()
    else String.format(Locale.US, "%.1f", v)
}

@Immutable
data class AnimatedChartBar(
    val id: String,
    val label: String,
    val valueText: String,
    val ratio: Float,
    val isHighlighted: Boolean = false,
    val isComplete: Boolean = false
)

/**
 * Shared spring-animated vertical bar chart with frosted pill tracks, vertical gradient fill,
 * top count labels, and optional tap-to-inspect callbacks (reused across Home & Monthly).
 */
@Composable
fun AnimatedRhythmBarChart(
    bars: List<AnimatedChartBar>,
    accentColor: Color,
    modifier: Modifier = Modifier,
    barHeight: Dp = 74.dp,
    completeColor: Color = LocalDomainColors.current.success,
    onBarClick: ((String) -> Unit)? = null
) {
    val cs = MaterialTheme.colorScheme
    val motion = LocalHabitMotion.current
    val view = LocalView.current
    val themeConfig = LocalThemeConfig.current
    val isDark = LocalIsDarkTheme.current

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        bars.forEach { bar ->
            val animRatio by animateFloatAsState(
                targetValue = bar.ratio.coerceIn(0f, 1f),
                animationSpec = motion.spatialSpec(),
                label = "chart_bar_${bar.id}"
            )
            val fillTint = if (bar.isComplete) completeColor else accentColor
            val activeAlpha = when {
                bar.isComplete || bar.isHighlighted -> 1f
                bar.ratio > 0f -> 0.56f
                else -> 0.2f
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .then(
                        if (onBarClick != null) {
                            Modifier.clickable {
                                motion.performHaptic(view)
                                onBarClick(bar.id)
                            }
                        } else Modifier
                    )
                    .padding(vertical = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = bar.valueText,
                    style = MaterialTheme.typography.labelSmall.tabular().copy(
                        fontWeight = if (bar.isHighlighted || bar.isComplete) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = when {
                        bar.isComplete -> completeColor
                        bar.isHighlighted -> accentColor
                        else -> cs.onSurfaceVariant
                    },
                    maxLines = 1
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(barHeight)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (themeConfig.isGlassActive) {
                                cs.surfaceContainerHigh.copy(alpha = if (isDark) 0.45f else 0.62f)
                            } else {
                                cs.surfaceContainer
                            }
                        )
                        .border(
                            width = 0.75.dp,
                            color = if (bar.isHighlighted) {
                                fillTint.copy(alpha = 0.42f)
                            } else {
                                cs.outlineVariant.copy(alpha = if (isDark) 0.24f else 0.35f)
                            },
                            shape = RoundedCornerShape(10.dp)
                        ),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    if (animRatio > 0.01f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(animRatio.coerceAtLeast(0.11f))
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            fillTint.copy(alpha = activeAlpha),
                                            fillTint.copy(alpha = (activeAlpha * 0.76f).coerceIn(0.25f, 1f))
                                        )
                                    )
                                )
                        )
                    }
                }
                Text(
                    text = bar.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (bar.isHighlighted) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = if (bar.isHighlighted) accentColor else cs.onSurfaceVariant,
                    maxLines = 1,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Segmented Streak-parity habit strength progress meter with milestone tier label
 * (`Building -> Steady -> Strong -> Unbreakable`).
 */
@Composable
fun HabitStrengthMeter(
    strengthPct: Int,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val domain = LocalDomainColors.current
    val motion = LocalHabitMotion.current
    val pct = strengthPct.coerceIn(0, 100)
    val animatedPct by animateFloatAsState(
        targetValue = pct / 100f,
        animationSpec = motion.spatialSpec(),
        label = "habit_strength_meter"
    )
    val tierLabel = when {
        pct >= 90 -> "Unbreakable"
        pct >= 70 -> "Strong"
        pct >= 45 -> "Steady"
        pct >= 20 -> "Building"
        else -> "Just started"
    }
    val tierColor = if (pct >= 70) domain.success else accentColor

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "HABIT STRENGTH",
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant
            )
            Box(
                modifier = Modifier.habitFrostedSurface(
                    shape = CircleShape,
                    tintColor = tierColor.copy(alpha = 0.22f),
                    accentRim = tierColor
                )
            ) {
                Text(
                    text = "$tierLabel • $pct%",
                    style = MaterialTheme.typography.labelSmall.tabular().copy(fontWeight = FontWeight.Bold),
                    color = tierColor,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            listOf(0.25f, 0.50f, 0.75f, 1.0f).forEachIndexed { idx, threshold ->
                val segStart = idx * 0.25f
                val segFill = ((animatedPct - segStart) / 0.25f).coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(cs.surfaceContainerHigh.copy(alpha = 0.65f))
                ) {
                    if (segFill > 0.01f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(segFill)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(
                                    if (animatedPct >= threshold - 0.01f && pct >= 70) domain.success else accentColor
                                )
                        )
                    }
                }
            }
        }
    }
}
