@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
package com.habitflow.app.ui.features.routine

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.habitflow.app.data.HabitTimeFormatter
import com.habitflow.app.data.db.RoutineItemEntity
import com.habitflow.app.ui.components.CompactIconBadge
import com.habitflow.app.ui.components.EditorialScreenHeader
import com.habitflow.app.ui.components.EmptyStateArtType
import com.habitflow.app.ui.components.GeometricEmptyState
import com.habitflow.app.ui.components.HabitTimePickerDialog
import com.habitflow.app.ui.components.MetricBadge
import com.habitflow.app.ui.components.RefinedLinearProgress
import com.habitflow.app.ui.components.SpatialRadialProgressRing
import com.habitflow.app.ui.components.TimePillActionRow
import com.habitflow.app.ui.glass.HabitCard
import com.habitflow.app.ui.glass.HabitFlowGlassBottomSheet
import com.habitflow.app.ui.glass.HabitFlowGlassButton
import com.habitflow.app.ui.glass.HabitFlowGlassChip
import com.habitflow.app.ui.glass.HabitFlowGlassIconButton
import com.habitflow.app.ui.glass.HabitFlowGlassToolbar
import com.habitflow.app.ui.glass.habitFlowGlassContainer
import com.habitflow.app.ui.glass.habitFlowScrollEdgeEffect
import com.habitflow.app.ui.theme.LocalDomainColors
import com.habitflow.app.ui.theme.LocalHabitMotion
import com.habitflow.app.ui.theme.LocalHabitSpacing
import com.habitflow.app.ui.theme.tabular

@Composable
internal fun RoutineEditorSheet(
    initialItem: RoutineItemEntity?,
    nextSortOrder: Int,
    onDismiss: () -> Unit,
    onSave: (RoutineItemEntity) -> Unit,
    onDelete: (() -> Unit)?,
    onPermissionDenied: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current

    var title by rememberSaveable { mutableStateOf(initialItem?.title ?: "") }
    var block by rememberSaveable { mutableStateOf(initialItem?.block ?: "Morning") }
    var customBlock by rememberSaveable {
        mutableStateOf(if (initialItem != null && initialItem.block !in STANDARD_BLOCKS) initialItem.block else "")
    }
    var useCustomBlock by rememberSaveable {
        mutableStateOf(initialItem != null && initialItem.block !in STANDARD_BLOCKS)
    }
    var timeString by rememberSaveable { mutableStateOf(initialItem?.timeString ?: "07:30") }
    var reminderEnabled by rememberSaveable { mutableStateOf(initialItem?.reminderEnabled ?: false) }

    var confirmDelete by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    val is24Hour = remember(context) { DateFormat.is24HourFormat(context) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) reminderEnabled = true else {
            reminderEnabled = false
            onPermissionDenied()
        }
    }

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
            Text(
                text = if (initialItem == null) "New Routine Step" else "Edit Routine Step",
                style = MaterialTheme.typography.headlineSmall,
                color = cs.onSurface
            )

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 64) title = it },
                label = { Text("Step title") },
                placeholder = { Text("e.g., Sunlight & Glass of Water") },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth().testTag("routine_editor_title")
            )

            Text("Time of day", style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                STANDARD_BLOCKS.forEach { b ->
                    FilterChip(
                        selected = !useCustomBlock && block == b,
                        onClick = {
                            useCustomBlock = false
                            block = b
                            if (initialItem == null) {
                                timeString = HabitTimeFormatter.formatStorageClock(
                                    HabitTimeFormatter.defaultMinuteForRoutineBlock(b)
                                )
                            }
                        },
                        label = { Text(b) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
                FilterChip(
                    selected = useCustomBlock,
                    onClick = { useCustomBlock = true },
                    label = { Text("Custom") },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }

            if (useCustomBlock) {
                OutlinedTextField(
                    value = customBlock,
                    onValueChange = { if (it.length <= 24) customBlock = it },
                    label = { Text("Custom block name") },
                    placeholder = { Text("e.g., Pre-Workout") },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            TimePillActionRow(
                icon = Icons.Rounded.Schedule,
                accentColor = cs.primary,
                label = "Scheduled time",
                value = HabitTimeFormatter.formatClockDisplay(timeString, is24Hour),
                onClick = { showTimePicker = true }
            )

            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Reminder notification", style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                    Text("Alert at the scheduled time", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                }
                Switch(
                    checked = reminderEnabled,
                    onCheckedChange = { enable ->
                        if (!enable) {
                            reminderEnabled = false
                        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                        ) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            reminderEnabled = true
                        }
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (onDelete != null) {
                    TextButton(
                        onClick = { confirmDelete = true },
                        colors = ButtonDefaults.textButtonColors(contentColor = cs.error),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("Delete")
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val trimmed = title.trim()
                        val resolvedBlock = if (useCustomBlock) customBlock.trim().ifBlank { "Custom" } else block
                        if (trimmed.isNotEmpty()) {
                            val entity = initialItem?.copy(
                                title = trimmed,
                                block = resolvedBlock,
                                timeString = timeString.ifBlank { "08:00" },
                                reminderEnabled = reminderEnabled
                            ) ?: RoutineItemEntity(
                                title = trimmed,
                                block = resolvedBlock,
                                timeString = timeString.ifBlank { "08:00" },
                                reminderEnabled = reminderEnabled,
                                sortOrder = nextSortOrder
                            )
                            onSave(entity)
                        }
                    },
                    enabled = title.trim().isNotEmpty(),
                    shape = CircleShape,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("routine_editor_save")
                ) {
                    Text(if (initialItem == null) "Add" else "Save")
                }
            }
        }
    }

    if (showTimePicker) {
        HabitTimePickerDialog(
            title = "Routine Step Time",
            initialMinuteOfDay = HabitTimeFormatter.parseClockMinutes(timeString) ?: (7 * 60 + 30),
            onDismiss = { showTimePicker = false },
            onConfirm = { mins ->
                showTimePicker = false
                if (mins != null) {
                    timeString = HabitTimeFormatter.formatStorageClock(mins)
                }
            }
        )
    }

    if (confirmDelete && onDelete != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete routine step?") },
            text = {
                Text("Remove \"${initialItem?.title ?: title}\" from your daily routine?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDelete()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = cs.error),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirmDelete = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}
