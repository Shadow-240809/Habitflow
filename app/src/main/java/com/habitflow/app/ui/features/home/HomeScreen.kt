@file:OptIn(ExperimentalMaterial3Api::class)

package com.habitflow.app.ui.features.home

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habitflow.app.Routes
import com.habitflow.app.data.HabitTimeFormatter
import com.habitflow.app.data.StreakCalculator
import com.habitflow.app.data.db.CompletionEntity
import com.habitflow.app.data.db.HabitEntity
import com.habitflow.app.data.db.RoutineItemEntity
import com.habitflow.app.data.db.TaskEntity
import com.habitflow.app.data.db.WaterLogEntity
import com.habitflow.app.ui.HabitWithStats
import com.habitflow.app.ui.components.AnimatedChartBar
import com.habitflow.app.ui.components.AnimatedRhythmBarChart
import com.habitflow.app.ui.components.CelebrationOverlay
import com.habitflow.app.ui.components.CollapsibleInsightCard
import com.habitflow.app.ui.components.CompactIconBadge
import com.habitflow.app.ui.components.EditorialScreenHeader
import com.habitflow.app.ui.components.EmptyStateArtType
import com.habitflow.app.ui.components.ExpressiveWavyLinearProgressIndicator
import com.habitflow.app.ui.components.GeometricEmptyState
import com.habitflow.app.ui.components.HabitGlyphBadge
import com.habitflow.app.ui.components.HabitMetricsExtraRow
import com.habitflow.app.ui.components.HeroHabitCheckButton
import com.habitflow.app.ui.components.InteractiveHabitWeekPills
import com.habitflow.app.ui.components.InteractiveWeekStrip
import com.habitflow.app.ui.components.MetricBadge
import com.habitflow.app.ui.components.OdometerCounter
import com.habitflow.app.ui.components.QuickGlanceDockTile
import com.habitflow.app.ui.components.RefinedLinearProgress
import com.habitflow.app.ui.components.SectionLabel
import com.habitflow.app.ui.components.SpatialRadialProgressRing
import com.habitflow.app.ui.components.StreakStatItem
import com.habitflow.app.ui.components.StreakStatPillRow
import com.habitflow.app.ui.components.WeekStripDay
import com.habitflow.app.ui.components.habitIconForKey
import com.habitflow.app.ui.glass.HabitCard
import com.habitflow.app.ui.glass.HabitFlowGlassButton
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

