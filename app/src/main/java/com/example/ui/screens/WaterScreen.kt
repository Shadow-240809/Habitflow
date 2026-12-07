@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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
import com.example.ui.glass.habitFlowGlassContainer
import com.example.ui.glass.habitFlowScrollEdgeEffect
import com.example.ui.theme.LocalDomainColors
import com.example.ui.theme.LocalHabitMotion
import com.example.ui.theme.LocalHabitSpacing
import com.example.ui.theme.tabular
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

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

    var showGoalDialog by remember { mutableStateOf(false) }
    var showCustomSheet by remember { mutableStateOf(false) }

    val todayLogs = remember(waterLogs, todayDateString) {
        waterLogs.filter { it.dateString == todayDateString }.sortedByDescending { it.timestamp }
    }
    val consumedMl = remember(todayLogs) { todayLogs.sumOf { it.amountMl } }
    val remainingMl = (dailyGoalMl - consumedMl).coerceAtLeast(0)
    val progress = if (dailyGoalMl > 0) (consumedMl.toFloat() / dailyGoalMl).coerceIn(0f, 1f) else 0f
    val goalReached = consumedMl >= dailyGoalMl && dailyGoalMl > 0

    val last7Days = remember(todayDateString) { StreakCalculator.lastSevenDays(todayDateString) }
    val totalsByDate = remember(waterLogs) {
        waterLogs.groupBy { it.dateString }.mapValues { (_, list) -> list.sumOf { it.amountMl } }
    }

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
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Editorial Header
            item(key = "water_header") {
                EditorialScreenHeader(
                    eyebrow = if (goalReached) "Daily hydration goal met" else "$remainingMl ml remaining today",
                    title = "Hydration",
                    trailing = {
                        HabitFlowGlassButton(
                            onClick = { showGoalDialog = true },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("water_edit_goal_button")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("${dailyGoalMl} ml", style = MaterialTheme.typography.labelLarge.tabular())
                        }
                    }
                )
            }

            // Geometric Liquid Vessel Hero Card (crisp solid Material 3 surface for gauge legibility)
            item(key = "water_vessel_card") {
                HabitCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        GeometricLiquidVessel(
                            progress = progress,
                            liquidColor = if (goalReached) domain.success else domain.hydration,
                            modifier = Modifier
                                .width(116.dp)
                                .height(168.dp)
                        )

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("CONSUMED", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                                OdometerCounter(
                                    count = consumedMl,
                                    suffix = " ml",
                                    style = MaterialTheme.typography.displayMedium.tabular(),
                                    color = cs.onSurface
                                )
                            }

                            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.55f))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("GOAL", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                                    Text(
                                        text = "$dailyGoalMl ml",
                                        style = MaterialTheme.typography.titleSmall.tabular(),
                                        color = cs.onSurface
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = if (goalReached) "STATUS" else "REMAINING",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.onSurfaceVariant
                                    )
                                    Text(
                                        text = if (goalReached) "Complete" else "$remainingMl ml",
                                        style = MaterialTheme.typography.titleSmall.tabular(),
                                        color = if (goalReached) domain.success else domain.hydration
                                    )
                                }
                            }

                            if (goalReached) {
                                MetricBadge(
                                    label = "Goal reached",
                                    icon = Icons.Rounded.CheckCircle,
                                    containerColor = domain.successContainer,
                                    contentColor = domain.onSuccessContainer
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Quick-Add (+150 / +250 / +500 / Custom) grouped with Vitro glassEffectContainer
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .habitFlowGlassContainer(spacing = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(150, 250, 500).forEach { ml ->
                                HabitFlowGlassButton(
                                    onClick = {
                                        motion.performHaptic(view, isHeroConfirmation = (consumedMl + ml) >= dailyGoalMl)
                                        onAddWater(ml, "Water")
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    tintColor = cs.secondaryContainer,
                                    contentColor = cs.onSecondaryContainer,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("water_quick_$ml")
                                ) {
                                    Text("+$ml", style = MaterialTheme.typography.labelLarge.tabular())
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HabitFlowGlassButton(
                                onClick = { showCustomSheet = true },
                                shape = RoundedCornerShape(14.dp),
                                tintColor = cs.primaryContainer,
                                contentColor = cs.onPrimaryContainer,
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
                                shape = MaterialTheme.shapes.medium,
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
            }

            // 7-Day Hydration History Chart
            item(key = "water_weekly_history") {
                val maxDayMl = remember(last7Days, totalsByDate, dailyGoalMl) {
                    maxOf(dailyGoalMl, last7Days.maxOfOrNull { (d, _) -> totalsByDate[d] ?: 0 } ?: dailyGoalMl).coerceAtLeast(500)
                }
                val avgMl = remember(last7Days, totalsByDate) {
                    last7Days.sumOf { (d, _) -> totalsByDate[d] ?: 0 } / 7
                }

                HabitCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("7-DAY HISTORY", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                            Text("Weekly average: $avgMl ml", style = MaterialTheme.typography.titleSmall.tabular(), color = cs.onSurface)
                        }
                        MetricBadge(label = "Goal ${dailyGoalMl} ml")
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        last7Days.forEach { (dateStr, dayLabel) ->
                            val ml = totalsByDate[dateStr] ?: 0
                            val barRatio = (ml.toFloat() / maxDayMl).coerceIn(0f, 1f)
                            val metGoal = ml >= dailyGoalMl
                            val isToday = dateStr == todayDateString

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = if (ml >= 1000) String.format(Locale.US, "%.1fL", ml / 1000f) else if (ml > 0) "${ml}" else "-",
                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                    color = cs.onSurfaceVariant
                                )
                                Box(
                                    modifier = Modifier
                                        .height(84.dp)
                                        .width(20.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(cs.surfaceContainerHigh),
                                    contentAlignment = Alignment.BottomCenter
                                ) {
                                    if (barRatio > 0f) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height((84f * barRatio).dp.coerceAtLeast(6.dp))
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(
                                                    when {
                                                        metGoal -> domain.success
                                                        isToday -> domain.hydration
                                                        else -> domain.hydration.copy(alpha = 0.55f)
                                                    }
                                                )
                                        )
                                    }
                                }
                                Text(
                                    text = dayLabel.take(3),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isToday) domain.hydration else cs.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Today's Water Log Header
            item(key = "water_log_header") {
                SectionLabel(title = "Today's Log (${todayLogs.size})")
            }

            if (todayLogs.isEmpty()) {
                item(key = "water_log_empty") {
                    HabitCard(modifier = Modifier.fillMaxWidth()) {
                        GeometricEmptyState(
                            artType = EmptyStateArtType.HYDRATION,
                            title = "No drinks logged today",
                            subtitle = "Use the quick-add buttons above to log your first glass of water."
                        )
                    }
                }
            } else {
                items(todayLogs, key = { it.id }) { log ->
                    val timeLabel = remember(log.timestamp) {
                        SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(log.timestamp))
                    }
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
                                icon = Icons.Rounded.WaterDrop,
                                accentColor = domain.hydration,
                                size = 38.dp,
                                iconSize = 18.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "+${log.amountMl} ml • ${log.drinkType}",
                                    style = MaterialTheme.typography.titleSmall.tabular(),
                                    color = cs.onSurface
                                )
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

    if (showGoalDialog) {
        var goalSlider by rememberSaveable { mutableIntStateOf(dailyGoalMl) }
        AlertDialog(
            onDismissRequest = { showGoalDialog = false },
            title = { Text("Daily Hydration Goal") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "$goalSlider ml",
                        style = MaterialTheme.typography.headlineMedium.tabular(),
                        color = domain.hydration
                    )
                    Slider(
                        value = goalSlider.toFloat(),
                        onValueChange = { goalSlider = (it.toInt() / 50) * 50 },
                        valueRange = 1000f..5000f
                    )
                    Text(
                        text = "Recommended range: 2,000 – 3,000 ml per day.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateGoal(goalSlider)
                        showGoalDialog = false
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Save Goal")
                }
            },
            dismissButton = {
                TextButton(onClick = { showGoalDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showCustomSheet) {
        var amountInput by rememberSaveable { mutableStateOf("350") }
        var drinkType by rememberSaveable { mutableStateOf("Water") }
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
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Water", "Sparkling", "Herbal Tea", "Electrolytes").forEach { type ->
                        FilterChip(
                            selected = drinkType == type,
                            onClick = { drinkType = type },
                            label = { Text(type) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                Button(
                    onClick = {
                        val valid = parsedAmount?.coerceIn(10, 5000) ?: return@Button
                        onAddWater(valid, drinkType)
                        showCustomSheet = false
                    },
                    enabled = parsedAmount != null && parsedAmount in 10..5000,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text("Add Entry")
                }
            }
        }
    }
}

/**
 * Architectural geometric liquid vessel with spring level rise, subtle dual-sine wave,
 * and a clean static layered meniscus fallback whenever animations are reduced or off.
 */
@Composable
private fun GeometricLiquidVessel(
    progress: Float,
    liquidColor: Color,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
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
                animation = tween(durationMillis = motion.durationMs(3200).coerceAtLeast(1000), easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wave_rad"
        )
        p
    } else {
        0f
    }

    val pctInt = (progress.coerceIn(0f, 1f) * 100).toInt()
    Box(
        modifier = modifier.semantics {
            contentDescription = "Hydration progress vessel at $pctInt percent"
        },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val corner = 24.dp.toPx()
            val vesselPath = Path().apply {
                addRoundRect(
                    RoundRect(
                        rect = Rect(0f, 0f, w, h),
                        cornerRadius = CornerRadius(corner, corner)
                    )
                )
            }

            // Vessel interior background
            drawPath(path = vesselPath, color = cs.surfaceContainer)

            // Clipped liquid layer
            clipPath(vesselPath) {
                val fillY = h * (1f - animatedFill)
                if (animatedFill > 0.005f) {
                    if (motion.isReducedOrOff || animatedFill >= 0.99f) {
                        // Crisp accessible static fill when animations are reduced/off
                        drawRect(
                            color = liquidColor.copy(alpha = 0.85f),
                            topLeft = Offset(0f, fillY),
                            size = androidx.compose.ui.geometry.Size(w, h - fillY)
                        )
                        drawLine(
                            color = liquidColor,
                            start = Offset(0f, fillY),
                            end = Offset(w, fillY),
                            strokeWidth = 2.5.dp.toPx()
                        )
                    } else {
                        val amp = 5.dp.toPx()
                        val backWave = Path().apply {
                            moveTo(0f, h)
                            lineTo(0f, fillY)
                            val steps = 28
                            for (i in 0..steps) {
                                val x = w * (i.toFloat() / steps)
                                val y = fillY + (sin((i.toFloat() / steps) * 2.0 * PI + wavePhase + 1.4) * amp).toFloat()
                                lineTo(x, y)
                            }
                            lineTo(w, h)
                            close()
                        }
                        drawPath(backWave, color = liquidColor.copy(alpha = 0.35f))

                        val frontWave = Path().apply {
                            moveTo(0f, h)
                            lineTo(0f, fillY)
                            val steps = 28
                            for (i in 0..steps) {
                                val x = w * (i.toFloat() / steps)
                                val y = fillY + (sin((i.toFloat() / steps) * 2.0 * PI + wavePhase) * amp).toFloat()
                                lineTo(x, y)
                            }
                            lineTo(w, h)
                            close()
                        }
                        drawPath(frontWave, color = liquidColor.copy(alpha = 0.88f))
                    }
                }

                // Subtle architectural measurement ticks (25%, 50%, 75%)
                listOf(0.25f, 0.50f, 0.75f).forEach { mark ->
                    val y = h * (1f - mark)
                    drawLine(
                        color = cs.outline.copy(alpha = 0.30f),
                        start = Offset(w - 14.dp.toPx(), y),
                        end = Offset(w - 4.dp.toPx(), y),
                        strokeWidth = 1.4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            // Crisp outer vessel hairline
            drawPath(
                path = vesselPath,
                color = cs.outlineVariant,
                style = Stroke(width = 1.5.dp.toPx())
            )
        }

        // Centered Percentage Label
        Text(
            text = "$pctInt%",
            style = MaterialTheme.typography.titleLarge.tabular().copy(fontWeight = FontWeight.Bold),
            color = if (progress > 0.52f) Color.White else cs.onSurface
        )
    }
}
