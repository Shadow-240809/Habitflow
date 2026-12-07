package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.StreakCalculator
import com.example.data.db.HabitEntity
import com.example.ui.HabitWithStats
import com.example.ui.components.CompactIconBadge
import com.example.ui.components.EmptyStateArtType
import com.example.ui.components.GeometricEmptyState
import com.example.ui.components.MetricBadge
import com.example.ui.components.RefinedLinearProgress
import com.example.ui.components.SpatialRadialProgressRing
import com.example.ui.components.habitIconForKey
import com.example.ui.glass.HabitCard
import com.example.ui.glass.HabitFlowGlassChip
import com.example.ui.glass.HabitFlowGlassIconButton
import com.example.ui.glass.habitFlowGlassContainer
import com.example.ui.glass.habitFlowScrollEdgeEffect
import com.example.ui.theme.LocalDomainColors
import com.example.ui.theme.LocalHabitMotion
import com.example.ui.theme.LocalHabitSpacing
import com.example.ui.theme.rememberHarmonizedColor
import com.example.ui.theme.tabular
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private val WEEKDAY_HEADERS = listOf("M", "T", "W", "T", "F", "S", "S")

/**
 * HabitFlow 3.0 Monthly Analytics view with month switcher, habit heatmap, visual legend,
 * weekly & monthly summaries, and interactive selected-day details.
 */
