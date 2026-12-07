@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.habitflow.app.ui.components

import android.text.format.DateFormat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habitflow.app.data.HabitTimeFormatter
import com.habitflow.app.ui.glass.HabitCard
import com.habitflow.app.ui.glass.HabitFlowGlassBottomSheet
import com.habitflow.app.ui.glass.habitFrostedSurface
import com.habitflow.app.ui.theme.tabular

/**
 * Interactive Material 3 clock/keyboard TimePicker dialog returning minute-of-day (0..1439)
 * or null when cleared (if [allowClear] is true).
 */
@Composable
fun HabitTimePickerDialog(
    title: String,
    initialMinuteOfDay: Int,
    allowClear: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (minuteOfDay: Int?) -> Unit
) {
    val context = LocalContext.current
    val is24Hour = remember(context) { DateFormat.is24HourFormat(context) }
    val safeMin = if (initialMinuteOfDay in 0 until HabitTimeFormatter.DAY_MINUTES) initialMinuteOfDay else 9 * 60
    val pickerState = rememberTimePickerState(
        initialHour = safeMin / 60,
        initialMinute = safeMin % 60,
        is24Hour = is24Hour
    )
    var useKeyboardInput by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                IconButton(onClick = { useKeyboardInput = !useKeyboardInput }) {
                    Icon(
                        imageVector = if (useKeyboardInput) Icons.Rounded.Schedule else Icons.Rounded.Keyboard,
                        contentDescription = if (useKeyboardInput) "Switch to clock dial" else "Switch to keyboard input"
                    )
                }
            }
        },
        text = {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                if (useKeyboardInput) {
                    TimeInput(state = pickerState)
                } else {
                    TimePicker(state = pickerState)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(pickerState.hour * 60 + pickerState.minute) }
            ) {
                Text("Set Time")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (allowClear) {
                    TextButton(onClick = { onConfirm(null) }) {
                        Text("Clear")
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    )
}

/**
 * Streak-parity duration picker bottom sheet with interactive Hour/Minute steppers and presets.
 */
@Composable
fun HabitDurationPickerSheet(
    initialMinutes: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var minutes by remember(initialMinutes) { mutableIntStateOf(initialMinutes.coerceIn(0, HabitTimeFormatter.DAY_MINUTES)) }
    val hours = minutes / 60
    val restMin = minutes % 60
    val presets = listOf(15, 30, 45, 60, 90, 120)

    HabitFlowGlassBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Planned Duration", style = MaterialTheme.typography.headlineSmall, color = cs.onSurface)

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = HabitTimeFormatter.formatDuration(minutes),
                    style = MaterialTheme.typography.displaySmall.tabular().copy(fontWeight = FontWeight.Bold),
                    color = cs.primary
                )
            }

            DurationStepRow(
                label = "Hours",
                valueText = "$hours",
                canDecrease = hours > 0,
                canIncrease = hours < 23,
                onDecrease = { minutes = (minutes - 60).coerceAtLeast(0) },
                onIncrease = { minutes = (minutes + 60).coerceAtMost(HabitTimeFormatter.DAY_MINUTES - 1) }
            )

            DurationStepRow(
                label = "Minutes",
                valueText = "$restMin",
                canDecrease = minutes >= 5,
                canIncrease = minutes + 5 < HabitTimeFormatter.DAY_MINUTES,
                onDecrease = { minutes = (minutes - 5).coerceAtLeast(0) },
                onIncrease = { minutes = (minutes + 5).coerceAtMost(HabitTimeFormatter.DAY_MINUTES - 1) }
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                presets.forEach { preset ->
                    FilterChip(
                        selected = minutes == preset,
                        onClick = { minutes = preset },
                        label = { Text(HabitTimeFormatter.formatDuration(preset)) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (minutes > 0) {
                    TextButton(onClick = { onConfirm(0) }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Clear")
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Cancel")
                }
                Button(
                    onClick = { onConfirm(minutes) },
                    shape = CircleShape,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Apply")
                }
            }
        }
    }
}

@Composable
fun DurationStepRow(
    label: String,
    valueText: String,
    canDecrease: Boolean,
    canIncrease: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cs.surfaceContainerHigh.copy(alpha = 0.65f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = cs.onSurface,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDecrease, enabled = canDecrease) {
                Icon(Icons.Rounded.Remove, contentDescription = "Decrease $label")
            }
            Text(
                text = valueText,
                style = MaterialTheme.typography.titleMedium.tabular().copy(fontWeight = FontWeight.Bold),
                color = cs.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(42.dp)
            )
            IconButton(onClick = onIncrease, enabled = canIncrease) {
                Icon(Icons.Rounded.Add, contentDescription = "Increase $label")
            }
        }
    }
}

