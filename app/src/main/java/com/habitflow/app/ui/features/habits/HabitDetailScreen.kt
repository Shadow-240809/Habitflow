package com.habitflow.app.ui.features.habits

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BeachAccess
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.habitflow.app.data.HabitTimeFormatter
import com.habitflow.app.data.StreakCalculator
import com.habitflow.app.data.db.HabitEntity
import com.habitflow.app.data.db.HabitKind
import com.habitflow.app.data.db.HabitNoteEntity
import com.habitflow.app.ui.HabitWithStats
import com.habitflow.app.ui.components.CompactIconBadge
import com.habitflow.app.ui.components.EditorialScreenHeader
import com.habitflow.app.ui.components.HabitGlyphBadge
import com.habitflow.app.ui.components.HabitIconCatalog
import com.habitflow.app.ui.components.HabitMetricsExtraRow
import com.habitflow.app.ui.components.HabitStrengthMeter
import com.habitflow.app.ui.components.MetricBadge
import com.habitflow.app.ui.components.RefinedLinearProgress
import com.habitflow.app.ui.components.ShareProgressExporter
import com.habitflow.app.ui.components.SpatialRadialProgressRing
import com.habitflow.app.ui.components.habitIconForKey
import com.habitflow.app.ui.glass.HabitCard
import com.habitflow.app.ui.glass.HabitFlowGlassIconButton
import com.habitflow.app.ui.glass.HabitFlowGlassToolbar
import com.habitflow.app.ui.glass.habitFlowGlassContainer
import com.habitflow.app.ui.glass.habitFlowScrollEdgeEffect
import com.habitflow.app.ui.theme.HabitCategory
import com.habitflow.app.ui.theme.LocalDomainColors
import com.habitflow.app.ui.theme.LocalHabitMotion
import com.habitflow.app.ui.theme.LocalHabitSpacing
import com.habitflow.app.ui.theme.rememberHarmonizedColor
import com.habitflow.app.ui.theme.tabular
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun HabitDetailScreen(
    habitWithStats: HabitWithStats?,
    todayDateString: String,
    onToggleToday: () -> Unit,
    onToggleDate: (String) -> Unit,
    onSaveHabit: (HabitEntity) -> Unit,
    onDeleteHabit: (HabitEntity) -> Unit,
    onPermissionDenied: () -> Unit,
    onBack: () -> Unit,
    weekStartDay: Int = 1,
    habitNotes: List<HabitNoteEntity> = emptyList(),
    onAdjustAmount: (Double) -> Unit = {},
    onToggleSubstep: (String) -> Unit = {},
    onToggleVacation: () -> Unit = {},
    onToggleArchive: () -> Unit = {},
    onSaveNote: (String, String) -> Unit = { _, _ -> },
    onDeleteNote: (HabitNoteEntity) -> Unit = {}
) {
    val cs = MaterialTheme.colorScheme
    val domain = LocalDomainColors.current
    val spacing = LocalHabitSpacing.current
    val motion = LocalHabitMotion.current
    val context = LocalContext.current

    if (habitWithStats == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Habit not found", style = MaterialTheme.typography.titleLarge, color = cs.onSurface)
                FilledTonalButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Go Back")
                }
            }
        }
        return
    }

    val habit = habitWithStats.habit
    val accent = rememberHarmonizedColor(Color(habit.colorArgb))
    val category = HabitCategory.forIconKey(habit.iconKey)

    val todayCal = remember(todayDateString) {
        StreakCalculator.parseDateToCalendar(todayDateString) ?: Calendar.getInstance()
    }
    var displayedYear by rememberSaveable { mutableIntStateOf(todayCal.get(Calendar.YEAR)) }
    var displayedMonth by rememberSaveable { mutableIntStateOf(todayCal.get(Calendar.MONTH) + 1) }
    var showEditSheet by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showAddNoteDialog by remember { mutableStateOf(false) }

    val monthPct = remember(habitWithStats.completedDates, displayedYear, displayedMonth, habit.frequencyPerWeek, todayDateString) {
        StreakCalculator.monthCompletionPercentage(
            completedDates = habitWithStats.completedDates,
            year = displayedYear,
            month1Based = displayedMonth,
            frequencyPerWeek = habit.frequencyPerWeek,
            referenceDate = todayDateString
        )
    }

    val monthLabel = remember(displayedYear, displayedMonth) {
        val cal = Calendar.getInstance().apply {
            clear()
            set(displayedYear, displayedMonth - 1, 1, 12, 0, 0)
        }
        SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onSaveHabit(habit.copy(reminderEnabled = true, reminderTime = habit.reminderTime.ifBlank { "08:00" }))
        } else {
            onPermissionDenied()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .testTag("habit_detail_screen"),
            contentPadding = PaddingValues(
                start = spacing.screenHorizontal,
                end = spacing.screenHorizontal,
                top = 8.dp,
                bottom = 32.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top App Bar
            item(key = "detail_top_bar") {
                EditorialScreenHeader(
                    eyebrow = HabitIconCatalog.categoryLabelFor(habit.iconKey),
                    title = habit.title,
                    leading = {
                        HabitFlowGlassIconButton(
                            onClick = onBack,
                            tintColor = cs.surfaceContainer,
                            contentColor = cs.onSurface,
                            modifier = Modifier.testTag("habit_detail_back")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                    },
                    trailing = {
                        HabitFlowGlassToolbar(
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
                        ) {
                            HabitFlowGlassIconButton(
                                onClick = { ShareProgressExporter.shareHabitCard(context, habitWithStats, todayDateString) },
                                tintColor = cs.surfaceContainer,
                                contentColor = cs.primary,
                                useGlassShader = false
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = "Share progress card")
                            }
                            HabitFlowGlassIconButton(
                                onClick = { showEditSheet = true },
                                tintColor = cs.surfaceContainer,
                                contentColor = cs.onSurface,
                                useGlassShader = false,
                                modifier = Modifier.testTag("habit_detail_edit")
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit habit")
                            }
                            HabitFlowGlassIconButton(
                                onClick = { showDeleteConfirm = true },
                                tintColor = cs.surfaceContainer,
                                contentColor = cs.error,
                                useGlassShader = false,
                                modifier = Modifier.testTag("habit_detail_delete")
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete habit", tint = cs.error)
                            }
                        }
                    }
                )
            }

            // Spatial Glass Hero Header Card
            item(key = "detail_hero") {
                HabitCard(
                    modifier = Modifier.fillMaxWidth(),
                    useGlassWhenEnabled = true,
                    elevated = true
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        HabitGlyphBadge(
                            iconKey = habit.iconKey,
                            accentColor = accent,
                            size = 54.dp,
                            iconSize = 26.dp
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            val is24Hour = remember(context) { android.text.format.DateFormat.is24HourFormat(context) }
                            Text(
                                text = if (habit.frequencyPerWeek >= 7) "Daily habit" else "${habit.frequencyPerWeek} times per week",
                                style = MaterialTheme.typography.titleSmall,
                                color = cs.onSurface
                            )
                            val plannedLabel = if (habit.plannedMinute >= 0) {
                                HabitTimeFormatter.formatTimeRange(habit.plannedMinute, habit.durationMinutes, is24Hour)
                            } else "This month"
                            Text(plannedLabel, style = MaterialTheme.typography.bodySmall.tabular(), color = cs.onSurfaceVariant)
                        }
                        SpatialRadialProgressRing(
                            progress = monthPct / 100f,
                            size = 54.dp,
                            strokeWidth = 5.5.dp,
                            fillColor = accent,
                            trackColor = cs.surfaceContainerHighest.copy(alpha = 0.7f)
                        ) {
                            Text(
                                text = "$monthPct%",
                                style = MaterialTheme.typography.labelSmall.tabular().copy(fontWeight = FontWeight.Bold),
                                color = cs.onSurface
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Button(
                        onClick = onToggleToday,
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = when {
                                habit.parsedKind == HabitKind.AVOID && habitWithStats.detailed.isRelapseToday -> cs.error
                                habitWithStats.isDoneToday -> domain.success
                                else -> accent
                            },
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("habit_detail_toggle_today")
                    ) {
                        val buttonText = when (habit.parsedKind) {
                            HabitKind.AVOID -> if (habitWithStats.detailed.isRelapseToday) "Undo Today's Relapse" else "Log Relapse"
                            HabitKind.QUANTITATIVE -> if (habitWithStats.isDoneToday) "Goal Reached Today (+More)" else "Add +${habit.incrementAmount.let { if (it % 1.0 == 0.0) it.toInt() else it }} ${habit.unitLabel}".trim()
                            HabitKind.POSITIVE -> if (habitWithStats.isDoneToday) "Completed Today" else "Mark Complete for Today"
                        }
                        if (habitWithStats.isDoneToday && habit.parsedKind != HabitKind.AVOID) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(8.dp))
                        }
                        Text(buttonText, style = MaterialTheme.typography.titleSmall)
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HabitMetricsExtraRow(
                        item = habitWithStats,
                        dateString = todayDateString,
                        accentColor = accent,
                        onAdjustAmount = onAdjustAmount,
                        onToggleSubstep = onToggleSubstep
                    )
                }
            }

            // Key Metrics Row + Habit Strength Meter
            item(key = "detail_metrics") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DetailMetricCard(
                            label = "CURRENT",
                            value = "${habitWithStats.streak.currentStreak}${habitWithStats.streak.unitLabel}",
                            accent = domain.streakFire,
                            icon = Icons.Rounded.LocalFireDepartment,
                            modifier = Modifier.weight(1f)
                        )
                        DetailMetricCard(
                            label = "BEST",
                            value = "${habitWithStats.streak.bestStreak}${habitWithStats.streak.unitLabel}",
                            accent = cs.primary,
                            icon = Icons.Rounded.EmojiEvents,
                            modifier = Modifier.weight(1f)
                        )
                        DetailMetricCard(
                            label = "STRENGTH",
                            value = "${habitWithStats.detailed.strengthPct}%",
                            accent = domain.success,
                            icon = Icons.Rounded.Bolt,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DetailMetricCard(
                            label = if (habit.parsedKind == HabitKind.AVOID) "CLEAN DAYS" else "TOTAL DONE",
                            value = "${habitWithStats.detailed.totalCompletions}",
                            accent = accent,
                            icon = Icons.Rounded.CheckCircle,
                            modifier = Modifier.weight(1f)
                        )
                        DetailMetricCard(
                            label = "THIS MONTH",
                            value = "${habitWithStats.detailed.thisMonthCount}d",
                            accent = cs.secondary,
                            icon = Icons.Rounded.CalendarMonth,
                            modifier = Modifier.weight(1f)
                        )
                        DetailMetricCard(
                            label = if (habit.parsedKind == HabitKind.AVOID && habit.dailyCost > 0) "SAVED" else "2ND CHANCES",
                            value = if (habit.parsedKind == HabitKind.AVOID && habit.dailyCost > 0) {
                                String.format(Locale.US, "%.0f", habitWithStats.detailed.moneySaved)
                            } else {
                                "${habitWithStats.detailed.secondChancesLeft}"
                            },
                            accent = cs.tertiary,
                            icon = Icons.Rounded.AutoAwesome,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    HabitCard(modifier = Modifier.fillMaxWidth(), useGlassWhenEnabled = true) {
                        HabitStrengthMeter(
                            strengthPct = habitWithStats.detailed.strengthPct,
                            accentColor = accent
                        )
                    }
                }
            }

            // Weekly Completion Strip (last 7 days via existing StreakCalculator)
            item(key = "detail_weekly") {
                val last7 = remember(todayDateString) { StreakCalculator.lastSevenDays(todayDateString) }
                val weekTarget = habitWithStats.streak.weeklyTarget.coerceAtLeast(1)
                val weekDone = habitWithStats.streak.thisWeekCount
                val weekRatio = (weekDone.toFloat() / weekTarget).coerceIn(0f, 1f)

                HabitCard(modifier = Modifier.fillMaxWidth(), useGlassWhenEnabled = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("WEEKLY COMPLETION", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                            Text(
                                text = "$weekDone of $weekTarget target this week",
                                style = MaterialTheme.typography.titleSmall.tabular(),
                                color = cs.onSurface
                            )
                        }
                        MetricBadge(
                            label = "${(weekRatio * 100).toInt()}%",
                            containerColor = accent.copy(alpha = 0.14f),
                            contentColor = accent
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    RefinedLinearProgress(progress = weekRatio, height = 6.dp, fillColor = accent)
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        last7.forEach { (dateStr, dayLabel) ->
                            val done = dateStr in habitWithStats.completedDates
                            val isToday = dateStr == todayDateString
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(if (done) accent else cs.surfaceContainer)
                                        .border(
                                            width = if (isToday && !done) 1.5.dp else 0.dp,
                                            color = if (isToday && !done) accent else Color.Transparent,
                                            shape = CircleShape
                                        )
                                        .clickable(role = Role.Checkbox) { onToggleDate(dateStr) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (done) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Completed on $dayLabel",
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = dayLabel.take(3),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isToday) accent else cs.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Interactive Monthly Completion History
            item(key = "detail_calendar") {
                HabitCard(modifier = Modifier.fillMaxWidth(), useGlassWhenEnabled = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("MONTHLY HEATMAP", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                            Text(monthLabel, style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.habitFlowGlassContainer(spacing = 6.dp)
                        ) {
                            MetricBadge(label = "$monthPct%", containerColor = accent.copy(alpha = 0.14f), contentColor = accent)
                            HabitFlowGlassIconButton(
                                onClick = {
                                    if (displayedMonth == 1) {
                                        displayedMonth = 12
                                        displayedYear--
                                    } else displayedMonth--
                                },
                                tintColor = cs.surfaceContainer,
                                contentColor = cs.onSurface
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month")
                            }
                            HabitFlowGlassIconButton(
                                onClick = {
                                    if (displayedMonth == 12) {
                                        displayedMonth = 1
                                        displayedYear++
                                    } else displayedMonth++
                                },
                                tintColor = cs.surfaceContainer,
                                contentColor = cs.onSurface
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    RefinedLinearProgress(progress = monthPct / 100f, height = 6.dp, fillColor = accent)
                    Spacer(modifier = Modifier.height(14.dp))

                    val (daysInMonth, mondayOffset) = remember(displayedYear, displayedMonth, weekStartDay) {
                        StreakCalculator.monthLayout(displayedYear, displayedMonth, weekStartDay)
                    }
                    val totalCells = mondayOffset + daysInMonth
                    val rows = (totalCells + 6) / 7

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (r in 0 until rows) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                for (c in 0 until 7) {
                                    val dayNum = r * 7 + c - mondayOffset + 1
                                    if (dayNum < 1 || dayNum > daysInMonth) {
                                        Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                                    } else {
                                        val dateStr = StreakCalculator.formatDate(displayedYear, displayedMonth, dayNum)
                                        val done = dateStr in habitWithStats.completedDates
                                        val isToday = dateStr == todayDateString
                                        val isFuture = dateStr > todayDateString
                                        val cellBg by animateColorAsState(
                                            targetValue = when {
                                                done -> accent
                                                isFuture -> cs.surfaceContainer.copy(alpha = 0.45f)
                                                else -> cs.surfaceContainer
                                            },
                                            animationSpec = motion.fastEffectsSpec(),
                                            label = "detail_cal_$dateStr"
                                        )

                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(cellBg)
                                                .border(
                                                    width = when {
                                                        isToday -> 1.6.dp
                                                        done -> 0.85.dp
                                                        else -> 0.dp
                                                    },
                                                    color = when {
                                                        isToday -> cs.onSurface
                                                        done -> Color.White.copy(alpha = 0.34f)
                                                        else -> Color.Transparent
                                                    },
                                                    shape = RoundedCornerShape(10.dp)
                                                )
                                                .clickable(enabled = !isFuture, role = Role.Checkbox) {
                                                    onToggleDate(dateStr)
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = dayNum.toString(),
                                                style = MaterialTheme.typography.labelMedium.tabular().copy(
                                                    fontWeight = if (isToday || done) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = when {
                                                    done -> Color.White
                                                    isFuture -> cs.onSurfaceVariant.copy(alpha = 0.4f)
                                                    isToday -> accent
                                                    else -> cs.onSurface
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Tap any past or present date to log or unlog this habit.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }

            // Schedule & Reminder Controls
            item(key = "detail_schedule") {
                HabitCard(modifier = Modifier.fillMaxWidth(), useGlassWhenEnabled = true) {
                    Text("SCHEDULE & REMINDER", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                            Column {
                                val is24Hour = remember(context) { android.text.format.DateFormat.is24HourFormat(context) }
                                Text("Habit Reminder", style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                                Text(
                                    text = if (habit.reminderEnabled && habit.reminderTime.isNotBlank()) {
                                        val timeTxt = HabitTimeFormatter.formatClockDisplay(habit.reminderTime, is24Hour)
                                        val everyTxt = if (habit.repeatEveryMinutes > 0) {
                                            " • every ${HabitTimeFormatter.formatDuration(habit.repeatEveryMinutes)}"
                                        } else ""
                                        "$timeTxt$everyTxt • ${habit.snoozeMinutes}m snooze"
                                    } else {
                                        "Reminders off"
                                    },
                                    style = MaterialTheme.typography.bodySmall.tabular(),
                                    color = cs.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = habit.reminderEnabled,
                            onCheckedChange = { enable ->
                                if (!enable) {
                                    onSaveHabit(habit.copy(reminderEnabled = false))
                                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                ) {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onSaveHabit(habit.copy(reminderEnabled = true, reminderTime = habit.reminderTime.ifBlank { "08:00" }))
                                }
                            }
                        )
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = cs.outlineVariant.copy(alpha = 0.5f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.BeachAccess, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                            Column {
                                Text("Vacation Pause", style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                                Text("Protect streak while away or resting", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                            }
                        }
                        Switch(checked = habit.isOnVacation, onCheckedChange = { onToggleVacation() })
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = cs.outlineVariant.copy(alpha = 0.5f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "This week: ${habitWithStats.streak.thisWeekCount} of ${habitWithStats.streak.weeklyTarget}",
                            style = MaterialTheme.typography.bodyMedium.tabular(),
                            color = cs.onSurface
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick = onToggleArchive, modifier = Modifier.heightIn(min = 48.dp)) {
                                Icon(
                                    if (habit.isArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.size(4.dp))
                                Text(if (habit.isArchived) "Unarchive" else "Archive")
                            }
                            TextButton(onClick = { showEditSheet = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text("Edit")
                            }
                        }
                    }
                }
            }

            // Day Notes & Journal
            item(key = "detail_notes") {
                val myNotes = habitNotes.filter { it.habitId == habit.id }
                HabitCard(modifier = Modifier.fillMaxWidth(), useGlassWhenEnabled = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("DAY NOTES (${myNotes.size})", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        TextButton(onClick = { showAddNoteDialog = true }) {
                            Text("+ Add Note")
                        }
                    }
                    if (myNotes.isEmpty()) {
                        Text(
                            text = "Capture reflections, triggers, or highlights for any check-in day.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            myNotes.take(15).forEach { note ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(note.dateString, style = MaterialTheme.typography.labelSmall.tabular(), color = accent)
                                        Text(note.text, style = MaterialTheme.typography.bodySmall, color = cs.onSurface)
                                    }
                                    IconButton(onClick = { onDeleteNote(note) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete note", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddNoteDialog) {
        var noteDraft by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddNoteDialog = false },
            title = { Text("Note for $todayDateString") },
            text = {
                OutlinedTextField(
                    value = noteDraft,
                    onValueChange = { noteDraft = it.take(300) },
                    label = { Text("Reflection or trigger") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveNote(todayDateString, noteDraft)
                        showAddNoteDialog = false
                    },
                    enabled = noteDraft.trim().isNotEmpty()
                ) {
                    Text("Save Note")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddNoteDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showEditSheet) {
        HabitEditorSheet(
            initialHabit = habit,
            nextSortOrder = habit.sortOrder,
            onDismiss = { showEditSheet = false },
            onSave = { updated ->
                onSaveHabit(updated)
                showEditSheet = false
            },
            onDelete = {
                showEditSheet = false
                showDeleteConfirm = true
            },
            onPermissionDenied = onPermissionDenied
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete \"${habit.title}\"?") },
            text = { Text("This removes the habit and its check-in history. You can still Undo right after deletion.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteHabit(habit)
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

@Composable
private fun DetailMetricCard(
    label: String,
    value: String,
    accent: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    HabitCard(
        modifier = modifier,
        useGlassWhenEnabled = true
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent.copy(alpha = 0.85f),
                modifier = Modifier.size(14.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall.tabular().copy(fontWeight = FontWeight.Bold),
            color = accent
        )
    }
}
