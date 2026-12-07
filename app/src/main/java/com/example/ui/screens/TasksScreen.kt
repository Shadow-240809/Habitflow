@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.StreakCalculator
import com.example.data.db.TaskEntity
import com.example.ui.components.EditorialScreenHeader
import com.example.ui.components.EmptyStateArtType
import com.example.ui.components.GeometricEmptyState
import com.example.ui.components.MetricBadge
import com.example.ui.components.RefinedLinearProgress
import com.example.ui.glass.HabitCard
import com.example.ui.glass.HabitFlowGlassBottomSheet
import com.example.ui.glass.HabitFlowGlassButton
import com.example.ui.glass.HabitFlowGlassChip
import com.example.ui.glass.HabitFlowGlassIconButton
import com.example.ui.glass.HabitFlowGlassSurface
import com.example.ui.glass.HabitFlowGlassToolbar
import com.example.ui.glass.habitFlowGlassContainer
import com.example.ui.glass.habitFlowScrollEdgeEffect
import com.example.ui.theme.LocalDomainColors
import com.example.ui.theme.LocalHabitSpacing
import com.example.ui.theme.tabular
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val TASK_TABS = listOf("Today", "Upcoming", "Completed", "All")
private val TASK_CATEGORIES = listOf("Personal", "Work", "Wellness", "Errands")

/**
 * Encodes an optional task category cleanly inside the existing Room v30 `notes` field
 * without altering the database schema.
 */
private object TaskCategoryCodec {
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

