@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.habitflow.app.ui.features.habits

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habitflow.app.data.HabitTimeFormatter
import com.habitflow.app.data.PerfectDaySummary
import com.habitflow.app.data.StreakCalculator
import com.habitflow.app.data.db.CompletionEntity
import com.habitflow.app.data.db.HabitEntity
import com.habitflow.app.ui.HabitWithStats
import com.habitflow.app.ui.components.CompactIconBadge
import com.habitflow.app.ui.components.CompactSearchPill
import com.habitflow.app.ui.components.EditorialScreenHeader
import com.habitflow.app.ui.components.EmptyStateArtType
import com.habitflow.app.ui.components.ExpressiveWavyLinearProgressIndicator
import com.habitflow.app.ui.components.GeometricEmptyState
import com.habitflow.app.ui.components.HabitGlyphBadge
import com.habitflow.app.ui.components.HabitIconCatalog
import com.habitflow.app.ui.components.HabitMetricsExtraRow
import com.habitflow.app.ui.components.HeroHabitCheckButton
import com.habitflow.app.ui.components.InteractiveHabitWeekPills
import com.habitflow.app.ui.components.MetricBadge
import com.habitflow.app.ui.components.RefinedLinearProgress
import com.habitflow.app.ui.components.SegmentedViewSwitch
import com.habitflow.app.ui.components.SpatialRadialProgressRing
import com.habitflow.app.ui.components.habitIconForKey
import com.habitflow.app.ui.glass.HabitCard
import com.habitflow.app.ui.glass.HabitFlowGlassButton
import com.habitflow.app.ui.glass.HabitFlowGlassChip
import com.habitflow.app.ui.glass.HabitFlowGlassIconButton
import com.habitflow.app.ui.glass.habitFlowGlassContainer
import com.habitflow.app.ui.glass.habitFlowScrollEdgeEffect
import com.habitflow.app.ui.glass.habitFrostedSurface
import com.habitflow.app.ui.theme.HabitCategory
import com.habitflow.app.ui.theme.LocalDomainColors
import com.habitflow.app.ui.theme.LocalHabitMotion
import com.habitflow.app.ui.theme.LocalHabitSpacing
import com.habitflow.app.ui.theme.rememberHarmonizedColor
import com.habitflow.app.ui.theme.tabular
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
    onPermissionDenied: () -> Unit,
    weekStartDay: Int = 1,
    compactHabitCards: Boolean = false,
    showWeekStripOnCards: Boolean = true,
    archivedCount: Int = 0,
    perfectDaySummary: PerfectDaySummary = PerfectDaySummary(0, 0, 0),
    allCompletions: List<CompletionEntity> = emptyList(),
    onAdjustHabitAmount: (HabitEntity, Double, String) -> Unit = { h, _, _ -> onToggleHabitToday(h) },
    onToggleHabitSubstep: (HabitEntity, String, String) -> Unit = { _, _, _ -> },
    onReorderHabits: (List<HabitEntity>) -> Unit = {},
    onOpenArchived: () -> Unit = {},
    onOpenFocus: () -> Unit = {}
) {
    val cs = MaterialTheme.colorScheme
    val spacing = LocalHabitSpacing.current
    val motion = LocalHabitMotion.current

    var selectedFilter by rememberSaveable { mutableStateOf(HabitCategory.ALL.name) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var reorderMode by rememberSaveable { mutableStateOf(false) }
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
                    .padding(horizontal = spacing.screenHorizontal, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                EditorialScreenHeader(
                    eyebrow = "$formattedDate • $completedToday of ${habitsWithStats.size} done",
                    title = if (activeSubTab == "monthly") "Monthly Insights" else "My Habits",
                    trailing = {
                        Row(
                            modifier = Modifier.habitFlowGlassContainer(spacing = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HabitFlowGlassIconButton(
                                onClick = onOpenFocus,
                                tintColor = cs.surfaceContainer,
                                contentColor = cs.primary
                            ) {
                                Icon(Icons.Rounded.Timer, contentDescription = "Focus Timer")
                            }
                            if (activeSubTab == "habits" && habitsWithStats.size > 1) {
                                HabitFlowGlassIconButton(
                                    onClick = { reorderMode = !reorderMode },
                                    tintColor = if (reorderMode) cs.primaryContainer else cs.surfaceContainer,
                                    contentColor = if (reorderMode) cs.onPrimaryContainer else cs.onSurfaceVariant
                                ) {
                                    Icon(Icons.Rounded.SwapVert, contentDescription = "Reorder habits")
                                }
                            }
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
                        onOpenHabitDetail = onOpenHabitDetail,
                        weekStartDay = weekStartDay,
                        perfectDaySummary = perfectDaySummary,
                        allCompletions = allCompletions
                    )
                } else {
                    HabitsListBody(
                        filteredHabits = filteredHabits,
                        allHabitsCount = habitsWithStats.size,
                        completedToday = completedToday,
                        todayDateString = todayDateString,
                        weekStartDay = weekStartDay,
                        compactHabitCards = compactHabitCards,
                        showWeekStripOnCards = showWeekStripOnCards,
                        reorderMode = reorderMode,
                        archivedCount = archivedCount,
                        selectedFilter = selectedFilter,
                        searchQuery = searchQuery,
                        onSearchQueryChange = { searchQuery = it },
                        onSelectFilter = { selectedFilter = it },
                        onToggleHabitToday = onToggleHabitToday,
                        onToggleHabitDate = onToggleHabitDate,
                        onAdjustHabitAmount = onAdjustHabitAmount,
                        onToggleHabitSubstep = onToggleHabitSubstep,
                        onMoveHabit = { fromIdx, toIdx ->
                            if (fromIdx != toIdx && fromIdx in filteredHabits.indices && toIdx in filteredHabits.indices) {
                                val full = habitsWithStats.map { it.habit }.toMutableList()
                                val moving = filteredHabits[fromIdx].habit
                                val target = filteredHabits[toIdx].habit
                                val f = full.indexOfFirst { it.id == moving.id }
                                val t = full.indexOfFirst { it.id == target.id }
                                if (f >= 0 && t >= 0) {
                                    full.removeAt(f)
                                    full.add(t, moving)
                                    onReorderHabits(full)
                                }
                            }
                        },
                        onOpenArchived = onOpenArchived,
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
    weekStartDay: Int,
    compactHabitCards: Boolean,
    showWeekStripOnCards: Boolean,
    reorderMode: Boolean,
    archivedCount: Int,
    selectedFilter: String,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSelectFilter: (String) -> Unit,
    onToggleHabitToday: (HabitEntity) -> Unit,
    onToggleHabitDate: (HabitEntity, String) -> Unit,
    onAdjustHabitAmount: (HabitEntity, Double, String) -> Unit,
    onToggleHabitSubstep: (HabitEntity, String, String) -> Unit,
    onMoveHabit: (Int, Int) -> Unit,
    onOpenArchived: () -> Unit,
    onOpenHabitDetail: (String) -> Unit,
    onEditHabit: (HabitEntity) -> Unit,
    onCreateNew: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val domain = LocalDomainColors.current
    val spacing = LocalHabitSpacing.current
    val motion = LocalHabitMotion.current
    val context = LocalContext.current
    val is24Hour = remember(context) { android.text.format.DateFormat.is24HourFormat(context) }
    val last7Days = remember(todayDateString, weekStartDay) {
        StreakCalculator.weekDatesAnchored(todayDateString, weekStartDay)
    }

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
            top = 2.dp,
            bottom = spacing.bottomNavClearance
        ),
        verticalArrangement = Arrangement.spacedBy(spacing.itemGap)
    ) {
        if (allHabitsCount > 0) {
            item(key = "habit_cadence_summary") {
                val allDone = completedToday == allHabitsCount
                val ratio = completedToday.toFloat() / allHabitsCount.coerceAtLeast(1)
                val accent = if (allDone) domain.success else cs.primary
                HabitCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.screenHorizontal),
                    containerColor = if (allDone) domain.successContainer.copy(alpha = 0.52f) else cs.primaryContainer.copy(alpha = 0.44f),
                    useGlassWhenEnabled = true,
                    elevated = true
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text("DAILY MOMENTUM", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                            Text(
                                text = if (allDone) "All $allHabitsCount habits complete" else "$completedToday of $allHabitsCount checked off",
                                style = MaterialTheme.typography.titleMedium.tabular().copy(fontWeight = FontWeight.Bold),
                                color = cs.onSurface
                            )
                        }
                        SpatialRadialProgressRing(
                            progress = ratio,
                            size = 50.dp,
                            strokeWidth = 5.dp,
                            fillColor = accent,
                            trackColor = cs.surfaceContainerHighest.copy(alpha = 0.65f)
                        ) {
                            Text(
                                text = "${(ratio * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall.tabular().copy(fontWeight = FontWeight.Bold),
                                color = accent
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    ExpressiveWavyLinearProgressIndicator(
                        progress = ratio,
                        color = accent,
                        trackColor = cs.surfaceContainerHighest.copy(alpha = 0.65f),
                        strokeWidth = 6.dp,
                        wavelength = 26.dp
                    )
                }
            }
        }

        item(key = "habit_search") {
            CompactSearchPill(
                query = searchQuery,
                onQueryChange = onSearchQueryChange,
                placeholder = "Search habits…",
                tag = "habits_search_input",
                modifier = Modifier.padding(horizontal = spacing.screenHorizontal)
            )
        }

        item(key = "habit_categories") {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = spacing.screenHorizontal, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                if (archivedCount > 0) {
                    item(key = "habits_archived_chip") {
                        HabitFlowGlassChip(
                            selected = false,
                            onClick = onOpenArchived,
                            label = "Archived ($archivedCount)"
                        )
                    }
                }
            }
        }

        if (filteredHabits.isEmpty()) {
            item(key = "habits_empty") {
                HabitCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.screenHorizontal),
                    useGlassWhenEnabled = true
                ) {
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
                            HabitFlowGlassButton(
                                onClick = onCreateNew,
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("Add Habit", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    )
                }
            }
        } else {
            itemsIndexed(filteredHabits, key = { _, it -> it.habit.id }) { idx, item ->
                val accent = rememberHarmonizedColor(Color(item.habit.colorArgb))
                val category = HabitCategory.forIconKey(item.habit.iconKey)
                val weeklyRatio = (item.streak.thisWeekCount.toFloat() / item.streak.weeklyTarget.coerceAtLeast(1)).coerceIn(0f, 1f)
                val cardWash by animateColorAsState(
                    targetValue = if (item.isDoneToday) accent.copy(alpha = 0.14f) else cs.surfaceContainerLow,
                    animationSpec = motion.fastEffectsSpec(),
                    label = "habit_card_wash_${item.habit.id}"
                )

                HabitCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.screenHorizontal)
                        .animateItem()
                        .testTag("habit_card_${item.habit.id}"),
                    containerColor = if (item.isDoneToday) cardWash else null,
                    useGlassWhenEnabled = true,
                    onClick = { onOpenHabitDetail(item.habit.id) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HabitGlyphBadge(
                            iconKey = item.habit.iconKey,
                            accentColor = accent,
                            size = 44.dp,
                            iconSize = 22.dp
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = item.habit.title,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    textDecoration = if (item.isDoneToday) TextDecoration.LineThrough else TextDecoration.None
                                ),
                                color = if (item.isDoneToday) cs.onSurfaceVariant else cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier.habitFrostedSurface(
                                        shape = CircleShape,
                                        tintColor = if (item.streak.currentStreak > 0) domain.streakFireContainer else accent.copy(alpha = 0.22f),
                                        accentRim = if (item.streak.currentStreak > 0) domain.streakFire else accent
                                    )
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    ) {
                                        if (item.streak.currentStreak > 0) {
                                            Icon(
                                                imageVector = Icons.Rounded.LocalFireDepartment,
                                                contentDescription = null,
                                                tint = domain.onStreakFireContainer,
                                                modifier = Modifier.size(11.dp)
                                            )
                                        }
                                        Text(
                                            text = if (item.streak.currentStreak > 0) {
                                                "${item.streak.currentStreak}${item.streak.unitLabel}"
                                            } else {
                                                HabitIconCatalog.categoryLabelFor(item.habit.iconKey)
                                            },
                                            style = MaterialTheme.typography.labelSmall.tabular().copy(fontWeight = FontWeight.SemiBold),
                                            color = if (item.streak.currentStreak > 0) domain.onStreakFireContainer else accent
                                        )
                                    }
                                }
                                Text(
                                    text = buildString {
                                        append("${item.detailed.strengthPct}% str")
                                        append(" • ${item.streak.thisWeekCount}/${item.streak.weeklyTarget} wk")
                                        val timeSummary = HabitTimeFormatter.formatHabitTimeBadge(
                                            plannedMinute = item.habit.plannedMinute,
                                            durationMinutes = item.habit.durationMinutes,
                                            reminderTime = item.habit.reminderTime,
                                            reminderEnabled = item.habit.reminderEnabled,
                                            is24Hour = is24Hour
                                        )
                                        if (item.detailed.isPausedToday) append(" • Paused")
                                        else if (timeSummary.isNotBlank()) {
                                            append(" • $timeSummary")
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                    color = cs.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (reorderMode) {
                            IconButton(
                                onClick = { onMoveHabit(idx, idx - 1) },
                                enabled = idx > 0,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Move up")
                            }
                            IconButton(
                                onClick = { onMoveHabit(idx, idx + 1) },
                                enabled = idx < filteredHabits.lastIndex,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Move down")
                            }
                        } else {
                            IconButton(
                                onClick = { onEditHabit(item.habit) },
                                modifier = Modifier
                                    .size(38.dp)
                                    .testTag("habit_edit_${item.habit.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Edit ${item.habit.title}",
                                    tint = cs.onSurfaceVariant.copy(alpha = 0.8f),
                                    modifier = Modifier.size(17.dp)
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
                    }

                    if (!compactHabitCards) {
                        Spacer(modifier = Modifier.height(8.dp))
                        HabitMetricsExtraRow(
                            item = item,
                            dateString = todayDateString,
                            accentColor = accent,
                            onAdjustAmount = { delta -> onAdjustHabitAmount(item.habit, delta, todayDateString) },
                            onToggleSubstep = { stepId -> onToggleHabitSubstep(item.habit, stepId, todayDateString) }
                        )
                    }

                    if (showWeekStripOnCards) {
                        Spacer(modifier = Modifier.height(10.dp))

                        InteractiveHabitWeekPills(
                            last7Days = last7Days,
                            completedDates = item.completedDates,
                            todayDateString = todayDateString,
                            accentColor = accent,
                            onToggleDate = { dateStr -> onToggleHabitDate(item.habit, dateStr) }
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    RefinedLinearProgress(
                        progress = weeklyRatio,
                        height = 4.dp,
                        fillColor = accent,
                        trackColor = cs.surfaceContainerHigh
                    )
                }
            }
        }
    }
}

@Composable
fun ArchivedHabitsDialog(
    archivedHabits: List<HabitWithStats>,
    onUnarchive: (HabitEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Archived Habits (${archivedHabits.size})") },
        text = {
            if (archivedHabits.isEmpty()) {
                Text("No archived habits right now.", style = MaterialTheme.typography.bodyMedium)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    archivedHabits.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.habit.title, style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                                Text(
                                    "${item.detailed.totalCompletions} check-ins • ${item.streak.bestStreak}${item.streak.unitLabel} best",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onUnarchive(item.habit) }) {
                                Icon(Icons.Rounded.Unarchive, contentDescription = "Unarchive ${item.habit.title}", tint = cs.primary)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )
}
