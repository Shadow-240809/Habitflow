package com.example.ui.glass

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import com.example.ui.components.HabitFlowMark
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalHabitMotion
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalThemeConfig
import io.github.itshedimisawi.vitro.rememberGlassEffectState

@Immutable
data class NavDestinationItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

/**
 * Floating 5-tab pill navigation bar with an expanding active tab capsule.
 *
 * - Active tab expands smoothly to display both its icon and label inside a tinted pill.
 * - Inactive tabs stay compact and icon-only with generous touch targets and TalkBack labels.
 * - When Liquid Glass is enabled (and Reduce Transparency is OFF): renders as a floating
 *   `CircleShape` Vitro glass capsule sampling live scrolling content (`sampleContent = true`).
 * - When Liquid Glass is OFF or Reduce Transparency is ON: renders as a floating elevated
 *   Material 3 pill with the same expanding active tab interaction.
 */
@Composable
fun HabitFlowGlassNavigation(
    items: List<NavDestinationItem>,
    currentRoute: String,
    onSelect: (NavDestinationItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val themeConfig = LocalThemeConfig.current
    val motion = LocalHabitMotion.current
    val colorScheme = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current
    val view = LocalView.current

    val barRow: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items.forEach { item ->
                val isSelected = item.route == currentRoute
                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()

                val tabWeight by animateFloatAsState(
                    targetValue = if (isSelected) 1.75f else 1.0f,
                    animationSpec = motion.fastSpatialSpec(),
                    label = "nav_tab_weight_${item.route}"
                )
                val iconScale by animateFloatAsState(
                    targetValue = when {
                        isPressed && !motion.isOff -> 0.90f
                        isSelected && !motion.isOff -> 1.04f
                        else -> 1f
                    },
                    animationSpec = motion.fastSpatialSpec(),
                    label = "nav_tab_scale_${item.route}"
                )
                val pillBg by animateColorAsState(
                    targetValue = if (isSelected) {
                        if (themeConfig.isGlassActive) colorScheme.primaryContainer.copy(alpha = 0.72f)
                        else colorScheme.primaryContainer
                    } else {
                        Color.Transparent
                    },
                    animationSpec = motion.fastEffectsSpec(),
                    label = "nav_tab_bg_${item.route}"
                )
                val fgColor by animateColorAsState(
                    targetValue = if (isSelected) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                    animationSpec = motion.fastEffectsSpec(),
                    label = "nav_tab_fg_${item.route}"
                )

                val pillRimModifier = if (isSelected && themeConfig.isGlassActive) {
                    Modifier.border(
                        width = 0.85.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = if (isDark) 0.28f else 0.72f),
                                colorScheme.primary.copy(alpha = 0.28f)
                            )
                        ),
                        shape = CircleShape
                    )
                } else {
                    Modifier
                }

                Box(
                    modifier = Modifier
                        .weight(tabWeight)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(pillBg)
                        .then(pillRimModifier)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = ripple(color = colorScheme.primary),
                            role = Role.Tab
                        ) {
                            motion.performHaptic(view)
                            onSelect(item)
                        }
                        .semantics { selected = isSelected }
                        .testTag("nav_tab_${item.route}"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .padding(horizontal = 8.dp)
                            .graphicsLayer {
                                scaleX = iconScale
                                scaleY = iconScale
                            }
                    ) {
                        Icon(
                            imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                            contentDescription = item.label,
                            tint = fgColor,
                            modifier = Modifier.size(22.dp)
                        )
                        AnimatedVisibility(
                            visible = isSelected,
                            enter = expandHorizontally(motion.fastSpatialSpec()) + fadeIn(motion.fastEffectsSpec()),
                            exit = shrinkHorizontally(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec())
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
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
        }
    }

    Box(
        modifier = modifier
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        if (!themeConfig.isGlassActive) {
            Surface(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth(),
                shape = CircleShape,
                color = colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.7f)),
                shadowElevation = 4.dp,
                tonalElevation = 1.dp
            ) {
                barRow()
            }
        } else {
            val dockGlassState = rememberGlassEffectState()
            HabitFlowGlassSurface(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth(),
                shape = CircleShape,
                tintColor = colorScheme.surfaceContainerLow,
                ensureReadableScrim = true,
                sampleContent = true,
                glassState = dockGlassState,
                showBorder = true
            ) {
                barRow()
            }
        }
    }
}

/**
 * Compatibility delegate preserving the existing `HabitBottomNavigation` call signature.
 */
