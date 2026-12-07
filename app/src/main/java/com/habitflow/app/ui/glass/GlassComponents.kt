@file:OptIn(ExperimentalMaterial3Api::class)

package com.habitflow.app.ui.glass

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import io.github.itshedimisawi.vitro.rememberGlassEffectState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habitflow.app.ui.theme.LocalHabitMotion
import com.habitflow.app.ui.theme.LocalIsDarkTheme
import com.habitflow.app.ui.theme.LocalThemeConfig

/**
 * Interactive Vitro Liquid Glass primary action button with spring touch feedback, haptic click,
 * >= 48.dp touch target, and crisp Material 3 Filled Button fallback when Glass is off.
 */
@Composable
fun HabitFlowGlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: CornerBasedShape = CircleShape,
    tintColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    sampleContent: Boolean = false,
    useGlassShader: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit
) {
    val themeConfig = LocalThemeConfig.current
    val motion = LocalHabitMotion.current
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val scale = rememberHabitPressScale(
        interactionSource = interactionSource,
        pressedScale = 0.94f,
        label = "vitro_btn_squish"
    )

    if (!themeConfig.isGlassActive) {
        Button(
            onClick = {
                motion.performHaptic(view)
                onClick()
            },
            enabled = enabled,
            shape = shape,
            colors = ButtonDefaults.buttonColors(
                containerColor = tintColor,
                contentColor = contentColor
            ),
            contentPadding = contentPadding,
            interactionSource = interactionSource,
            modifier = modifier
                .heightIn(min = 48.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                },
            content = content
        )
        return
    }

    if (!useGlassShader) {
        val rimBrush = remember(tintColor, contentColor) {
            Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.42f),
                    contentColor.copy(alpha = 0.18f)
                )
            )
        }
        Box(
            modifier = modifier
                .heightIn(min = 48.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    alpha = if (enabled) 1f else 0.45f
                }
                .clip(shape)
                .background(tintColor.copy(alpha = 0.88f))
                .border(width = 0.85.dp, brush = rimBrush, shape = shape)
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = ripple(color = contentColor),
                    role = Role.Button
                ) {
                    motion.performHaptic(view)
                    onClick()
                },
            contentAlignment = Alignment.Center,
            propagateMinConstraints = true
        ) {
            Row(
                modifier = Modifier.padding(contentPadding),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CompositionLocalProvider(LocalContentColor provides contentColor) {
                    content()
                }
            }
        }
        return
    }

    val glassState = rememberGlassEffectState()
    HabitFlowGlassSurface(
        shape = shape,
        tintColor = tintColor,
        interactive = enabled && !motion.isReducedOrOff,
        ensureReadableScrim = true,
        sampleContent = sampleContent,
        elevated = true,
        glassState = glassState,
        interactionSource = interactionSource,
        onClick = {
            motion.performHaptic(view)
            onClick()
        },
        clickEnabled = enabled,
        clickRole = Role.Button,
        clickInteractionSource = interactionSource,
        clickIndication = ripple(color = contentColor),
        contentAlignment = Alignment.Center,
        propagateMinConstraints = false,
        modifier = modifier
            .heightIn(min = 48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.45f
            }
    ) {
        Row(
            modifier = Modifier.padding(contentPadding),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CompositionLocalProvider(LocalContentColor provides contentColor) {
                content()
            }
        }
    }
}

/**
 * Compatibility wrapper preserving existing [GlassActionButton] callers.
 */
@Composable
fun GlassActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = MaterialTheme.shapes.medium,
    tintColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit
) {
    HabitFlowGlassButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = shape.asCornerBasedShape(),
        tintColor = tintColor,
        contentColor = contentColor,
        contentPadding = contentPadding,
        content = content
    )
}

/**
 * Circular >= 48.dp interactive Vitro glass icon button with clean Material 3 FilledTonalIconButton
 * fallback when Liquid Glass is disabled or Reduce Transparency is enabled.
 */
