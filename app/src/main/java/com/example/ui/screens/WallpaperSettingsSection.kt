@file:OptIn(ExperimentalLayoutApi::class)

package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.glass.HabitCard
import com.example.ui.glass.HabitFlowGlassSegmentedControl
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.ThemeConfig
import com.example.ui.theme.WallpaperConfig
import com.example.ui.theme.WallpaperDisplayScope
import com.example.ui.theme.WallpaperSourceType
import com.example.ui.theme.tabular
import com.example.ui.wallpaper.GeometricPatternWallpaperCanvas
import com.example.ui.wallpaper.MeshGradientWallpaperCanvas
import com.example.ui.wallpaper.WallpaperBackdropLayer
import com.example.ui.wallpaper.WallpaperCatalog
import kotlin.math.roundToInt

@Composable
fun WallpaperSettingsSection(
    themeConfig: ThemeConfig,
    wallpaperBusy: Boolean,
    onSelectWallpaper: (WallpaperConfig) -> Unit,
    onImportGalleryPhoto: (Uri) -> Unit,
    onClearCustomPhoto: () -> Unit,
    onExtractAccent: () -> Unit,
    onUpdateTheme: ((ThemeConfig) -> ThemeConfig) -> Unit
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current
    val wallpaper = themeConfig.wallpaper

    var selectedCategory by rememberSaveable(wallpaper.sourceType) {
        mutableStateOf(
            if (wallpaper.sourceType == WallpaperSourceType.NONE) {
                WallpaperSourceType.CURATED_ART
            } else {
                wallpaper.sourceType
            }
        )
    }
    var glassHintDismissed by rememberSaveable { mutableStateOf(false) }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            selectedCategory = WallpaperSourceType.CUSTOM_PHOTO
            onImportGalleryPhoto(uri)
        }
    }

    // Zero-permission Android Photo Picker with automatic OpenDocument fallback
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedCategory = WallpaperSourceType.CUSTOM_PHOTO
            onImportGalleryPhoto(uri)
        }
    }

    fun launchGalleryPicker(preferFiles: Boolean = false) {
        if (preferFiles || !ActivityResultContracts.PickVisualMedia.isPhotoPickerAvailable(context)) {
            runCatching { openDocumentLauncher.launch(arrayOf("image/*")) }
            return
        }
        val launched = runCatching {
            photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }.isSuccess
        if (!launched) {
            runCatching { openDocumentLauncher.launch(arrayOf("image/*")) }
        }
    }

    val activeTitle = remember(wallpaper) { describeActiveWallpaper(wallpaper) }

    HabitCard(modifier = Modifier.fillMaxWidth()) {
        // Section header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Wallpaper, contentDescription = null, tint = cs.primary)
                Column {
                    Text(
                        text = "Wallpaper & Backdrop",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = cs.onSurface
                    )
                    Text(
                        text = if (wallpaper.isActive) {
                            "$activeTitle • ${wallpaper.displayScope.label}"
                        } else {
                            "Default clean Material 3 canvas"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (wallpaper.isActive) {
                TextButton(
                    onClick = {
                        onSelectWallpaper(wallpaper.copy(sourceType = WallpaperSourceType.NONE))
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("wallpaper_reset_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Reset")
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Live Miniature Studio Preview
        WallpaperLivePreviewCard(
            wallpaper = wallpaper,
            isGlassActive = themeConfig.isGlassActive,
            modifier = Modifier.testTag("wallpaper_live_preview")
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Category Filter Row (Default / Art / Mesh / Patterns / Solids / Photo)
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            items(WallpaperSourceType.entries, key = { it.name }) { category ->
                val isSelected = selectedCategory == category
                val tagSuffix = when (category) {
                    WallpaperSourceType.NONE -> "none"
                    WallpaperSourceType.CURATED_ART -> "art"
                    WallpaperSourceType.MESH_GRADIENT -> "mesh"
                    WallpaperSourceType.GEOMETRIC_PATTERN -> "pattern"
                    WallpaperSourceType.SOLID -> "solid"
                    WallpaperSourceType.CUSTOM_PHOTO -> "photo"
                }
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        selectedCategory = category
                        if (category == WallpaperSourceType.NONE) {
                            onSelectWallpaper(wallpaper.copy(sourceType = WallpaperSourceType.NONE))
                        }
                    },
                    label = { Text(category.label) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("wallpaper_cat_$tagSuffix")
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Source-Specific Picker Grid / Controls
        when (selectedCategory) {
            WallpaperSourceType.NONE -> {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = cs.surfaceContainer,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Default Minimal Canvas",
                            style = MaterialTheme.typography.titleSmall,
                            color = cs.onSurface
                        )
                        Text(
                            text = "Uses your adaptive Material 3 background tone (or subtle ambient drift when Liquid Glass is active). Pick Curated Art, Mesh, Patterns, Solids, or a Gallery Photo above to personalize.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
            }

            WallpaperSourceType.CURATED_ART -> {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    WallpaperCatalog.curatedArt.chunked(2).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowItems.forEach { preset ->
                                val isPicked = wallpaper.sourceType == WallpaperSourceType.CURATED_ART &&
                                    wallpaper.presetId == preset.id
                                WallpaperThumbnailTile(
                                    title = preset.name,
                                    subtitle = preset.mood,
                                    selected = isPicked,
                                    onClick = {
                                        onSelectWallpaper(
                                            wallpaper.copy(
                                                sourceType = WallpaperSourceType.CURATED_ART,
                                                presetId = preset.id
                                            )
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1.12f)
                                        .testTag("wallpaper_art_${preset.id}")
                                ) {
                                    Image(
                                        painter = painterResource(id = preset.drawableRes),
                                        contentDescription = preset.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }
                }
            }

            WallpaperSourceType.MESH_GRADIENT -> {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    WallpaperCatalog.meshGradients.chunked(3).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowItems.forEach { preset ->
                                val isPicked = wallpaper.sourceType == WallpaperSourceType.MESH_GRADIENT &&
                                    wallpaper.presetId == preset.id
                                WallpaperThumbnailTile(
                                    title = preset.name,
                                    selected = isPicked,
                                    onClick = {
                                        onSelectWallpaper(
                                            wallpaper.copy(
                                                sourceType = WallpaperSourceType.MESH_GRADIENT,
                                                presetId = preset.id
                                            )
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(0.95f)
                                        .testTag("wallpaper_mesh_${preset.id}")
                                ) {
                                    MeshGradientWallpaperCanvas(
                                        preset = preset,
                                        isDark = isDark,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                            repeat(3 - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            WallpaperSourceType.GEOMETRIC_PATTERN -> {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    WallpaperCatalog.geometricPatterns.chunked(3).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowItems.forEach { preset ->
                                val isPicked = wallpaper.sourceType == WallpaperSourceType.GEOMETRIC_PATTERN &&
                                    wallpaper.presetId == preset.id
                                WallpaperThumbnailTile(
                                    title = preset.name,
                                    selected = isPicked,
                                    onClick = {
                                        onSelectWallpaper(
                                            wallpaper.copy(
                                                sourceType = WallpaperSourceType.GEOMETRIC_PATTERN,
                                                presetId = preset.id
                                            )
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(0.95f)
                                        .testTag("wallpaper_pattern_${preset.id}")
                                ) {
                                    GeometricPatternWallpaperCanvas(
                                        preset = preset,
                                        isDark = isDark,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                            repeat(3 - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            WallpaperSourceType.SOLID -> {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    WallpaperCatalog.solidTones.chunked(4).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { tone ->
                                val isPicked = wallpaper.sourceType == WallpaperSourceType.SOLID &&
                                    wallpaper.solidColorArgb == tone.argb
                                WallpaperThumbnailTile(
                                    title = tone.name,
                                    selected = isPicked,
                                    onClick = {
                                        onSelectWallpaper(
                                            wallpaper.copy(
                                                sourceType = WallpaperSourceType.SOLID,
                                                presetId = tone.id,
                                                solidColorArgb = tone.argb
                                            )
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(0.95f)
                                        .testTag("wallpaper_solid_${tone.id}")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color(tone.argb))
                                    )
                                }
                            }
                        }
                    }
                }
            }

            WallpaperSourceType.CUSTOM_PHOTO -> {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = cs.surfaceContainer,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Personal Gallery Photo",
                            style = MaterialTheme.typography.titleSmall,
                            color = cs.onSurface
                        )
                        Text(
                            text = "Uses Android's privacy-safe Photo Picker (no storage permissions required). A local copy is saved offline inside HabitFlow.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilledTonalButton(
                                onClick = { launchGalleryPicker(preferFiles = false) },
                                enabled = !wallpaperBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("wallpaper_pick_photo_button")
                            ) {
                                if (wallpaperBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Importing...")
                                } else {
                                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (!wallpaper.customPhotoPath.isNullOrBlank()) "Change Photo" else "Choose Photo")
                                }
                            }
                            if (!wallpaper.customPhotoPath.isNullOrBlank()) {
                                OutlinedButton(
                                    onClick = onClearCustomPhoto,
                                    enabled = !wallpaperBusy,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("wallpaper_clear_photo_button")
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove photo", modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Remove")
                                }
                            }
                        }
                        TextButton(
                            onClick = { launchGalleryPicker(preferFiles = true) },
                            enabled = !wallpaperBusy,
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                            modifier = Modifier.testTag("wallpaper_browse_files_button")
                        ) {
                            Text("Or pick image from Files / Downloads", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // Contextual Customization Controls (active whenever any wallpaper is set)
        AnimatedVisibility(visible = wallpaper.isActive) {
            Column(
                modifier = Modifier.padding(top = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.55f))

                // 1. Display Scope
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Display Scope",
                        style = MaterialTheme.typography.labelLarge,
                        color = cs.onSurfaceVariant
                    )
                    HabitFlowGlassSegmentedControl(
                        options = listOf(
                            "scope_all" to WallpaperDisplayScope.ALL_SCREENS.label,
                            "scope_tabs" to WallpaperDisplayScope.MAIN_TABS_ONLY.label,
                            "scope_home" to WallpaperDisplayScope.HOME_ONLY.label
                        ),
                        selectedId = when (wallpaper.displayScope) {
                            WallpaperDisplayScope.ALL_SCREENS -> "scope_all"
                            WallpaperDisplayScope.MAIN_TABS_ONLY -> "scope_tabs"
                            WallpaperDisplayScope.HOME_ONLY -> "scope_home"
                        },
                        onSelect = { id ->
                            val scope = when (id) {
                                "scope_tabs" -> WallpaperDisplayScope.MAIN_TABS_ONLY
                                "scope_home" -> WallpaperDisplayScope.HOME_ONLY
                                else -> WallpaperDisplayScope.ALL_SCREENS
                            }
                            onSelectWallpaper(wallpaper.copy(displayScope = scope))
                        }
                    )
                }

                // 2. Blur & Per-Mode Dimming Sliders
                GlassParamSlider(
                    label = "Background Blur",
                    valueText = if (wallpaper.blurRadiusDp < 0.5f) "Off" else "${wallpaper.blurRadiusDp.roundToInt()} dp",
                    value = wallpaper.blurRadiusDp,
                    valueRange = 0f..28f,
                    onValueChange = { blur ->
                        onSelectWallpaper(wallpaper.copy(blurRadiusDp = blur))
                    }
                )

                GlassParamSlider(
                    label = if (!isDark) "Light Mode Dimming (Active)" else "Light Mode Dimming",
                    valueText = "${(wallpaper.lightDimming * 100).roundToInt()}%",
                    value = wallpaper.lightDimming,
                    valueRange = 0f..0.85f,
                    onValueChange = { dim ->
                        onSelectWallpaper(wallpaper.copy(lightDimming = dim))
                    }
                )

                GlassParamSlider(
                    label = if (isDark) "Dark Mode Dimming (Active)" else "Dark Mode Dimming",
                    valueText = "${(wallpaper.darkDimming * 100).roundToInt()}%",
                    value = wallpaper.darkDimming,
                    valueRange = 0f..0.85f,
                    onValueChange = { dim ->
                        onSelectWallpaper(wallpaper.copy(darkDimming = dim))
                    }
                )

                // 3. Subtle Drift & Parallax Motion
                SettingsToggleRow(
                    title = "Subtle drift & parallax motion",
                    subtitle = "Gentle ambient movement and tilt parallax while honoring Reduced Motion",
                    checked = wallpaper.enableMotion,
                    onCheckedChange = { enabled ->
                        onSelectWallpaper(wallpaper.copy(enableMotion = enabled))
                    },
                    testTag = "wallpaper_motion_toggle"
                )

                // 4. Auto-Extract Accent Color from Wallpaper
                SettingsToggleRow(
                    title = "Auto-extract accent color",
                    subtitle = "Automatically harmonize Material 3 theme colors when switching wallpapers",
                    checked = wallpaper.autoExtractAccent,
                    onCheckedChange = { enabled ->
                        onSelectWallpaper(wallpaper.copy(autoExtractAccent = enabled))
                    },
                    testTag = "wallpaper_auto_accent_toggle"
                )

                FilledTonalButton(
                    onClick = onExtractAccent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("wallpaper_extract_accent_button")
                ) {
                    Icon(Icons.Rounded.Colorize, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Match Theme Accent to Wallpaper")
                }

                // 5. Optional Manual One-Tap Vitro Liquid Glass Hint (only when Glass is OFF)
                if (!themeConfig.isGlassActive && !glassHintDismissed) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = cs.primaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.28f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = cs.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Pairs beautifully with Vitro Liquid Glass",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = cs.onPrimaryContainer
                                )
                            }
                            Text(
                                text = "Turn on Liquid Glass to softly refract your wallpaper through the floating dock, hero cards, and toolbars.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilledTonalButton(
                                    onClick = {
                                        onUpdateTheme {
                                            it.copy(
                                                glass = it.glass.copy(
                                                    enabled = true,
                                                    reduceTransparency = false
                                                )
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("wallpaper_enable_glass_hint_button")
                                ) {
                                    Text("Enable Liquid Glass")
                                }
                                TextButton(
                                    onClick = { glassHintDismissed = true },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Not now")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WallpaperLivePreviewCard(
    wallpaper: WallpaperConfig,
    isGlassActive: Boolean,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(168.dp)
            .clip(RoundedCornerShape(20.dp))
            .border(1.dp, cs.outlineVariant.copy(alpha = 0.65f), RoundedCornerShape(20.dp))
    ) {
        WallpaperBackdropLayer(
            wallpaper = wallpaper,
            showWallpaper = wallpaper.isActive,
            isPreview = true,
            modifier = Modifier.fillMaxSize()
        )

        // Miniature HabitFlow UI overlay showing real legibility over the chosen wallpaper
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = cs.surface.copy(alpha = if (isGlassActive) 0.72f else 0.88f),
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = if (wallpaper.isActive) "LIVE PREVIEW" else "DEFAULT CANVAS",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                if (wallpaper.isActive) {
                    Surface(
                        shape = CircleShape,
                        color = cs.primaryContainer.copy(alpha = 0.90f)
                    ) {
                        Text(
                            text = wallpaper.displayScope.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Sample translucent/solid habit card inside preview
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cs.surfaceContainerLow.copy(alpha = if (isGlassActive) 0.72f else 0.92f),
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(cs.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.SelfImprovement,
                                contentDescription = null,
                                tint = cs.onPrimaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Morning Focus",
                                style = MaterialTheme.typography.labelLarge,
                                color = cs.onSurface
                            )
                            Text(
                                text = "Blur ${wallpaper.blurRadiusDp.roundToInt()}dp • Scrim ${(wallpaper.effectiveDimming(LocalIsDarkTheme.current) * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = cs.primary,
                        modifier = Modifier.size(26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = null,
                                tint = cs.onPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WallpaperThumbnailTile(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    content: @Composable () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = if (selected) cs.primary else cs.outlineVariant.copy(alpha = 0.7f),
                shape = shape
            )
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        content()

        // Bottom gradient scrim for legible tile caption
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.45f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = 0.62f)
                    )
                )
        )

        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(cs.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Selected",
                    tint = cs.onPrimary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun describeActiveWallpaper(wallpaper: WallpaperConfig): String = when (wallpaper.sourceType) {
    WallpaperSourceType.NONE -> "Default"
    WallpaperSourceType.CURATED_ART -> WallpaperCatalog.findArt(wallpaper.presetId).name
    WallpaperSourceType.MESH_GRADIENT -> WallpaperCatalog.findMesh(wallpaper.presetId).name
    WallpaperSourceType.GEOMETRIC_PATTERN -> WallpaperCatalog.findPattern(wallpaper.presetId).name
    WallpaperSourceType.SOLID -> WallpaperCatalog.solidTones.firstOrNull { it.argb == wallpaper.solidColorArgb }?.name ?: "Solid Tone"
    WallpaperSourceType.CUSTOM_PHOTO -> "Gallery Photo"
}
