package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.example.data.StreakCalculator
import com.example.data.db.HabitEntity
import com.example.ui.HabitWithStats
import com.example.ui.components.CompactIconBadge
import com.example.ui.components.MetricBadge
import com.example.ui.components.RefinedLinearProgress
import com.example.ui.components.SpatialRadialProgressRing
import com.example.ui.components.habitIconForKey
import com.example.ui.glass.HabitCard
import com.example.ui.glass.HabitFlowGlassIconButton
import com.example.ui.glass.HabitFlowGlassToolbar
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
fun HabitDetailScreen(
    habitWithStats: HabitWithStats?,
    todayDateString: String,
    onToggleToday: () -> Unit,
    onToggleDate: (String) -> Unit,
    onSaveHabit: (HabitEntity) -> Unit,
    onDeleteHabit: (HabitEntity) -> Unit,
    onPermissionDenied: () -> Unit,
    onBack: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val domain = LocalDomainColors.current
    val spacing = LocalHabitSpacing.current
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    HabitFlowGlassIconButton(
                        onClick = onBack,
                        tintColor = cs.surfaceContainer,
                        contentColor = cs.onSurface,
                        modifier = Modifier.testTag("habit_detail_back")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    HabitFlowGlassToolbar(
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
                    ) {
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
            }

            // Spatial Glass Hero Header Card
            item(key = "detail_hero") {
                HabitCard(
                    modifier = Modifier.fillMaxWidth(),
                    useGlassWhenEnabled = true
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        CompactIconBadge(
                            icon = habitIconForKey(habit.iconKey),
                            accentColor = accent,
                            size = 54.dp,
                            iconSize = 26.dp
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = category.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = accent
                            )
                            Text(
                                text = habit.title,
                                style = MaterialTheme.typography.headlineSmall,
                                color = cs.onSurface
                            )
                            Text(
                                text = if (habit.frequencyPerWeek >= 7) "Daily habit" else "${habit.frequencyPerWeek} times per week",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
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
                            containerColor = if (habitWithStats.isDoneToday) domain.success else accent,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("habit_detail_toggle_today")
                    ) {
                        if (habitWithStats.isDoneToday) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(8.dp))
                            Text("Completed Today", style = MaterialTheme.typography.titleSmall)
                        } else {
                            Text("Mark Complete for Today", style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            }

            // Key Metrics Row
            item(key = "detail_metrics") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DetailMetricCard(
                        label = "CURRENT",
                        value = "${habitWithStats.streak.currentStreak}${habitWithStats.streak.unitLabel}",
                        accent = domain.streakFire,
                        modifier = Modifier.weight(1f)
                    )
                    DetailMetricCard(
                        label = "BEST",
                        value = "${habitWithStats.streak.bestStreak}${habitWithStats.streak.unitLabel}",
                        accent = cs.primary,
                        modifier = Modifier.weight(1f)
                    )
                    DetailMetricCard(
                        label = "TOTAL",
                        value = "${habitWithStats.completedDates.size}",
                        accent = domain.success,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Weekly Completion Strip (last 7 days via existing StreakCalculator)
            item(key = "detail_weekly") {
                val last7 = remember(todayDateString) { StreakCalculator.lastSevenDays(todayDateString) }
                val weekTarget = habitWithStats.streak.weeklyTarget.coerceAtLeast(1)
                val weekDone = habitWithStats.streak.thisWeekCount
                val weekRatio = (weekDone.toFloat() / weekTarget).coerceIn(0f, 1f)

                HabitCard(modifier = Modifier.fillMaxWidth()) {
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
                HabitCard(modifier = Modifier.fillMaxWidth()) {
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

                    val (daysInMonth, mondayOffset) = remember(displayedYear, displayedMonth) {
                        StreakCalculator.monthLayout(displayedYear, displayedMonth)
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

                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(
                                                    when {
                                                        done -> accent
                                                        isFuture -> cs.surfaceContainer.copy(alpha = 0.45f)
                                                        else -> cs.surfaceContainer
                                                    }
                                                )
                                                .border(
                                                    width = if (isToday) 1.5.dp else 0.dp,
                                                    color = if (isToday) cs.onSurface else Color.Transparent,
                                                    shape = RoundedCornerShape(10.dp)
                                                )
                                                .clickable(enabled = !isFuture, role = Role.Checkbox) {
                                                    onToggleDate(dateStr)
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = dayNum.toString(),
                                                style = MaterialTheme.typography.labelMedium.tabular(),
                                                color = when {
                                                    done -> Color.White
                                                    isFuture -> cs.onSurfaceVariant.copy(alpha = 0.4f)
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
                HabitCard(modifier = Modifier.fillMaxWidth()) {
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
                                Text("Habit Reminder", style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                                Text(
                                    text = if (habit.reminderEnabled && habit.reminderTime.isNotBlank()) {
                                        "Scheduled daily at ${habit.reminderTime}"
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
                        Text(
                            text = "This week: ${habitWithStats.streak.thisWeekCount} of ${habitWithStats.streak.weeklyTarget}",
                            style = MaterialTheme.typography.bodyMedium.tabular(),
                            color = cs.onSurface
                        )
                        TextButton(onClick = { showEditSheet = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Edit Schedule")
                        }
                    }
                }
            }
        }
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
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    HabitCard(
        modifier = modifier,
        useGlassWhenEnabled = true
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall.tabular().copy(fontWeight = FontWeight.Bold),
            color = accent
        )
    }
}