@Composable
fun HabitFlowGlassIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = 48.dp,
    tintColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    sampleContent: Boolean = false,
    useGlassShader: Boolean = true,
    content: @Composable () -> Unit
) {
    val themeConfig = LocalThemeConfig.current
    val motion = LocalHabitMotion.current
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val scale = rememberHabitPressScale(
        interactionSource = interactionSource,
        pressedScale = 0.92f,
        label = "vitro_icon_btn_scale"
    )

    if (!themeConfig.isGlassActive) {
        FilledTonalIconButton(
            onClick = {
                motion.performHaptic(view)
                onClick()
            },
            enabled = enabled,
            interactionSource = interactionSource,
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = tintColor,
                contentColor = contentColor
            ),
            modifier = modifier
                .size(size.coerceAtLeast(48.dp))
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                },
            content = content
        )
        return
    }

    val resolvedSize = size.coerceAtLeast(48.dp)
    if (!useGlassShader) {
        Box(
            modifier = modifier
                .size(resolvedSize)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    alpha = if (enabled) 1f else 0.45f
                }
                .clip(CircleShape)
                .background(tintColor.copy(alpha = 0.65f))
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = ripple(color = contentColor),
                    role = Role.Button
                ) {
                    motion.performHaptic(view)
                    onClick()
                },
            contentAlignment = Alignment.Center
        ) {
            CompositionLocalProvider(LocalContentColor provides contentColor) {
                content()
            }
        }
        return
    }

    val glassState = rememberGlassEffectState()
    HabitFlowGlassSurface(
        shape = CircleShape,
        tintColor = tintColor,
        interactive = enabled && !motion.isReducedOrOff,
        ensureReadableScrim = true,
        sampleContent = sampleContent,
        glassState = glassState,
        interactionSource = interactionSource,
        onClick = {
            motion.performHaptic(view)
            onClick()
        },
        clickEnabled = enabled,
        clickRole = Role.Button,
        clickInteractionSource = interactionSource,
        clickIndication = ripple(color = contentColor),
        contentAlignment = Alignment.Center,
        propagateMinConstraints = false,
        modifier = modifier
            .size(resolvedSize)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.45f
            }
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            content()
        }
    }
}

/**
 * Reusable Vitro Liquid Glass segmented control utilizing `glassEffectContainer` for smooth
 * liquid grouping between the outer pill and sliding selection thumb. Falls back cleanly to a
 * crisp Material 3 segmented pill when Liquid Glass is off or Reduce Transparency is enabled.
 */
