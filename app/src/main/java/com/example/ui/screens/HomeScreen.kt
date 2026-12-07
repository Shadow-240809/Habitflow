@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.Routes
import com.example.data.StreakCalculator
import com.example.data.db.CompletionEntity
import com.example.data.db.HabitEntity
import com.example.data.db.RoutineItemEntity
import com.example.data.db.TaskEntity
import com.example.data.db.WaterLogEntity
import com.example.ui.HabitWithStats
import com.example.ui.components.CollapsibleInsightCard
import com.example.ui.components.CompactIconBadge
import com.example.ui.components.EditorialScreenHeader
import com.example.ui.components.EmptyStateArtType
import com.example.ui.components.GeometricEmptyState
import com.example.ui.components.HeroHabitCheckButton
import com.example.ui.components.MetricBadge
import com.example.ui.components.OdometerCounter
import com.example.ui.components.RefinedLinearProgress
import com.example.ui.components.SectionLabel
import com.example.ui.components.SegmentedProgressStrip
import com.example.ui.components.SpatialBentoTile
import com.example.ui.components.SpatialRadialProgressRing
import com.example.ui.components.habitIconForKey
import com.example.ui.glass.HabitCard
import com.example.ui.glass.HabitFlowGlassBottomSheet
import com.example.ui.glass.HabitFlowGlassButton
import com.example.ui.glass.HabitFlowGlassIconButton
import com.example.ui.glass.habitFlowGlassContainer
import com.example.ui.glass.habitFlowScrollEdgeEffect
import com.example.ui.theme.HabitCategory
import com.example.ui.theme.LocalDomainColors
import com.example.ui.theme.LocalHabitSpacing
import com.example.ui.theme.rememberHarmonizedColor
import com.example.ui.theme.tabular
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun HomeScreen(
    userName: String,
    habitsWithStats: List<HabitWithStats>,
    allCompletions: List<CompletionEntity>,
    routineItems: List<RoutineItemEntity>,
    tasks: List<TaskEntity>,
    waterLogs: List<WaterLogEntity>,
    dailyWaterGoalMl: Int,
    todayDateString: String,
    onToggleHabit: (HabitEntity) -> Unit,
    onOpenHabitDetail: (String) -> Unit,
    onQuickAddWater: (Int) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onOpenSettings: () -> Unit,
    onNavigateToTab: (String) -> Unit,
    onOpenMonthlyInsights: () -> Unit,
    onToggleRoutine: ((RoutineItemEntity) -> Unit)? = null
) {
    val cs = MaterialTheme.colorScheme
    val domain = LocalDomainColors.current
    val spacing = LocalHabitSpacing.current

    val greeting = remember(userName) {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val base = when {
            hour < 12 -> "Good morning"
            hour < 17 -> "Good afternoon"
            else -> "Good evening"
        }
        val clean = userName.trim()
        if (clean.isNotEmpty()) "$base, $clean" else base
    }
    val dateHeader = remember(todayDateString) {
        val cal = StreakCalculator.parseDateToCalendar(todayDateString) ?: Calendar.getInstance()
        SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(cal.time)
    }

    val totalHabits = habitsWithStats.size
    val completedHabits = habitsWithStats.count { it.isDoneToday }
    val todayProgress = if (totalHabits > 0) completedHabits.toFloat() / totalHabits else 0f
    val topStreak = habitsWithStats.maxOfOrNull { it.streak.currentStreak } ?: 0
    val nextUpHabit = habitsWithStats.firstOrNull { !it.isDoneToday }
    val upcomingRoutineItems = remember(routineItems, todayDateString) {
        routineItems
            .filter { !(it.isCompleted && it.lastCompletedDate == todayDateString) }
            .sortedWith(compareBy({ it.timeString }, { it.sortOrder }))
    }
    val nextUpRoutine = upcomingRoutineItems.firstOrNull()

    val waterTodayMl = remember(waterLogs, todayDateString) {
        waterLogs.filter { it.dateString == todayDateString }.sumOf { it.amountMl }
    }
    val waterPct = if (dailyWaterGoalMl > 0) ((waterTodayMl * 100) / dailyWaterGoalMl).coerceIn(0, 100) else 0
    val tasksDueToday = remember(tasks, todayDateString) {
        tasks.filter { !it.isCompleted && (it.dueDateMillis == 0L || StreakCalculator.isSameLocalDay(it.dueDateMillis, todayDateString)) }
    }
    val routineDoneCount = remember(routineItems, todayDateString) {
        routineItems.count { it.isCompleted && it.lastCompletedDate == todayDateString }
    }
    val activeReminderCount = remember(habitsWithStats, routineItems) {
        habitsWithStats.count { it.habit.reminderEnabled && it.habit.reminderTime.isNotBlank() } +
            routineItems.count { it.reminderEnabled }
    }
    val last7Days = remember(todayDateString) { StreakCalculator.lastSevenDays(todayDateString) }
    val completionsByDate = remember(allCompletions) {
        allCompletions.groupBy { it.dateString }.mapValues { it.value.size }
    }

    var hydrationExpanded by rememberSaveable { mutableStateOf(false) }
    var tasksExpanded by rememberSaveable { mutableStateOf(false) }
    var routineExpanded by rememberSaveable { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }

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
                .testTag("home_screen_list"),
            contentPadding = PaddingValues(
                start = spacing.screenHorizontal,
                end = spacing.screenHorizontal,
                top = 14.dp,
                bottom = spacing.bottomNavClearance
            ),
            verticalArrangement = Arrangement.spacedBy(spacing.sectionGap)
        ) {
            // 1. Calm Editorial Top Header
            item(key = "home_header") {
                EditorialScreenHeader(
                    eyebrow = dateHeader,
                    title = greeting,
                    trailing = {
                        Row(
                            modifier = Modifier.habitFlowGlassContainer(spacing = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HabitFlowGlassIconButton(
                                onClick = { showNotificationsSheet = true },
                                tintColor = cs.surfaceContainer,
                                contentColor = cs.onSurfaceVariant,
                                sampleContent = false,
                                modifier = Modifier.testTag("home_notifications_button")
                            ) {
                                Box {
                                    Icon(
                                        imageVector = Icons.Outlined.Notifications,
                                        contentDescription = "Active reminders"
                                    )
                                    if (activeReminderCount > 0) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(cs.primary)
                                        )
                                    }
                                }
                            }
                            HabitFlowGlassIconButton(
                                onClick = onOpenSettings,
                                tintColor = cs.surfaceContainer,
                                contentColor = cs.onSurfaceVariant,
                                sampleContent = false,
                                modifier = Modifier.testTag("home_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = "Open settings"
                                )
                            }
                        }
                    }
                )
            }

            // 2. Spatial Glass Daily Overview Hero Card
            item(key = "home_daily_overview") {
                val heroAccent = if (todayProgress >= 1f && totalHabits > 0) domain.success else cs.primary
                HabitCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_overview_card"),
                    useGlassWhenEnabled = true
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "TODAY'S FLOW",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant
                            )
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OdometerCounter(
                                    count = (todayProgress * 100).toInt(),
                                    suffix = "%",
                                    style = MaterialTheme.typography.displayMedium.tabular(),
                                    color = cs.onSurface
                                )
                                MetricBadge(
                                    label = if (topStreak > 0) "${topStreak}d streak" else "Day 1",
                                    icon = Icons.Rounded.LocalFireDepartment,
                                    containerColor = domain.streakFireContainer,
                                    contentColor = domain.onStreakFireContainer,
                                    modifier = Modifier.padding(bottom = 4.dp)
                                )
                            }
                            Text(
                                text = "$completedHabits of $totalHabits habits completed",
                                style = MaterialTheme.typography.bodyMedium.tabular(),
                                color = cs.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.size(12.dp))

                        SpatialRadialProgressRing(
                            progress = todayProgress,
                            size = 86.dp,
                            strokeWidth = 9.dp,
                            fillColor = heroAccent,
                            trackColor = cs.surfaceContainerHighest.copy(alpha = 0.7f)
                        ) {
                            Text(
                                text = "$completedHabits/$totalHabits",
                                style = MaterialTheme.typography.titleSmall.tabular().copy(fontWeight = FontWeight.Bold),
                                color = cs.onSurface
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    SegmentedProgressStrip(
                        completed = completedHabits,
                        total = totalHabits,
                        height = 9.dp,
                        fillColor = heroAccent,
                        trackColor = cs.surfaceContainerHighest.copy(alpha = 0.75f)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when {
                                totalHabits == 0 -> "Add your first habit to begin tracking"
                                completedHabits == totalHabits -> "All daily habits completed"
                                else -> "${totalHabits - completedHabits} remaining today"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (completedHabits == totalHabits && totalHabits > 0) domain.success else cs.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )

                        TextButton(
                            onClick = onOpenMonthlyInsights,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("home_open_insights")
                        ) {
                            Text("Monthly insights", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // 2b. 2x2 Spatial Bento Summary Grid (Instant glanceability + 1-tap quick actions)
            item(key = "home_bento_grid") {
                val weekTotal = last7Days.sumOf { (d, _) -> completionsByDate[d] ?: 0 }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SpatialBentoTile(
                            eyebrow = "Hydration",
                            value = "$waterTodayMl ml",
                            subtitle = "$waterPct% of $dailyWaterGoalMl ml",
                            icon = Icons.Rounded.WaterDrop,
                            accentColor = domain.hydration,
                            onClick = { onNavigateToTab(Routes.WATER) },
                            useGlassWhenEnabled = true,
                            trailingAction = {
                                Surface(
                                    onClick = { onQuickAddWater(250) },
                                    shape = CircleShape,
                                    color = domain.hydrationContainer,
                                    modifier = Modifier
                                        .heightIn(min = 36.dp)
                                        .testTag("home_bento_water_250")
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "+250",
                                            style = MaterialTheme.typography.labelMedium.tabular(),
                                            color = domain.onHydrationContainer
                                        )
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_bento_hydration")
                        )

                        SpatialBentoTile(
                            eyebrow = "Routine",
                            value = "$routineDoneCount / ${routineItems.size}",
                            subtitle = nextUpRoutine?.let { "${it.timeString} • ${it.title}" } ?: "All steps done",
                            icon = Icons.Rounded.Schedule,
                            accentColor = domain.focus,
                            onClick = { onNavigateToTab(Routes.ROUTINE) },
                            useGlassWhenEnabled = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_bento_routine")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SpatialBentoTile(
                            eyebrow = "Tasks Due",
                            value = if (tasksDueToday.isEmpty()) "All clear" else "${tasksDueToday.size} open",
                            subtitle = tasksDueToday.firstOrNull()?.title ?: "No pending tasks today",
                            icon = Icons.Rounded.Checklist,
                            accentColor = cs.primary,
                            onClick = { onNavigateToTab(Routes.TASKS) },
                            useGlassWhenEnabled = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_bento_tasks")
                        )

                        SpatialBentoTile(
                            eyebrow = "7-Day Rhythm",
                            value = "$weekTotal check-ins",
                            subtitle = if (topStreak > 0) "Top streak ${topStreak}d" else "Tap for heatmap",
                            icon = Icons.Rounded.CalendarMonth,
                            accentColor = domain.success,
                            onClick = onOpenMonthlyInsights,
                            useGlassWhenEnabled = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_bento_rhythm")
                        )
                    }
                }
            }

            // 3. Priority "Next Up" Focus Card
            item(key = "home_next_up") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel(title = "Up Next")
                    if (nextUpHabit != null) {
                        val accent = rememberHarmonizedColor(Color(nextUpHabit.habit.colorArgb))
                        val nextCategory = HabitCategory.forIconKey(nextUpHabit.habit.iconKey)
                        HabitCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_next_up_card"),
                            useGlassWhenEnabled = true,
                            containerColor = cs.primaryContainer.copy(alpha = 0.36f),
                            onClick = { onOpenHabitDetail(nextUpHabit.habit.id) }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                CompactIconBadge(
                                    icon = habitIconForKey(nextUpHabit.habit.iconKey),
                                    accentColor = accent,
                                    size = 44.dp,
                                    iconSize = 22.dp
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = nextCategory.label.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accent
                                    )
                                    Text(
                                        text = nextUpHabit.habit.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = cs.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val sub = buildString {
                                        if (nextUpHabit.habit.reminderTime.isNotBlank()) {
                                            append(nextUpHabit.habit.reminderTime)
                                            append(" • ")
                                        }
                                        append(
                                            if (nextUpHabit.streak.currentStreak > 0) {
                                                "${nextUpHabit.streak.currentStreak}${nextUpHabit.streak.unitLabel} streak"
                                            } else {
                                                "${nextUpHabit.habit.frequencyPerWeek}x / week"
                                            }
                                        )
                                    }
                                    Text(
                                        text = sub,
                                        style = MaterialTheme.typography.bodySmall.tabular(),
                                        color = cs.onSurfaceVariant
                                    )
                                }
                                HabitFlowGlassButton(
                                    onClick = { onToggleHabit(nextUpHabit.habit) },
                                    shape = CircleShape,
                                    tintColor = cs.primary,
                                    contentColor = cs.onPrimary,
                                    useGlassShader = false,
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                    modifier = Modifier.testTag("home_next_up_complete_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text("Done", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    } else if (nextUpRoutine != null) {
                        HabitCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_next_up_card"),
                            useGlassWhenEnabled = true,
                            containerColor = domain.focusContainer.copy(alpha = 0.42f),
                            onClick = { onNavigateToTab(Routes.ROUTINE) }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                CompactIconBadge(
                                    icon = Icons.Rounded.Schedule,
                                    accentColor = domain.focus,
                                    size = 44.dp,
                                    iconSize = 22.dp
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = "${nextUpRoutine.block.uppercase()} ROUTINE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = domain.focus
                                    )
                                    Text(
                                        text = nextUpRoutine.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = cs.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Scheduled ${nextUpRoutine.timeString}",
                                        style = MaterialTheme.typography.bodySmall.tabular(),
                                        color = cs.onSurfaceVariant
                                    )
                                }
                                HabitFlowGlassButton(
                                    onClick = {
                                        onToggleRoutine?.invoke(nextUpRoutine)
                                            ?: onNavigateToTab(Routes.ROUTINE)
                                    },
                                    shape = CircleShape,
                                    tintColor = cs.primary,
                                    contentColor = cs.onPrimary,
                                    useGlassShader = false,
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                    modifier = Modifier.testTag("home_next_up_complete_button")
                                ) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text("Done", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    } else if (totalHabits > 0) {
                        HabitCard(
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = domain.successContainer.copy(alpha = 0.45f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CompactIconBadge(
                                    icon = Icons.Rounded.CheckCircle,
                                    accentColor = domain.success
                                )
                                Column {
                                    Text(
                                        text = "Everything checked off for today",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = cs.onSurface
                                    )
                                    Text(
                                        text = "Rest well or review your monthly consistency.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Clean Today's Habits List
            item(key = "home_habits_header") {
                SectionLabel(
                    title = "Today's Habits",
                    actionLabel = "All habits",
                    onAction = { onNavigateToTab(Routes.HABITS) }
                )
            }

            if (habitsWithStats.isEmpty()) {
                item(key = "home_habits_empty") {
                    HabitCard(modifier = Modifier.fillMaxWidth()) {
                        GeometricEmptyState(
                            artType = EmptyStateArtType.HABITS,
                            title = "No habits yet",
                            subtitle = "Create a small, repeatable habit to start your daily rhythm.",
                            action = {
                                FilledTonalButton(
                                    onClick = { onNavigateToTab(Routes.HABITS) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text("Create Habit")
                                }
                            }
                        )
                    }
                }
            } else {
                items(habitsWithStats, key = { it.habit.id }) { item ->
                    val accent = rememberHarmonizedColor(Color(item.habit.colorArgb))
                    val category = HabitCategory.forIconKey(item.habit.iconKey)
                    HabitCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                            .testTag("home_habit_row_${item.habit.id}"),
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
                                size = 40.dp
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = item.habit.title,
                                    style = MaterialTheme.typography.titleSmall.copy(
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
                                    Text(
                                        text = category.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accent
                                    )
                                    Text(
                                        text = "•",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant
                                    )
                                    Text(
                                        text = if (item.streak.isWeeklyMode) {
                                            "${item.streak.thisWeekCount}/${item.streak.weeklyTarget} wk"
                                        } else if (item.streak.currentStreak > 0) {
                                            "${item.streak.currentStreak}d streak"
                                        } else {
                                            "Daily"
                                        },
                                        style = MaterialTheme.typography.bodySmall.tabular(),
                                        color = cs.onSurfaceVariant
                                    )
                                    if (item.habit.reminderTime.isNotBlank()) {
                                        Text(
                                            text = "• ${item.habit.reminderTime}",
                                            style = MaterialTheme.typography.bodySmall.tabular(),
                                            color = cs.onSurfaceVariant
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                // Compact 7-day cadence dot strip
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    last7Days.forEach { (dateStr, _) ->
                                        val dotDone = dateStr in item.completedDates
                                        val isTodayDot = dateStr == todayDateString
                                        Box(
                                            modifier = Modifier
                                                .size(if (isTodayDot) 9.dp else 7.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    when {
                                                        dotDone -> accent
                                                        isTodayDot -> accent.copy(alpha = 0.25f)
                                                        else -> cs.surfaceContainerHighest
                                                    }
                                                )
                                        )
                                    }
                                }
                            }
                            HeroHabitCheckButton(
                                checked = item.isDoneToday,
                                accentColor = accent,
                                habitTitle = item.habit.title,
                                onToggle = { onToggleHabit(item.habit) },
                                size = 44.dp,
                                modifier = Modifier.testTag("home_habit_check_${item.habit.id}")
                            )
                        }
                    }
                }
            }

            // 5. Compact Weekly Rhythm Card (always scannable 7-day consistency view)
            item(key = "home_weekly_rhythm") {
                val weekTotal = last7Days.sumOf { (d, _) -> completionsByDate[d] ?: 0 }
                HabitCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_weekly_rhythm_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("WEEKLY RHYTHM", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                            Text(
                                text = "$weekTotal check-ins over 7 days",
                                style = MaterialTheme.typography.titleSmall.tabular(),
                                color = cs.onSurface
                            )
                        }
                        TextButton(
                            onClick = onOpenMonthlyInsights,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Monthly", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        last7Days.forEach { (dateStr, dayLabel) ->
                            val count = completionsByDate[dateStr] ?: 0
                            val ratio = if (totalHabits > 0) (count.toFloat() / totalHabits).coerceIn(0f, 1f) else 0f
                            val isToday = dateStr == todayDateString
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(cs.surfaceContainerHigh)
                                        .widthIn(min = 16.dp, max = 20.dp),
                                    contentAlignment = Alignment.BottomCenter
                                ) {
                                    if (ratio > 0f) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height((48f * ratio).dp.coerceAtLeast(6.dp))
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(
                                                    when {
                                                        ratio >= 1f -> domain.success
                                                        isToday -> cs.primary
                                                        else -> cs.primary.copy(alpha = 0.55f)
                                                    }
                                                )
                                        )
                                    }
                                }
                                Text(
                                    text = dayLabel.take(1),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isToday) cs.primary else cs.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // 6. Progressive Disclosure Secondary Context (Tasks Due, Hydration Snapshot, Upcoming Routine)
            item(key = "home_insights_header") {
                SectionLabel(title = "Daily Context")
            }

            // Tasks Due Collapsible Card
            item(key = "home_insight_tasks") {
                CollapsibleInsightCard(
                    title = "Tasks Due",
                    summaryText = if (tasksDueToday.isEmpty()) "No open tasks due today" else "${tasksDueToday.size} open tasks for today",
                    expanded = tasksExpanded,
                    onToggle = { tasksExpanded = !tasksExpanded },
                    leadingIcon = Icons.Rounded.Checklist,
                    accentColor = domain.focus,
                    tag = "home_collapsible_tasks"
                ) {
                    if (tasksDueToday.isEmpty()) {
                        Text(
                            text = "No open tasks due today.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            tasksDueToday.take(3).forEach { task ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = task.isCompleted,
                                        onCheckedChange = { onToggleTask(task) }
                                    )
                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = cs.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    TextButton(
                        onClick = { onNavigateToTab(Routes.TASKS) },
                        modifier = Modifier.align(Alignment.End).heightIn(min = 48.dp)
                    ) {
                        Text("All Tasks")
                        Spacer(modifier = Modifier.size(4.dp))
                        Icon(Icons.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }

            // Hydration Snapshot Collapsible Card
            item(key = "home_insight_hydration") {
                val waterPct = if (dailyWaterGoalMl > 0) ((waterTodayMl * 100) / dailyWaterGoalMl).coerceIn(0, 100) else 0
                CollapsibleInsightCard(
                    title = "Hydration Snapshot",
                    summaryText = "$waterTodayMl / $dailyWaterGoalMl ml ($waterPct%)",
                    expanded = hydrationExpanded,
                    onToggle = { hydrationExpanded = !hydrationExpanded },
                    leadingIcon = Icons.Rounded.WaterDrop,
                    accentColor = domain.hydration,
                    tag = "home_collapsible_hydration"
                ) {
                    RefinedLinearProgress(
                        progress = if (dailyWaterGoalMl > 0) waterTodayMl.toFloat() / dailyWaterGoalMl else 0f,
                        fillColor = domain.hydration,
                        height = 8.dp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HabitFlowGlassButton(
                            onClick = { onQuickAddWater(250) },
                            shape = CircleShape,
                            tintColor = domain.hydrationContainer,
                            contentColor = domain.onHydrationContainer,
                            useGlassShader = false,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("home_quick_water_250")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(4.dp))
                            Text("250 ml", style = MaterialTheme.typography.labelLarge.tabular())
                        }
                        TextButton(
                            onClick = { onNavigateToTab(Routes.WATER) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Open Hydration")
                        }
                    }
                }
            }

            // Upcoming Routine Collapsible Card
            item(key = "home_insight_routine") {
                CollapsibleInsightCard(
                    title = "Upcoming Routine",
                    summaryText = "$routineDoneCount of ${routineItems.size} steps completed today",
                    expanded = routineExpanded,
                    onToggle = { routineExpanded = !routineExpanded },
                    leadingIcon = Icons.Rounded.Schedule,
                    accentColor = cs.primary,
                    tag = "home_collapsible_routine"
                ) {
                    if (upcomingRoutineItems.isEmpty()) {
                        Text(
                            text = if (routineItems.isEmpty()) "No routine steps scheduled yet." else "All routine steps completed for today.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            upcomingRoutineItems.take(3).forEach { step ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 44.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    MetricBadge(label = step.timeString)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = step.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = cs.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = step.block,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cs.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    TextButton(
                        onClick = { onNavigateToTab(Routes.ROUTINE) },
                        modifier = Modifier.align(Alignment.End).heightIn(min = 48.dp)
                    ) {
                        Text("Open Routine")
                        Spacer(modifier = Modifier.size(4.dp))
                        Icon(Icons.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }

    // Quiet Active Reminders Sheet (replaces dead-end bell icon with genuine utility!)
    if (showNotificationsSheet) {
        val activeHabitReminders = habitsWithStats.filter { it.habit.reminderEnabled && it.habit.reminderTime.isNotBlank() }
        val activeRoutineReminders = routineItems.filter { it.reminderEnabled }

        HabitFlowGlassBottomSheet(
            onDismissRequest = { showNotificationsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CompactIconBadge(icon = Icons.Rounded.NotificationsActive, accentColor = cs.primary)
                    Column {
                        Text("Scheduled Reminders", style = MaterialTheme.typography.titleLarge, color = cs.onSurface)
                        Text(
                            "Local on-device notifications currently active",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
                if (activeHabitReminders.isEmpty() && activeRoutineReminders.isEmpty()) {
                    Text(
                        text = "No reminders are enabled yet. Turn on per-item reminders inside any habit or routine step.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    activeHabitReminders.forEach { h ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(h.habit.title, style = MaterialTheme.typography.bodyMedium, color = cs.onSurface)
                            MetricBadge(label = h.habit.reminderTime)
                        }
                    }
                    activeRoutineReminders.forEach { r ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${r.title} (${r.block})", style = MaterialTheme.typography.bodyMedium, color = cs.onSurface)
                            MetricBadge(label = r.timeString)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                FilledTonalButton(
                    onClick = {
                        showNotificationsSheet = false
                        onOpenSettings()
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text("Notification Settings")
                }
            }
        }
    }
}
