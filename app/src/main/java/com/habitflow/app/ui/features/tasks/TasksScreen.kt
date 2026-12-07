@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.habitflow.app.ui.features.tasks

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habitflow.app.data.HabitTimeFormatter
import com.habitflow.app.data.SmartTitleParser
import com.habitflow.app.data.StreakCalculator
import com.habitflow.app.data.db.TaskEntity
import com.habitflow.app.ui.components.CompactSearchPill
import com.habitflow.app.ui.components.EditorialScreenHeader
import com.habitflow.app.ui.components.EmptyStateArtType
import com.habitflow.app.ui.components.ExpressiveWavyLinearProgressIndicator
import com.habitflow.app.ui.components.GeometricEmptyState
import com.habitflow.app.ui.components.HabitFlowOptionStrip
import com.habitflow.app.ui.components.HabitGlyphBadge
import com.habitflow.app.ui.components.MetricBadge
import com.habitflow.app.ui.components.OptionStripItem
import com.habitflow.app.ui.components.SpatialRadialProgressRing
import com.habitflow.app.ui.glass.HabitCard
import com.habitflow.app.ui.glass.HabitFlowGlassButton
import com.habitflow.app.ui.glass.HabitFlowGlassChip
import com.habitflow.app.ui.glass.HabitFlowGlassIconButton
import com.habitflow.app.ui.glass.HabitFlowGlassToolbar
import com.habitflow.app.ui.glass.habitFlowGlassContainer
import com.habitflow.app.ui.glass.habitFlowScrollEdgeEffect
import com.habitflow.app.ui.glass.habitFrostedSurface
import com.habitflow.app.ui.glass.rememberHabitPressScale
import com.habitflow.app.ui.theme.LocalDomainColors
import com.habitflow.app.ui.theme.LocalHabitMotion
import com.habitflow.app.ui.theme.LocalHabitSpacing
import com.habitflow.app.ui.theme.tabular
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val TASK_TABS = listOf("Today", "Upcoming", "Completed", "All")
internal val TASK_CATEGORIES = listOf("Personal", "Work", "Wellness", "Errands")

/**
 * Encodes an optional task category cleanly inside the existing Room v30 `notes` field
 * without altering the database schema.
 */
internal object TaskCategoryCodec {
    private val prefixRegex = Regex("^\\[([A-Za-z ]+)]\\s*")

    fun extractCategory(notes: String): String? =
        prefixRegex.find(notes)?.groupValues?.getOrNull(1)?.trim()

    fun extractPlainNotes(notes: String): String =
        notes.replaceFirst(prefixRegex, "").trim()

    fun encode(category: String?, plainNotes: String): String {
        val clean = plainNotes.trim()
        return if (category.isNullOrBlank()) clean else "[$category] $clean".trim()
    }
}

