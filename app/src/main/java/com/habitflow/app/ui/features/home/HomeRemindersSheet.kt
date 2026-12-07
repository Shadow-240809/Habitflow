@file:OptIn(ExperimentalMaterial3Api::class)
package com.habitflow.app.ui.features.home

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
import com.habitflow.app.Routes
import com.habitflow.app.data.StreakCalculator
import com.habitflow.app.data.db.CompletionEntity
import com.habitflow.app.data.db.HabitEntity
import com.habitflow.app.data.db.RoutineItemEntity
import com.habitflow.app.data.db.TaskEntity
import com.habitflow.app.data.db.WaterLogEntity
import com.habitflow.app.ui.HabitWithStats
import com.habitflow.app.ui.components.CollapsibleInsightCard
import com.habitflow.app.ui.components.CompactIconBadge
import com.habitflow.app.ui.components.EditorialScreenHeader
import com.habitflow.app.ui.components.EmptyStateArtType
import com.habitflow.app.ui.components.GeometricEmptyState
import com.habitflow.app.ui.components.HeroHabitCheckButton
import com.habitflow.app.ui.components.MetricBadge
import com.habitflow.app.ui.components.OdometerCounter
import com.habitflow.app.ui.components.RefinedLinearProgress
import com.habitflow.app.ui.components.SectionLabel
import com.habitflow.app.ui.components.SegmentedProgressStrip
import com.habitflow.app.ui.components.SpatialBentoTile
import com.habitflow.app.ui.components.SpatialRadialProgressRing
import com.habitflow.app.ui.components.habitIconForKey
import com.habitflow.app.ui.glass.HabitCard
import com.habitflow.app.ui.glass.HabitFlowGlassBottomSheet
import com.habitflow.app.ui.glass.HabitFlowGlassButton
import com.habitflow.app.ui.glass.HabitFlowGlassIconButton
import com.habitflow.app.ui.glass.habitFlowGlassContainer
import com.habitflow.app.ui.glass.habitFlowScrollEdgeEffect
import com.habitflow.app.ui.theme.HabitCategory
import com.habitflow.app.ui.theme.LocalDomainColors
import com.habitflow.app.ui.theme.LocalHabitSpacing
import com.habitflow.app.ui.theme.rememberHarmonizedColor
import com.habitflow.app.ui.theme.tabular
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
internal fun HomeRemindersSheet(
    habitsWithStats: List<HabitWithStats>,
    routineItems: List<RoutineItemEntity>,
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val activeHabitReminders = habitsWithStats.filter { it.habit.reminderEnabled && it.habit.reminderTime.isNotBlank() }
    val activeRoutineReminders = routineItems.filter { it.reminderEnabled }

    HabitFlowGlassBottomSheet(
        onDismissRequest = onDismiss,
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
                onClick = onOpenSettings,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text("Notification Settings")
            }
        }
    }
}
