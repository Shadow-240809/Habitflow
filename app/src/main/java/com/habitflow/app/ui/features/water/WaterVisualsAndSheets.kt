@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
package com.habitflow.app.ui.features.water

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
import com.habitflow.app.data.StreakCalculator
import com.habitflow.app.data.db.WaterLogEntity
import com.habitflow.app.ui.components.CompactIconBadge
import com.habitflow.app.ui.components.EditorialScreenHeader
import com.habitflow.app.ui.components.EmptyStateArtType
import com.habitflow.app.ui.components.GeometricEmptyState
import com.habitflow.app.ui.components.HabitFlowSlider
import com.habitflow.app.ui.components.MetricBadge
import com.habitflow.app.ui.components.OdometerCounter
import com.habitflow.app.ui.components.SectionLabel
import com.habitflow.app.ui.glass.HabitCard
import com.habitflow.app.ui.glass.HabitFlowGlassBottomSheet
import com.habitflow.app.ui.glass.HabitFlowGlassButton
import com.habitflow.app.ui.glass.habitFlowScrollEdgeEffect
import com.habitflow.app.ui.theme.LocalDomainColors
import com.habitflow.app.ui.theme.LocalHabitMotion
import com.habitflow.app.ui.theme.LocalHabitSpacing
import com.habitflow.app.ui.theme.LocalIsDarkTheme
import com.habitflow.app.ui.theme.tabular
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

@Immutable
internal data class DrinkOption(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val accentHex: Long
)

internal val DRINK_OPTIONS = listOf(
    DrinkOption("Water", "Water", Icons.Rounded.WaterDrop, 0xFF0284C7L),
    DrinkOption("Sparkling", "Sparkling", Icons.Rounded.Waves, 0xFF0891B2L),
    DrinkOption("Herbal Tea", "Tea", Icons.Rounded.EmojiFoodBeverage, 0xFF059669L),
    DrinkOption("Electrolytes", "Electrolytes", Icons.Rounded.Bolt, 0xFFD97706L)
)

@Immutable
internal data class ContainerQuickOption(
    val amountMl: Int,
    val title: String,
    val caption: String,
    val icon: ImageVector
)

internal val QUICK_CONTAINERS = listOf(
    ContainerQuickOption(150, "+150", "Cup", Icons.Rounded.LocalCafe),
    ContainerQuickOption(250, "+250", "Glass", Icons.Rounded.LocalDrink),
    ContainerQuickOption(500, "+500", "Bottle", Icons.Rounded.WaterDrop)
)


@Composable
internal fun HydrationGoalSheet(
    dailyGoalMl: Int,
    onDismiss: () -> Unit,
    onSaveGoal: (Int) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val domain = LocalDomainColors.current
    var goalSlider by rememberSaveable { mutableIntStateOf(dailyGoalMl) }

    HabitFlowGlassBottomSheet(
        onDismissRequest = onDismiss,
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
            HabitFlowSlider(
                value = goalSlider.toFloat(),
                onValueChange = { goalSlider = (it.toInt() / 50) * 50 },
                valueRange = 1000f..5000f,
                accentColor = domain.hydration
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
                    onClick = onDismiss,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = { onSaveGoal(goalSlider) },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Text("Save Goal")
                }
            }
        }
    }
}

@Composable
internal fun CustomHydrationSheet(
    initialDrink: String,
    onDismiss: () -> Unit,
    onLogCustom: (amountMl: Int, drinkType: String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var amountInput by rememberSaveable { mutableStateOf("350") }
    var drinkType by rememberSaveable { mutableStateOf(initialDrink) }
    val parsedAmount = amountInput.toIntOrNull()

    HabitFlowGlassBottomSheet(
        onDismissRequest = onDismiss,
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
                    onLogCustom(valid, drinkType)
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

internal fun drinkColorFor(drinkType: String, defaultColor: Color): Color {
    return DRINK_OPTIONS.firstOrNull { it.id.equals(drinkType, ignoreCase = true) }
        ?.let { Color(it.accentHex) }
        ?: defaultColor
}

internal fun drinkIconFor(drinkType: String): ImageVector {
    return DRINK_OPTIONS.firstOrNull { it.id.equals(drinkType, ignoreCase = true) }?.icon
        ?: Icons.Rounded.WaterDrop
}

/**
 * Zero-allocation sculpted Liquid Glass carafe vessel with depth gradient fill, dual harmonic
 * waves, floating micro-bubbles, calibration marks, and high-contrast readable % capsule.
 */
@Composable
internal fun SpatialLiquidVessel(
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

