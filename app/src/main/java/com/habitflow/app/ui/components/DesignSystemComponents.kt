package com.habitflow.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.habitflow.app.ui.glass.HabitCard
import com.habitflow.app.ui.glass.HabitFlowGlassSegmentedControl
import com.habitflow.app.ui.glass.habitFrostedSurface
import com.habitflow.app.ui.theme.LocalHabitMotion
import com.habitflow.app.ui.theme.LocalIsDarkTheme
import com.habitflow.app.ui.theme.LocalThemeConfig
import com.habitflow.app.ui.theme.tabular

/**
 * Consistent botanical screen header with a quiet accent marker and accessible page heading.
 */
@Composable
fun EditorialScreenHeader(
    eyebrow: String,
    title: String,
    modifier: Modifier = Modifier,
    leading: (@Composable RowScope.() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leading != null) {
            Row(
                modifier = Modifier.padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                content = leading
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(14.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(cs.primary)
                )
                Text(
                    text = eyebrow,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.85.sp
                    ),
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = cs.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() }
            )
        }
        if (trailing != null) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                content = trailing
            )
        }
    }
}

/**
 * Quiet section header with optional right-side action link.
 */
@Composable
fun SectionLabel(
    title: String,
    modifier: Modifier = Modifier,
    badgeText: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = cs.onSurface
            )
            if (!badgeText.isNullOrBlank()) {
                Box(
                    modifier = Modifier.habitFrostedSurface(
                        shape = CircleShape,
                        tintColor = cs.surfaceContainerHigh,
                        accentRim = cs.primary
                    )
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.tabular().copy(fontWeight = FontWeight.SemiBold),
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }
        if (actionLabel != null && onAction != null) {
            TextButton(
                onClick = onAction,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = cs.primary
                )
            }
        }
    }
}

/**
 * Crisp linear progress bar with smooth animated fill and subtle rounded track.
 * Avoids visual overload from repetitive circular rings.
 */
@Composable
fun RefinedLinearProgress(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
    fillColor: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest
) {
    val motion = LocalHabitMotion.current
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = motion.spatialSpec(),
        label = "refined_linear_progress"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(trackColor)
    ) {
        if (animated > 0.005f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animated)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(fillColor)
            )
        }
    }
}

/**
 * Restrained tabular-numeral pill for streaks, percentages, or compact summaries.
 */