@Composable
fun HabitFlowGlassSegmentedControl(
    options: List<Pair<String, String>>,
    selectedId: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    sampleContent: Boolean = false
) {
    val cs = MaterialTheme.colorScheme
    val themeConfig = LocalThemeConfig.current
    val motion = LocalHabitMotion.current
    val view = LocalView.current

    if (!themeConfig.isGlassActive) {
        Surface(
            shape = CircleShape,
            color = cs.surfaceContainer,
            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.7f)),
            modifier = modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                options.forEach { (id, label) ->
                    val isSelected = id == selectedId
                    val bg by animateColorAsState(
                        targetValue = if (isSelected) cs.surfaceContainerLowest else Color.Transparent,
                        animationSpec = motion.fastEffectsSpec(),
                        label = "seg_bg_$id"
                    )
                    val fg by animateColorAsState(
                        targetValue = if (isSelected) cs.onSurface else cs.onSurfaceVariant,
                        animationSpec = motion.fastEffectsSpec(),
                        label = "seg_fg_$id"
                    )
                    Surface(
                        onClick = {
                            motion.performHaptic(view)
                            onSelect(id)
                        },
                        shape = CircleShape,
                        color = bg,
                        border = if (isSelected) BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.6f)) else null,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .semantics { selected = isSelected }
                            .testTag("segment_$id")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = fg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
        return
    }

    val selectedIndex = options.indexOfFirst { it.first == selectedId }.coerceAtLeast(0)
    val animatedIndex by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = motion.spatialSpec(),
        label = "vitro_seg_indicator"
    )

    Box(modifier = modifier.fillMaxWidth()) {
        HabitFlowGlassSurface(
            shape = CircleShape,
            tintColor = cs.surfaceContainerLow,
            ensureReadableScrim = true,
            sampleContent = sampleContent,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .padding(4.dp)
            ) {
                val count = options.size.coerceAtLeast(1)
                val segWidth = maxWidth / count

                // Single-pass frosted selection capsule inside the outer Vitro glass pill
                val isDarkSeg = LocalIsDarkTheme.current
                Box(
                    modifier = Modifier
                        .width(segWidth)
                        .fillMaxHeight()
                        .graphicsLayer {
                            translationX = animatedIndex * size.width
                        }
                        .padding(horizontal = 1.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    cs.primaryContainer.copy(alpha = if (isDarkSeg) 0.78f else 0.90f),
                                    cs.primaryContainer.copy(alpha = if (isDarkSeg) 0.62f else 0.74f)
                                )
                            )
                        )
                        .border(
                            width = 0.9.dp,
                            brush = Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = if (isDarkSeg) 0.36f else 0.78f),
                                    cs.primary.copy(alpha = 0.32f)
                                )
                            ),
                            shape = CircleShape
                        )
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    options.forEach { (id, label) ->
                        val isSelected = id == selectedId
                        val fg by animateColorAsState(
                            targetValue = if (isSelected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                            animationSpec = motion.fastEffectsSpec(),
                            label = "vitro_seg_fg_$id"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .clickable(role = Role.Tab) {
                                    motion.performHaptic(view)
                                    onSelect(id)
                                }
                                .semantics { selected = isSelected }
                                .testTag("segment_$id"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = fg,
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

/**
 * Floating contextual glass toolbar container grouped with Vitro `glassEffectContainer` so adjacent
 * pills and quick actions optically merge cleanly.
 */
@Composable
fun HabitFlowGlassToolbar(
    modifier: Modifier = Modifier,
    sampleContent: Boolean = false,
    tintColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    contentPadding: PaddingValues = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
    content: @Composable RowScope.() -> Unit
) {
    val containerMod = modifier.habitFlowGlassContainer(spacing = 8.dp)

    Box(modifier = containerMod) {
        HabitFlowGlassSurface(
            shape = CircleShape,
            style = HabitFlowGlassStyle.CLEAR,
            tintColor = tintColor,
            ensureReadableScrim = true,
            sampleContent = sampleContent,
            elevated = true
        ) {
            Row(
                modifier = Modifier.padding(contentPadding),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                content = content
            )
        }
    }
}

/**
 * Reusable HabitFlow 3.0 ModalBottomSheet container with refined rounded top corners, calm
 * translucent/frosted surface elevation when Liquid Glass is active, and high-contrast solid
 * Material 3 surface when Liquid Glass is off or Reduce Transparency is enabled.
 */
@Composable
fun HabitFlowGlassBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    content: @Composable ColumnScope.() -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val themeConfig = LocalThemeConfig.current
    val isDark = LocalIsDarkTheme.current
    val isGlass = themeConfig.isGlassActive
    val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        modifier = modifier,
        shape = sheetShape,
        containerColor = if (isGlass) {
            cs.surfaceContainerLow.copy(alpha = if (isDark) 0.86f else 0.90f)
        } else {
            cs.surfaceContainerLow
        },
        contentColor = cs.onSurface,
        scrimColor = cs.scrim.copy(alpha = if (isGlass) 0.44f else 0.32f),
        dragHandle = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (isGlass) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = if (isDark) 0.36f else 0.78f),
                                        cs.primary.copy(alpha = 0.28f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                }
                Box(
                    modifier = Modifier
                        .padding(top = 12.dp, bottom = 6.dp)
                        .size(width = 40.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(
                            if (isGlass) cs.primary.copy(alpha = 0.55f)
                            else cs.outlineVariant
                        )
                )
            }
        }
    ) {
        CompositionLocalProvider(LocalInsideModalSurface provides true) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                content = content
            )
        }
    }
}

