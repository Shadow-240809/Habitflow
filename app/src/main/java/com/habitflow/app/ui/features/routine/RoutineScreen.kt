@file:OptIn(ExperimentalMaterial3Api::class)

package com.habitflow.app.ui.features.routine

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.habitflow.app.data.db.RoutineItemEntity
import com.habitflow.app.ui.components.CompactIconBadge
import com.habitflow.app.ui.components.EditorialScreenHeader
import com.habitflow.app.ui.components.EmptyStateArtType
import com.habitflow.app.ui.components.ExpressiveWavyLinearProgressIndicator
import com.habitflow.app.ui.components.GeometricEmptyState
import com.habitflow.app.ui.components.SpatialRadialProgressRing
import com.habitflow.app.ui.components.StreakStatItem
import com.habitflow.app.ui.components.StreakStatPillRow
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

internal val STANDARD_BLOCKS = listOf("Morning", "Afternoon", "Evening")

private fun routineStepIcon(title: String, block: String): ImageVector {
    val lower = title.lowercase()
    return when {
        "water" in lower || "hydrat" in lower || "drink" in lower -> Icons.Rounded.WaterDrop
        "read" in lower || "study" in lower || "journal" in lower || "book" in lower -> Icons.AutoMirrored.Rounded.MenuBook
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

    val blockStats = remember(routineItems, todayDateString) {
        STANDARD_BLOCKS.map { block ->
            val items = routineItems.filter { it.block.equals(block, ignoreCase = true) }
            val done = items.count { it.isCompleted && it.lastCompletedDate == todayDateString }
            Triple(block, done, items.size)
        }
    }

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
                top = 12.dp,
                bottom = spacing.bottomNavClearance
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Editorial Header
            item(key = "routine_header") {
                EditorialScreenHeader(
                    eyebrow = "$doneCount of ${routineItems.size} steps completed",
                    title = "Daily Routine",
                    modifier = Modifier.padding(horizontal = spacing.screenHorizontal),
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

            // Streak-Inspired Day Cadence Hero
            item(key = "routine_progress") {
                val allDone = progress >= 1f && routineItems.isNotEmpty()
                val heroAccent = if (allDone) domain.success else cs.primary
                val heroContainer = if (allDone) domain.successContainer.copy(alpha = 0.48f) else cs.primaryContainer.copy(alpha = 0.42f)
                HabitCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.screenHorizontal),
                    containerColor = heroContainer,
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
                            Text("DAY CADENCE", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                            Text(
                                text = if (allDone) "All routine steps complete" else "$doneCount of ${routineItems.size} steps completed",
                                style = MaterialTheme.typography.titleMedium.tabular().copy(fontWeight = FontWeight.Bold),
                                color = cs.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        SpatialRadialProgressRing(
                            progress = progress,
                            size = 56.dp,
                            strokeWidth = 5.5.dp,
                            fillColor = heroAccent,
                            trackColor = cs.surfaceContainerHighest.copy(alpha = 0.65f)
                        ) {
                            Text(
                                text = "${(progress * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium.tabular().copy(fontWeight = FontWeight.Bold),
                                color = cs.onSurface
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    ExpressiveWavyLinearProgressIndicator(
                        progress = progress,
                        color = heroAccent,
                        trackColor = cs.surfaceContainerHighest.copy(alpha = 0.65f),
                        strokeWidth = 6.dp,
                        wavelength = 26.dp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    StreakStatPillRow(
                        items = blockStats.map { (block, done, total) ->
                            val (icon, tint) = when (block) {
                                "Morning" -> Icons.Rounded.WbSunny to domain.warning
                                "Afternoon" -> Icons.Rounded.LightMode to cs.primary
                                else -> Icons.Rounded.Bedtime to domain.focus
                            }
                            StreakStatItem(
                                icon = icon,
                                value = "$done/$total",
                                label = block,
                                tint = tint
                            )
                        }
                    )
                }
            }

            // Full-bleed Block Filter Chips
            item(key = "routine_block_chips") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = spacing.screenHorizontal),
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
                            val count = routineItems.count { it.block.equals(block, ignoreCase = true) }
                            HabitFlowGlassChip(
                                selected = selectedBlockFilter == block,
                                onClick = { selectedBlockFilter = block },
                                label = if (count > 0) "$block ($count)" else block
                            )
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
                    HabitCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spacing.screenHorizontal),
                        useGlassWhenEnabled = true
                    ) {
                        GeometricEmptyState(
                            artType = EmptyStateArtType.ROUTINE,
                            title = "No routine steps here",
                            subtitle = "Build a gentle chronological flow across Morning, Afternoon, and Evening.",
                            action = {
                                HabitFlowGlassButton(
                                    onClick = {
                                        editingItem = null
                                        showEditor = true
                                    },
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text("Add Step", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        )
                    }
                }
            } else {
                grouped.forEach { (blockName, itemsInBlock) ->
                    item(key = "block_section_$blockName") {
                        val blockDone = itemsInBlock.count { it.isCompleted && it.lastCompletedDate == todayDateString }
                        val allBlockDone = blockDone == itemsInBlock.size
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
                                .padding(horizontal = spacing.screenHorizontal)
                                .testTag("routine_block_${blockName.lowercase()}"),
                            containerColor = if (allBlockDone) domain.success.copy(alpha = 0.14f) else null,
                            useGlassWhenEnabled = true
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
                                    CompactIconBadge(icon = blockIcon, accentColor = blockAccent, size = 38.dp, iconSize = 19.dp)
                                    Column {
                                        Text(
                                            text = blockName,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = cs.onSurface
                                        )
                                        Text(
                                            text = "$blockDone of ${itemsInBlock.size} completed",
                                            style = MaterialTheme.typography.bodySmall.tabular(),
                                            color = cs.onSurfaceVariant
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier.habitFrostedSurface(
                                        shape = CircleShape,
                                        tintColor = if (allBlockDone) domain.successContainer else blockAccent.copy(alpha = 0.22f),
                                        accentRim = if (allBlockDone) domain.success else blockAccent
                                    )
                                ) {
                                    Text(
                                        text = "$blockDone/${itemsInBlock.size}",
                                        style = MaterialTheme.typography.labelMedium.tabular().copy(fontWeight = FontWeight.Bold),
                                        color = if (allBlockDone) domain.onSuccessContainer else blockAccent,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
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
                                val checkInteraction = remember { MutableInteractionSource() }
                                val checkScale = rememberHabitPressScale(
                                    interactionSource = checkInteraction,
                                    pressedScale = 0.85f,
                                    label = "routine_check_scale_${item.id}"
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
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    // Chronological Time Pill + Rail Column
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.width(52.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier.habitFrostedSurface(
                                                shape = RoundedCornerShape(8.dp),
                                                tintColor = if (isDone) domain.success.copy(alpha = 0.22f) else cs.surfaceContainerHigh,
                                                accentRim = if (isDone) domain.success else blockAccent
                                            )
                                        ) {
                                            Text(
                                                text = item.timeString,
                                                style = MaterialTheme.typography.labelSmall.tabular().copy(fontWeight = FontWeight.SemiBold),
                                                color = if (isDone) domain.success else cs.onSurface,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(5.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(if (isDone) nodeColor else nodeColor.copy(alpha = 0.28f))
                                        )
                                        if (!isLast) {
                                            Box(
                                                modifier = Modifier
                                                    .padding(top = 3.dp)
                                                    .width(1.5.dp)
                                                    .height(18.dp)
                                                    .background(cs.outlineVariant.copy(alpha = 0.65f))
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
                                                fontWeight = if (isDone) FontWeight.Normal else FontWeight.Medium,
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
                                            modifier = Modifier.size(44.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (item.reminderEnabled) Icons.Rounded.NotificationsActive else Icons.Outlined.NotificationsOff,
                                                contentDescription = if (item.reminderEnabled) "Disable reminder for ${item.title}" else "Enable reminder for ${item.title}",
                                                tint = if (item.reminderEnabled) blockAccent else cs.onSurfaceVariant.copy(alpha = 0.55f),
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }

                                        Box(
                                            modifier = Modifier
                                                .size(46.dp)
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
                                                    motion.performHaptic(view, isHeroConfirmation = !isDone)
                                                    onToggleDone(item)
                                                }
                                                .testTag("routine_check_${item.id}"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(if (isDone) 11.dp else 16.dp),
                                                color = if (isDone) domain.success else Color.Transparent,
                                                border = BorderStroke(
                                                    width = if (isDone) 0.dp else 1.8.dp,
                                                    color = if (isDone) domain.success else cs.outline
                                                ),
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    if (isDone) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Check,
                                                            contentDescription = "Completed",
                                                            tint = Color.White,
                                                            modifier = Modifier.size(17.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                if (!isLast) {
                                    HorizontalDivider(
                                        color = cs.outlineVariant.copy(alpha = 0.42f),
                                        modifier = Modifier.padding(start = 62.dp)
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