@Composable
fun MetricBadge(
    label: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    val themeConfig = LocalThemeConfig.current
    val contentRow: @Composable () -> Unit = {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.tabular(),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
    if (themeConfig.isGlassActive) {
        Box(
            modifier = modifier.habitFrostedSurface(
                shape = CircleShape,
                tintColor = containerColor,
                accentRim = contentColor
            )
        ) {
            contentRow()
        }
    } else {
        Surface(
            shape = CircleShape,
            color = containerColor,
            modifier = modifier
        ) {
            contentRow()
        }
    }
}

/**
 * Harmonized subtle icon badge used in habit rows, routine blocks, and detail headers.
 */
@Composable
fun CompactIconBadge(
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp
) {
    IconBadgeFrame(accentColor = accentColor, modifier = modifier, size = size) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Renders either a Material vector icon or a crisp Unicode emoji inside a harmonized glass badge
 * based on [iconKey] from [HabitIconCatalog].
 */
@Composable
fun HabitGlyphBadge(
    iconKey: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp
) {
    IconBadgeFrame(accentColor = accentColor, modifier = modifier, size = size) {
        if (HabitIconCatalog.isEmojiIconKey(iconKey)) {
            Text(
                text = iconKey.trim(),
                fontSize = (iconSize.value * 0.92f).sp,
                lineHeight = (iconSize.value * 1.05f).sp
            )
        } else {
            Icon(
                imageVector = habitIconForKey(iconKey),
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

@Composable
private fun IconBadgeFrame(
    accentColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val themeConfig = LocalThemeConfig.current
    val isDark = LocalIsDarkTheme.current
    val container by animateColorAsState(
        targetValue = accentColor.copy(alpha = if (themeConfig.isGlassActive) 0.18f else 0.13f),
        animationSpec = LocalHabitMotion.current.fastEffectsSpec(),
        label = "icon_badge_bg"
    )
    val badgeShape = RoundedCornerShape(12.dp)
    Surface(
        shape = badgeShape,
        color = container,
        border = if (themeConfig.isGlassActive) {
            BorderStroke(
                width = 0.8.dp,
                brush = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = if (isDark) 0.30f else 0.72f),
                        accentColor.copy(alpha = 0.28f)
                    )
                )
            )
        } else null,
        modifier = modifier.size(size)
    ) {
        Box(contentAlignment = Alignment.Center, content = content)
    }
}

/**
 * Progressive-disclosure collapsible section for secondary dashboard insights.
 */
@Composable
fun CollapsibleInsightCard(
    title: String,
    summaryText: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    tag: String = "collapsible_insight",
    content: @Composable ColumnScope.() -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val motion = LocalHabitMotion.current
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = motion.fastSpatialSpec(),
        label = "chevron_rotate"
    )

    HabitCard(
        modifier = modifier.fillMaxWidth(),
        useGlassWhenEnabled = true
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(MaterialTheme.shapes.medium)
                .clickable(role = Role.Button, onClick = onToggle)
                .testTag(tag),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (leadingIcon != null) {
                CompactIconBadge(icon = leadingIcon, accentColor = accentColor, size = 36.dp, iconSize = 18.dp)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = cs.onSurface
                )
                Text(
                    text = summaryText,
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                tint = cs.onSurfaceVariant,
                modifier = Modifier
                    .size(22.dp)
                    .rotate(rotation)
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(motion.spatialSpec()) + fadeIn(motion.fastEffectsSpec()),
            exit = shrinkVertically(motion.spatialSpec()) + fadeOut(motion.fastEffectsSpec())
        ) {
            Column(modifier = Modifier.padding(top = 14.dp)) {
                content()
            }
        }
    }
}

/**
 * Clean 2-option segmented switcher for views like Habits / Monthly Insights.
 */
@Composable
fun SegmentedViewSwitch(
    options: List<Pair<String, String>>,
    selectedId: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    HabitFlowGlassSegmentedControl(
        options = options,
        selectedId = selectedId,
        onSelect = onSelect,
        modifier = modifier
    )
}

/**
 * Editorial segmented progress bar for discrete daily counts (1..12 items), seamlessly falling
 * back to [RefinedLinearProgress] when empty or above 12 items so segments never crowd.
 */
@Composable
fun SegmentedProgressStrip(
    completed: Int,
    total: Int,
    modifier: Modifier = Modifier,
    height: Dp = 10.dp,
    fillColor: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest
) {
    val motion = LocalHabitMotion.current
    if (total <= 0 || total > 12) {
        RefinedLinearProgress(
            progress = if (total > 0) completed.toFloat() / total else 0f,
            modifier = modifier,
            height = height,
            fillColor = fillColor,
            trackColor = trackColor
        )
        return
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        for (i in 0 until total) {
            val filled = i < completed
            val segColor by animateColorAsState(
                targetValue = if (filled) fillColor else trackColor,
                animationSpec = motion.fastEffectsSpec(),
                label = "seg_progress_$i"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(height)
                    .clip(CircleShape)
                    .background(segColor)
            )
        }
    }
}

/**
 * Calm inline loading banner for asynchronous local I/O operations (e.g., backup export/restore
 * or photo wallpaper import) with subtle indeterminate linear progress.
 */
@Composable
fun LoadingStateCard(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    HabitCard(modifier = modifier.fillMaxWidth(), useGlassWhenEnabled = true) {
        Text(text = title, style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        Spacer(modifier = Modifier.height(10.dp))
        LinearProgressIndicator(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape),
            color = cs.primary,
            trackColor = cs.surfaceContainerHighest
        )
    }
}

/**
 * Clear, non-intrusive error recovery card explaining the issue and offering a direct action.
 */
@Composable
fun ErrorRecoveryCard(
    title: String,
    message: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    HabitCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = cs.errorContainer.copy(alpha = 0.45f),
        useGlassWhenEnabled = true
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CompactIconBadge(
                icon = Icons.Rounded.ErrorOutline,
                accentColor = cs.error,
                size = 40.dp,
                iconSize = 20.dp
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = title, style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                Text(text = message, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        FilledTonalButton(
            onClick = onAction,
            modifier = Modifier.heightIn(min = 48.dp)
        ) {
            Text(actionLabel)
        }
    }
}

/**
 * Smooth spring-animated radial progress ring for hero progress cards & Bento tiles.
 */
@Composable
fun SpatialRadialProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 84.dp,
    strokeWidth: Dp = 9.dp,
    fillColor: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    centerContent: (@Composable BoxScope.() -> Unit)? = null
) {
    val motion = LocalHabitMotion.current
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = motion.spatialSpec(),
        label = "spatial_radial_ring"
    )
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            val topLeft = Offset(inset, inset)
            val radius = (this.size.minDimension - strokePx) / 2f
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f

            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            if (animated > 0.005f) {
                val sweepDeg = 360f * animated
                drawArc(
                    color = fillColor.copy(alpha = 0.16f),
                    startAngle = -90f,
                    sweepAngle = sweepDeg,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx * 1.55f, cap = StrokeCap.Round)
                )
                drawArc(
                    brush = Brush.sweepGradient(
                        0f to fillColor.copy(alpha = 0.68f),
                        0.45f to fillColor,
                        1f to fillColor
                    ),
                    startAngle = -90f,
                    sweepAngle = sweepDeg,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
                if (animated in 0.04f..0.995f) {
                    val tipRad = Math.toRadians((-90f + sweepDeg).toDouble())
                    val tipCenter = Offset(
                        x = cx + (radius * cos(tipRad)).toFloat(),
                        y = cy + (radius * sin(tipRad)).toFloat()
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.85f),
                        radius = strokePx * 0.28f,
                        center = tipCenter
                    )
                }
            }
        }
        if (centerContent != null) {
            Box(contentAlignment = Alignment.Center, content = centerContent)
        }
    }
}

/**
 * Modular Liquid Glass Spatial Bento tile for glanceable Home dashboard summaries and quick actions.
 */
@Composable
fun SpatialBentoTile(
    eyebrow: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    useGlassWhenEnabled: Boolean = true,
    trailingAction: (@Composable () -> Unit)? = null
) {
    val cs = MaterialTheme.colorScheme
    HabitCard(
        modifier = modifier,
        useGlassWhenEnabled = useGlassWhenEnabled,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CompactIconBadge(
                icon = icon,
                accentColor = accentColor,
                size = 36.dp,
                iconSize = 18.dp
            )
            if (trailingAction != null) {
                trailingAction()
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = eyebrow.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = cs.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.tabular().copy(fontWeight = FontWeight.Bold),
            color = cs.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall.tabular(),
            color = cs.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