@Composable
fun HabitBottomNavigation(
    items: List<NavDestinationItem>,
    currentRoute: String,
    onSelect: (NavDestinationItem) -> Unit,
    modifier: Modifier = Modifier
) {
    HabitFlowGlassNavigation(
        items = items,
        currentRoute = currentRoute,
        onSelect = onSelect,
        modifier = modifier
    )
}

/**
 * Wide-screen adaptive floating NavigationRail with matching expanding active pill
 * feedback, switching cleanly between elevated Material 3 Surface and Vitro Liquid Glass.
 */
@Composable
fun HabitNavigationRail(
    items: List<NavDestinationItem>,
    currentRoute: String,
    onSelect: (NavDestinationItem) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeConfig = LocalThemeConfig.current
    val motion = LocalHabitMotion.current
    val colorScheme = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current
    val view = LocalView.current

    val railBody: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
                Surface(
                    shape = CircleShape,
                    color = colorScheme.primaryContainer,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        HabitFlowMark(
                            size = 26.dp,
                            color = colorScheme.onPrimaryContainer,
                            bouncy = true
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(0.3f))
                items.forEach { item ->
                    val isSelected = currentRoute == item.route
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()

                    val itemScale by animateFloatAsState(
                        targetValue = when {
                            isPressed && !motion.isOff -> 0.92f
                            isSelected && !motion.isOff -> 1.03f
                            else -> 1f
                        },
                        animationSpec = motion.fastSpatialSpec(),
                        label = "rail_item_scale_${item.route}"
                    )
                    val pillBg by animateColorAsState(
                        targetValue = if (isSelected) {
                            if (themeConfig.isGlassActive) colorScheme.primaryContainer.copy(alpha = 0.72f)
                            else colorScheme.primaryContainer
                        } else {
                            Color.Transparent
                        },
                        animationSpec = motion.fastEffectsSpec(),
                        label = "rail_item_bg_${item.route}"
                    )
                    val fgColor by animateColorAsState(
                        targetValue = if (isSelected) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                        animationSpec = motion.fastEffectsSpec(),
                        label = "rail_item_fg_${item.route}"
                    )

                    val pillRim = if (isSelected && themeConfig.isGlassActive) {
                        Modifier.border(
                            width = 0.85.dp,
                            brush = Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = if (isDark) 0.28f else 0.72f),
                                    colorScheme.primary.copy(alpha = 0.28f)
                                )
                            ),
                            shape = RoundedCornerShape(18.dp)
                        )
                    } else {
                        Modifier
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                scaleX = itemScale
                                scaleY = itemScale
                            }
                            .clip(RoundedCornerShape(18.dp))
                            .background(pillBg)
                            .then(pillRim)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = ripple(color = colorScheme.primary),
                                role = Role.Tab
                            ) {
                                motion.performHaptic(view)
                                onSelect(item)
                            }
                            .semantics { selected = isSelected }
                            .padding(vertical = 12.dp, horizontal = 4.dp)
                            .testTag("nav_rail_${item.route}")
                    ) {
                        Icon(
                            imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                            contentDescription = item.label,
                            tint = fgColor,
                            modifier = Modifier.size(22.dp)
                        )
                        AnimatedVisibility(
                            visible = isSelected,
                            enter = expandVertically(motion.fastSpatialSpec()) + fadeIn(motion.fastEffectsSpec()),
                            exit = shrinkVertically(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec())
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = fgColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                if (themeConfig.isGlassActive) {
                    HabitFlowGlassIconButton(
                        onClick = onOpenSettings,
                        sampleContent = true,
                        modifier = Modifier.testTag("nav_rail_settings")
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Settings")
                    }
                } else {
                    FilledTonalIconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("nav_rail_settings")
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Settings")
                    }
                }
            }
    }

    Box(
        modifier = modifier
            .fillMaxHeight()
            .statusBarsPadding()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(start = 12.dp, top = 12.dp, bottom = 12.dp)
    ) {
        if (!themeConfig.isGlassActive) {
            Surface(
                modifier = Modifier
                    .width(82.dp)
                    .fillMaxHeight(),
                shape = RoundedCornerShape(28.dp),
                color = colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.7f)),
                shadowElevation = 4.dp,
                tonalElevation = 1.dp
            ) {
                railBody()
            }
        } else {
            val railGlassState = rememberGlassEffectState()
            HabitFlowGlassSurface(
                modifier = Modifier
                    .width(82.dp)
                    .fillMaxHeight(),
                shape = RoundedCornerShape(28.dp),
                tintColor = colorScheme.surfaceContainerLow,
                ensureReadableScrim = true,
                sampleContent = true,
                glassState = railGlassState,
                showBorder = true
            ) {
                railBody()
            }
        }
    }
}
