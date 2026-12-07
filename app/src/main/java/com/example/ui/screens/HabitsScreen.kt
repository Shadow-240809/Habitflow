@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.example.ui.screens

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
import androidx.compose.material3.Slider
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
import androidx.core.content.ContextCompat
import com.example.data.StreakCalculator
import com.example.data.db.HabitEntity
import com.example.ui.HabitWithStats
import com.example.ui.components.CompactIconBadge
import com.example.ui.components.EditorialScreenHeader
import com.example.ui.components.EmptyStateArtType
import com.example.ui.components.GeometricEmptyState
import com.example.ui.components.HABIT_ICONS
import com.example.ui.components.HeroHabitCheckButton
import com.example.ui.components.MetricBadge
import com.example.ui.components.RefinedLinearProgress
import com.example.ui.components.SegmentedProgressStrip
import com.example.ui.components.SegmentedViewSwitch
import com.example.ui.components.habitIconForKey
import com.example.ui.glass.HabitCard
import com.example.ui.glass.HabitFlowGlassBottomSheet
import com.example.ui.glass.HabitFlowGlassButton
import com.example.ui.glass.HabitFlowGlassChip
import com.example.ui.glass.habitFlowScrollEdgeEffect
import com.example.ui.theme.HabitCategory
import com.example.ui.theme.LocalDomainColors
import com.example.ui.theme.LocalHabitMotion
import com.example.ui.theme.LocalHabitSpacing
import com.example.ui.theme.SEED_COLOR_PRESETS
import com.example.ui.theme.rememberHarmonizedColor
import com.example.ui.theme.tabular
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private val HABIT_TIME_FILTERS = listOf("Morning", "Afternoon", "Evening")

private fun matchesTimeOfDay(reminderTime: String, filter: String): Boolean {
    val hour = reminderTime.substringBefore(":").toIntOrNull() ?: return false
    return when (filter) {
        "Morning" -> hour in 4..11
        "Afternoon" -> hour in 12..16
        "Evening" -> hour >= 17 || hour < 4
        else -> true
    }
}