    var selectedTab by rememberSaveable { mutableStateOf("Today") }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var priorityFilter by rememberSaveable { mutableStateOf("All") }
    var categoryFilter by rememberSaveable { mutableStateOf("All") }
    var sortOption by rememberSaveable { mutableStateOf("Manual") }
    var reorderMode by rememberSaveable { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TaskEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var pendingDeleteTask by remember { mutableStateOf<TaskEntity?>(null) }

    val openCount = remember(tasks) { tasks.count { !it.isCompleted } }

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
                start = spacing.screenHorizontal,
                end = spacing.screenHorizontal,
                top = 14.dp,
                bottom = spacing.bottomNavClearance
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Editorial Header
            item(key = "tasks_header") {
                EditorialScreenHeader(
                    eyebrow = "$openCount open • ${tasks.size - openCount} completed",
                    title = "Tasks",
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

            // Spatial Glass Task Overview Summary
            item(key = "tasks_summary_hero") {
                if (tasks.isNotEmpty()) {
                    val completedCount = tasks.size - openCount
                    val highOpenCount = tasks.count { !it.isCompleted && it.priority.equals("High", ignoreCase = true) }
                    val ratio = completedCount.toFloat() / tasks.size.coerceAtLeast(1)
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
                                Text("FOCUS QUEUE", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                                Text(
                                    text = if (openCount == 0) "All tasks completed" else "$openCount open tasks remaining",
                                    style = MaterialTheme.typography.titleSmall.tabular(),
                                    color = cs.onSurface
                                )
                            }
                            if (highOpenCount > 0) {
                                MetricBadge(
                                    label = "$highOpenCount High",
                                    containerColor = cs.errorContainer,
                                    contentColor = cs.onErrorContainer
                                )
                            } else {
                                MetricBadge(
                                    label = "${(ratio * 100).toInt()}% done",
                                    containerColor = domain.successContainer,
                                    contentColor = domain.onSuccessContainer
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        RefinedLinearProgress(
                            progress = ratio,
                            height = 6.dp,
                            fillColor = if (openCount == 0) domain.success else cs.primary
                        )
                    }
                }
            }

            // Segmented Tabs: Today / Upcoming / Completed / All
            item(key = "tasks_tabs") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(TASK_TABS, key = { it }) { tab ->
                        HabitFlowGlassChip(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            label = tab,
                            modifier = Modifier.testTag("tasks_tab_${tab.lowercase()}")
                        )
                    }
                }
            }

            // Search & Priority Filter Bar
            item(key = "tasks_search_and_priority") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search tasks or categories") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(20.dp)) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tasks_search_input")
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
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

                    if (reorderMode) {
                        HabitFlowGlassToolbar(
                            tintColor = cs.primaryContainer,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            modifier = Modifier.fillMaxWidth()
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
                    HabitCard(modifier = Modifier.fillMaxWidth()) {
                        GeometricEmptyState(
                            artType = EmptyStateArtType.TASKS,
                            title = when {
                                searchQuery.isNotBlank() -> "No matching tasks"
                                selectedTab == "Completed" -> "No completed tasks yet"
                                else -> "All clear for $selectedTab"
                            },
                            subtitle = "Add a focused task with priority and due date when something needs your attention.",
                            action = {
                                FilledTonalButton(
                                    onClick = {
                                        editingTask = null
                                        showEditor = true
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text("New Task")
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

                    val dismissState = rememberSwipeToDismissBoxState(
                        confirmValueChange = { value ->
                            when (value) {
                                SwipeToDismissBoxValue.StartToEnd -> {
                                    onToggleTask(task)
                                    false
                                }
                                SwipeToDismissBoxValue.EndToStart -> {
                                    onDeleteTask(task)
                                    true
                                }
                                SwipeToDismissBoxValue.Settled -> false
                            }
                        }
                    )

                    val rowContent: @Composable () -> Unit = {
                        HabitCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer { translationY = dragOffsetY }
                                .testTag("task_card_${task.id}"),
                            onClick = {
                                editingTask = task
                                showEditor = true
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Priority indicator accent bar
                                Box(
                                    modifier = Modifier
                                        .width(4.dp)
                                        .height(42.dp)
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
                                    Checkbox(
                                        checked = task.isCompleted,
                                        onCheckedChange = { onToggleTask(task) },
                                        modifier = Modifier.testTag("task_check_${task.id}")
                                    )
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.titleSmall.copy(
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
                                        MetricBadge(
                                            label = task.priority,
                                            containerColor = priorityColor.copy(alpha = 0.12f),
                                            contentColor = priorityColor
                                        )
                                        if (dueLabel != null) {
                                            MetricBadge(label = dueLabel)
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
                                                .size(48.dp)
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

@Composable
private fun TaskEditorSheet(
    initialTask: TaskEntity?,
    nextSortOrder: Int,
    onDismiss: () -> Unit,
    onSave: (TaskEntity) -> Unit,
    onDelete: (() -> Unit)?
) {
    val cs = MaterialTheme.colorScheme
    var title by rememberSaveable { mutableStateOf(initialTask?.title ?: "") }
    var plainNotes by rememberSaveable { mutableStateOf(TaskCategoryCodec.extractPlainNotes(initialTask?.notes ?: "")) }
    var category by rememberSaveable { mutableStateOf(TaskCategoryCodec.extractCategory(initialTask?.notes ?: "") ?: "Personal") }
    var priority by rememberSaveable { mutableStateOf(initialTask?.priority ?: "Medium") }
    var dueMillis by rememberSaveable { mutableLongStateOf(initialTask?.dueDateMillis ?: StreakCalculator.todayEndOfDayMillis()) }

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (initialTask == null) "New Task" else "Edit Task",
                style = MaterialTheme.typography.headlineSmall,
                color = cs.onSurface
            )

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 80) title = it },
                label = { Text("Task title") },
                placeholder = { Text("What needs to get done?") },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth().testTag("task_editor_title")
            )

            OutlinedTextField(
                value = plainNotes,
                onValueChange = { if (it.length <= 240) plainNotes = it },
                label = { Text("Notes (optional)") },
                minLines = 2,
                maxLines = 3,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            )

            Text("Category", style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TASK_CATEGORIES.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            Text("Priority", style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("High", "Medium", "Low").forEach { p ->
                    FilterChip(
                        selected = priority == p,
                        onClick = { priority = p },
                        label = { Text(p) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            Text("Due date", style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
            val todayEnd = remember { StreakCalculator.todayEndOfDayMillis() }
            val tomorrowEnd = remember { StreakCalculator.daysFromNowMillis(1) }
            val in3Days = remember { StreakCalculator.daysFromNowMillis(3) }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "Today" to todayEnd,
                    "Tomorrow" to tomorrowEnd,
                    "In 3 Days" to in3Days,
                    "No date" to 0L
                ).forEach { (label, millis) ->
                    val selected = if (millis == 0L) dueMillis == 0L else kotlin.math.abs(dueMillis - millis) < 43_200_000L
                    FilterChip(
                        selected = selected,
                        onClick = { dueMillis = millis },
                        label = { Text(label) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (onDelete != null) {
                    TextButton(
                        onClick = onDelete,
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
                            val encodedNotes = TaskCategoryCodec.encode(category, plainNotes)
                            val entity = initialTask?.copy(
                                title = trimmed,
                                notes = encodedNotes,
                                priority = priority,
                                dueDateMillis = dueMillis
                            ) ?: TaskEntity(
                                title = trimmed,
                                notes = encodedNotes,
                                priority = priority,
                                dueDateMillis = dueMillis,
                                sortOrder = nextSortOrder
                            )
                            onSave(entity)
                        }
                    },
                    enabled = title.trim().isNotEmpty(),
                    shape = CircleShape,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("task_editor_save")
                ) {
                    Text(if (initialTask == null) "Add" else "Save")
                }
            }
        }
    }
}