@Composable
fun TasksScreen(
    tasks: List<TaskEntity>,
    todayDateString: String,
    onToggleTask: (TaskEntity) -> Unit,
    onSaveTask: (TaskEntity) -> Unit,
    onDeleteTask: (TaskEntity) -> Unit,
    onReorderTasks: (List<TaskEntity>) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val domain = LocalDomainColors.current
    val spacing = LocalHabitSpacing.current
    val motion = LocalHabitMotion.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    var selectedTab by rememberSaveable { mutableStateOf("Today") }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var priorityFilter by rememberSaveable { mutableStateOf("All") }
    var categoryFilter by rememberSaveable { mutableStateOf("All") }
    var sortOption by rememberSaveable { mutableStateOf("Manual") }
    var filtersExpanded by rememberSaveable { mutableStateOf(false) }
    var reorderMode by rememberSaveable { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TaskEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var pendingDeleteTask by remember { mutableStateOf<TaskEntity?>(null) }

    val openCount = remember(tasks) { tasks.count { !it.isCompleted } }
    val activeExtraFilterCount = listOf(
        priorityFilter != "All",
        categoryFilter != "All",
        sortOption != "Manual"
    ).count { it }

    val filteredTasks = remember(tasks, selectedTab, searchQuery, priorityFilter, categoryFilter, sortOption, todayDateString) {
        val q = searchQuery.trim().lowercase()
        val endOfToday = StreakCalculator.todayEndOfDayMillis()
        val base = tasks.filter { task ->
            val tabMatches = when (selectedTab) {
                "Today" -> !task.isCompleted && (task.dueDateMillis == 0L || StreakCalculator.isSameLocalDay(task.dueDateMillis, todayDateString) || task.dueDateMillis < endOfToday)
                "Upcoming" -> !task.isCompleted && task.dueDateMillis > endOfToday && !StreakCalculator.isSameLocalDay(task.dueDateMillis, todayDateString)
                "Completed" -> task.isCompleted
                else -> true
            }
            val priorityMatches = priorityFilter == "All" || task.priority.equals(priorityFilter, ignoreCase = true)
            val taskCategory = TaskCategoryCodec.extractCategory(task.notes) ?: "Personal"
            val categoryMatches = categoryFilter == "All" || taskCategory.equals(categoryFilter, ignoreCase = true)
            val searchMatches = q.isEmpty() ||
                task.title.lowercase().contains(q) ||
                task.notes.lowercase().contains(q)
            tabMatches && priorityMatches && categoryMatches && searchMatches
        }
        when (sortOption) {
            "Due Date" -> base.sortedWith(
                compareBy<TaskEntity> { if (it.dueDateMillis <= 0L) Long.MAX_VALUE else it.dueDateMillis }
                    .thenBy { it.sortOrder }
            )
            "Priority" -> base.sortedWith(
                compareBy<TaskEntity> {
                    when (it.priority.lowercase()) {
                        "high" -> 0
                        "medium" -> 1
                        else -> 2
                    }
                }.thenBy { it.sortOrder }
            )
            else -> base
        }
    }

    fun moveTask(fromIndex: Int, toIndex: Int) {
        if (fromIndex == toIndex || fromIndex !in filteredTasks.indices || toIndex !in filteredTasks.indices) return
        val fullMutable = tasks.toMutableList()
        val moving = filteredTasks[fromIndex]
        val target = filteredTasks[toIndex]
        val fullFrom = fullMutable.indexOfFirst { it.id == moving.id }
        val fullTo = fullMutable.indexOfFirst { it.id == target.id }
        if (fullFrom >= 0 && fullTo >= 0) {
            fullMutable.removeAt(fullFrom)
            fullMutable.add(fullTo, moving)
            onReorderTasks(fullMutable)
        }
    }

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
                .testTag("tasks_screen_list"),
            contentPadding = PaddingValues(
                top = 12.dp,
                bottom = spacing.bottomNavClearance
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Editorial Header
            item(key = "tasks_header") {
                EditorialScreenHeader(
                    eyebrow = "$openCount open • ${tasks.size - openCount} completed",
                    title = "Tasks",
                    modifier = Modifier.padding(horizontal = spacing.screenHorizontal),
                    trailing = {
                        Row(
                            modifier = Modifier.habitFlowGlassContainer(spacing = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HabitFlowGlassIconButton(
                                onClick = {
                                    reorderMode = !reorderMode
                                    if (reorderMode) sortOption = "Manual"
                                },
                                tintColor = if (reorderMode) cs.primaryContainer else cs.surfaceContainer,
                                contentColor = if (reorderMode) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                modifier = Modifier.testTag("tasks_reorder_toggle")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapVert,
                                    contentDescription = if (reorderMode) "Exit reorder mode" else "Reorder tasks"
                                )
                            }
                            HabitFlowGlassButton(
                                onClick = {
                                    editingTask = null
                                    showEditor = true
                                },
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("tasks_add_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.size(4.dp))
                                Text("Add", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                )
            }

            // Focus Queue Hero Card (only when tasks exist)
            if (tasks.isNotEmpty()) {
                item(key = "tasks_summary_hero") {
                    val completedCount = tasks.size - openCount
                    val highOpenCount = tasks.count { !it.isCompleted && it.priority.equals("High", ignoreCase = true) }
                    val ratio = completedCount.toFloat() / tasks.size.coerceAtLeast(1)
                    val accent = if (openCount == 0) domain.success else cs.primary
                    HabitCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spacing.screenHorizontal),
                        containerColor = cs.primaryContainer.copy(alpha = 0.42f),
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
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("FOCUS QUEUE", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                                Text(
                                    text = if (openCount == 0) "All tasks completed" else "$openCount open tasks remaining",
                                    style = MaterialTheme.typography.titleMedium.tabular().copy(fontWeight = FontWeight.Bold),
                                    color = cs.onSurface
                                )
                                if (highOpenCount > 0) {
                                    MetricBadge(
                                        label = "$highOpenCount High priority",
                                        containerColor = cs.errorContainer,
                                        contentColor = cs.onErrorContainer
                                    )
                                }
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

            // Segmented Tabs: Today / Upcoming / Completed / All
            item(key = "tasks_tabs") {
                HabitFlowOptionStrip(
                    items = TASK_TABS.map { tab ->
                        OptionStripItem(
                            id = tab,
                            label = if (tab == "Completed") "Done" else tab,
                            tag = "tasks_tab_${tab.lowercase()}"
                        )
                    },
                    selectedId = selectedTab,
                    onSelect = { selectedTab = it },
                    modifier = Modifier.padding(horizontal = spacing.screenHorizontal)
                )
            }

            // Compact Search Pill + Expandable Filter Drawer
            item(key = "tasks_search_and_priority") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CompactSearchPill(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = "Search tasks…",
                        tag = "tasks_search_input",
                        modifier = Modifier.padding(horizontal = spacing.screenHorizontal),
                        trailingSlot = {
                            Box(
                                modifier = Modifier
                                    .habitFrostedSurface(
                                        shape = CircleShape,
                                        tintColor = if (filtersExpanded || activeExtraFilterCount > 0) {
                                            cs.primaryContainer
                                        } else {
                                            cs.surfaceContainerHighest
                                        },
                                        accentRim = cs.primary
                                    )
                                    .clickable { filtersExpanded = !filtersExpanded }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Tune,
                                        contentDescription = "Filter tasks",
                                        tint = if (filtersExpanded || activeExtraFilterCount > 0) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = if (activeExtraFilterCount > 0) "Filters ($activeExtraFilterCount)" else "Filter",
                                        style = MaterialTheme.typography.labelSmall.tabular().copy(fontWeight = FontWeight.SemiBold),
                                        color = if (filtersExpanded || activeExtraFilterCount > 0) cs.onPrimaryContainer else cs.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    )

                    AnimatedVisibility(visible = filtersExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = spacing.screenHorizontal),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(listOf("All", "High", "Medium", "Low"), key = { "prio_$it" }) { prio ->
                                    HabitFlowGlassChip(
                                        selected = priorityFilter == prio,
                                        onClick = { priorityFilter = prio },
                                        label = if (prio == "All") "All Priorities" else prio
                                    )
                                }
                            }

                            LazyRow(
                                contentPadding = PaddingValues(horizontal = spacing.screenHorizontal),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(listOf("All") + TASK_CATEGORIES, key = { "cat_$it" }) { cat ->
                                    HabitFlowGlassChip(
                                        selected = categoryFilter == cat,
                                        onClick = { categoryFilter = cat },
                                        label = if (cat == "All") "All Categories" else cat
                                    )
                                }
                                items(listOf("Manual", "Due Date", "Priority"), key = { "sort_$it" }) { sort ->
                                    HabitFlowGlassChip(
                                        selected = sortOption == sort,
                                        onClick = {
                                            sortOption = sort
                                            if (sort != "Manual") reorderMode = false
                                        },
                                        label = "Sort: $sort"
                                    )
                                }
                            }
                        }
                    }

                    if (reorderMode) {
                        HabitFlowGlassToolbar(
                            tintColor = cs.primaryContainer,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = spacing.screenHorizontal)
                        ) {
                            Text(
                                text = "Drag handles or tap arrows to reorder",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onPrimaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { reorderMode = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text("Done")
                            }
                        }
                    }
                }
            }

            if (filteredTasks.isEmpty()) {
                item(key = "tasks_empty") {
                    HabitCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spacing.screenHorizontal),
                        useGlassWhenEnabled = true
                    ) {
                        GeometricEmptyState(
                            artType = EmptyStateArtType.TASKS,
                            title = when {
                                searchQuery.isNotBlank() -> "No matching tasks"
                                selectedTab == "Completed" -> "No completed tasks yet"
                                else -> "All clear for $selectedTab"
                            },
                            subtitle = "Add a focused task with priority and due date when something needs your attention.",
                            action = {
                                HabitFlowGlassButton(
                                    onClick = {
                                        editingTask = null
                                        showEditor = true
                                    },
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text("New Task", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        )
                    }
                }
            } else {
                itemsIndexed(filteredTasks, key = { _, t -> t.id }) { idx, task ->
                    val category = TaskCategoryCodec.extractCategory(task.notes)
                    val plainNotes = TaskCategoryCodec.extractPlainNotes(task.notes)
                    val priorityColor = when (task.priority.lowercase()) {
                        "high" -> cs.error
                        "medium" -> domain.warning
                        else -> domain.success
                    }
                    val dueLabel = remember(task.dueDateMillis, todayDateString) {
                        when {
                            task.dueDateMillis <= 0L -> null
                            StreakCalculator.isSameLocalDay(task.dueDateMillis, todayDateString) -> "Today"
                            else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(task.dueDateMillis))
                        }
                    }

                    var dragOffsetY by remember { mutableFloatStateOf(0f) }

                    val dismissState = rememberSwipeToDismissBoxState()

                    val rowContent: @Composable () -> Unit = {
                        val checkInteraction = remember { MutableInteractionSource() }
                        val checkScale = rememberHabitPressScale(
                            interactionSource = checkInteraction,
                            pressedScale = 0.85f,
                            label = "task_check_scale_${task.id}"
                        )
                        HabitCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = spacing.screenHorizontal)
                                .graphicsLayer { translationY = dragOffsetY }
                                .testTag("task_card_${task.id}"),
                            containerColor = if (task.isCompleted) domain.success.copy(alpha = 0.10f) else null,
                            useGlassWhenEnabled = true,
                            onClick = {
                                editingTask = task
                                showEditor = true
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Priority indicator accent bar
                                Box(
                                    modifier = Modifier
                                        .width(4.dp)
                                        .height(40.dp)
                                        .clip(CircleShape)
                                        .background(if (task.isCompleted) cs.outlineVariant else priorityColor)
                                )
                                if (reorderMode) {
                                    Icon(
                                        imageVector = Icons.Rounded.DragHandle,
                                        contentDescription = "Drag to reorder ${task.title}",
                                        tint = cs.onSurfaceVariant,
                                        modifier = Modifier
                                            .size(28.dp)
                                            .pointerInput(task.id, idx, filteredTasks.size) {
                                                detectDragGesturesAfterLongPress(
                                                    onDragEnd = { dragOffsetY = 0f },
                                                    onDragCancel = { dragOffsetY = 0f },
                                                    onDrag = { change, dragAmount ->
                                                        change.consume()
                                                        dragOffsetY += dragAmount.y
                                                        if (dragOffsetY > 64f && idx < filteredTasks.lastIndex) {
                                                            moveTask(idx, idx + 1)
                                                            dragOffsetY = 0f
                                                        } else if (dragOffsetY < -64f && idx > 0) {
                                                            moveTask(idx, idx - 1)
                                                            dragOffsetY = 0f
                                                        }
                                                    }
                                                )
                                            }
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .graphicsLayer {
                                                scaleX = checkScale
                                                scaleY = checkScale
                                            }
                                            .clip(CircleShape)
                                            .clickable(
                                                interactionSource = checkInteraction,
                                                indication = null,
                                                role = Role.Checkbox
                                            ) {
                                                motion.performHaptic(view, isHeroConfirmation = !task.isCompleted)
                                                onToggleTask(task)
                                            }
                                            .testTag("task_check_${task.id}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(if (task.isCompleted) 10.dp else 15.dp),
                                            color = if (task.isCompleted) domain.success else Color.Transparent,
                                            border = BorderStroke(
                                                width = if (task.isCompleted) 0.dp else 1.8.dp,
                                                color = if (task.isCompleted) domain.success else priorityColor.copy(alpha = 0.72f)
                                            ),
                                            modifier = Modifier.size(26.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                if (task.isCompleted) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = "Completed",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                if (task.iconKey.isNotBlank()) {
                                    HabitGlyphBadge(
                                        iconKey = task.iconKey,
                                        accentColor = if (task.isCompleted) cs.onSurfaceVariant else priorityColor,
                                        size = 36.dp,
                                        iconSize = 18.dp
                                    )
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                        ),
                                        color = if (task.isCompleted) cs.onSurfaceVariant else cs.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (plainNotes.isNotEmpty()) {
                                        Text(
                                            text = plainNotes,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = cs.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (task.isPinned) {
                                            MetricBadge(
                                                label = "Pinned",
                                                containerColor = cs.primaryContainer,
                                                contentColor = cs.onPrimaryContainer
                                            )
                                        }
                                        MetricBadge(
                                            label = task.priority,
                                            containerColor = priorityColor.copy(alpha = 0.14f),
                                            contentColor = priorityColor
                                        )
                                        if (dueLabel != null) {
                                            MetricBadge(label = dueLabel)
                                        }
                                        if (task.dueTimeMinutes >= 0) {
                                            val ctx = LocalContext.current
                                            val is24 = remember(ctx) { android.text.format.DateFormat.is24HourFormat(ctx) }
                                            MetricBadge(label = HabitTimeFormatter.formatClockDisplay(task.dueTimeMinutes, is24))
                                        }
                                        if (task.repeatRule.isNotBlank()) {
                                            MetricBadge(
                                                label = SmartTitleParser.formatRepeatLabel(task.repeatRule).ifBlank { "Repeat" },
                                                containerColor = cs.tertiaryContainer.copy(alpha = 0.72f),
                                                contentColor = cs.onTertiaryContainer
                                            )
                                        }
                                        if (category != null) {
                                            MetricBadge(
                                                label = category,
                                                containerColor = cs.secondaryContainer.copy(alpha = 0.7f),
                                                contentColor = cs.onSecondaryContainer
                                            )
                                        }
                                    }
                                }

                                if (reorderMode) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { moveTask(idx, idx - 1) },
                                            enabled = idx > 0,
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("task_move_up_${task.id}")
                                        ) {
                                            Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Move ${task.title} up")
                                        }
                                        IconButton(
                                            onClick = { moveTask(idx, idx + 1) },
                                            enabled = idx < filteredTasks.lastIndex,
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("task_move_down_${task.id}")
                                        ) {
                                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Move ${task.title} down")
                                        }
                                    }
                                } else {
                                    var menuExpanded by remember { mutableStateOf(false) }
                                    Box {
                                        IconButton(
                                            onClick = { menuExpanded = true },
                                            modifier = Modifier
                                                .size(44.dp)
                                                .testTag("task_more_${task.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.MoreVert,
                                                contentDescription = "More actions for ${task.title}",
                                                tint = cs.onSurfaceVariant
                                            )
                                        }
                                        DropdownMenu(
                                            expanded = menuExpanded,
                                            onDismissRequest = { menuExpanded = false }
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("Edit") },
                                                leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                                onClick = {
                                                    menuExpanded = false
                                                    editingTask = task
                                                    showEditor = true
                                                }
                                            )
                                            if (sortOption == "Manual" && idx > 0) {
                                                DropdownMenuItem(
                                                    text = { Text("Move up") },
                                                    leadingIcon = { Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = null) },
                                                    onClick = {
                                                        menuExpanded = false
                                                        moveTask(idx, idx - 1)
                                                    }
                                                )
                                            }
                                            if (sortOption == "Manual" && idx < filteredTasks.lastIndex) {
                                                DropdownMenuItem(
                                                    text = { Text("Move down") },
                                                    leadingIcon = { Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null) },
                                                    onClick = {
                                                        menuExpanded = false
                                                        moveTask(idx, idx + 1)
                                                    }
                                                )
                                            }
                                            DropdownMenuItem(
                                                text = { Text("Delete", color = cs.error) },
                                                leadingIcon = {
                                                    Icon(
                                                        Icons.Rounded.DeleteOutline,
                                                        contentDescription = null,
                                                        tint = cs.error
                                                    )
                                                },
                                                onClick = {
                                                    menuExpanded = false
                                                    pendingDeleteTask = task
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (reorderMode) {
                        Box(modifier = Modifier.animateItem()) { rowContent() }
                    } else {
                        SwipeToDismissBox(
                            state = dismissState,
                            onDismiss = { direction ->
                                when (direction) {
                                    SwipeToDismissBoxValue.StartToEnd -> {
                                        motion.performHaptic(view, isHeroConfirmation = !task.isCompleted)
                                        onToggleTask(task)
                                        scope.launch { dismissState.reset() }
                                    }
                                    SwipeToDismissBoxValue.EndToStart -> {
                                        onDeleteTask(task)
                                    }
                                    SwipeToDismissBoxValue.Settled -> Unit
                                }
                            },
                            modifier = Modifier.animateItem(),
                            backgroundContent = {
                                val bgColor by animateColorAsState(
                                    targetValue = when (dismissState.targetValue) {
                                        SwipeToDismissBoxValue.StartToEnd -> domain.successContainer
                                        SwipeToDismissBoxValue.EndToStart -> cs.errorContainer
                                        SwipeToDismissBoxValue.Settled -> Color.Transparent
                                    },
                                    label = "task_swipe_bg"
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = spacing.screenHorizontal)
                                        .clip(MaterialTheme.shapes.large)
                                        .background(bgColor)
                                        .padding(horizontal = 20.dp),
                                    contentAlignment = if (dismissState.targetValue == SwipeToDismissBoxValue.StartToEnd) {
                                        Alignment.CenterStart
                                    } else {
                                        Alignment.CenterEnd
                                    }
                                ) {
                                    when (dismissState.targetValue) {
                                        SwipeToDismissBoxValue.StartToEnd -> Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = "Complete",
                                            tint = domain.onSuccessContainer
                                        )
                                        SwipeToDismissBoxValue.EndToStart -> Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete",
                                            tint = cs.onErrorContainer
                                        )
                                        SwipeToDismissBoxValue.Settled -> Unit
                                    }
                                }
                            }
                        ) {
                            rowContent()
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        TaskEditorSheet(
            initialTask = editingTask,
            nextSortOrder = (tasks.maxOfOrNull { it.sortOrder } ?: 0) + 1,
            onDismiss = { showEditor = false },
            onSave = { task ->
                onSaveTask(task)
                showEditor = false
            },
            onDelete = editingTask?.let { target ->
                {
                    showEditor = false
                    pendingDeleteTask = target
                }
            }
        )
    }

    pendingDeleteTask?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteTask = null },
            title = { Text("Delete task?") },
            text = { Text("Remove \"${target.title}\" from your task list? You can still undo right after deleting.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteTask(target)
                        pendingDeleteTask = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = cs.error),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteTask = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}