@Composable
fun MonthlyInsightsContent(
    habitsWithStats: List<HabitWithStats>,
    todayDateString: String,
    onToggleHabitDate: (HabitEntity, String) -> Unit,
    onOpenHabitDetail: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val domain = LocalDomainColors.current
    val spacing = LocalHabitSpacing.current
    val motion = LocalHabitMotion.current

    val todayCal = remember(todayDateString) {
        StreakCalculator.parseDateToCalendar(todayDateString) ?: Calendar.getInstance()
    }
    var displayedYear by rememberSaveable { mutableIntStateOf(todayCal.get(Calendar.YEAR)) }
    var displayedMonth by rememberSaveable { mutableIntStateOf(todayCal.get(Calendar.MONTH) + 1) }
    var selectedHabitId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedDate by rememberSaveable { mutableStateOf(todayDateString) }

    val selectedHabit = remember(habitsWithStats, selectedHabitId) {
        habitsWithStats.firstOrNull { it.habit.id == selectedHabitId }
    }
    val accentColor = if (selectedHabit != null) {
        rememberHarmonizedColor(Color(selectedHabit.habit.colorArgb))
    } else {
        cs.primary
    }

    val monthLabel = remember(displayedYear, displayedMonth) {
        val cal = Calendar.getInstance().apply {
            clear()
            set(displayedYear, displayedMonth - 1, 1, 12, 0, 0)
        }
        SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time)
    }

    val monthPct = remember(habitsWithStats, selectedHabit, displayedYear, displayedMonth, todayDateString) {
        if (selectedHabit != null) {
            StreakCalculator.monthCompletionPercentage(
                completedDates = selectedHabit.completedDates,
                year = displayedYear,
                month1Based = displayedMonth,
                frequencyPerWeek = selectedHabit.habit.frequencyPerWeek,
                referenceDate = todayDateString
            )
        } else {
            StreakCalculator.overallMonthCompletionPercentage(
                habitsData = habitsWithStats.map { it.completedDates to it.habit.frequencyPerWeek },
                year = displayedYear,
                month1Based = displayedMonth,
                referenceDate = todayDateString
            )
        }
    }

    val monthPrefix = remember(displayedYear, displayedMonth) {
        String.format(Locale.US, "%04d-%02d-", displayedYear, displayedMonth)
    }
    val monthTotalCompletions = remember(habitsWithStats, selectedHabit, monthPrefix) {
        val targetHabits = if (selectedHabit != null) listOf(selectedHabit) else habitsWithStats
        targetHabits.sumOf { h -> h.completedDates.count { it.startsWith(monthPrefix) } }
    }

    val currentStreak = selectedHabit?.streak?.currentStreak
        ?: (habitsWithStats.maxOfOrNull { it.streak.currentStreak } ?: 0)
    val bestStreak = selectedHabit?.streak?.bestStreak
        ?: (habitsWithStats.maxOfOrNull { it.streak.bestStreak } ?: 0)

    val last7Days = remember(todayDateString) { StreakCalculator.lastSevenDays(todayDateString) }
    val weeklyCheckIns = remember(habitsWithStats, selectedHabit, last7Days) {
        val targetHabits = if (selectedHabit != null) listOf(selectedHabit) else habitsWithStats
        val daySet = last7Days.map { it.first }.toSet()
        targetHabits.sumOf { h -> h.completedDates.count { it in daySet } }
    }

    // 4 rolling 7-day windows for honest weekly comparison
    val fourWeekWindows = remember(habitsWithStats, selectedHabit, todayDateString) {
        val targetHabits = if (selectedHabit != null) listOf(selectedHabit) else habitsWithStats
        val labels = listOf("3w ago", "2w ago", "Last wk", "This wk")
        val baseCal = StreakCalculator.parseDateToCalendar(todayDateString) ?: Calendar.getInstance()
        (3 downTo 0).mapIndexed { idx, weeksAgo ->
            val startOffset = weeksAgo * 7 + 6
            val endOffset = weeksAgo * 7
            val windowDates = (startOffset downTo endOffset).map { offset ->
                val c = (baseCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -offset) }
                StreakCalculator.formatDate(
                    c.get(Calendar.YEAR),
                    c.get(Calendar.MONTH) + 1,
                    c.get(Calendar.DAY_OF_MONTH)
                )
            }.toSet()
            val count = targetHabits.sumOf { h -> h.completedDates.count { it in windowDates } }
            labels[idx] to count
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .habitFlowScrollEdgeEffect(bottom = 88.dp)
            .testTag("monthly_analytics_list"),
        contentPadding = PaddingValues(
            start = spacing.screenHorizontal,
            end = spacing.screenHorizontal,
            top = 2.dp,
            bottom = spacing.bottomNavClearance
        ),
        verticalArrangement = Arrangement.spacedBy(spacing.itemGap)
    ) {
        if (habitsWithStats.isEmpty()) {
            item(key = "monthly_empty") {
                HabitCard(modifier = Modifier.fillMaxWidth()) {
                    GeometricEmptyState(
                        artType = EmptyStateArtType.ANALYTICS,
                        title = "No analytics yet",
                        subtitle = "Track habits for a few days to see your monthly heatmap, streaks, and consistency trends."
                    )
                }
            }
            return@LazyColumn
        }

        // 1. Habit Scope Selector
        item(key = "monthly_habit_filter") {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                item(key = "filter_all") {
                    HabitFlowGlassChip(
                        selected = selectedHabitId == null,
                        onClick = { selectedHabitId = null },
                        label = "All Habits"
                    )
                }
                items(habitsWithStats, key = { it.habit.id }) { item ->
                    HabitFlowGlassChip(
                        selected = selectedHabitId == item.habit.id,
                        onClick = { selectedHabitId = item.habit.id },
                        label = item.habit.title
                    )
                }
            }
        }

        // 2. Spatial Glass Weekly & Monthly Summary Cards
        item(key = "monthly_summary_metrics") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HabitCard(
                    modifier = Modifier.weight(1f),
                    useGlassWhenEnabled = true
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("MONTH RATE", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "$monthPct%",
                                style = MaterialTheme.typography.headlineMedium.tabular(),
                                color = accentColor
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "$monthTotalCompletions completed",
                                style = MaterialTheme.typography.bodySmall.tabular(),
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        SpatialRadialProgressRing(
                            progress = monthPct / 100f,
                            size = 48.dp,
                            strokeWidth = 5.dp,
                            fillColor = accentColor,
                            trackColor = cs.surfaceContainerHighest.copy(alpha = 0.7f)
                        )
                    }
                }
                HabitCard(
                    modifier = Modifier.weight(1f),
                    useGlassWhenEnabled = true
                ) {
                    Text("STREAK", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = domain.streakFire,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "${currentStreak}d",
                            style = MaterialTheme.typography.headlineMedium.tabular(),
                            color = cs.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Best ${bestStreak}d • $weeklyCheckIns last 7d",
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 3. Calendar Heatmap Card with Vitro Glass Month Switcher & Clear Visual Legend
        item(key = "monthly_calendar_card") {
            HabitCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .habitFlowGlassContainer(spacing = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    HabitFlowGlassIconButton(
                        onClick = {
                            if (displayedMonth == 1) {
                                displayedMonth = 12
                                displayedYear--
                            } else {
                                displayedMonth--
                            }
                        },
                        tintColor = cs.surfaceContainer,
                        contentColor = cs.onSurface,
                        modifier = Modifier.testTag("monthly_prev_month")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month")
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = monthLabel,
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.onSurface
                        )
                        if (displayedYear != todayCal.get(Calendar.YEAR) || displayedMonth != todayCal.get(Calendar.MONTH) + 1) {
                            TextButton(
                                onClick = {
                                    displayedYear = todayCal.get(Calendar.YEAR)
                                    displayedMonth = todayCal.get(Calendar.MONTH) + 1
                                    selectedDate = todayDateString
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                            ) {
                                Text("Jump to today", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    HabitFlowGlassIconButton(
                        onClick = {
                            if (displayedMonth == 12) {
                                displayedMonth = 1
                                displayedYear++
                            } else {
                                displayedMonth++
                            }
                        },
                        tintColor = cs.surfaceContainer,
                        contentColor = cs.onSurface,
                        modifier = Modifier.testTag("monthly_next_month")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Weekday Header Row
                Row(modifier = Modifier.fillMaxWidth()) {
                    WEEKDAY_HEADERS.forEach { d ->
                        Text(
                            text = d,
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Animated Month Grid
                AnimatedContent(
                    targetState = displayedYear to displayedMonth,
                    transitionSpec = {
                        if (motion.isOff) {
                            fadeIn(motion.fastEffectsSpec()) togetherWith fadeOut(motion.fastEffectsSpec())
                        } else {
                            val forward = (targetState.first * 12 + targetState.second) >= (initialState.first * 12 + initialState.second)
                            val dir = if (forward) 1 else -1
                            (slideInHorizontally(motion.spatialSpec()) { dir * (it / 4) } + fadeIn(motion.fastEffectsSpec())) togetherWith
                                (slideOutHorizontally(motion.spatialSpec()) { -dir * (it / 4) } + fadeOut(motion.fastEffectsSpec()))
                        }
                    },
                    label = "monthly_grid_transition"
                ) { (year, month) ->
                    val (daysInMonth, mondayOffset) = remember(year, month) {
                        StreakCalculator.monthLayout(year, month)
                    }
                    val totalCells = mondayOffset + daysInMonth
                    val rows = (totalCells + 6) / 7

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (r in 0 until rows) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                for (c in 0 until 7) {
                                    val cellIndex = r * 7 + c
                                    val dayNum = cellIndex - mondayOffset + 1
                                    if (dayNum < 1 || dayNum > daysInMonth) {
                                        Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                                    } else {
                                        val dateStr = StreakCalculator.formatDate(year, month, dayNum)
                                        val ratio = if (selectedHabit != null) {
                                            if (dateStr in selectedHabit.completedDates) 1f else 0f
                                        } else {
                                            val done = habitsWithStats.count { dateStr in it.completedDates }
                                            done.toFloat() / habitsWithStats.size.coerceAtLeast(1)
                                        }
                                        val isToday = dateStr == todayDateString
                                        val isSelected = dateStr == selectedDate
                                        val isFuture = dateStr > todayDateString

                                        val cellColor = when {
                                            isFuture -> cs.surfaceContainer.copy(alpha = 0.45f)
                                            ratio <= 0f -> cs.surfaceContainer
                                            ratio < 0.35f -> accentColor.copy(alpha = 0.25f)
                                            ratio < 0.70f -> accentColor.copy(alpha = 0.55f)
                                            ratio < 0.99f -> accentColor.copy(alpha = 0.80f)
                                            else -> accentColor
                                        }
                                        val textColor = when {
                                            ratio >= 0.70f && !isFuture -> Color.White
                                            isFuture -> cs.onSurfaceVariant.copy(alpha = 0.45f)
                                            else -> cs.onSurface
                                        }

                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(cellColor)
                                                .border(
                                                    width = when {
                                                        isSelected -> 2.dp
                                                        isToday -> 1.2.dp
                                                        else -> 0.dp
                                                    },
                                                    color = when {
                                                        isSelected -> cs.onSurface
                                                        isToday -> accentColor
                                                        else -> Color.Transparent
                                                    },
                                                    shape = RoundedCornerShape(10.dp)
                                                )
                                                .clickable(enabled = !isFuture, role = Role.Button) {
                                                    selectedDate = dateStr
                                                }
                                                .testTag("calendar_day_$dateStr"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = dayNum.toString(),
                                                style = MaterialTheme.typography.labelMedium.tabular().copy(
                                                    fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = textColor
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Clear Heatmap Visual Legend
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Tap any day for details",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Less", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        listOf(0f, 0.28f, 0.58f, 0.82f, 1f).forEach { alpha ->
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(if (alpha == 0f) cs.surfaceContainer else accentColor.copy(alpha = alpha))
                            )
                        }
                        Text("More", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                    }
                }
            }
        }

        // 4. Interactive Selected-Day Breakdown Card
        item(key = "monthly_selected_day_details") {
            val selectedCal = remember(selectedDate) { StreakCalculator.parseDateToCalendar(selectedDate) }
            val formattedSelected = remember(selectedDate) {
                selectedCal?.let { SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(it.time) } ?: selectedDate
            }
            val dayDoneCount = habitsWithStats.count { selectedDate in it.completedDates }
            val dayPct = if (habitsWithStats.isNotEmpty()) (dayDoneCount * 100) / habitsWithStats.size else 0

            HabitCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("monthly_selected_day_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (selectedDate == todayDateString) "SELECTED DAY • TODAY" else "SELECTED DAY",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                        Text(
                            text = formattedSelected,
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.onSurface
                        )
                    }
                    MetricBadge(
                        label = "$dayDoneCount/${habitsWithStats.size} ($dayPct%)",
                        containerColor = if (dayPct == 100) domain.successContainer else cs.primaryContainer,
                        contentColor = if (dayPct == 100) domain.onSuccessContainer else cs.onPrimaryContainer
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.55f))
                Spacer(modifier = Modifier.height(8.dp))

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    habitsWithStats.forEach { item ->
                        val isDone = selectedDate in item.completedDates
                        val hAccent = rememberHarmonizedColor(Color(item.habit.colorArgb))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(MaterialTheme.shapes.small)
                                .clickable { onOpenHabitDetail(item.habit.id) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CompactIconBadge(
                                icon = habitIconForKey(item.habit.iconKey),
                                accentColor = hAccent,
                                size = 34.dp,
                                iconSize = 17.dp
                            )
                            Text(
                                text = item.habit.title,
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                onClick = { onToggleHabitDate(item.habit, selectedDate) },
                                shape = CircleShape,
                                color = if (isDone) domain.successContainer else cs.surfaceContainer,
                                border = BorderStroke(1.dp, if (isDone) domain.success.copy(alpha = 0.4f) else cs.outlineVariant),
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("day_detail_toggle_${item.habit.id}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isDone) Icons.Rounded.Check else Icons.Rounded.Close,
                                        contentDescription = if (isDone) "Completed on $formattedSelected" else "Missed on $formattedSelected",
                                        tint = if (isDone) domain.success else cs.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Four-Week Comparison Chart
        item(key = "monthly_weekly_comparison") {
            val maxWeekCount = (fourWeekWindows.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
            val thisWeekCount = fourWeekWindows.lastOrNull()?.second ?: 0
            val lastWeekCount = fourWeekWindows.getOrNull(2)?.second ?: 0
            val delta = thisWeekCount - lastWeekCount
            val deltaLabel = when {
                delta > 0 -> "+$delta vs last wk"
                delta < 0 -> "$delta vs last wk"
                else -> "Steady vs last wk"
            }

            HabitCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("monthly_weekly_comparison_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("4-WEEK TREND", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        Text("Weekly comparison", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                    }
                    MetricBadge(
                        label = deltaLabel,
                        containerColor = if (delta >= 0) domain.successContainer else cs.surfaceContainer,
                        contentColor = if (delta >= 0) domain.onSuccessContainer else cs.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    fourWeekWindows.forEachIndexed { idx, (label, count) ->
                        val isCurrent = idx == fourWeekWindows.lastIndex
                        val barRatio = (count.toFloat() / maxWeekCount).coerceIn(0f, 1f)
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = count.toString(),
                                style = MaterialTheme.typography.labelMedium.tabular(),
                                color = if (isCurrent) accentColor else cs.onSurfaceVariant
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(72.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(cs.surfaceContainer),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                if (count > 0) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height((72f * barRatio).dp.coerceAtLeast(8.dp))
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (isCurrent) accentColor else accentColor.copy(alpha = 0.45f))
                                    )
                                }
                            }
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isCurrent) cs.onSurface else cs.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // 6. Habit-by-Habit Breakdown (when viewing All Habits)
        if (selectedHabit == null && habitsWithStats.isNotEmpty()) {
            item(key = "monthly_habit_breakdown") {
                val breakdownRows = remember(habitsWithStats, displayedYear, displayedMonth, todayDateString, monthPrefix) {
                    habitsWithStats.map { item ->
                        val pct = StreakCalculator.monthCompletionPercentage(
                            completedDates = item.completedDates,
                            year = displayedYear,
                            month1Based = displayedMonth,
                            frequencyPerWeek = item.habit.frequencyPerWeek,
                            referenceDate = todayDateString
                        )
                        val count = item.completedDates.count { it.startsWith(monthPrefix) }
                        Triple(item, pct, count)
                    }.sortedByDescending { it.second }
                }

                HabitCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("monthly_habit_breakdown_card")
                ) {
                    Text("HABIT BREAKDOWN", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                    Text(
                        text = "$monthLabel by habit",
                        style = MaterialTheme.typography.titleMedium,
                        color = cs.onSurface
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        breakdownRows.forEach { (item, pct, count) ->
                            val hAccent = rememberHarmonizedColor(Color(item.habit.colorArgb))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable { onOpenHabitDetail(item.habit.id) }
                                    .padding(vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CompactIconBadge(
                                        icon = habitIconForKey(item.habit.iconKey),
                                        accentColor = hAccent,
                                        size = 32.dp,
                                        iconSize = 16.dp
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.habit.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = cs.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "$count check-ins • ${item.streak.currentStreak}d streak",
                                            style = MaterialTheme.typography.bodySmall.tabular(),
                                            color = cs.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "$pct%",
                                        style = MaterialTheme.typography.titleSmall.tabular(),
                                        color = hAccent
                                    )
                                }
                                RefinedLinearProgress(
                                    progress = pct / 100f,
                                    height = 5.dp,
                                    fillColor = hAccent
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
