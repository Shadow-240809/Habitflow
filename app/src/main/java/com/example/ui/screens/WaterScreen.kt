@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiFoodBeverage
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.StreakCalculator
import com.example.data.db.WaterLogEntity
import com.example.ui.components.CompactIconBadge
import com.example.ui.components.EditorialScreenHeader
import com.example.ui.components.EmptyStateArtType
import com.example.ui.components.GeometricEmptyState
import com.example.ui.components.MetricBadge
import com.example.ui.components.OdometerCounter
import com.example.ui.components.SectionLabel
import com.example.ui.glass.HabitCard
import com.example.ui.glass.HabitFlowGlassBottomSheet
import com.example.ui.glass.HabitFlowGlassButton
import com.example.ui.glass.habitFlowScrollEdgeEffect
import com.example.ui.theme.LocalDomainColors
import com.example.ui.theme.LocalHabitMotion
import com.example.ui.theme.LocalHabitSpacing
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.tabular
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

@Immutable
private data class DrinkOption(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val accentHex: Long
)

private val DRINK_OPTIONS = listOf(
    DrinkOption("Water", "Water", Icons.Rounded.WaterDrop, 0xFF0284C7L),
    DrinkOption("Sparkling", "Sparkling", Icons.Rounded.Waves, 0xFF0891B2L),
    DrinkOption("Herbal Tea", "Tea", Icons.Rounded.EmojiFoodBeverage, 0xFF059669L),
    DrinkOption("Electrolytes", "Electrolytes", Icons.Rounded.Bolt, 0xFFD97706L)
)

@Immutable
private data class ContainerQuickOption(
    val amountMl: Int,
    val title: String,
    val caption: String,
    val icon: ImageVector
)

private val QUICK_CONTAINERS = listOf(
    ContainerQuickOption(150, "+150", "Cup", Icons.Rounded.LocalCafe),
    ContainerQuickOption(250, "+250", "Glass", Icons.Rounded.LocalDrink),
    ContainerQuickOption(500, "+500", "Bottle", Icons.Rounded.WaterDrop)
)