@Composable
fun HabitsScreen(
    habitsWithStats: List<HabitWithStats>,
    todayDateString: String,
    activeSubTab: String,
    onSelectSubTab: (String) -> Unit,
    onToggleHabitToday: (HabitEntity) -> Unit,
    onToggleHabitDate: (HabitEntity, String) -> Unit,
    onOpenHabitDetail: (String) -> Unit,
    onSaveHabit: (HabitEntity) -> Unit,
    onDeleteHabit: (HabitEntity) -> Unit,
    onPermissionDenied: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val spacing = LocalHabitSpacing.current
    val motion = LocalHabitMotion.current

    var selectedFilter by rememberSaveable { mutableStateOf(HabitCategory.ALL.name) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var editingHabit by remember { mutableStateOf<HabitEntity?>(null) }
    var showCreateSheet by remember { mutableStateOf(false) }

    val formattedDate = remember(todayDateString) {
        val cal = StreakCalculator.parseDateToCalendar(todayDateString) ?: Calendar.getInstance()
        SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(cal.time)
    }

    val filteredHabits = remember(habitsWithStats, selectedFilter, searchQuery) {
        val q = searchQuery.trim().lowercase()
        habitsWithStats.filter { item ->
            val filterMatch = when {
                selectedFilter == HabitCategory.ALL.name -> true
                selectedFilter in HABIT_TIME_FILTERS -> matchesTimeOfDay(item.habit.reminderTime, selectedFilter)
                else -> {
                    val cat = runCatching { HabitCategory.valueOf(selectedFilter) }.getOrNull()
                    cat == null || HabitCategory.forIconKey(item.habit.iconKey) == cat
                }
            }
            val searchMatch = q.isEmpty() || item.habit.title.lowercase().contains(q)
            filterMatch && searchMatch
        }
    }

    val completedToday = habitsWithStats.count { it.isDoneToday }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.screenHorizontal, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                EditorialScreenHeader(
                    eyebrow = "$formattedDate • $completedToday of ${habitsWithStats.size} done",
                    title = if (activeSubTab == "monthly") "Monthly Insights" else "My Habits",
                    trailing = {
                        HabitFlowGlassButton(
                            onClick = {
                                editingHabit = null
                                showCreateSheet = true
                            },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("habits_add_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(4.dp))
                            Text("New", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                )

                SegmentedViewSwitch(
                    options = listOf(
                        "habits" to "Habits",
                        "monthly" to "Monthly"
                    ),
                    selectedId = activeSubTab,
                    onSelect = onSelectSubTab
                )
            }

            AnimatedContent(
                targetState = activeSubTab,
                transitionSpec = {
                    fadeIn(motion.fastEffectsSpec()) togetherWith fadeOut(motion.fastEffectsSpec())
                },
                label = "habits_subtab_switch",
                modifier = Modifier.weight(1f)
            ) { tab ->
                if (tab == "monthly") {
                    MonthlyInsightsContent(
                        habitsWithStats = habitsWithStats,
                        todayDateString = todayDateString,
                        onToggleHabitDate = onToggleHabitDate,
                        onOpenHabitDetail = onOpenHabitDetail
                    )
                } else {
                    HabitsListBody(
                        filteredHabits = filteredHabits,
                        allHabitsCount = habitsWithStats.size,
                        completedToday = completedToday,
                        todayDateString = todayDateString,
                        selectedFilter = selectedFilter,
                        searchQuery = searchQuery,
                        onSearchQueryChange = { searchQuery = it },
                        onSelectFilter = { selectedFilter = it },
                        onToggleHabitToday = onToggleHabitToday,
                        onOpenHabitDetail = onOpenHabitDetail,
                        onEditHabit = {
                            editingHabit = it
                            showCreateSheet = true
                        },
                        onCreateNew = {
                            editingHabit = null
                            showCreateSheet = true
                        }
                    )
                }
            }
        }
    }

    if (showCreateSheet) {
        HabitEditorSheet(
            initialHabit = editingHabit,
            nextSortOrder = (habitsWithStats.maxOfOrNull { it.habit.sortOrder } ?: 0) + 1,
            onDismiss = { showCreateSheet = false },
            onSave = { habit ->
                onSaveHabit(habit)
                showCreateSheet = false
            },
            onDelete = editingHabit?.let { target ->
                {
                    onDeleteHabit(target)
                    showCreateSheet = false
                }
            },
            onPermissionDenied = onPermissionDenied
        )
    }
}

@Composable
private fun HabitsListBody(
    filteredHabits: List<HabitWithStats>,
    allHabitsCount: Int,
    completedToday: Int,
    todayDateString: String,
    selectedFilter: String,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSelectFilter: (String) -> Unit,
    onToggleHabitToday: (HabitEntity) -> Unit,
    onOpenHabitDetail: (String) -> Unit,
    onEditHabit: (HabitEntity) -> Unit,
    onCreateNew: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val domain = LocalDomainColors.current
    val spacing = LocalHabitSpacing.current
    val last7Days = remember(todayDateString) { StreakCalculator.lastSevenDays(todayDateString) }

    val activeFilterLabel = when {
        selectedFilter == HabitCategory.ALL.name -> "All"
        selectedFilter in HABIT_TIME_FILTERS -> selectedFilter
        else -> runCatching { HabitCategory.valueOf(selectedFilter).label }.getOrDefault("All")
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .habitFlowScrollEdgeEffect(bottom = 88.dp)
            .testTag("habits_list"),
        contentPadding = PaddingValues(
            start = spacing.screenHorizontal,
            end = spacing.screenHorizontal,
            top = 2.dp,
            bottom = spacing.bottomNavClearance
        ),
        verticalArrangement = Arrangement.spacedBy(spacing.itemGap)
    ) {
        item(key = "habit_cadence_summary") {
            if (allHabitsCount > 0) {
                val allDone = completedToday == allHabitsCount
                HabitCard(
                    modifier = Modifier.fillMaxWidth(),
                    useGlassWhenEnabled = true
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("DAILY MOMENTUM", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                            Text(
                                text = if (allDone) "All $allHabitsCount habits complete" else "$completedToday of $allHabitsCount checked off",
                                style = MaterialTheme.typography.titleSmall.tabular(),
                                color = cs.onSurface
                            )
                        }
                        MetricBadge(
                            label = "${((completedToday * 100) / allHabitsCount.coerceAtLeast(1))}%",
                            containerColor = if (allDone) domain.successContainer else cs.primaryContainer,
                            contentColor = if (allDone) domain.onSuccessContainer else cs.onPrimaryContainer
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    SegmentedProgressStrip(
                        completed = completedToday,
                        total = allHabitsCount,
                        height = 6.dp,
                        fillColor = if (allDone) domain.success else cs.primary
                    )
                }
            }
        }

        item(key = "habit_search") {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("Search habits") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(20.dp)) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("habits_search_input")
            )
        }

        item(key = "habit_categories") {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                item(key = HabitCategory.ALL.name) {
                    HabitFlowGlassChip(
                        selected = selectedFilter == HabitCategory.ALL.name,
                        onClick = { onSelectFilter(HabitCategory.ALL.name) },
                        label = HabitCategory.ALL.label,
                        modifier = Modifier.testTag("habit_cat_all")
                    )
                }
                items(HABIT_TIME_FILTERS, key = { "time_$it" }) { timeFilter ->
                    HabitFlowGlassChip(
                        selected = selectedFilter == timeFilter,
                        onClick = { onSelectFilter(timeFilter) },
                        label = timeFilter,
                        modifier = Modifier.testTag("habit_time_${timeFilter.lowercase()}")
                    )
                }
                items(HabitCategory.entries.filter { it != HabitCategory.ALL }, key = { it.name }) { category ->
                    HabitFlowGlassChip(
                        selected = selectedFilter == category.name,
                        onClick = { onSelectFilter(category.name) },
                        label = category.label,
                        modifier = Modifier.testTag("habit_cat_${category.name.lowercase()}")
                    )
                }
            }
        }

        if (filteredHabits.isEmpty()) {
            item(key = "habits_empty") {
                HabitCard(modifier = Modifier.fillMaxWidth()) {
                    GeometricEmptyState(
                        artType = EmptyStateArtType.HABITS,
                        title = when {
                            allHabitsCount == 0 -> "Start your first habit"
                            searchQuery.isNotBlank() -> "No matching habits"
                            else -> "No habits in $activeFilterLabel"
                        },
                        subtitle = if (allHabitsCount == 0) {
                            "Keep it simple — choose one small practice you want to repeat daily."
                        } else {
                            "Adjust your search or category filter, or add a new habit."
                        },
                        action = {
                            FilledTonalButton(
                                onClick = onCreateNew,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("Add Habit")
                            }
                        }
                    )
                }
            }
        } else {
            items(filteredHabits, key = { it.habit.id }) { item ->
                val accent = rememberHarmonizedColor(Color(item.habit.colorArgb))
                val category = HabitCategory.forIconKey(item.habit.iconKey)
                val weeklyRatio = (item.streak.thisWeekCount.toFloat() / item.streak.weeklyTarget.coerceAtLeast(1)).coerceIn(0f, 1f)

                HabitCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem()
                        .testTag("habit_card_${item.habit.id}"),
                    onClick = { onOpenHabitDetail(item.habit.id) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CompactIconBadge(
                            icon = habitIconForKey(item.habit.iconKey),
                            accentColor = accent,
                            size = 44.dp,
                            iconSize = 22.dp
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = item.habit.title,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    textDecoration = if (item.isDoneToday) TextDecoration.LineThrough else TextDecoration.None
                                ),
                                color = if (item.isDoneToday) cs.onSurfaceVariant else cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = buildString {
                                    append(category.label)
                                    append(" • ")
                                    append(if (item.habit.frequencyPerWeek >= 7) "Daily" else "${item.habit.frequencyPerWeek}x / week")
                                    if (item.habit.reminderEnabled && item.habit.reminderTime.isNotBlank()) {
                                        append(" • ${item.habit.reminderTime}")
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall.tabular(),
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        HeroHabitCheckButton(
                            checked = item.isDoneToday,
                            accentColor = accent,
                            habitTitle = item.habit.title,
                            onToggle = { onToggleHabitToday(item.habit) },
                            size = 44.dp,
                            modifier = Modifier.testTag("habit_toggle_${item.habit.id}")
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // 7-day cadence pills (monochrome surface vs harmonized accent)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        last7Days.forEach { (dateStr, dayLabel) ->
                            val dayDone = dateStr in item.completedDates
                            val isTodayCell = dateStr == todayDateString
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                dayDone -> accent
                                                isTodayCell -> accent.copy(alpha = 0.16f)
                                                else -> cs.surfaceContainerHigh
                                            }
                                        )
                                        .border(
                                            width = if (isTodayCell && !dayDone) 1.dp else 0.dp,
                                            color = if (isTodayCell && !dayDone) accent else Color.Transparent,
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (dayDone) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = dayLabel.take(1),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isTodayCell) accent else cs.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MetricBadge(
                                label = "${item.streak.currentStreak}${item.streak.unitLabel} streak",
                                icon = Icons.Rounded.LocalFireDepartment,
                                containerColor = if (item.streak.currentStreak > 0) domain.streakFireContainer else cs.surfaceContainer,
                                contentColor = if (item.streak.currentStreak > 0) domain.onStreakFireContainer else cs.onSurfaceVariant
                            )
                            MetricBadge(
                                label = "${item.streak.thisWeekCount}/${item.streak.weeklyTarget} wk"
                            )
                        }
                        IconButton(
                            onClick = { onEditHabit(item.habit) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("habit_edit_${item.habit.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit ${item.habit.title}",
                                tint = cs.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    RefinedLinearProgress(
                        progress = weeklyRatio,
                        height = 5.dp,
                        fillColor = accent,
                        trackColor = cs.surfaceContainerHigh
                    )
                }
            }
        }
    }
}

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
    var iconKey by rememberSaveable { mutableStateOf(initialHabit?.iconKey ?: "target") }
    var colorArgb by rememberSaveable { mutableLongStateOf(initialHabit?.colorArgb ?: SEED_COLOR_PRESETS.first().argb) }
    var frequency by rememberSaveable { mutableIntStateOf(initialHabit?.frequencyPerWeek ?: 7) }
    var reminderEnabled by rememberSaveable { mutableStateOf(initialHabit?.reminderEnabled ?: false) }
    var reminderTime by rememberSaveable { mutableStateOf(initialHabit?.reminderTime?.ifBlank { "08:00" } ?: "08:00") }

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
                    CompactIconBadge(
                        icon = habitIconForKey(iconKey),
                        accentColor = previewAccent,
                        size = 42.dp,
                        iconSize = 21.dp
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = title.trim().ifEmpty { "Habit preview" },
                            style = MaterialTheme.typography.titleSmall,
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = (if (frequency >= 7) "Daily" else "${frequency}x / week") +
                                if (reminderEnabled) " • $reminderTime" else "",
                            style = MaterialTheme.typography.bodySmall.tabular(),
                            color = cs.onSurfaceVariant
                        )
                    }
                    MetricBadge(
                        label = HabitCategory.forIconKey(iconKey).label,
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

            // Icon Picker
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Icon & Category", style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HABIT_ICONS.forEach { spec ->
                        val selected = spec.key == iconKey
                        Surface(
                            onClick = { iconKey = spec.key },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) cs.primaryContainer else cs.surfaceContainer,
                            border = BorderStroke(1.dp, if (selected) cs.primary else cs.outlineVariant.copy(alpha = 0.6f)),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = spec.icon,
                                    contentDescription = spec.label,
                                    tint = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }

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

            // Weekly Frequency Slider
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Weekly target", style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                    Text(
                        text = if (frequency >= 7) "Every day (7x)" else "$frequency days / week",
                        style = MaterialTheme.typography.labelLarge.tabular(),
                        color = cs.primary
                    )
                }
                Slider(
                    value = frequency.toFloat(),
                    onValueChange = { frequency = it.toInt().coerceIn(1, 7) },
                    valueRange = 1f..7f,
                    steps = 5
                )
            }

            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.55f))

            // Reminder Toggle + Time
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
                val quickTimes = listOf("07:00", "08:30", "13:00", "18:00", "21:00")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    quickTimes.forEach { t ->
                        FilterChip(
                            selected = reminderTime == t,
                            onClick = { reminderTime = t },
                            label = { Text(t, style = MaterialTheme.typography.labelMedium.tabular()) },
                            modifier = Modifier.heightIn(min = 44.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = reminderTime,
                    onValueChange = { if (it.length <= 5) reminderTime = it },
                    label = { Text("Time (HH:mm)") },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                )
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
                            val entity = initialHabit?.copy(
                                title = trimmed,
                                iconKey = iconKey,
                                colorArgb = colorArgb,
                                frequencyPerWeek = frequency,
                                reminderEnabled = reminderEnabled,
                                reminderTime = if (reminderEnabled) reminderTime.ifBlank { "08:00" } else reminderTime
                            ) ?: HabitEntity(
                                title = trimmed,
                                iconKey = iconKey,
                                colorArgb = colorArgb,
                                frequencyPerWeek = frequency,
                                reminderEnabled = reminderEnabled,
                                reminderTime = if (reminderEnabled) reminderTime.ifBlank { "08:00" } else "",
                                sortOrder = nextSortOrder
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
}
