@file:OptIn(ExperimentalMaterial3Api::class)

package com.habitflow.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.habitflow.app.ui.glass.HabitFlowGlassBottomSheet
import com.habitflow.app.ui.glass.HabitFlowGlassChip

/**
 * Shared inline Icon & Emoji quick-pick strip paired with the full 155+ searchable catalog sheet.
 * Reused across habit and task editors so selection UX stays identical.
 */
@Composable
fun IconAndEmojiPickerSection(
    selectedKey: String,
    onSelectKey: (String) -> Unit,
    allowClear: Boolean = false,
    accentColor: Color? = null,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val activeFill = accentColor?.copy(alpha = 0.18f) ?: cs.primaryContainer
    val activeBorder = accentColor ?: cs.primary
    val activeTint = accentColor ?: cs.onPrimaryContainer
    var showFullIconPicker by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Icon & Emoji", style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (allowClear && selectedKey.isNotBlank()) {
                    TextButton(onClick = { onSelectKey("") }) {
                        Text("Clear")
                    }
                }
                TextButton(
                    onClick = { showFullIconPicker = true },
                    modifier = Modifier.testTag("open_full_icon_picker")
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(4.dp))
                    Text("All ${HabitIconCatalog.ALL_ICONS.size}+ Icons & Emojis")
                }
            }
        }

        val isCustomNonQuick = selectedKey.isNotBlank() &&
            HabitIconCatalog.QUICK_PICKS.none { it.key.equals(selectedKey, ignoreCase = true) }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (allowClear) {
                item(key = "icon_none") {
                    val isNone = selectedKey.isBlank()
                    Surface(
                        onClick = { onSelectKey("") },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isNone) activeFill else cs.surfaceContainer,
                        border = BorderStroke(
                            width = if (isNone) 1.5.dp else 1.dp,
                            color = if (isNone) activeBorder else cs.outlineVariant.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("icon_picker_none")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Block,
                                contentDescription = "No icon",
                                tint = if (isNone) activeTint else cs.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            if (isCustomNonQuick) {
                item(key = "selected_custom_glyph") {
                    Surface(
                        onClick = { showFullIconPicker = true },
                        shape = RoundedCornerShape(12.dp),
                        color = activeFill,
                        border = BorderStroke(1.5.dp, activeBorder),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (HabitIconCatalog.isEmojiIconKey(selectedKey)) {
                                Text(selectedKey, fontSize = 21.sp)
                            } else {
                                Icon(
                                    imageVector = habitIconForKey(selectedKey),
                                    contentDescription = selectedKey,
                                    tint = activeTint,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }

            items(HABIT_ICONS, key = { it.key }) { spec ->
                val selected = spec.key.equals(selectedKey, ignoreCase = true)
                Surface(
                    onClick = { onSelectKey(spec.key) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) activeFill else cs.surfaceContainer,
                    border = BorderStroke(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) activeBorder else cs.outlineVariant.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = spec.icon,
                            contentDescription = spec.label,
                            tint = if (selected) activeTint else cs.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }

    if (showFullIconPicker) {
        HabitIconAndEmojiPickerSheet(
            selectedKey = selectedKey,
            onSelect = {
                onSelectKey(it)
                showFullIconPicker = false
            },
            onDismiss = { showFullIconPicker = false },
            allowClear = allowClear
        )
    }
}

/**
 * Full searchable modal bottom sheet listing all Material Rounded icons and curated emojis
 * organized by category.
 */
@Composable
fun HabitIconAndEmojiPickerSheet(
    selectedKey: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
    allowClear: Boolean = false
) {
    val cs = MaterialTheme.colorScheme
    var mode by rememberSaveable { mutableStateOf(if (HabitIconCatalog.isEmojiIconKey(selectedKey)) "emojis" else "icons") }
    var search by rememberSaveable { mutableStateOf("") }
    var selectedCategoryName by rememberSaveable { mutableStateOf("ALL") }
    val selectedCategory = remember(selectedCategoryName) {
        runCatching { HabitIconCategory.valueOf(selectedCategoryName) }.getOrNull()
    }
    val filteredIcons = remember(search, selectedCategory) {
        HabitIconCatalog.searchIcons(search, selectedCategory)
    }
    val filteredEmojis = remember(selectedCategory) {
        HabitIconCatalog.emojisForCategory(selectedCategory)
    }

    HabitFlowGlassBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Choose Icon or Emoji",
                    style = MaterialTheme.typography.headlineSmall,
                    color = cs.onSurface
                )
                if (allowClear && selectedKey.isNotBlank()) {
                    TextButton(onClick = { onSelect("") }) {
                        Text("No Icon")
                    }
                }
            }

            HabitFlowOptionStrip(
                items = listOf(
                    OptionStripItem("icons", "Icons (${HabitIconCatalog.ALL_ICONS.size})"),
                    OptionStripItem("emojis", "Emojis (${HabitIconCatalog.emojisForCategory(null).size})")
                ),
                selectedId = mode,
                onSelect = { mode = it }
            )

            if (mode == "icons") {
                CompactSearchPill(
                    query = search,
                    onQueryChange = { search = it },
                    placeholder = "Search fitness, study, home, finance...",
                    tag = "icon_picker_search"
                )
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item(key = "cat_all") {
                    HabitFlowGlassChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategoryName = "ALL" },
                        label = "All"
                    )
                }
                items(HabitIconCategory.entries, key = { it.name }) { cat ->
                    HabitFlowGlassChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategoryName = cat.name },
                        label = cat.label
                    )
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 54.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 240.dp, max = 380.dp)
            ) {
                if (mode == "icons") {
                    gridItems(filteredIcons, key = { it.key }) { entry ->
                        val isSelected = entry.key.equals(selectedKey, ignoreCase = true)
                        Surface(
                            onClick = { onSelect(entry.key) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) cs.primaryContainer else cs.surfaceContainer,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) cs.primary else cs.outlineVariant.copy(alpha = 0.55f)
                            ),
                            modifier = Modifier.size(54.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = entry.icon,
                                    contentDescription = entry.label,
                                    tint = if (isSelected) cs.onPrimaryContainer else cs.onSurface,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                } else {
                    gridItems(filteredEmojis, key = { it }) { emoji ->
                        val isSelected = emoji == selectedKey
                        Surface(
                            onClick = { onSelect(emoji) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) cs.primaryContainer else cs.surfaceContainer,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) cs.primary else cs.outlineVariant.copy(alpha = 0.55f)
                            ),
                            modifier = Modifier.size(54.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(text = emoji, fontSize = 24.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