private val DAILY_QUOTES = listOf(
    "We are what we repeatedly do. Excellence is not an act, but a habit.",
    "Small daily improvements over time create remarkable results.",
    "Never miss twice — keep your chain resilient, not fragile.",
    "Focus on who you wish to become with every single check-in.",
    "Consistency beats intensity when building a life you love.",
    "Systems beat goals. Fall in love with the daily process.",
    "One tiny win today fuels tomorrow's momentum."
)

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
    onToggleHabitDate: (HabitEntity, String) -> Unit = { habit, _ -> onToggleHabit(habit) },
    onOpenHabitDetail: (String) -> Unit,
    onQuickAddWater: (Int) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onOpenSettings: () -> Unit,
    onNavigateToTab: (String) -> Unit,
    onOpenMonthlyInsights: () -> Unit,
    onToggleRoutine: ((RoutineItemEntity) -> Unit)? = null,
    dayCutoffHour: Int = 0,
    weekStartDay: Int = 1,
    showDailyQuotes: Boolean = true,
    showConfetti: Boolean = true,
    compactHabitCards: Boolean = false,
    showWeekStripOnCards: Boolean = true,
    perfectDaysTotal: Int = 0,
    todayFocusMinutes: Int = 0,
    onAdjustHabitAmount: (HabitEntity, Double, String) -> Unit = { h, _, _ -> onToggleHabit(h) },
    onToggleHabitSubstep: (HabitEntity, String, String) -> Unit = { _, _, _ -> },
    onOpenFocus: () -> Unit = {}
) {
    val cs = MaterialTheme.colorScheme
    val domain = LocalDomainColors.current
    val spacing = LocalHabitSpacing.current
    val motion = LocalHabitMotion.current
    val context = LocalContext.current
    val is24Hour = remember(context) { android.text.format.DateFormat.is24HourFormat(context) }

    var focusedDateString by rememberSaveable(todayDateString) { mutableStateOf(todayDateString) }
    LaunchedEffect(todayDateString) {
        if (focusedDateString > todayDateString) {
            focusedDateString = todayDateString
        }
    }
    val isViewingToday = focusedDateString == todayDateString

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
        SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(cal.time)
    }
    val focusedDayBadge = remember(focusedDateString, todayDateString) {
        if (focusedDateString == todayDateString) {
            "TODAY'S MOMENTUM"
        } else {
            val cal = StreakCalculator.parseDateToCalendar(focusedDateString) ?: Calendar.getInstance()
            SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(cal.time).uppercase()
        }
    }

    val totalHabits = habitsWithStats.size
    val completedOnFocused = habitsWithStats.count { focusedDateString in it.completedDates }
    val focusedProgress = if (totalHabits > 0) completedOnFocused.toFloat() / totalHabits else 0f
    val topStreak = habitsWithStats.maxOfOrNull { it.streak.currentStreak } ?: 0
    val bestStreak = habitsWithStats.maxOfOrNull { it.streak.bestStreak } ?: 0

    val nextUpHabit = habitsWithStats.firstOrNull { focusedDateString !in it.completedDates }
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
    val tasksDueToday = remember(tasks, todayDateString, dayCutoffHour) {
        tasks.filter {
            !it.isCompleted &&
                (it.dueDateMillis == 0L || StreakCalculator.isSameLocalDay(it.dueDateMillis, todayDateString, dayCutoffHour))
        }
    }
    val routineDoneCount = remember(routineItems, todayDateString) {
        routineItems.count { it.isCompleted && it.lastCompletedDate == todayDateString }
    }
    val activeReminderCount = remember(habitsWithStats, routineItems) {
        habitsWithStats.count { it.habit.reminderEnabled && it.habit.reminderTime.isNotBlank() } +
            routineItems.count { it.reminderEnabled }
    }

    val last7Days = remember(todayDateString, weekStartDay) {
        StreakCalculator.weekDatesAnchored(todayDateString, weekStartDay)
    }
    var confettiBurstKey by remember { mutableIntStateOf(0) }
    var wasAllCompleteBefore by remember(focusedDateString) {
        mutableStateOf(totalHabits > 0 && completedOnFocused >= totalHabits)
    }
    LaunchedEffect(completedOnFocused, totalHabits, showConfetti) {
        val allNow = totalHabits > 0 && completedOnFocused >= totalHabits
        if (allNow && !wasAllCompleteBefore && showConfetti) {
            confettiBurstKey++
        }
        wasAllCompleteBefore = allNow
    }
    val completionsByDate = remember(allCompletions) {
        allCompletions.groupBy { it.dateString }.mapValues { it.value.size }
    }
    val weekDays = remember(last7Days, completionsByDate, totalHabits) {
        last7Days.map { (dateStr, shortLabel) ->
            WeekStripDay(
                dateString = dateStr,
                shortDayLabel = shortLabel,
                dayOfMonth = dateStr.takeLast(2).toIntOrNull()?.toString() ?: dateStr.takeLast(2),
                completedCount = completionsByDate[dateStr] ?: 0,
                totalCount = totalHabits
            )
        }
    }
    val weekTotalCheckIns = remember(last7Days, completionsByDate) {
        last7Days.sumOf { (d, _) -> completionsByDate[d] ?: 0 }
    }
    val weekRatePct = if (totalHabits > 0) {
        ((weekTotalCheckIns * 100f) / (totalHabits * 7f)).toInt().coerceIn(0, 100)
    } else 0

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
                top = 12.dp,
                bottom = spacing.bottomNavClearance
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Clean Top Header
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
                                onClick = onOpenFocus,
                                tintColor = cs.surfaceContainer,
                                contentColor = cs.primary,
                                sampleContent = false,
                                modifier = Modifier.testTag("home_focus_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Timer,
                                    contentDescription = "Open Focus Timer"
                                )
                            }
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

            // 2. Elevated Streak-Inspired Momentum Hero Card (always leads immediately below Header)
            item(key = "home_daily_overview") {
                val allDone = focusedProgress >= 1f && totalHabits > 0
                val heroAccent = if (allDone) domain.success else cs.primary
                HabitCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_overview_card"),
                    useGlassWhenEnabled = true,
                    elevated = true
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(heroAccent)
                            )
                            Text(
                                text = focusedDayBadge,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = cs.onSurfaceVariant
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (!isViewingToday) {
                                Box(
                                    modifier = Modifier
                                        .habitFrostedSurface(
                                            shape = CircleShape,
                                            tintColor = cs.primaryContainer,
                                            accentRim = cs.primary
                                        )
                                        .clickable { focusedDateString = todayDateString }
                                ) {
                                    Text(
                                        text = "Today",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = cs.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .testTag("home_open_insights")
                                    .habitFrostedSurface(
                                        shape = CircleShape,
                                        tintColor = cs.surfaceContainerHigh,
                                        accentRim = cs.primary
                                    )
                                    .clickable { onOpenMonthlyInsights() }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = "Insights",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = cs.primary
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = null,
                                        tint = cs.primary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            OdometerCounter(
                                count = (focusedProgress * 100).toInt(),
                                suffix = "%",
                                style = MaterialTheme.typography.displayMedium.tabular(),
                                color = cs.onSurface
                            )
                            Text(
                                text = when {
                                    totalHabits == 0 -> "Create your first habit to begin"
                                    allDone -> "All $totalHabits habits completed"
                                    else -> "$completedOnFocused of $totalHabits completed"
                                },
                                style = MaterialTheme.typography.bodyMedium.tabular(),
                                color = if (allDone) domain.success else cs.onSurfaceVariant
                            )
                        }
                        SpatialRadialProgressRing(
                            progress = focusedProgress,
                            size = 62.dp,
                            strokeWidth = 6.dp,
                            fillColor = heroAccent,
                            trackColor = cs.surfaceContainerHighest.copy(alpha = 0.68f)
                        ) {
                            Text(
                                text = "$completedOnFocused/$totalHabits",
                                style = MaterialTheme.typography.labelMedium.tabular().copy(fontWeight = FontWeight.Bold),
                                color = heroAccent
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    ExpressiveWavyLinearProgressIndicator(
                        progress = focusedProgress,
                        color = heroAccent,
                        trackColor = cs.surfaceContainerHighest.copy(alpha = 0.72f),
                        strokeWidth = 6.dp,
                        wavelength = 28.dp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    StreakStatPillRow(
                        items = listOf(
                            StreakStatItem(
                                icon = Icons.Rounded.LocalFireDepartment,
                                value = if (topStreak > 0) "${topStreak}d" else "0d",
                                label = "Streak",
                                tint = domain.streakFire
                            ),
                            StreakStatItem(
                                icon = Icons.Rounded.EmojiEvents,
                                value = if (bestStreak > 0) "${bestStreak}d" else "0d",
                                label = "Best",
                                tint = domain.warning
                            ),
                            StreakStatItem(
                                icon = Icons.Rounded.TrackChanges,
                                value = if (perfectDaysTotal > 0) "${perfectDaysTotal}d" else "$weekRatePct%",
                                label = if (perfectDaysTotal > 0) "Perfect" else "7d Rate",
                                tint = domain.success
                            )
                        )
                    )
                }
            }

            // 2b. Interactive 7-Day Activity Strip (tap any day to inspect/toggle habits)
            item(key = "home_week_strip") {
                InteractiveWeekStrip(
                    days = weekDays,
                    todayDateString = todayDateString,
                    selectedDateString = focusedDateString,
                    onSelectDate = { focusedDateString = it }
                )
            }

            // 2c. Compact Single-Row Quick Glance Bar (keeps Habits immediately visible above the fold)
            item(key = "home_bento_grid") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickGlanceDockTile(
                        label = "Water ($waterPct%)",
                        value = "$waterTodayMl ml",
                        icon = Icons.Rounded.WaterDrop,
                        accentColor = domain.hydration,
                        onClick = { onNavigateToTab(Routes.WATER) },
                        actionLabel = "+250",
                        onAction = { onQuickAddWater(250) },
                        actionTag = "home_bento_water_250",
                        modifier = Modifier
                            .weight(1.22f)
                            .testTag("home_bento_hydration")
                    )

                    QuickGlanceDockTile(
                        label = "Routine",
                        value = "$routineDoneCount / ${routineItems.size}",
                        icon = Icons.Rounded.Schedule,
                        accentColor = domain.focus,
                        onClick = { onNavigateToTab(Routes.ROUTINE) },
                        modifier = Modifier
                            .weight(0.95f)
                            .testTag("home_bento_routine")
                    )

                    QuickGlanceDockTile(
                        label = "Tasks",
                        value = if (tasksDueToday.isEmpty()) "All clear" else "${tasksDueToday.size} open",
                        icon = Icons.Rounded.Checklist,
                        accentColor = cs.primary,
                        onClick = { onNavigateToTab(Routes.TASKS) },
                        modifier = Modifier
                            .weight(0.95f)
                            .testTag("home_bento_tasks")
                    )
                }
            }

            // 3. Priority "Up Next" Focus Card (only rendered when there is an active next item)
            if (nextUpHabit != null || (isViewingToday && nextUpRoutine != null) || (totalHabits > 0 && completedOnFocused == totalHabits)) {
                item(key = "home_next_up") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionLabel(title = if (isViewingToday) "Up Next" else "Selected Day")
                        when {
                            nextUpHabit != null -> {
                                val accent = rememberHarmonizedColor(Color(nextUpHabit.habit.colorArgb))
                                val nextCategory = HabitCategory.forIconKey(nextUpHabit.habit.iconKey)
                                HabitCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("home_next_up_card"),
                                    useGlassWhenEnabled = true,
                                    containerColor = accent.copy(alpha = 0.14f),
                                    onClick = { onOpenHabitDetail(nextUpHabit.habit.id) }
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        HabitGlyphBadge(
                                            iconKey = nextUpHabit.habit.iconKey,
                                            accentColor = accent,
                                            size = 42.dp,
                                            iconSize = 21.dp
                                        )
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = nextCategory.label.uppercase(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = accent
                                            )
                                            Text(
                                                text = nextUpHabit.habit.title,
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = cs.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = buildString {
                                                    if (nextUpHabit.habit.reminderTime.isNotBlank()) {
                                                        append(nextUpHabit.habit.reminderTime)
                                                        append(" • ")
                                                    }
                                                    if (nextUpHabit.streak.currentStreak > 0) {
                                                        append("${nextUpHabit.streak.currentStreak}${nextUpHabit.streak.unitLabel} streak")
                                                    } else {
                                                        append("${nextUpHabit.habit.frequencyPerWeek}x / week")
                                                    }
                                                },
                                                style = MaterialTheme.typography.bodySmall.tabular(),
                                                color = cs.onSurfaceVariant
                                            )
                                        }
                                        HabitFlowGlassButton(
                                            onClick = { onToggleHabitDate(nextUpHabit.habit, focusedDateString) },
                                            shape = CircleShape,
                                            tintColor = accent,
                                            contentColor = Color.White,
                                            useGlassShader = true,
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                            modifier = Modifier.testTag("home_next_up_complete_button")
                                        ) {
                                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.size(4.dp))
                                            Text("Done", style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                }
                            }
                            isViewingToday && nextUpRoutine != null -> {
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
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        CompactIconBadge(
                                            icon = Icons.Rounded.Schedule,
                                            accentColor = domain.focus,
                                            size = 42.dp,
                                            iconSize = 21.dp
                                        )
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = "${nextUpRoutine.block.uppercase()} ROUTINE",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = domain.focus
                                            )
                                            Text(
                                                text = nextUpRoutine.title,
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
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
                                            useGlassShader = true,
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                            modifier = Modifier.testTag("home_next_up_complete_button")
                                        ) {
                                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.size(4.dp))
                                            Text("Done", style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                }
                            }
                            else -> {
                                HabitCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    containerColor = domain.successContainer.copy(alpha = 0.45f),
                                    useGlassWhenEnabled = true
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
                                                text = if (isViewingToday) "Everything checked off for today" else "All habits completed on this day",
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
                }
            }

            // 4. Clean Today's Habits List with Streak-style Interactive 7-day Week Pills
            item(key = "home_habits_header") {
                SectionLabel(
                    title = if (isViewingToday) "Today's Habits" else "Habits on $focusedDayBadge",
                    badgeText = if (totalHabits > 0) "$completedOnFocused/$totalHabits" else null,
                    actionLabel = "All habits",
                    onAction = { onNavigateToTab(Routes.HABITS) }
                )
            }

            if (habitsWithStats.isEmpty()) {
                item(key = "home_habits_empty") {
                    HabitCard(modifier = Modifier.fillMaxWidth(), useGlassWhenEnabled = true) {
                        GeometricEmptyState(
                            artType = EmptyStateArtType.HABITS,
                            title = "No habits yet",
                            subtitle = "Create a small, repeatable habit to start your daily rhythm.",
                            action = {
                                HabitFlowGlassButton(
                                    onClick = { onNavigateToTab(Routes.HABITS) },
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text("Create Habit", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        )
                    }
                }
            } else {
                items(habitsWithStats, key = { it.habit.id }) { item ->
                    val accent = rememberHarmonizedColor(Color(item.habit.colorArgb))
                    val category = HabitCategory.forIconKey(item.habit.iconKey)
                    val isDoneOnFocused = focusedDateString in item.completedDates
                    val cardWash by animateColorAsState(
                        targetValue = if (isDoneOnFocused) accent.copy(alpha = 0.14f) else cs.surfaceContainerLow,
                        animationSpec = motion.fastEffectsSpec(),
                        label = "home_habit_wash_${item.habit.id}"
                    )

                    HabitCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                            .testTag("home_habit_row_${item.habit.id}"),
                        containerColor = if (isDoneOnFocused) cardWash else null,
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
                                size = 42.dp
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = item.habit.title,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        textDecoration = if (isDoneOnFocused) TextDecoration.LineThrough else TextDecoration.None
                                    ),
                                    color = if (isDoneOnFocused) cs.onSurfaceVariant else cs.onSurface,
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
                                            tintColor = accent.copy(alpha = 0.22f),
                                            accentRim = accent
                                        )
                                    ) {
                                        Text(
                                            text = if (item.streak.currentStreak > 0) {
                                                "${item.streak.currentStreak}${item.streak.unitLabel} streak"
                                            } else {
                                                category.label
                                            },
                                            style = MaterialTheme.typography.labelSmall.tabular().copy(fontWeight = FontWeight.SemiBold),
                                            color = accent,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                    val timeBadge = HabitTimeFormatter.formatHabitTimeBadge(
                                        plannedMinute = item.habit.plannedMinute,
                                        durationMinutes = item.habit.durationMinutes,
                                        reminderTime = item.habit.reminderTime,
                                        reminderEnabled = item.habit.reminderEnabled,
                                        is24Hour = is24Hour
                                    )
                                    Text(
                                        text = when {
                                            item.streak.isWeeklyMode && timeBadge.isNotBlank() ->
                                                "${item.streak.thisWeekCount}/${item.streak.weeklyTarget} wk • $timeBadge"
                                            item.streak.isWeeklyMode ->
                                                "${item.streak.thisWeekCount}/${item.streak.weeklyTarget} wk"
                                            timeBadge.isNotBlank() -> timeBadge
                                            else -> "Daily"
                                        },
                                        style = MaterialTheme.typography.labelSmall.tabular(),
                                        color = cs.onSurfaceVariant
                                    )
                                }
                            }
                            HeroHabitCheckButton(
                                checked = isDoneOnFocused,
                                accentColor = accent,
                                habitTitle = item.habit.title,
                                onToggle = { onToggleHabitDate(item.habit, focusedDateString) },
                                size = 44.dp,
                                modifier = Modifier.testTag("home_habit_check_${item.habit.id}")
                            )
                        }

                        if (!compactHabitCards) {
                            Spacer(modifier = Modifier.height(8.dp))
                            HabitMetricsExtraRow(
                                item = item,
                                dateString = focusedDateString,
                                accentColor = accent,
                                onAdjustAmount = { delta -> onAdjustHabitAmount(item.habit, delta, focusedDateString) },
                                onToggleSubstep = { stepId -> onToggleHabitSubstep(item.habit, stepId, focusedDateString) }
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
                    }
                }
            }

            // 5. Animated Weekly Rhythm Bar Chart + Focus/Quote Reflection
            item(key = "home_weekly_rhythm") {
                HabitCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_weekly_rhythm_card"),
                    useGlassWhenEnabled = true
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("WEEKLY RHYTHM", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                            Text(
                                text = "$weekTotalCheckIns check-ins over 7 days",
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
                    AnimatedRhythmBarChart(
                        bars = last7Days.map { (dateStr, dayLabel) ->
                            val count = completionsByDate[dateStr] ?: 0
                            val ratio = if (totalHabits > 0) (count.toFloat() / totalHabits).coerceIn(0f, 1f) else 0f
                            AnimatedChartBar(
                                id = dateStr,
                                label = dayLabel.take(1),
                                valueText = if (count > 0) "$count" else "0",
                                ratio = ratio,
                                isHighlighted = dateStr == focusedDateString,
                                isComplete = totalHabits > 0 && ratio >= 1f
                            )
                        },
                        accentColor = cs.primary,
                        barHeight = 64.dp,
                        onBarClick = { clickedDate ->
                            if (clickedDate <= todayDateString) {
                                focusedDateString = clickedDate
                            }
                        }
                    )
                }
            }

            if (showDailyQuotes) {
                item(key = "home_daily_quote") {
                    val quote = remember(todayDateString) {
                        val idx = kotlin.math.abs(todayDateString.hashCode()) % DAILY_QUOTES.size
                        DAILY_QUOTES[idx]
                    }
                    HabitCard(modifier = Modifier.fillMaxWidth(), useGlassWhenEnabled = true) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MetricBadge(
                                label = "Focus ${todayFocusMinutes}m",
                                icon = Icons.Rounded.Timer,
                                containerColor = cs.primaryContainer.copy(alpha = 0.65f),
                                contentColor = cs.onPrimaryContainer
                            )
                            Text(
                                text = "“$quote”",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 6. Progressive Disclosure Secondary Context
            item(key = "home_insights_header") {
                SectionLabel(title = "Daily Context")
            }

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
                                    if (task.iconKey.isNotBlank()) {
                                        HabitGlyphBadge(
                                            iconKey = task.iconKey,
                                            accentColor = when (task.priority) {
                                                "High" -> cs.error
                                                "Low" -> cs.tertiary
                                                else -> cs.primary
                                            },
                                            size = 28.dp,
                                            iconSize = 15.dp
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                    }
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
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }

            item(key = "home_insight_hydration") {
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
                            useGlassShader = true,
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
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }

    CelebrationOverlay(
        triggerKey = confettiBurstKey,
        accentColor = cs.primary
    )

    if (showNotificationsSheet) {
        HomeRemindersSheet(
            habitsWithStats = habitsWithStats,
            routineItems = routineItems,
            onDismiss = { showNotificationsSheet = false },
            onOpenSettings = {
                showNotificationsSheet = false
                onOpenSettings()
            }
        )
    }
}
