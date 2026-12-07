@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
package com.habitflow.app.ui.features.focus

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.habitflow.app.data.HabitTimeFormatter
import com.habitflow.app.focus.FocusTimerMode
import com.habitflow.app.ui.components.DurationStepRow
import com.habitflow.app.ui.components.HabitFlowOptionStrip
import com.habitflow.app.ui.components.OptionStripItem
import com.habitflow.app.ui.glass.HabitCard
import com.habitflow.app.ui.glass.HabitFlowGlassBottomSheet
import com.habitflow.app.ui.theme.tabular

/**
 * Streak-inspired custom Focus & Pomodoro time configuration sheet supporting:
 * - Mode switching (Timer countdown, Pomodoro cycles, open-ended Flowtime)
 * - Exact minute/hour customization via presets, steppers (+/-1, +/-5, +/-1h) or direct keypad entry
 * - Live Pomodoro break duration & round count configuration + saving custom quick presets
 */
@Composable
fun FocusCustomTimeSheet(
    initialMode: FocusTimerMode,
    initialFocusMinutes: Int,
    initialBreakMinutes: Int,
    initialRounds: Int,
    isActiveSession: Boolean,
    isBreakPhase: Boolean,
    canSavePreset: Boolean,
    onDismiss: () -> Unit,
    onApply: (
        mode: FocusTimerMode,
        targetMinutes: Int,
        breakMinutes: Int,
        rounds: Int,
        saveAsPreset: Boolean
    ) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val is24Hour = remember(context) { DateFormat.is24HourFormat(context) }

    var mode by remember(initialMode) {
        mutableStateOf(if (isBreakPhase) FocusTimerMode.POMODORO else initialMode)
    }
    var focusMinutes by remember(initialFocusMinutes) {
        mutableIntStateOf(initialFocusMinutes.coerceIn(1, 600))
    }
    var breakMinutes by remember(initialBreakMinutes) {
        mutableIntStateOf(if (initialBreakMinutes > 0) initialBreakMinutes.coerceIn(1, 120) else 5)
    }
    var rounds by remember(initialRounds) {
        mutableIntStateOf(initialRounds.coerceIn(1, 12))
    }
    var showExactFocusInput by remember { mutableStateOf(false) }
    var exactFocusText by remember(initialFocusMinutes) { mutableStateOf(focusMinutes.toString()) }
    var saveAsPreset by remember { mutableStateOf(false) }

    val focusPresets = listOf(10, 15, 25, 45, 60, 90)
    val breakPresets = listOf(5, 10, 15, 20)
    val roundPresets = listOf(1, 2, 4, 6, 8)
    val nowMillis = remember(focusMinutes, breakMinutes, rounds, mode) { System.currentTimeMillis() }

    HabitFlowGlassBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (isActiveSession) "Change Timer" else "Custom Focus & Pomodoro",
                    style = MaterialTheme.typography.headlineSmall,
                    color = cs.onSurface
                )
                Text(
                    text = if (isActiveSession) {
                        "Adjust duration, break time, or rounds live without resetting elapsed focus."
                    } else {
                        "Choose Timer, Pomodoro cycles, or Flowtime with exact minute control."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }

            if (!isBreakPhase) {
                HabitFlowOptionStrip(
                    items = FocusTimerMode.entries.map { OptionStripItem(it.name, it.label) },
                    selectedId = mode.name,
                    onSelect = { selected ->
                        mode = runCatching { FocusTimerMode.valueOf(selected) }.getOrDefault(FocusTimerMode.TIMER)
                    }
                )
            }

            if (mode == FocusTimerMode.FLOW) {
                HabitCard(
                    useGlassWhenEnabled = true,
                    containerColor = cs.surfaceContainerHigh.copy(alpha = 0.55f)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "∞  Open Flowtime",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = cs.primary
                        )
                        Text(
                            text = "Counts upward with no countdown limit. End whenever your flow naturally wraps.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                // Live duration + end-time summary card
                HabitCard(
                    useGlassWhenEnabled = true,
                    containerColor = cs.surfaceContainerHigh.copy(alpha = 0.52f)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val headline = if (mode == FocusTimerMode.POMODORO) {
                            "${HabitTimeFormatter.formatDuration(focusMinutes)} + ${breakMinutes}m"
                        } else {
                            HabitTimeFormatter.formatDuration(focusMinutes)
                        }
                        Text(
                            text = headline,
                            style = MaterialTheme.typography.displaySmall.tabular().copy(fontWeight = FontWeight.Bold),
                            color = cs.primary
                        )
                        val endHint = HabitTimeFormatter.formatFocusEndAt(nowMillis, focusMinutes * 60, is24Hour)
                        val cycleTotalMin = focusMinutes * rounds + if (mode == FocusTimerMode.POMODORO) {
                            breakMinutes * (rounds - 1).coerceAtLeast(0)
                        } else 0
                        Text(
                            text = if (mode == FocusTimerMode.POMODORO) {
                                "$endHint • $rounds rounds (${HabitTimeFormatter.formatDuration(cycleTotalMin)} total)"
                            } else {
                                endHint
                            },
                            style = MaterialTheme.typography.labelLarge.tabular(),
                            color = cs.onSurfaceVariant
                        )
                    }
                }

                // Focus Duration Selection & Exact Custom Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Focus Duration",
                        style = MaterialTheme.typography.titleSmall,
                        color = cs.onSurface
                    )
                    TextButton(
                        onClick = {
                            exactFocusText = focusMinutes.toString()
                            showExactFocusInput = !showExactFocusInput
                        }
                    ) {
                        Icon(
                            imageVector = if (showExactFocusInput) Icons.Rounded.Timer else Icons.Rounded.Keyboard,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (showExactFocusInput) "Use Steppers" else "Type Minutes")
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    focusPresets.forEach { preset ->
                        FilterChip(
                            selected = focusMinutes == preset,
                            onClick = {
                                focusMinutes = preset
                                exactFocusText = preset.toString()
                            },
                            label = { Text(HabitTimeFormatter.formatDuration(preset)) }
                        )
                    }
                }

                if (showExactFocusInput) {
                    OutlinedTextField(
                        value = exactFocusText,
                        onValueChange = { raw ->
                            val filtered = raw.filter { it.isDigit() }.take(3)
                            exactFocusText = filtered
                            val parsed = filtered.toIntOrNull()
                            if (parsed != null && parsed in 1..600) {
                                focusMinutes = parsed
                            }
                        },
                        label = { Text("Exact Focus Minutes (1–600)") },
                        suffix = { Text("min (${HabitTimeFormatter.formatDuration(focusMinutes)})") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    val focusHours = focusMinutes / 60
                    val focusRestMin = focusMinutes % 60
                    DurationStepRow(
                        label = "Hours",
                        valueText = "$focusHours",
                        canDecrease = focusMinutes > 60,
                        canIncrease = focusMinutes + 60 <= 600,
                        onDecrease = { focusMinutes = (focusMinutes - 60).coerceAtLeast(1) },
                        onIncrease = { focusMinutes = (focusMinutes + 60).coerceAtMost(600) }
                    )
                    FineMinuteStepRow(
                        label = "Minutes",
                        displayText = "${focusRestMin}m",
                        value = focusMinutes,
                        min = 1,
                        max = 600,
                        onChanged = { focusMinutes = it }
                    )
                }

                if (mode == FocusTimerMode.POMODORO) {
                    Text(
                        text = "Break Duration",
                        style = MaterialTheme.typography.titleSmall,
                        color = cs.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        breakPresets.forEach { preset ->
                            FilterChip(
                                selected = breakMinutes == preset,
                                onClick = { breakMinutes = preset },
                                label = { Text("${preset}m") }
                            )
                        }
                    }
                    FineMinuteStepRow(
                        label = "Custom Break",
                        displayText = "${breakMinutes}m",
                        value = breakMinutes,
                        min = 1,
                        max = 120,
                        onChanged = { breakMinutes = it }
                    )

                    Text(
                        text = "Pomodoro Rounds",
                        style = MaterialTheme.typography.titleSmall,
                        color = cs.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        roundPresets.forEach { count ->
                            FilterChip(
                                selected = rounds == count,
                                onClick = { rounds = count },
                                label = { Text("${count}x") }
                            )
                        }
                    }
                    DurationStepRow(
                        label = "Custom Rounds (1–12)",
                        valueText = "${rounds}x",
                        canDecrease = rounds > 1,
                        canIncrease = rounds < 12,
                        onDecrease = { rounds = (rounds - 1).coerceAtLeast(1) },
                        onIncrease = { rounds = (rounds + 1).coerceAtMost(12) }
                    )
                }
            }

            if (canSavePreset && !isActiveSession) {
                Surface(
                    onClick = { saveAsPreset = !saveAsPreset },
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceContainerHigh.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BookmarkAdd,
                            contentDescription = null,
                            tint = cs.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Save as quick preset pill",
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Checkbox(checked = saveAsPreset, onCheckedChange = { saveAsPreset = it })
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Spacer(modifier = Modifier.weight(1f))
                TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val finalTarget = if (mode == FocusTimerMode.FLOW) 0 else focusMinutes.coerceIn(1, 600)
                        val finalBreak = if (mode == FocusTimerMode.POMODORO) breakMinutes.coerceIn(1, 120) else 0
                        val finalRounds = if (mode == FocusTimerMode.POMODORO) rounds.coerceIn(1, 12) else 1
                        onApply(mode, finalTarget, finalBreak, finalRounds, saveAsPreset)
                    },
                    shape = CircleShape,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(if (isActiveSession) "Apply Changes" else "Set Timer")
                }
            }
        }
    }
}

@Composable
private fun FineMinuteStepRow(
    label: String,
    displayText: String,
    value: Int,
    min: Int,
    max: Int,
    onChanged: (Int) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cs.surfaceContainerHigh.copy(alpha = 0.65f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = cs.onSurface,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = { onChanged((value - 5).coerceAtLeast(min)) },
                enabled = value > min
            ) {
                Text("-5")
            }
            IconButton(
                onClick = { onChanged((value - 1).coerceAtLeast(min)) },
                enabled = value > min
            ) {
                Icon(Icons.Rounded.Remove, contentDescription = "Decrease $label by 1 minute")
            }
            Text(
                text = displayText,
                style = MaterialTheme.typography.titleMedium.tabular().copy(fontWeight = FontWeight.Bold),
                color = cs.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(46.dp)
            )
            IconButton(
                onClick = { onChanged((value + 1).coerceAtMost(max)) },
                enabled = value < max
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Increase $label by 1 minute")
            }
            TextButton(
                onClick = { onChanged((value + 5).coerceAtMost(max)) },
                enabled = value < max
            ) {
                Text("+5")
            }
        }
    }
}
