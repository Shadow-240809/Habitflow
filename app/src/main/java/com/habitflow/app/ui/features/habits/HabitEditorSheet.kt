@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
package com.habitflow.app.ui.features.habits

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.habitflow.app.data.HabitTimeFormatter
import com.habitflow.app.data.StreakCalculator
import com.habitflow.app.data.db.HabitEntity
import com.habitflow.app.data.db.HabitIntervalType
import com.habitflow.app.data.db.HabitKind
import com.habitflow.app.data.db.HabitSubstep
import com.habitflow.app.ui.HabitWithStats
import com.habitflow.app.ui.components.CompactIconBadge
import com.habitflow.app.ui.components.CompactSearchPill
import com.habitflow.app.ui.components.EditorialScreenHeader
import com.habitflow.app.ui.components.EmptyStateArtType
import com.habitflow.app.ui.components.GeometricEmptyState
import com.habitflow.app.ui.components.HABIT_ICONS
import com.habitflow.app.ui.components.HabitFlowOptionStrip
import com.habitflow.app.ui.components.HabitFlowSlider
import com.habitflow.app.ui.components.HabitGlyphBadge
import com.habitflow.app.ui.components.HabitIconAndEmojiPickerSheet
import com.habitflow.app.ui.components.HabitIconCatalog
import com.habitflow.app.ui.components.HabitIconCategory
import com.habitflow.app.ui.components.HabitTimeAndDurationSection
import com.habitflow.app.ui.components.HabitTimePickerDialog
import com.habitflow.app.ui.components.HeroHabitCheckButton
import com.habitflow.app.ui.components.IconAndEmojiPickerSection
import com.habitflow.app.ui.components.TimePillActionRow
import com.habitflow.app.ui.components.MetricBadge
import com.habitflow.app.ui.components.OptionStripItem
import com.habitflow.app.ui.components.RefinedLinearProgress
import com.habitflow.app.ui.components.SegmentedProgressStrip
import com.habitflow.app.ui.components.SegmentedViewSwitch
import com.habitflow.app.ui.components.habitIconForKey
import com.habitflow.app.ui.glass.HabitCard
import com.habitflow.app.ui.glass.HabitFlowGlassBottomSheet
import com.habitflow.app.ui.glass.HabitFlowGlassButton
import com.habitflow.app.ui.glass.HabitFlowGlassChip
import com.habitflow.app.ui.glass.habitFlowScrollEdgeEffect
import com.habitflow.app.ui.theme.HabitCategory
import com.habitflow.app.ui.theme.LocalDomainColors
import com.habitflow.app.ui.theme.LocalHabitMotion
import com.habitflow.app.ui.theme.LocalHabitSpacing
import com.habitflow.app.ui.theme.SEED_COLOR_PRESETS
import com.habitflow.app.ui.theme.rememberHarmonizedColor
import com.habitflow.app.ui.theme.tabular
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Shared Add/Edit Habit bottom sheet reused across HabitsScreen and HabitDetailScreen.
 */
