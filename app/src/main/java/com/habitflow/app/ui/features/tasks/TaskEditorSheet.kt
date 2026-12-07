@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
package com.habitflow.app.ui.features.tasks

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habitflow.app.data.HabitTimeFormatter
import com.habitflow.app.data.SmartTitleParser
import com.habitflow.app.data.StreakCalculator
import com.habitflow.app.data.db.TaskEntity
import com.habitflow.app.ui.components.HabitTimePickerDialog
import com.habitflow.app.ui.components.EditorialScreenHeader
import com.habitflow.app.ui.components.EmptyStateArtType
import com.habitflow.app.ui.components.GeometricEmptyState
import com.habitflow.app.ui.components.IconAndEmojiPickerSection
import com.habitflow.app.ui.components.MetricBadge
import com.habitflow.app.ui.components.RefinedLinearProgress
import com.habitflow.app.ui.glass.HabitCard
import com.habitflow.app.ui.glass.HabitFlowGlassBottomSheet
import com.habitflow.app.ui.glass.HabitFlowGlassButton
import com.habitflow.app.ui.glass.HabitFlowGlassChip
import com.habitflow.app.ui.glass.HabitFlowGlassIconButton
import com.habitflow.app.ui.glass.HabitFlowGlassSurface
import com.habitflow.app.ui.glass.HabitFlowGlassToolbar
import com.habitflow.app.ui.glass.habitFlowGlassContainer
import com.habitflow.app.ui.glass.habitFlowScrollEdgeEffect
import com.habitflow.app.ui.theme.LocalDomainColors
import com.habitflow.app.ui.theme.LocalHabitSpacing
import com.habitflow.app.ui.theme.tabular
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun TaskEditorSheet(
    initialTask: TaskEntity?,
    nextSortOrder: Int,
    onDismiss: () -> Unit,
    onSave: (TaskEntity) -> Unit,
    onDelete: (() -> Unit)?
) {
    val cs = MaterialTheme.colorScheme
    var title by rememberSaveable { mutableStateOf(initialTask?.title ?: "") }
    var plainNotes by rememberSaveable { mutableStateOf(TaskCategoryCodec.extractPlainNotes(initialTask?.notes ?: "")) }
    var category by rememberSaveable { mutableStateOf(TaskCategoryCodec.extractCategory(initialTask?.notes ?: "") ?: "Personal") }
    var priority by rememberSaveable { mutableStateOf(initialTask?.priority ?: "Medium") }
    var dueMillis by rememberSaveable { mutableLongStateOf(initialTask?.dueDateMillis ?: StreakCalculator.todayEndOfDayMillis()) }
    var dueTimeMinutes by rememberSaveable { mutableIntStateOf(initialTask?.dueTimeMinutes ?: -1) }
    var repeatRule by rememberSaveable { mutableStateOf(initialTask?.repeatRule ?: "") }
    var isPinned by rememberSaveable { mutableStateOf(initialTask?.isPinned ?: false) }
    var iconKey by rememberSaveable { mutableStateOf(initialTask?.iconKey ?: "") }
    var showTaskTimePicker by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val is24Hour = remember(context) { android.text.format.DateFormat.is24HourFormat(context) }
    val smartSuggestion = remember(title) { SmartTitleParser.parse(title) }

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
                text = if (initialTask == null) "New Task" else "Edit Task",
                style = MaterialTheme.typography.headlineSmall,
                color = cs.onSurface
            )

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 80) title = it },
                label = { Text("Task title") },
                placeholder = { Text("Try: Gym tomorrow at 6pm weekly") },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth().testTag("task_editor_title")
            )

            if (smartSuggestion != null) {
                HabitCard(
                    onClick = {
                        title = smartSuggestion.cleanTitle
                        if (smartSuggestion.dueDateMillis > 0L) dueMillis = smartSuggestion.dueDateMillis
                        if (smartSuggestion.dueTimeMinutes >= 0) dueTimeMinutes = smartSuggestion.dueTimeMinutes
                        if (smartSuggestion.repeatRule.isNotBlank()) repeatRule = smartSuggestion.repeatRule
                    },
                    useGlassWhenEnabled = true,
                    containerColor = cs.primaryContainer.copy(alpha = 0.28f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Smart Schedule Detected", style = MaterialTheme.typography.labelSmall, color = cs.primary)
                            Text(smartSuggestion.summaryLabel, style = MaterialTheme.typography.bodySmall, color = cs.onSurface)
                        }
                        MetricBadge(label = "Apply", containerColor = cs.primary, contentColor = cs.onPrimary)
                    }
                }
            }

            OutlinedTextField(
                value = plainNotes,
                onValueChange = { if (it.length <= 240) plainNotes = it },
                label = { Text("Notes (optional)") },
                minLines = 2,
                maxLines = 3,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            )

            IconAndEmojiPickerSection(
                selectedKey = iconKey,
                onSelectKey = { iconKey = it },
                allowClear = true
            )

            Text("Category", style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TASK_CATEGORIES.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            Text("Priority", style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("High", "Medium", "Low").forEach { p ->
                    FilterChip(
                        selected = priority == p,
                        onClick = { priority = p },
                        label = { Text(p) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            Text("Due date", style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
            val todayEnd = remember { StreakCalculator.todayEndOfDayMillis() }
            val tomorrowEnd = remember { StreakCalculator.daysFromNowMillis(1) }
            val in3Days = remember { StreakCalculator.daysFromNowMillis(3) }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "Today" to todayEnd,
                    "Tomorrow" to tomorrowEnd,
                    "In 3 Days" to in3Days,
                    "No date" to 0L
                ).forEach { (label, millis) ->
                    val selected = if (millis == 0L) dueMillis == 0L else kotlin.math.abs(dueMillis - millis) < 43_200_000L
                    FilterChip(
                        selected = selected,
                        onClick = { dueMillis = millis },
                        label = { Text(label) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            Text("Time of day", style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
            val quickTaskMinutes = listOf(9 * 60, 13 * 60, 18 * 60, 21 * 60)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = dueTimeMinutes < 0,
                    onClick = { dueTimeMinutes = -1 },
                    label = { Text("Anytime") }
                )
                quickTaskMinutes.forEach { mins ->
                    FilterChip(
                        selected = dueTimeMinutes == mins,
                        onClick = { dueTimeMinutes = mins },
                        label = {
                            Text(
                                HabitTimeFormatter.formatClockDisplay(mins, is24Hour),
                                style = MaterialTheme.typography.labelMedium.tabular()
                            )
                        }
                    )
                }
                FilterChip(
                    selected = dueTimeMinutes >= 0 && dueTimeMinutes !in quickTaskMinutes,
                    onClick = { showTaskTimePicker = true },
                    label = {
                        Text(
                            if (dueTimeMinutes >= 0 && dueTimeMinutes !in quickTaskMinutes) {
                                HabitTimeFormatter.formatClockDisplay(dueTimeMinutes, is24Hour)
                            } else "Custom…"
                        )
                    }
                )
            }

            Text("Repeat", style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "" to "None",
                    "DAILY" to "Daily",
                    "WEEKLY:1" to "Weekly",
                    "MONTHLY" to "Monthly",
                    "EVERY:3:DAYS" to "Every 3d",
                    "SPACED:1" to "Spaced review"
                ).forEach { (rule, label) ->
                    FilterChip(
                        selected = if (rule.isEmpty()) repeatRule.isEmpty() else repeatRule.startsWith(rule.substringBefore(":")),
                        onClick = { repeatRule = rule },
                        label = { Text(label) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Pin to top of Tasks", style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                Switch(checked = isPinned, onCheckedChange = { isPinned = it })
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (onDelete != null) {
                    TextButton(
                        onClick = onDelete,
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
                        if (trimmed.isNotEmpty()) {
                            val encodedNotes = TaskCategoryCodec.encode(category, plainNotes)
                            val entity = initialTask?.copy(
                                title = trimmed,
                                notes = encodedNotes,
                                priority = priority,
                                dueDateMillis = dueMillis,
                                dueTimeMinutes = dueTimeMinutes,
                                repeatRule = repeatRule,
                                isPinned = isPinned,
                                iconKey = iconKey.trim()
                            ) ?: TaskEntity(
                                title = trimmed,
                                notes = encodedNotes,
                                priority = priority,
                                dueDateMillis = dueMillis,
                                dueTimeMinutes = dueTimeMinutes,
                                repeatRule = repeatRule,
                                isPinned = isPinned,
                                iconKey = iconKey.trim(),
                                sortOrder = nextSortOrder
                            )
                            onSave(entity)
                        }
                    },
                    enabled = title.trim().isNotEmpty(),
                    shape = CircleShape,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("task_editor_save")
                ) {
                    Text(if (initialTask == null) "Add" else "Save")
                }
            }
        }
    }

    if (showTaskTimePicker) {
        HabitTimePickerDialog(
            title = "Task Due Time",
            initialMinuteOfDay = if (dueTimeMinutes >= 0) dueTimeMinutes else 9 * 60,
            allowClear = dueTimeMinutes >= 0,
            onDismiss = { showTaskTimePicker = false },
            onConfirm = { chosen ->
                showTaskTimePicker = false
                dueTimeMinutes = chosen ?: -1
            }
        )
    }
}
