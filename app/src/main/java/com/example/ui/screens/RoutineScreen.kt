@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WorkOutline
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.db.RoutineItemEntity
import com.example.ui.components.CompactIconBadge
import com.example.ui.components.EditorialScreenHeader
import com.example.ui.components.EmptyStateArtType
import com.example.ui.components.GeometricEmptyState
import com.example.ui.components.MetricBadge
import com.example.ui.components.RefinedLinearProgress
import com.example.ui.components.SpatialRadialProgressRing
import com.example.ui.glass.HabitCard
import com.example.ui.glass.HabitFlowGlassBottomSheet
import com.example.ui.glass.HabitFlowGlassButton
import com.example.ui.glass.HabitFlowGlassChip
import com.example.ui.glass.HabitFlowGlassIconButton
import com.example.ui.glass.HabitFlowGlassToolbar
import com.example.ui.glass.habitFlowGlassContainer
import com.example.ui.glass.habitFlowScrollEdgeEffect
import com.example.ui.theme.LocalDomainColors
import com.example.ui.theme.LocalHabitMotion
import com.example.ui.theme.LocalHabitSpacing
import com.example.ui.theme.tabular

private val STANDARD_BLOCKS = listOf("Morning", "Afternoon", "Evening")

private fun routineStepIcon(title: String, block: String): ImageVector {
    val lower = title.lowercase()
    return when {
        "water" in lower || "hydrat" in lower || "drink" in lower -> Icons.Rounded.WaterDrop
        "read" in lower || "study" in lower || "journal" in lower || "book" in lower -> Icons.Rounded.MenuBook
        "walk" in lower || "run" in lower || "workout" in lower || "stretch" in lower || "exercise" in lower -> Icons.Rounded.FitnessCenter
        "meditat" in lower || "breath" in lower || "mindful" in lower || "calm" in lower -> Icons.Rounded.SelfImprovement
        "work" in lower || "focus" in lower || "plan" in lower || "inbox" in lower || "review" in lower -> Icons.Rounded.WorkOutline
        "sleep" in lower || "wind" in lower || "bed" in lower || "screen" in lower -> Icons.Rounded.Bedtime
        block.equals("Morning", ignoreCase = true) -> Icons.Rounded.WbSunny
        block.equals("Afternoon", ignoreCase = true) -> Icons.Rounded.LightMode
        block.equals("Evening", ignoreCase = true) -> Icons.Rounded.Bedtime
        else -> Icons.Rounded.Schedule
    }
}