@Composable
fun HabitEditorSheet(
    initialHabit: HabitEntity?,
    nextSortOrder: Int,
    onDismiss: () -> Unit,
    onSave: (HabitEntity) -> Unit,
    onDelete: (() -> Unit)?,
    onPermissionDenied: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current

    var title by rememberSaveable { mutableStateOf(initialHabit?.title ?: "") }
    var description by rememberSaveable { mutableStateOf(initialHabit?.description ?: "") }
    var iconKey by rememberSaveable { mutableStateOf(initialHabit?.iconKey ?: "target") }
    var colorArgb by rememberSaveable { mutableLongStateOf(initialHabit?.colorArgb ?: SEED_COLOR_PRESETS.first().argb) }
    var habitKind by rememberSaveable { mutableStateOf(initialHabit?.parsedKind?.name ?: HabitKind.POSITIVE.name) }
    var intervalType by rememberSaveable { mutableStateOf(initialHabit?.parsedInterval?.name ?: HabitIntervalType.DAILY.name) }
    var frequency by rememberSaveable { mutableIntStateOf(initialHabit?.frequencyPerWeek ?: 7) }
    var selectedWeekdaysCsv by rememberSaveable { mutableStateOf(initialHabit?.scheduleWeekdaysCsv?.ifBlank { "1,2,3,4,5" } ?: "1,2,3,4,5") }
    var everyDaysText by rememberSaveable { mutableStateOf((initialHabit?.scheduleEveryDays ?: 2).toString()) }
    var fromLastDone by rememberSaveable { mutableStateOf(initialHabit?.fromLastDone ?: false) }
    var targetText by rememberSaveable {
        mutableStateOf(
            (initialHabit?.perDayTarget ?: 1.0).let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() }
        )
    }
    var unitLabel by rememberSaveable { mutableStateOf(initialHabit?.unitLabel ?: "") }
    var incrementText by rememberSaveable {
        mutableStateOf(
            (initialHabit?.incrementAmount ?: 1.0).let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() }
        )
    }
    var dailyCostText by rememberSaveable {
        mutableStateOf(
            (initialHabit?.dailyCost ?: 0.0).let { if (it <= 0.0) "" else it.toString() }
        )
    }
    var substeps by remember { mutableStateOf(initialHabit?.substeps ?: emptyList()) }
    var newStepDraft by rememberSaveable { mutableStateOf("") }
    var reminderEnabled by rememberSaveable { mutableStateOf(initialHabit?.reminderEnabled ?: false) }
    var reminderTime by rememberSaveable { mutableStateOf(initialHabit?.reminderTime?.ifBlank { "08:00" } ?: "08:00") }
    var keepReminding by rememberSaveable { mutableStateOf(initialHabit?.keepReminding ?: false) }
    var plannedMinute by rememberSaveable { mutableIntStateOf(initialHabit?.plannedMinute ?: -1) }
    var durationMinutes by rememberSaveable { mutableIntStateOf(initialHabit?.durationMinutes ?: 0) }
    var snoozeMinutes by rememberSaveable { mutableIntStateOf(initialHabit?.snoozeMinutes ?: 10) }
    var repeatEveryMinutes by rememberSaveable { mutableIntStateOf(initialHabit?.repeatEveryMinutes ?: 0) }
    var repeatUntilMinute by rememberSaveable { mutableIntStateOf(initialHabit?.repeatUntilMinute ?: (22 * 60)) }
    var showFullIconPicker by remember { mutableStateOf(false) }
    var showReminderTimePicker by remember { mutableStateOf(false) }
    var showUntilTimePicker by remember { mutableStateOf(false) }
    val is24Hour = remember(context) { android.text.format.DateFormat.is24HourFormat(context) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            reminderEnabled = true
        } else {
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = if (initialHabit == null) "New Habit" else "Edit Habit",
                style = MaterialTheme.typography.headlineSmall,
                color = cs.onSurface
            )

            // Live Habit Preview Pill
            val previewAccent = rememberHarmonizedColor(Color(colorArgb))
            HabitCard(
                modifier = Modifier.fillMaxWidth(),
                useGlassWhenEnabled = true,
                containerColor = previewAccent.copy(alpha = 0.12f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HabitGlyphBadge(
                        iconKey = iconKey,
                        accentColor = previewAccent,
                        size = 42.dp,
                        iconSize = 21.dp,
                        modifier = Modifier.clickable { showFullIconPicker = true }
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = title.trim().ifEmpty { "Habit preview" },
                            style = MaterialTheme.typography.titleSmall,
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val timeSummary = HabitTimeFormatter.formatHabitTimeBadge(
                            plannedMinute = plannedMinute,
                            durationMinutes = durationMinutes,
                            reminderTime = reminderTime,
                            reminderEnabled = reminderEnabled,
                            is24Hour = is24Hour
                        )
                        Text(
                            text = (if (frequency >= 7) "Daily" else "${frequency}x / week") +
                                if (timeSummary.isNotBlank()) " • $timeSummary" else "",
                            style = MaterialTheme.typography.bodySmall.tabular(),
                            color = cs.onSurfaceVariant
                        )
                    }
                    MetricBadge(
                        label = HabitIconCatalog.categoryLabelFor(iconKey),
                        containerColor = previewAccent.copy(alpha = 0.16f),
                        contentColor = previewAccent
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 60) title = it },
                label = { Text("Habit name") },
                placeholder = { Text("e.g., Morning Meditation") },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("habit_editor_title")
            )

            OutlinedTextField(
                value = description,
                onValueChange = { if (it.length <= 160) description = it },
                label = { Text("Why or Cue (optional)") },
                placeholder = { Text("e.g., After pouring coffee") },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            )

            // Habit Kind
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Habit Type", style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                HabitFlowOptionStrip(
                    items = HabitKind.entries.map { OptionStripItem(it.name, it.label) },
                    selectedId = habitKind,
                    onSelect = { habitKind = it }
                )
            }

            if (habitKind == HabitKind.QUANTITATIVE.name) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = targetText,
                        onValueChange = { targetText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(6) },
                        label = { Text("Daily Target") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = incrementText,
                        onValueChange = { incrementText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(5) },
                        label = { Text("+ Step") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = unitLabel,
                        onValueChange = { unitLabel = it.take(16) },
                        label = { Text("Unit") },
                        placeholder = { Text("min") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("min", "pages", "km", "steps", "glasses").forEach { unit ->
                        FilterChip(
                            selected = unitLabel.equals(unit, ignoreCase = true),
                            onClick = { unitLabel = unit },
                            label = { Text(unit) }
                        )
                    }
                }
            } else if (habitKind == HabitKind.AVOID.name) {
                OutlinedTextField(
                    value = dailyCostText,
                    onValueChange = { dailyCostText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(7) },
                    label = { Text("Estimated daily cost saved (optional)") },
                    placeholder = { Text("e.g., 5.00") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Icon & Emoji Picker
            IconAndEmojiPickerSection(
                selectedKey = iconKey,
                onSelectKey = { iconKey = it },
                allowClear = false
            )

            // Harmonized Accent Color Picker
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Accent Color", style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(SEED_COLOR_PRESETS, key = { it.name }) { preset ->
                        val selected = colorArgb == preset.argb
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(preset.color)
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) cs.onSurface else cs.outlineVariant,
                                    shape = CircleShape
                                )
                                .clickable(role = Role.Button) { colorArgb = preset.argb },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(Icons.Rounded.Check, contentDescription = preset.name, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            // Scheduling & Cadence
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Schedule", style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HabitIntervalType.entries.forEach { iv ->
                        FilterChip(
                            selected = intervalType == iv.name,
                            onClick = {
                                intervalType = iv.name
                                if (iv == HabitIntervalType.DAILY) frequency = 7
                                else if (iv == HabitIntervalType.WEEKLY && frequency >= 7) frequency = 4
                            },
                            label = { Text(iv.label) }
                        )
                    }
                }

                when (intervalType) {
                    HabitIntervalType.WEEKLY.name -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Weekly target", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                            Text(
                                text = "$frequency days / week",
                                style = MaterialTheme.typography.labelLarge.tabular(),
                                color = cs.primary
                            )
                        }
                        HabitFlowSlider(
                            value = frequency.coerceIn(1, 6).toFloat(),
                            onValueChange = { frequency = it.toInt().coerceIn(1, 6) },
                            valueRange = 1f..6f,
                            steps = 4
                        )
                    }
                    HabitIntervalType.WEEKDAYS.name -> {
                        val activeDays = selectedWeekdaysCsv.split(",")
                            .mapNotNull { it.trim().toIntOrNull() }
                            .toMutableSet()
                        val dayNames = listOf(1 to "M", 2 to "T", 3 to "W", 4 to "T", 5 to "F", 6 to "S", 7 to "S")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            dayNames.forEach { (iso, lbl) ->
                                val selected = iso in activeDays
                                Surface(
                                    onClick = {
                                        if (selected && activeDays.size > 1) activeDays.remove(iso)
                                        else activeDays.add(iso)
                                        selectedWeekdaysCsv = activeDays.sorted().joinToString(",")
                                    },
                                    shape = CircleShape,
                                    color = if (selected) cs.primary else cs.surfaceContainerHigh,
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = lbl,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) cs.onPrimary else cs.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                    HabitIntervalType.EVERY_X_DAYS.name -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = everyDaysText,
                                onValueChange = { everyDaysText = it.filter(Char::isDigit).take(2) },
                                label = { Text("Every N days") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("From last done", style = MaterialTheme.typography.bodySmall)
                                Switch(checked = fromLastDone, onCheckedChange = { fromLastDone = it })
                            }
                        }
                    }
                }
            }

            if (habitKind == HabitKind.POSITIVE.name) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Sub-steps / Mini Checklist", style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                    substeps.forEach { step ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("• ${step.title}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            IconButton(onClick = { substeps = substeps.filterNot { it.id == step.id } }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove step", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newStepDraft,
                            onValueChange = { newStepDraft = it.take(48) },
                            placeholder = { Text("Add a sub-step...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalButton(
                            onClick = {
                                val t = newStepDraft.trim()
                                if (t.isNotEmpty() && substeps.size < 12) {
                                    substeps = substeps + HabitSubstep(title = t)
                                    newStepDraft = ""
                                }
                            },
                            enabled = newStepDraft.trim().isNotEmpty()
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add sub-step")
                        }
                    }
                }
            }

            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.55f))

            // Streak-style Planned Time & Duration Section
            HabitTimeAndDurationSection(
                plannedMinute = plannedMinute,
                durationMinutes = durationMinutes,
                accentColor = previewAccent,
                onChanged = { nextStart, nextDuration ->
                    plannedMinute = nextStart
                    durationMinutes = nextDuration
                    if (nextStart >= 0 && !reminderEnabled && initialHabit == null) {
                        reminderTime = HabitTimeFormatter.formatStorageClock(nextStart)
                    }
                }
            )

            // Reminder Toggle + Interactive Clock & Snooze/Interval Logic
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = cs.primary, modifier = Modifier.size(20.dp))
                    Column {
                        Text("Daily reminder", style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                        Text("Local on-device notification", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    }
                }
                Switch(
                    checked = reminderEnabled,
                    onCheckedChange = { wantEnable ->
                        if (!wantEnable) {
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

            if (reminderEnabled) {
                TimePillActionRow(
                    icon = Icons.Rounded.Schedule,
                    accentColor = cs.primary,
                    label = "Reminder clock",
                    value = HabitTimeFormatter.formatClockDisplay(reminderTime, is24Hour),
                    onClick = { showReminderTimePicker = true }
                )

                val quickTimes = listOf("07:00", "08:30", "13:00", "18:00", "21:00")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (plannedMinute >= 0) {
                        val plannedStr = HabitTimeFormatter.formatStorageClock(plannedMinute)
                        FilterChip(
                            selected = reminderTime == plannedStr,
                            onClick = { reminderTime = plannedStr },
                            label = { Text("Planned (${HabitTimeFormatter.formatClockDisplay(plannedStr, is24Hour)})") },
                            modifier = Modifier.heightIn(min = 42.dp)
                        )
                    }
                    quickTimes.forEach { t ->
                        FilterChip(
                            selected = reminderTime == t,
                            onClick = { reminderTime = t },
                            label = {
                                Text(
                                    HabitTimeFormatter.formatClockDisplay(t, is24Hour),
                                    style = MaterialTheme.typography.labelMedium.tabular()
                                )
                            },
                            modifier = Modifier.heightIn(min = 42.dp)
                        )
                    }
                }

                Text("Repeat hourly / window", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "Once", 60 to "Every 1h", 120 to "Every 2h", 180 to "Every 3h", 240 to "Every 4h")
                        .forEach { (mins, label) ->
                            FilterChip(
                                selected = repeatEveryMinutes == mins,
                                onClick = { repeatEveryMinutes = mins },
                                label = { Text(label) }
                            )
                        }
                }
                if (repeatEveryMinutes > 0) {
                    val effectiveUntil = if (repeatUntilMinute >= 0) repeatUntilMinute else 22 * 60
                    TimePillActionRow(
                        icon = Icons.Rounded.Schedule,
                        accentColor = cs.secondary,
                        label = "Stop repeating at",
                        value = HabitTimeFormatter.formatClockDisplay(effectiveUntil, is24Hour),
                        onClick = { showUntilTimePicker = true }
                    )
                }

                Text("Snooze length", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 10, 15, 30).forEach { sMin ->
                        FilterChip(
                            selected = snoozeMinutes == sMin,
                            onClick = { snoozeMinutes = sMin },
                            label = { Text("${sMin}m") }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Keep reminding if incomplete", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    Switch(checked = keepReminding, onCheckedChange = { keepReminding = it })
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            var showDeleteConfirm by remember { mutableStateOf(false) }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (onDelete != null) {
                    TextButton(
                        onClick = { showDeleteConfirm = true },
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
                            val parsedTarget = (targetText.toDoubleOrNull() ?: 1.0).coerceAtLeast(1.0)
                            val parsedInc = (incrementText.toDoubleOrNull() ?: 1.0).coerceAtLeast(0.5)
                            val parsedEvery = (everyDaysText.toIntOrNull() ?: 2).coerceIn(1, 90)
                            val parsedCost = (dailyCostText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                            val resolvedFreq = when (intervalType) {
                                HabitIntervalType.DAILY.name -> 7
                                HabitIntervalType.WEEKDAYS.name -> selectedWeekdaysCsv.split(",").count { it.isNotBlank() }.coerceIn(1, 7)
                                HabitIntervalType.MONTHLY.name -> 1
                                else -> frequency.coerceIn(1, 7)
                            }
                            val encodedSubsteps = if (habitKind == HabitKind.POSITIVE.name) {
                                HabitEntity.encodeSubsteps(substeps)
                            } else "[]"
                            val entity = initialHabit?.copy(
                                title = trimmed,
                                description = description.trim(),
                                iconKey = iconKey,
                                colorArgb = colorArgb,
                                frequencyPerWeek = resolvedFreq,
                                reminderEnabled = reminderEnabled,
                                reminderTime = if (reminderEnabled) reminderTime.ifBlank { "08:00" } else reminderTime,
                                habitKind = habitKind,
                                intervalType = intervalType,
                                scheduleWeekdaysCsv = selectedWeekdaysCsv,
                                scheduleEveryDays = parsedEvery,
                                fromLastDone = fromLastDone,
                                perDayTarget = if (habitKind == HabitKind.QUANTITATIVE.name) parsedTarget else 1.0,
                                unitLabel = if (habitKind == HabitKind.QUANTITATIVE.name) unitLabel.trim() else "",
                                incrementAmount = if (habitKind == HabitKind.QUANTITATIVE.name) parsedInc else 1.0,
                                dailyCost = if (habitKind == HabitKind.AVOID.name) parsedCost else 0.0,
                                keepReminding = keepReminding,
                                substepsJson = encodedSubsteps,
                                plannedMinute = plannedMinute,
                                durationMinutes = durationMinutes,
                                snoozeMinutes = snoozeMinutes,
                                repeatEveryMinutes = repeatEveryMinutes,
                                repeatUntilMinute = if (repeatEveryMinutes > 0) repeatUntilMinute else -1
                            ) ?: HabitEntity(
                                title = trimmed,
                                description = description.trim(),
                                iconKey = iconKey,
                                colorArgb = colorArgb,
                                frequencyPerWeek = resolvedFreq,
                                reminderEnabled = reminderEnabled,
                                reminderTime = if (reminderEnabled) reminderTime.ifBlank { "08:00" } else "",
                                sortOrder = nextSortOrder,
                                habitKind = habitKind,
                                intervalType = intervalType,
                                scheduleWeekdaysCsv = selectedWeekdaysCsv,
                                scheduleEveryDays = parsedEvery,
                                fromLastDone = fromLastDone,
                                perDayTarget = if (habitKind == HabitKind.QUANTITATIVE.name) parsedTarget else 1.0,
                                unitLabel = if (habitKind == HabitKind.QUANTITATIVE.name) unitLabel.trim() else "",
                                incrementAmount = if (habitKind == HabitKind.QUANTITATIVE.name) parsedInc else 1.0,
                                dailyCost = if (habitKind == HabitKind.AVOID.name) parsedCost else 0.0,
                                keepReminding = keepReminding,
                                substepsJson = encodedSubsteps,
                                plannedMinute = plannedMinute,
                                durationMinutes = durationMinutes,
                                snoozeMinutes = snoozeMinutes,
                                repeatEveryMinutes = repeatEveryMinutes,
                                repeatUntilMinute = if (repeatEveryMinutes > 0) repeatUntilMinute else -1
                            )
                            onSave(entity)
                        }
                    },
                    enabled = title.trim().isNotEmpty(),
                    shape = CircleShape,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("habit_editor_save")
                ) {
                    Text(if (initialHabit == null) "Create" else "Save")
                }
            }

            if (showDeleteConfirm && onDelete != null) {
                AlertDialog(
                    onDismissRequest = { showDeleteConfirm = false },
                    title = { Text("Delete \"${initialHabit?.title ?: title}\"?") },
                    text = { Text("This removes the habit and its check-ins. You can Undo right after deletion.") },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                showDeleteConfirm = false
                                onDelete()
                            },
                            colors = ButtonDefaults.textButtonColors(contentColor = cs.error)
                        ) {
                            Text("Delete")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDeleteConfirm = false }) {
                            Text("Cancel")
                        }
                    }
                )
            }
        }
    }

    if (showFullIconPicker) {
        HabitIconAndEmojiPickerSheet(
            selectedKey = iconKey,
            onSelect = {
                iconKey = it
                showFullIconPicker = false
            },
            onDismiss = { showFullIconPicker = false }
        )
    }

    if (showReminderTimePicker) {
        HabitTimePickerDialog(
            title = "Reminder Time",
            initialMinuteOfDay = HabitTimeFormatter.parseClockMinutes(reminderTime) ?: (8 * 60),
            onDismiss = { showReminderTimePicker = false },
            onConfirm = { picked ->
                showReminderTimePicker = false
                if (picked != null) reminderTime = HabitTimeFormatter.formatStorageClock(picked)
            }
        )
    }

    if (showUntilTimePicker) {
        HabitTimePickerDialog(
            title = "Stop Hourly Reminders At",
            initialMinuteOfDay = if (repeatUntilMinute >= 0) repeatUntilMinute else (22 * 60),
            onDismiss = { showUntilTimePicker = false },
            onConfirm = { picked ->
                showUntilTimePicker = false
                if (picked != null) repeatUntilMinute = picked
            }
        )
    }
}