@Composable
fun WaterScreen(
    waterLogs: List<WaterLogEntity>,
    dailyGoalMl: Int,
    todayDateString: String,
    onAddWater: (Int, String) -> Unit,
    onUndoLastLog: () -> Unit,
    onDeleteLog: (WaterLogEntity) -> Unit,
    onUpdateGoal: (Int) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val domain = LocalDomainColors.current
    val spacing = LocalHabitSpacing.current
    val motion = LocalHabitMotion.current
    val view = LocalView.current

    var showGoalSheet by remember { mutableStateOf(false) }
    var showCustomSheet by remember { mutableStateOf(false) }
    var selectedDrink by rememberSaveable { mutableStateOf("Water") }

    val todayLogs = remember(waterLogs, todayDateString) {
        waterLogs.filter { it.dateString == todayDateString }.sortedByDescending { it.timestamp }
    }
    val consumedMl = remember(todayLogs) { todayLogs.sumOf { it.amountMl } }
    val remainingMl = (dailyGoalMl - consumedMl).coerceAtLeast(0)
    val surplusMl = (consumedMl - dailyGoalMl).coerceAtLeast(0)
    val progress = if (dailyGoalMl > 0) (consumedMl.toFloat() / dailyGoalMl).coerceIn(0f, 1f) else 0f
    val goalReached = consumedMl >= dailyGoalMl && dailyGoalMl > 0

    val last7Days = remember(todayDateString) { StreakCalculator.lastSevenDays(todayDateString) }
    val totalsByDate = remember(waterLogs) {
        waterLogs.groupBy { it.dateString }.mapValues { (_, list) -> list.sumOf { it.amountMl } }
    }
    val drinkBreakdown = remember(todayLogs) {
        todayLogs.groupBy { it.drinkType.ifBlank { "Water" } }
            .mapValues { (_, logs) -> logs.sumOf { it.amountMl } }
            .entries
            .sortedByDescending { it.value }
    }

    val activeDrinkSpec = remember(selectedDrink, domain.hydration) {
        DRINK_OPTIONS.firstOrNull { it.id == selectedDrink } ?: DRINK_OPTIONS.first()
    }
    val liquidTint = if (goalReached) domain.success else Color(activeDrinkSpec.accentHex)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .habitFlowScrollEdgeEffect(bottom = 88.dp)
                .testTag("water_screen_list"),
            contentPadding = PaddingValues(
                start = spacing.screenHorizontal,
                end = spacing.screenHorizontal,
                top = 14.dp,
                bottom = spacing.bottomNavClearance
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Editorial Header
            item(key = "water_header") {
                val headerEyebrow = when {
                    goalReached && surplusMl > 0 -> "Goal reached • +$surplusMl ml surplus"
                    goalReached -> "Daily hydration goal complete"
                    else -> "$remainingMl ml left today"
                }
                EditorialScreenHeader(
                    eyebrow = headerEyebrow,
                    title = "Hydration",
                    trailing = {
                        HabitFlowGlassButton(
                            onClick = { showGoalSheet = true },
                            shape = CircleShape,
                            tintColor = cs.surfaceContainer,
                            contentColor = cs.onSurface,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("water_edit_goal_button")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("${dailyGoalMl} ml", style = MaterialTheme.typography.labelLarge.tabular())
                        }
                    }
                )
            }

            // 2. Spatial Glass Hydration Carafe Hero + Beverage Selector + Quick Containers
            item(key = "water_vessel_card") {
                HabitCard(
                    modifier = Modifier.fillMaxWidth(),
                    useGlassWhenEnabled = true
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        SpatialLiquidVessel(
                            progress = progress,
                            liquidColor = liquidTint,
                            goalMl = dailyGoalMl,
                            modifier = Modifier
                                .width(118.dp)
                                .height(182.dp)
                        )

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("TODAY'S INTAKE", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                                OdometerCounter(
                                    count = consumedMl,
                                    suffix = " ml",
                                    style = MaterialTheme.typography.displayMedium.tabular(),
                                    color = cs.onSurface
                                )
                                Text(
                                    text = "of $dailyGoalMl ml target",
                                    style = MaterialTheme.typography.bodySmall.tabular(),
                                    color = cs.onSurfaceVariant
                                )
                            }

                            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.55f))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = cs.surfaceContainerHighest.copy(alpha = 0.55f),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = if (goalReached) "STATUS" else "REMAINING",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cs.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = if (goalReached) "Complete" else "$remainingMl ml",
                                            style = MaterialTheme.typography.titleSmall.tabular(),
                                            color = if (goalReached) domain.success else liquidTint,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = cs.surfaceContainerHighest.copy(alpha = 0.55f),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    val glassesLeft = (remainingMl + 249) / 250
                                    Column(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = if (goalReached) "POURS" else "PACE",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cs.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = if (goalReached) {
                                                "${todayLogs.size} today"
                                            } else {
                                                "~$glassesLeft ${if (glassesLeft == 1) "glass" else "glasses"}"
                                            },
                                            style = MaterialTheme.typography.titleSmall.tabular(),
                                            color = cs.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            AnimatedVisibility(visible = goalReached) {
                                MetricBadge(
                                    label = "Hydration goal reached",
                                    icon = Icons.Rounded.CheckCircle,
                                    containerColor = domain.successContainer,
                                    contentColor = domain.onSuccessContainer
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Beverage selector strip (lets quick-add log Tea / Sparkling / Electrolytes directly!)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DRINK_OPTIONS.forEach { option ->
                            val isSelected = selectedDrink == option.id
                            val optionAccent = Color(option.accentHex)
                            val bgColor by animateColorAsState(
                                targetValue = if (isSelected) optionAccent.copy(alpha = 0.16f) else cs.surfaceContainerHighest.copy(alpha = 0.48f),
                                animationSpec = motion.fastEffectsSpec(),
                                label = "drink_pill_bg_${option.id}"
                            )
                            val fgColor by animateColorAsState(
                                targetValue = if (isSelected) optionAccent else cs.onSurfaceVariant,
                                animationSpec = motion.fastEffectsSpec(),
                                label = "drink_pill_fg_${option.id}"
                            )
                            Surface(
                                shape = CircleShape,
                                color = bgColor,
                                border = BorderStroke(
                                    width = if (isSelected) 1.2.dp else 0.85.dp,
                                    color = if (isSelected) optionAccent.copy(alpha = 0.55f) else cs.outlineVariant.copy(alpha = 0.45f)
                                ),
                                modifier = Modifier
                                    .heightIn(min = 38.dp)
                                    .clip(CircleShape)
                                    .clickable(role = Role.Tab) {
                                        motion.performHaptic(view)
                                        selectedDrink = option.id
                                    }
                                    .semantics { selected = isSelected }
                                    .testTag("water_drink_${option.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = option.icon,
                                        contentDescription = null,
                                        tint = fgColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = option.label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                        ),
                                        color = if (isSelected) cs.onSurface else cs.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Tactile Container Quick-Add Cards (+150 Cup / +250 Glass / +500 Bottle)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QUICK_CONTAINERS.forEach { container ->
                            val accent = Color(activeDrinkSpec.accentHex)
                            val isHeroSize = container.amountMl == 250
                            HabitFlowGlassButton(
                                onClick = {
                                    motion.performHaptic(
                                        view,
                                        isHeroConfirmation = (consumedMl + container.amountMl) >= dailyGoalMl
                                    )
                                    onAddWater(container.amountMl, selectedDrink)
                                },
                                shape = RoundedCornerShape(16.dp),
                                tintColor = if (isHeroSize) domain.hydrationContainer else cs.surfaceContainerHigh,
                                contentColor = if (isHeroSize) domain.onHydrationContainer else cs.onSurface,
                                useGlassShader = false,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("water_quick_${container.amountMl}")
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Icon(
                                        imageVector = container.icon,
                                        contentDescription = null,
                                        tint = if (isHeroSize) domain.onHydrationContainer else accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = container.title,
                                        style = MaterialTheme.typography.labelLarge.tabular().copy(fontWeight = FontWeight.Bold),
                                        color = if (isHeroSize) domain.onHydrationContainer else cs.onSurface
                                    )
                                    Text(
                                        text = "${container.caption} • ml",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isHeroSize) domain.onHydrationContainer.copy(alpha = 0.80f) else cs.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Custom & Undo Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HabitFlowGlassButton(
                            onClick = { showCustomSheet = true },
                            shape = RoundedCornerShape(14.dp),
                            tintColor = cs.primaryContainer,
                            contentColor = cs.onPrimaryContainer,
                            useGlassShader = false,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("water_custom_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Custom", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = onUndoLastLog,
                            enabled = todayLogs.isNotEmpty(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("water_undo_last_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Undo Last")
                        }
                    }
                }
            }

            // 3. Today's Drink Breakdown Strip (only when logged today)
            if (drinkBreakdown.isNotEmpty() && consumedMl > 0) {
                item(key = "water_drink_mix") {
                    HabitCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("BEVERAGE MIX TODAY", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                            Text(
                                text = "${todayLogs.size} ${if (todayLogs.size == 1) "entry" else "entries"}",
                                style = MaterialTheme.typography.labelMedium.tabular(),
                                color = cs.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(cs.surfaceContainerHighest),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            drinkBreakdown.forEach { (drink, ml) ->
                                val fraction = (ml.toFloat() / consumedMl.toFloat()).coerceAtLeast(0.05f)
                                val color = drinkColorFor(drink, domain.hydration)
                                Box(
                                    modifier = Modifier
                                        .weight(fraction)
                                        .fillMaxHeight()
                                        .background(color)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            drinkBreakdown.forEach { (drink, ml) ->
                                val color = drinkColorFor(drink, domain.hydration)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(color)
                                    )
                                    Text(
                                        text = "$drink $ml ml",
                                        style = MaterialTheme.typography.labelMedium.tabular(),
                                        color = cs.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Upgraded 7-Day Hydration Chart with Goal Threshold Line
            item(key = "water_weekly_history") {
                val maxDayMl = remember(last7Days, totalsByDate, dailyGoalMl) {
                    maxOf(dailyGoalMl, last7Days.maxOfOrNull { (d, _) -> totalsByDate[d] ?: 0 } ?: dailyGoalMl)
                        .coerceAtLeast(500)
                }
                val avgMl = remember(last7Days, totalsByDate) {
                    last7Days.sumOf { (d, _) -> totalsByDate[d] ?: 0 } / 7
                }
                val goalDaysCount = remember(last7Days, totalsByDate, dailyGoalMl) {
                    last7Days.count { (d, _) -> (totalsByDate[d] ?: 0) >= dailyGoalMl }
                }
                val goalLineRatio = remember(dailyGoalMl, maxDayMl) {
                    (dailyGoalMl.toFloat() / maxDayMl.toFloat()).coerceIn(0.05f, 1f)
                }

                HabitCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("7-DAY RHYTHM", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                            Text(
                                text = "Average $avgMl ml / day",
                                style = MaterialTheme.typography.titleSmall.tabular(),
                                color = cs.onSurface
                            )
                        }
                        MetricBadge(
                            label = "$goalDaysCount / 7 goal days",
                            containerColor = if (goalDaysCount >= 5) domain.successContainer else cs.primaryContainer,
                            contentColor = if (goalDaysCount >= 5) domain.onSuccessContainer else cs.onPrimaryContainer
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    val chartHeight = 96.dp
                    val dashColor = cs.outline.copy(alpha = 0.60f)

                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Top value labels
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            last7Days.forEach { (dateStr, _) ->
                                val ml = totalsByDate[dateStr] ?: 0
                                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = when {
                                            ml >= 1000 -> String.format(Locale.US, "%.1fL", ml / 1000f)
                                            ml > 0 -> "$ml"
                                            else -> "-"
                                        },
                                        style = MaterialTheme.typography.labelSmall.tabular(),
                                        color = if (dateStr == todayDateString) domain.hydration else cs.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // Bars with overlaid dashed daily goal threshold line
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(chartHeight)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                last7Days.forEach { (dateStr, _) ->
                                    val ml = totalsByDate[dateStr] ?: 0
                                    val targetRatio = (ml.toFloat() / maxDayMl).coerceIn(0f, 1f)
                                    val animatedRatio by animateFloatAsState(
                                        targetValue = targetRatio,
                                        animationSpec = motion.spatialSpec(),
                                        label = "water_bar_$dateStr"
                                    )
                                    val metGoal = ml >= dailyGoalMl
                                    val isToday = dateStr == todayDateString

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight(),
                                        contentAlignment = Alignment.BottomCenter
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .width(22.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(cs.surfaceContainerHigh.copy(alpha = 0.72f)),
                                            contentAlignment = Alignment.BottomCenter
                                        ) {
                                            if (animatedRatio > 0f) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .fillMaxHeight(animatedRatio.coerceAtLeast(0.06f))
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(
                                                            when {
                                                                metGoal -> domain.success
                                                                isToday -> domain.hydration
                                                                else -> domain.hydration.copy(alpha = 0.50f)
                                                            }
                                                        )
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val goalY = size.height * (1f - goalLineRatio)
                                drawLine(
                                    color = dashColor,
                                    start = Offset(0f, goalY),
                                    end = Offset(size.width, goalY),
                                    strokeWidth = 1.25.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 9f), 0f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // Day labels
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            last7Days.forEach { (dateStr, dayLabel) ->
                                val isToday = dateStr == todayDateString
                                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (isToday) "Today" else dayLabel.take(3),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (isToday) domain.hydration else cs.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 5. Today's Water Log Header
            item(key = "water_log_header") {
                SectionLabel(title = "Today's Log (${todayLogs.size})")
            }

            if (todayLogs.isEmpty()) {
                item(key = "water_log_empty") {
                    HabitCard(modifier = Modifier.fillMaxWidth()) {
                        GeometricEmptyState(
                            artType = EmptyStateArtType.HYDRATION,
                            title = "No drinks logged today",
                            subtitle = "Pick a beverage type above and tap +150, +250, or +500 to start."
                        )
                    }
                }
            } else {
                items(todayLogs, key = { it.id }) { log ->
                    val timeLabel = remember(log.timestamp) {
                        SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(log.timestamp))
                    }
                    val drinkAccent = drinkColorFor(log.drinkType, domain.hydration)
                    val drinkIcon = drinkIconFor(log.drinkType)
                    HabitCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CompactIconBadge(
                                icon = drinkIcon,
                                accentColor = drinkAccent,
                                size = 40.dp,
                                iconSize = 20.dp
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "+${log.amountMl} ml",
                                        style = MaterialTheme.typography.titleSmall.tabular().copy(fontWeight = FontWeight.Bold),
                                        color = cs.onSurface
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = drinkAccent.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = log.drinkType,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = drinkAccent,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = timeLabel,
                                    style = MaterialTheme.typography.bodySmall.tabular(),
                                    color = cs.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { onDeleteLog(log) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete ${log.amountMl} ml entry",
                                    tint = cs.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showGoalSheet) {
        var goalSlider by rememberSaveable { mutableIntStateOf(dailyGoalMl) }
        HabitFlowGlassBottomSheet(
            onDismissRequest = { showGoalSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Daily Hydration Target", style = MaterialTheme.typography.headlineSmall, color = cs.onSurface)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = "$goalSlider ml",
                        style = MaterialTheme.typography.headlineMedium.tabular().copy(fontWeight = FontWeight.Bold),
                        color = domain.hydration
                    )
                    Text(
                        text = "≈ ${goalSlider / 250} glasses / day",
                        style = MaterialTheme.typography.labelMedium.tabular(),
                        color = cs.onSurfaceVariant
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1500, 2000, 2500, 3000, 3500).forEach { presetMl ->
                        FilterChip(
                            selected = goalSlider == presetMl,
                            onClick = { goalSlider = presetMl },
                            label = {
                                val liters = presetMl / 1000f
                                Text(String.format(Locale.US, "%.1fL", liters))
                            },
                            modifier = Modifier.heightIn(min = 44.dp)
                        )
                    }
                }
                Slider(
                    value = goalSlider.toFloat(),
                    onValueChange = { goalSlider = (it.toInt() / 50) * 50 },
                    valueRange = 1000f..5000f
                )
                Text(
                    text = "Most adults aim between 2,000 ml and 3,000 ml daily depending on climate and activity.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showGoalSheet = false },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f).height(50.dp)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            onUpdateGoal(goalSlider)
                            showGoalSheet = false
                        },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f).height(50.dp)
                    ) {
                        Text("Save Goal")
                    }
                }
            }
        }
    }

    if (showCustomSheet) {
        var amountInput by rememberSaveable { mutableStateOf("350") }
        var drinkType by rememberSaveable { mutableStateOf(selectedDrink) }
        val parsedAmount = amountInput.toIntOrNull()

        HabitFlowGlassBottomSheet(
            onDismissRequest = { showCustomSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Log Custom Hydration", style = MaterialTheme.typography.headlineSmall, color = cs.onSurface)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(200, 330, 450, 750, 1000).forEach { quickMl ->
                        FilterChip(
                            selected = parsedAmount == quickMl,
                            onClick = { amountInput = quickMl.toString() },
                            label = { Text("$quickMl ml", style = MaterialTheme.typography.labelLarge.tabular()) },
                            modifier = Modifier.heightIn(min = 44.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { input -> amountInput = input.filter { it.isDigit() }.take(4) },
                    label = { Text("Amount (ml)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Drink type", style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DRINK_OPTIONS.forEach { opt ->
                        FilterChip(
                            selected = drinkType == opt.id,
                            onClick = { drinkType = opt.id },
                            label = { Text(opt.id) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                Button(
                    onClick = {
                        val valid = parsedAmount?.coerceIn(10, 5000) ?: return@Button
                        selectedDrink = drinkType
                        onAddWater(valid, drinkType)
                        showCustomSheet = false
                    },
                    enabled = parsedAmount != null && parsedAmount in 10..5000,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text(
                        text = if (parsedAmount != null && parsedAmount in 10..5000) {
                            "Log $parsedAmount ml $drinkType"
                        } else {
                            "Enter 10 – 5000 ml"
                        }
                    )
                }
            }
        }
    }
}

private fun drinkColorFor(drinkType: String, defaultColor: Color): Color {
    return DRINK_OPTIONS.firstOrNull { it.id.equals(drinkType, ignoreCase = true) }
        ?.let { Color(it.accentHex) }
        ?: defaultColor
}

private fun drinkIconFor(drinkType: String): ImageVector {
    return DRINK_OPTIONS.firstOrNull { it.id.equals(drinkType, ignoreCase = true) }?.icon
        ?: Icons.Rounded.WaterDrop
}

/**
 * Zero-allocation sculpted Liquid Glass carafe vessel with depth gradient fill, dual harmonic
 * waves, floating micro-bubbles, calibration marks, and high-contrast readable % capsule.
 */
@Composable
private fun SpatialLiquidVessel(
    progress: Float,
    liquidColor: Color,
    goalMl: Int,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current
    val motion = LocalHabitMotion.current
    val animatedFill by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = motion.spatialSpec(),
        label = "water_vessel_fill"
    )

    val wavePhase = if (!motion.isReducedOrOff && animatedFill > 0.01f && animatedFill < 0.99f) {
        val infinite = rememberInfiniteTransition(label = "water_wave_phase")
        val p by infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = motion.durationMs(3000).coerceAtLeast(1000), easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wave_rad"
        )
        p
    } else {
        0f
    }

    val vesselPath = remember { Path() }
    val backWave = remember { Path() }
    val frontWave = remember { Path() }

    val pctInt = (progress.coerceIn(0f, 1f) * 100).toInt()
    Box(
        modifier = modifier.semantics {
            contentDescription = "Hydration progress vessel at $pctInt percent of $goalMl ml goal"
        },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val corner = 28.dp.toPx()

            vesselPath.reset()
            vesselPath.addRoundRect(
                RoundRect(
                    rect = Rect(0f, 0f, w, h),
                    cornerRadius = CornerRadius(corner, corner)
                )
            )

            // Interior glass chamber tint
            drawPath(
                path = vesselPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        cs.surfaceContainerHigh.copy(alpha = 0.78f),
                        cs.surfaceContainer.copy(alpha = 0.92f)
                    )
                )
            )

            val liquidGradient = Brush.verticalGradient(
                colors = listOf(
                    liquidColor.copy(alpha = 0.78f),
                    liquidColor
                )
            )

            clipPath(vesselPath) {
                val fillY = h * (1f - animatedFill)
                if (animatedFill > 0.005f) {
                    if (motion.isReducedOrOff || animatedFill >= 0.99f) {
                        drawRect(
                            brush = liquidGradient,
                            topLeft = Offset(0f, fillY),
                            size = Size(w, h - fillY)
                        )
                        drawLine(
                            color = Color.White.copy(alpha = 0.45f),
                            start = Offset(0f, fillY),
                            end = Offset(w, fillY),
                            strokeWidth = 2.dp.toPx()
                        )
                    } else {
                        val amp = 5.dp.toPx()
                        val steps = 28

                        backWave.reset()
                        backWave.moveTo(0f, h)
                        backWave.lineTo(0f, fillY)
                        for (i in 0..steps) {
                            val t = i.toFloat() / steps
                            val x = w * t
                            val y = fillY + (sin(t * 2.0 * PI + wavePhase + 1.55) * amp).toFloat()
                            backWave.lineTo(x, y)
                        }
                        backWave.lineTo(w, h)
                        backWave.close()
                        drawPath(backWave, color = liquidColor.copy(alpha = 0.34f))

                        frontWave.reset()
                        frontWave.moveTo(0f, h)
                        frontWave.lineTo(0f, fillY)
                        for (i in 0..steps) {
                            val t = i.toFloat() / steps
                            val x = w * t
                            val y = fillY + (sin(t * 2.0 * PI + wavePhase) * amp).toFloat()
                            frontWave.lineTo(x, y)
                        }
                        frontWave.lineTo(w, h)
                        frontWave.close()
                        drawPath(frontWave, brush = liquidGradient)

                        // Rising subtle caustic bubbles inside liquid volume
                        if (animatedFill > 0.16f) {
                            val bY1 = fillY + (h - fillY) * (0.28f + 0.08f * sin(wavePhase))
                            val bY2 = fillY + (h - fillY) * (0.62f - 0.06f * sin(wavePhase + 1.1f))
                            val bY3 = fillY + (h - fillY) * (0.78f + 0.05f * sin(wavePhase + 2.2f))
                            drawCircle(
                                color = Color.White.copy(alpha = 0.24f),
                                radius = 3.2.dp.toPx(),
                                center = Offset(w * 0.28f, bY1)
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = 0.20f),
                                radius = 2.2.dp.toPx(),
                                center = Offset(w * 0.72f, bY2)
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = 0.18f),
                                radius = 2.6.dp.toPx(),
                                center = Offset(w * 0.48f, bY3)
                            )
                        }
                    }
                }

                // Subtle measurement ticks (25%, 50%, 75%)
                listOf(0.25f, 0.50f, 0.75f).forEach { mark ->
                    val y = h * (1f - mark)
                    drawLine(
                        color = cs.outline.copy(alpha = 0.35f),
                        start = Offset(w - 15.dp.toPx(), y),
                        end = Offset(w - 5.dp.toPx(), y),
                        strokeWidth = 1.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Left glass specular highlight edge
                drawLine(
                    color = Color.White.copy(alpha = if (isDark) 0.20f else 0.46f),
                    start = Offset(10.dp.toPx(), 18.dp.toPx()),
                    end = Offset(10.dp.toPx(), h - 18.dp.toPx()),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Outer specular glass rim stroke
            drawPath(
                path = vesselPath,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (isDark) 0.26f else 0.68f),
                        cs.outlineVariant.copy(alpha = 0.65f),
                        liquidColor.copy(alpha = 0.35f)
                    )
                ),
                style = Stroke(width = 1.5.dp.toPx())
            )
        }

        // High-contrast readable % pill regardless of meniscus intersection
        Surface(
            shape = CircleShape,
            color = cs.surface.copy(alpha = if (isDark) 0.78f else 0.86f),
            border = BorderStroke(0.85.dp, Color.White.copy(alpha = if (isDark) 0.18f else 0.55f))
        ) {
            Text(
                text = "$pctInt%",
                style = MaterialTheme.typography.titleMedium.tabular().copy(fontWeight = FontWeight.Bold),
                color = cs.onSurface,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
            )
        }
    }
}