/**
 * Interactive Vitro Liquid Glass filter / category / period selection chip with >= 48.dp touch
 * height, shared [MutableInteractionSource], selected semantics, and a clean Material 3
 * [FilterChip] fallback whenever Liquid Glass is OFF or Reduce Transparency is ON.
 */
@Composable
fun HabitFlowGlassChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    sampleContent: Boolean = false,
    useGlassShader: Boolean = false
) {
    val cs = MaterialTheme.colorScheme
    val themeConfig = LocalThemeConfig.current
    val motion = LocalHabitMotion.current
    val view = LocalView.current

    if (!themeConfig.isGlassActive) {
        FilterChip(
            selected = selected,
            onClick = {
                motion.performHaptic(view)
                onClick()
            },
            label = {
                Text(
                    text = label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            modifier = modifier.heightIn(min = 48.dp)
        )
        return
    }

    val interactionSource = remember { MutableInteractionSource() }
    val scale = rememberHabitPressScale(
        interactionSource = interactionSource,
        pressedScale = 0.94f,
        label = "vitro_chip_scale"
    )
    val tint by animateColorAsState(
        targetValue = if (selected) cs.primaryContainer else cs.surfaceContainerLow,
        animationSpec = motion.fastEffectsSpec(),
        label = "vitro_chip_tint"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
        animationSpec = motion.fastEffectsSpec(),
        label = "vitro_chip_fg"
    )

    if (!useGlassShader) {
        val isDark = LocalIsDarkTheme.current
        // Translucent frosted specular glass pill optimized for smooth LazyRow scrolling
        val rimBrush = remember(selected, isDark, cs.primary, cs.outlineVariant) {
            Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = if (selected) 0.55f else if (isDark) 0.32f else 0.72f),
                    (if (selected) cs.primary else cs.outlineVariant).copy(alpha = if (selected) 0.50f else 0.38f),
                    Color.White.copy(alpha = if (isDark) 0.10f else 0.30f)
                )
            )
        }
        val frostedFill = Brush.verticalGradient(
            listOf(
                tint.copy(alpha = if (selected) 0.82f else if (isDark) 0.48f else 0.68f),
                tint.copy(alpha = if (selected) 0.66f else if (isDark) 0.34f else 0.52f)
            )
        )
        Box(
            modifier = modifier
                .heightIn(min = 48.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(CircleShape)
                .background(frostedFill)
                .border(width = 0.9.dp, brush = rimBrush, shape = CircleShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(color = contentColor),
                    role = Role.Tab
                ) {
                    motion.performHaptic(view)
                    onClick()
                }
                .semantics { this.selected = selected }
                .padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        return
    }

    val glassState = rememberGlassEffectState()
    HabitFlowGlassSurface(
        shape = CircleShape,
        style = if (selected) HabitFlowGlassStyle.REGULAR else HabitFlowGlassStyle.AUTO,
        tintColor = tint,
        interactive = !motion.isReducedOrOff,
        ensureReadableScrim = true,
        sampleContent = sampleContent,
        glassState = glassState,
        interactionSource = interactionSource,
        onClick = {
            motion.performHaptic(view)
            onClick()
        },
        clickRole = Role.Tab,
        clickInteractionSource = interactionSource,
        clickIndication = ripple(color = contentColor),
        contentAlignment = Alignment.Center,
        propagateMinConstraints = false,
        modifier = modifier
            .heightIn(min = 48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .semantics { this.selected = selected }
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

