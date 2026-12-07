package com.example.ui.glass

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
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
import com.example.ui.theme.LocalThemeConfig
import io.github.itshedimisawi.vitro.rememberGlassEffectState
import kotlin.math.abs

@Immutable
data class NavDestinationItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

/**
 * Floating 5-tab Vitro Liquid Glass navigation bar for HabitFlow 3.0.
 *
 * - When Liquid Glass is enabled (and Reduce Transparency is OFF): renders as a floating Vitro
 *   `glassEffectContainer` pill dock sampling live scrolling content (`sampleContent = true`) with
 *   a sliding interactive Vitro glass active pill indicator.
 * - When Liquid Glass is OFF or Reduce Transparency is ON: renders as an authentic Material 3
 *   `NavigationBar` with crisp hairline top divider and full gesture inset support.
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
    val view = LocalView.current

    if (!themeConfig.isGlassActive) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            color = colorScheme.surfaceContainerLowest,
            tonalElevation = 0.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(colorScheme.outlineVariant.copy(alpha = 0.55f))
                )
                NavigationBar(
                    containerColor = colorScheme.surfaceContainerLowest,
                    tonalElevation = 0.dp,
                    windowInsets = WindowInsets.navigationBars
                ) {
                    items.forEach { item ->
                        val isSelected = currentRoute == item.route
                        NavigationBarItem(
                            selected = isSelected,
                            onClick = {
                                motion.performHaptic(view)
                                onSelect(item)
                            },
                            icon = {
                                Icon(
                                    imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.label
                                )
                            },
                            label = {
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = colorScheme.primaryContainer,
                                selectedIconColor = colorScheme.onPrimaryContainer,
                                selectedTextColor = colorScheme.onSurface,
                                unselectedIconColor = colorScheme.onSurfaceVariant,
                                unselectedTextColor = colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag("nav_tab_${item.route}")
                        )
                    }
                }
            }
        }
        return
    }

    // Floating Vitro Liquid Glass Dock with sliding & stretching active glass capsule
    val selectedIndex = items.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)
    val animatedIndex by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = motion.spatialSpec(),
        label = "vitro_nav_blob_pos"
    )
    val travelDelta = abs(selectedIndex.toFloat() - animatedIndex).coerceIn(0f, 1.5f)
    val blobStretchX = if (motion.isReducedOrOff) 1f else 1f + (travelDelta * 0.18f).coerceAtMost(0.22f)
    val blobSquishY = if (motion.isReducedOrOff) 1f else 1f - (travelDelta * 0.06f).coerceAtMost(0.08f)

    val dockGlassState = rememberGlassEffectState()
    val indicatorGlassState = rememberGlassEffectState()

    Box(
        modifier = modifier
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .fillMaxWidth()
            .habitFlowGlassContainer(spacing = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        HabitFlowGlassSurface(
            shape = CircleShape,
            tintColor = colorScheme.surfaceContainerLow,
            ensureReadableScrim = true,
            sampleContent = true,
            glassState = dockGlassState,
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .height(68.dp)
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .padding(horizontal = 6.dp, vertical = 5.dp)
            ) {
                val count = items.size.coerceAtLeast(1)
                val tabWidth = maxWidth / count

                // Sliding interactive Vitro Liquid Glass selection pill
                Box(
                    modifier = Modifier
                        .width(tabWidth)
                        .fillMaxHeight()
                        .graphicsLayer {
                            translationX = animatedIndex * size.width
                            scaleX = blobStretchX
                            scaleY = blobSquishY
                        },
                    contentAlignment = Alignment.Center
                ) {
                    HabitFlowGlassSurface(
                        shape = CircleShape,
                        style = HabitFlowGlassStyle.REGULAR,
                        tintColor = colorScheme.primaryContainer,
                        interactive = !motion.isReducedOrOff,
                        ensureReadableScrim = true,
                        sampleContent = true,
                        glassState = indicatorGlassState,
                        modifier = Modifier
                            .fillMaxWidth(0.94f)
                            .fillMaxHeight(0.92f)
                    ) {}
                }

                // Five top-level navigation tabs (>= 48.dp touch height each)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items.forEach { item ->
                        val isSelected = item.route == currentRoute
                        val interactionSource = remember { MutableInteractionSource() }
                        val isPressed by interactionSource.collectIsPressedAsState()

                        val iconTint by animateColorAsState(
                            targetValue = if (isSelected) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                            animationSpec = motion.fastEffectsSpec(),
                            label = "vitro_tab_tint"
                        )
                        val iconScale by animateFloatAsState(
                            targetValue = when {
                                isPressed && !motion.isOff -> 0.88f
                                isSelected && !motion.isOff -> 1.06f
                                else -> 1f
                            },
                            animationSpec = motion.fastSpatialSpec(),
                            label = "vitro_tab_scale"
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(CircleShape)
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
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                }
                            ) {
                                Icon(
                                    imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.label,
                                    tint = iconTint,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = iconTint,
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
 * Wide-screen adaptive NavigationRail that automatically switches between Material 3 Rail
 * and a floating Vitro Liquid Glass Rail when Liquid Glass is active.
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
    val view = LocalView.current

    if (!themeConfig.isGlassActive) {
        NavigationRail(
            modifier = modifier.fillMaxHeight(),
            containerColor = colorScheme.surfaceContainerLow,
            header = {
                Surface(
                    shape = CircleShape,
                    color = colorScheme.primaryContainer,
                    modifier = Modifier
                        .padding(vertical = 12.dp)
                        .size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.TrackChanges,
                            contentDescription = "HabitFlow",
                            tint = colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        ) {
            Spacer(modifier = Modifier.weight(0.3f))
            items.forEach { item ->
                val isSelected = currentRoute == item.route
                NavigationRailItem(
                    selected = isSelected,
                    onClick = {
                        motion.performHaptic(view)
                        onSelect(item)
                    },
                    icon = {
                        Icon(
                            imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                            contentDescription = item.label
                        )
                    },
                    label = { Text(item.label, maxLines = 1) },
                    colors = NavigationRailItemDefaults.colors(
                        indicatorColor = colorScheme.secondaryContainer,
                        selectedIconColor = colorScheme.onSecondaryContainer,
                        unselectedIconColor = colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier.testTag("nav_rail_${item.route}")
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            FilledTonalIconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .padding(bottom = 16.dp)
                    .size(48.dp)
                    .testTag("nav_rail_settings")
            ) {
                Icon(Icons.Rounded.Settings, contentDescription = "Settings")
            }
        }
        return
    }

    Box(
        modifier = modifier
            .fillMaxHeight()
            .statusBarsPadding()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(start = 12.dp, top = 12.dp, bottom = 12.dp)
            .habitFlowGlassContainer(spacing = 8.dp)
    ) {
        HabitFlowGlassSurface(
            shape = RoundedCornerShape(28.dp),
            tintColor = colorScheme.surfaceContainerLow,
            sampleContent = true,
            modifier = Modifier
                .width(82.dp)
                .fillMaxHeight()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(vertical = 14.dp, horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = colorScheme.primaryContainer,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.TrackChanges,
                            contentDescription = "HabitFlow",
                            tint = colorScheme.onPrimaryContainer
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(0.3f))
                items.forEach { item ->
                    val isSelected = currentRoute == item.route
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                if (isSelected) colorScheme.primaryContainer.copy(alpha = 0.72f)
                                else Color.Transparent
                            )
                            .clickable(role = Role.Tab) {
                                motion.performHaptic(view)
                                onSelect(item)
                            }
                            .semantics { selected = isSelected }
                            .padding(vertical = 10.dp)
                            .testTag("nav_rail_${item.route}")
                    ) {
                        Icon(
                            imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                            contentDescription = item.label,
                            tint = if (isSelected) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = if (isSelected) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                HabitFlowGlassIconButton(
                    onClick = onOpenSettings,
                    sampleContent = true,
                    modifier = Modifier.testTag("nav_rail_settings")
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Settings")
                }
            }
        }
    }
}