/**
 * Streak-parity HabitTimeFields composable: allows picking a Planned Start Time via visual
 * Clock Picker, picking a Duration via presets or custom stepper sheet, and previewing end time.
 */
@Composable
fun HabitTimeAndDurationSection(
    plannedMinute: Int,
    durationMinutes: Int,
    accentColor: Color,
    onChanged: (plannedMinute: Int, durationMinutes: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val is24Hour = remember(context) { DateFormat.is24HourFormat(context) }

    var showTimeDialog by remember { mutableStateOf(false) }
    var showDurationSheet by remember { mutableStateOf(false) }

    val isPlanned = plannedMinute >= 0
    val presets = listOf(15, 30, 60)

    HabitCard(
        modifier = modifier.fillMaxWidth(),
        useGlassWhenEnabled = true,
        containerColor = cs.surfaceContainerHigh.copy(alpha = 0.48f)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            TimePillActionRow(
                icon = Icons.Rounded.Schedule,
                accentColor = accentColor,
                label = "Planned time",
                value = if (isPlanned) HabitTimeFormatter.formatClockDisplay(plannedMinute, is24Hour) else "Anytime",
                onClick = { showTimeDialog = true },
                onClear = if (isPlanned) ({ onChanged(-1, 0) }) else null
            )

            Text(
                text = if (isPlanned) {
                    if (durationMinutes > 0) {
                        "Window: ${HabitTimeFormatter.formatTimeRange(plannedMinute, durationMinutes, is24Hour)}"
                    } else {
                        "Tap duration below to block time in your day"
                    }
                } else {
                    "Pick a preferred time of day so HabitFlow orders and guides your flow."
                },
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )

            if (isPlanned) {
                TimePillActionRow(
                    icon = Icons.Rounded.HourglassBottom,
                    accentColor = accentColor,
                    label = "Duration",
                    value = HabitTimeFormatter.formatDuration(durationMinutes),
                    onClick = { showDurationSheet = true },
                    onClear = if (durationMinutes > 0) ({ onChanged(plannedMinute, 0) }) else null
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = durationMinutes == preset,
                            onClick = { onChanged(plannedMinute, preset) },
                            label = { Text(HabitTimeFormatter.formatDuration(preset)) }
                        )
                    }
                    FilterChip(
                        selected = durationMinutes > 0 && durationMinutes !in presets,
                        onClick = { showDurationSheet = true },
                        label = {
                            Text(
                                if (durationMinutes > 0 && durationMinutes !in presets) {
                                    HabitTimeFormatter.formatDuration(durationMinutes)
                                } else "Custom"
                            )
                        }
                    )
                }
            }
        }
    }

    if (showTimeDialog) {
        HabitTimePickerDialog(
            title = "Set Planned Time",
            initialMinuteOfDay = if (isPlanned) plannedMinute else 9 * 60,
            allowClear = isPlanned,
            onDismiss = { showTimeDialog = false },
            onConfirm = { picked ->
                showTimeDialog = false
                if (picked == null) {
                    onChanged(-1, 0)
                } else {
                    onChanged(picked, durationMinutes)
                }
            }
        )
    }

    if (showDurationSheet) {
        HabitDurationPickerSheet(
            initialMinutes = durationMinutes,
            onDismiss = { showDurationSheet = false },
            onConfirm = { chosen ->
                showDurationSheet = false
                onChanged(plannedMinute, chosen)
            }
        )
    }
}

@Composable
fun TimePillActionRow(
    icon: ImageVector,
    accentColor: Color,
    label: String,
    value: String,
    onClick: () -> Unit,
    onClear: (() -> Unit)? = null
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = cs.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .habitFrostedSurface(
                    shape = RoundedCornerShape(12.dp),
                    tintColor = accentColor.copy(alpha = 0.18f),
                    accentRim = accentColor
                )
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.tabular().copy(fontWeight = FontWeight.Bold),
                color = accentColor
            )
        }
        if (onClear != null) {
            IconButton(onClick = onClear, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "Clear $label", modifier = Modifier.size(16.dp))
            }
        }
    }
}