@Composable
fun RoutineScreen(
    routineItems: List<RoutineItemEntity>,
    todayDateString: String,
    onToggleDone: (RoutineItemEntity) -> Unit,
    onToggleReminder: (RoutineItemEntity, Boolean) -> Unit,
    onSaveRoutine: (RoutineItemEntity) -> Unit,
    onDeleteRoutine: (RoutineItemEntity) -> Unit,
    onPermissionDenied: () -> Unit,
    onReorderRoutines: ((List<RoutineItemEntity>) -> Unit)? = null
) {
    val cs = MaterialTheme.colorScheme
    val domain = LocalDomainColors.current
    val spacing = LocalHabitSpacing.current
    val motion = LocalHabitMotion.current
    val context = LocalContext.current
    val view = LocalView.current

    var selectedBlockFilter by rememberSaveable { mutableStateOf("All") }
    var reorderMode by rememberSaveable { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<RoutineItemEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var pendingReminderItem by remember { mutableStateOf<RoutineItemEntity?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val pending = pendingReminderItem
        pendingReminderItem = null
        if (granted && pending != null) {
            onToggleReminder(pending, true)
        } else if (!granted) {
            onPermissionDenied()
        }
    }

    val allBlocks = remember(routineItems) {
        val custom = routineItems.map { it.block }.distinct().filter { it !in STANDARD_BLOCKS }
        STANDARD_BLOCKS + custom
    }

    val doneCount = remember(routineItems, todayDateString) {
        routineItems.count { it.isCompleted && it.lastCompletedDate == todayDateString }
    }
    val progress = if (routineItems.isNotEmpty()) doneCount.toFloat() / routineItems.size else 0f

    val grouped = remember(routineItems, selectedBlockFilter, allBlocks) {
        val targetBlocks = if (selectedBlockFilter == "All") allBlocks else listOf(selectedBlockFilter)
        targetBlocks.mapNotNull { block ->
            val itemsInBlock = routineItems
                .filter { it.block.equals(block, ignoreCase = true) }
                .sortedWith(compareBy({ it.sortOrder }, { it.timeString }))
            if (itemsInBlock.isNotEmpty()) block to itemsInBlock else null
        }
    }

    fun moveRoutineInBlock(itemsInBlock: List<RoutineItemEntity>, fromIndex: Int, toIndex: Int) {
        val reorderCallback = onReorderRoutines ?: return
        if (fromIndex == toIndex || fromIndex !in itemsInBlock.indices || toIndex !in itemsInBlock.indices) return
        val reorderedBlock = itemsInBlock.toMutableList().apply {
            val moved = removeAt(fromIndex)
            add(toIndex, moved)
        }
        val blockName = itemsInBlock.first().block
        val rebuiltAll = buildList {
            allBlocks.forEach { block ->
                if (block.equals(blockName, ignoreCase = true)) {
                    addAll(reorderedBlock)
                } else {
                    addAll(
                        routineItems
                            .filter { it.block.equals(block, ignoreCase = true) }
                            .sortedWith(compareBy({ it.sortOrder }, { it.timeString }))
                    )
                }
            }
        }
        reorderCallback(rebuiltAll)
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
                .testTag("routine_screen_list"),
            contentPadding = PaddingValues(
                start = spacing.screenHorizontal,
                end = spacing.screenHorizontal,
                top = 14.dp,
                bottom = spacing.bottomNavClearance
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Editorial Header
            item(key = "routine_header") {
                EditorialScreenHeader(
                    eyebrow = "$doneCount of ${routineItems.size} steps completed",
                    title = "Daily Routine",
                    trailing = {
                        Row(
                            modifier = Modifier.habitFlowGlassContainer(spacing = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (onReorderRoutines != null && routineItems.size > 1) {
                                HabitFlowGlassIconButton(
                                    onClick = { reorderMode = !reorderMode },
                                    tintColor = if (reorderMode) cs.primaryContainer else cs.surfaceContainer,
                                    contentColor = if (reorderMode) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                    modifier = Modifier.testTag("routine_reorder_toggle")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SwapVert,
                                        contentDescription = if (reorderMode) "Exit routine reorder mode" else "Reorder routine steps"
                                    )
                                }
                            }
                            HabitFlowGlassButton(
                                onClick = {
                                    editingItem = null
                                    showEditor = true
                                },
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("routine_add_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.size(4.dp))
                                Text("Add", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                )
            }

            // Spatial Glass Day Cadence Hero
            item(key = "routine_progress") {
                val allDone = progress >= 1f && routineItems.isNotEmpty()
                val heroAccent = if (allDone) domain.success else cs.primary
                HabitCard(
                    modifier = Modifier.fillMaxWidth(),
                    useGlassWhenEnabled = true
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
                            Text("DAY CADENCE", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                            Text(
                                text = if (allDone) "All routine steps done" else "$doneCount of ${routineItems.size} steps completed",
                                style = MaterialTheme.typography.titleMedium.tabular(),
                                color = cs.onSurface
                            )
                            Text(
                                text = "Structured across ${allBlocks.size} daily blocks",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        SpatialRadialProgressRing(
                            progress = progress,
                            size = 64.dp,
                            strokeWidth = 6.dp,
                            fillColor = heroAccent,
                            trackColor = cs.surfaceContainerHighest.copy(alpha = 0.7f)
                        ) {
                            Text(
                                text = "${(progress * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium.tabular(),
                                color = cs.onSurface
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    RefinedLinearProgress(
                        progress = progress,
                        height = 7.dp,
                        fillColor = heroAccent
                    )
                }
            }

            // Block Filter Chips
            item(key = "routine_block_chips") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item(key = "block_all") {
                            HabitFlowGlassChip(
                                selected = selectedBlockFilter == "All",
                                onClick = { selectedBlockFilter = "All" },
                                label = "All"
                            )
                        }
                        items(allBlocks, key = { it }) { block ->
                            HabitFlowGlassChip(
                                selected = selectedBlockFilter == block,
                                onClick = { selectedBlockFilter = block },
                                label = block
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
                                text = "Use arrows to adjust step order within each block",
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

            if (grouped.isEmpty()) {
                item(key = "routine_empty") {
                    HabitCard(modifier = Modifier.fillMaxWidth()) {
                        GeometricEmptyState(
                            artType = EmptyStateArtType.ROUTINE,
                            title = "No routine steps here",
                            subtitle = "Build a gentle chronological flow across Morning, Afternoon, and Evening.",
                            action = {
                                FilledTonalButton(
                                    onClick = {
                                        editingItem = null
                                        showEditor = true
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text("Add Step")
                                }
                            }
                        )
                    }
                }
            } else {
                grouped.forEach { (blockName, itemsInBlock) ->
                    item(key = "block_section_$blockName") {
                        val blockDone = itemsInBlock.count { it.isCompleted && it.lastCompletedDate == todayDateString }
                        val blockIcon: ImageVector = when (blockName.lowercase()) {
                            "morning" -> Icons.Rounded.WbSunny
                            "afternoon" -> Icons.Rounded.LightMode
                            "evening" -> Icons.Rounded.Bedtime
                            else -> Icons.Rounded.Schedule
                        }
                        val blockAccent = when (blockName.lowercase()) {
                            "morning" -> domain.warning
                            "afternoon" -> cs.primary
                            "evening" -> domain.focus
                            else -> cs.secondary
                        }

                        HabitCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("routine_block_${blockName.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CompactIconBadge(icon = blockIcon, accentColor = blockAccent, size = 36.dp, iconSize = 18.dp)
                                    Column {
                                        Text(blockName, style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                                        Text(
                                            text = "$blockDone of ${itemsInBlock.size} completed",
                                            style = MaterialTheme.typography.bodySmall.tabular(),
                                            color = cs.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            itemsInBlock.forEachIndexed { idx, item ->
                                val isDone = item.isCompleted && item.lastCompletedDate == todayDateString
                                val isLast = idx == itemsInBlock.lastIndex
                                val nodeColor by animateColorAsState(
                                    targetValue = if (isDone) domain.success else blockAccent,
                                    animationSpec = motion.fastEffectsSpec(),
                                    label = "timeline_node_${item.id}"
                                )

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(MaterialTheme.shapes.medium)
                                        .clickable {
                                            editingItem = item
                                            showEditor = true
                                        }
                                        .padding(vertical = 6.dp)
                                        .testTag("routine_item_${item.id}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    // Chronological Time + Rail Column
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.width(46.dp)
                                    ) {
                                        Text(
                                            text = item.timeString,
                                            style = MaterialTheme.typography.labelMedium.tabular(),
                                            color = if (isDone) cs.onSurfaceVariant else cs.onSurface
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(if (isDone) nodeColor else Color.Transparent)
                                                .let {
                                                    if (!isDone) it.background(nodeColor.copy(alpha = 0.25f)) else it
                                                }
                                        )
                                        if (!isLast) {
                                            Box(
                                                modifier = Modifier
                                                    .padding(top = 4.dp)
                                                    .width(1.5.dp)
                                                    .height(22.dp)
                                                    .background(cs.outlineVariant.copy(alpha = 0.7f))
                                            )
                                        }
                                    }

                                    // Step Icon + Title
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = routineStepIcon(item.title, blockName),
                                            contentDescription = null,
                                            tint = if (isDone) cs.onSurfaceVariant.copy(alpha = 0.65f) else blockAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
                                            ),
                                            color = if (isDone) cs.onSurfaceVariant else cs.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    if (reorderMode) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = { moveRoutineInBlock(itemsInBlock, idx, idx - 1) },
                                                enabled = idx > 0,
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .testTag("routine_move_up_${item.id}")
                                            ) {
                                                Icon(
                                                    Icons.Rounded.KeyboardArrowUp,
                                                    contentDescription = "Move ${item.title} up"
                                                )
                                            }
                                            IconButton(
                                                onClick = { moveRoutineInBlock(itemsInBlock, idx, idx + 1) },
                                                enabled = idx < itemsInBlock.lastIndex,
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .testTag("routine_move_down_${item.id}")
                                            ) {
                                                Icon(
                                                    Icons.Rounded.KeyboardArrowDown,
                                                    contentDescription = "Move ${item.title} down"
                                                )
                                            }
                                        }
                                    } else {
                                        // Quick Reminder Toggle
                                        IconButton(
                                            onClick = {
                                                if (item.reminderEnabled) {
                                                    onToggleReminder(item, false)
                                                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                                ) {
                                                    pendingReminderItem = item
                                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                } else {
                                                    onToggleReminder(item, true)
                                                }
                                            },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (item.reminderEnabled) Icons.Rounded.NotificationsActive else Icons.Outlined.NotificationsOff,
                                                contentDescription = if (item.reminderEnabled) "Disable reminder for ${item.title}" else "Enable reminder for ${item.title}",
                                                tint = if (item.reminderEnabled) blockAccent else cs.onSurfaceVariant.copy(alpha = 0.55f),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }

                                        // Check Button (>= 48dp touch zone)
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .clickable(role = Role.Checkbox) {
                                                    motion.performHaptic(view, isHeroConfirmation = !isDone)
                                                    onToggleDone(item)
                                                }
                                                .testTag("routine_check_${item.id}"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = if (isDone) domain.success else Color.Transparent,
                                                border = BorderStroke(
                                                    width = if (isDone) 0.dp else 1.8.dp,
                                                    color = if (isDone) domain.success else cs.outline
                                                ),
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    if (isDone) {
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
                                }

                                if (!isLast) {
                                    HorizontalDivider(
                                        color = cs.outlineVariant.copy(alpha = 0.45f),
                                        modifier = Modifier.padding(start = 58.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        RoutineEditorSheet(
            initialItem = editingItem,
            nextSortOrder = (routineItems.maxOfOrNull { it.sortOrder } ?: 0) + 1,
            onDismiss = { showEditor = false },
            onSave = { item ->
                onSaveRoutine(item)
                showEditor = false
            },
            onDelete = editingItem?.let { target ->
                {
                    onDeleteRoutine(target)
                    showEditor = false
                }
            },
            onPermissionDenied = onPermissionDenied
        )
    }
}

@Composable
private fun RoutineEditorSheet(
    initialItem: RoutineItemEntity?,
    nextSortOrder: Int,
    onDismiss: () -> Unit,
    onSave: (RoutineItemEntity) -> Unit,
    onDelete: (() -> Unit)?,
    onPermissionDenied: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current

    var title by rememberSaveable { mutableStateOf(initialItem?.title ?: "") }
    var block by rememberSaveable { mutableStateOf(initialItem?.block ?: "Morning") }
    var customBlock by rememberSaveable {
        mutableStateOf(if (initialItem != null && initialItem.block !in STANDARD_BLOCKS) initialItem.block else "")
    }
    var useCustomBlock by rememberSaveable {
        mutableStateOf(initialItem != null && initialItem.block !in STANDARD_BLOCKS)
    }
    var timeString by rememberSaveable { mutableStateOf(initialItem?.timeString ?: "07:30") }
    var reminderEnabled by rememberSaveable { mutableStateOf(initialItem?.reminderEnabled ?: false) }

    var confirmDelete by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) reminderEnabled = true else {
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (initialItem == null) "New Routine Step" else "Edit Routine Step",
                style = MaterialTheme.typography.headlineSmall,
                color = cs.onSurface
            )

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 64) title = it },
                label = { Text("Step title") },
                placeholder = { Text("e.g., Sunlight & Glass of Water") },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth().testTag("routine_editor_title")
            )

            Text("Time of day", style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                STANDARD_BLOCKS.forEach { b ->
                    FilterChip(
                        selected = !useCustomBlock && block == b,
                        onClick = {
                            useCustomBlock = false
                            block = b
                        },
                        label = { Text(b) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
                FilterChip(
                    selected = useCustomBlock,
                    onClick = { useCustomBlock = true },
                    label = { Text("Custom") },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }

            if (useCustomBlock) {
                OutlinedTextField(
                    value = customBlock,
                    onValueChange = { if (it.length <= 24) customBlock = it },
                    label = { Text("Custom block name") },
                    placeholder = { Text("e.g., Pre-Workout") },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            OutlinedTextField(
                value = timeString,
                onValueChange = { if (it.length <= 5) timeString = it },
                label = { Text("Time (HH:mm)") },
                placeholder = { Text("07:30") },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Reminder notification", style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                    Text("Alert at the scheduled time", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                }
                Switch(
                    checked = reminderEnabled,
                    onCheckedChange = { enable ->
                        if (!enable) {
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (onDelete != null) {
                    TextButton(
                        onClick = { confirmDelete = true },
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
                        val resolvedBlock = if (useCustomBlock) customBlock.trim().ifBlank { "Custom" } else block
                        if (trimmed.isNotEmpty()) {
                            val entity = initialItem?.copy(
                                title = trimmed,
                                block = resolvedBlock,
                                timeString = timeString.ifBlank { "08:00" },
                                reminderEnabled = reminderEnabled
                            ) ?: RoutineItemEntity(
                                title = trimmed,
                                block = resolvedBlock,
                                timeString = timeString.ifBlank { "08:00" },
                                reminderEnabled = reminderEnabled,
                                sortOrder = nextSortOrder
                            )
                            onSave(entity)
                        }
                    },
                    enabled = title.trim().isNotEmpty(),
                    shape = CircleShape,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("routine_editor_save")
                ) {
                    Text(if (initialItem == null) "Add" else "Save")
                }
            }
        }
    }

    if (confirmDelete && onDelete != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete routine step?") },
            text = {
                Text("Remove \"${initialItem?.title ?: title}\" from your daily routine?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDelete()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = cs.error),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirmDelete = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}
