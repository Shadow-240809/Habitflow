@file:OptIn(ExperimentalLayoutApi::class)

package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.backup.HabitFlowBackupManager
import com.example.notification.ReminderScheduler
import com.example.ui.components.CompactIconBadge
import com.example.ui.components.HeroHabitCheckButton
import com.example.ui.components.LoadingStateCard
import com.example.ui.components.MetricBadge
import com.example.ui.components.RefinedLinearProgress
import com.example.ui.glass.HabitCard
import com.example.ui.glass.HabitFlowGlassIconButton
import com.example.ui.glass.habitFlowScrollEdgeEffect
import com.example.ui.theme.AnimationLevel
import com.example.ui.theme.Bounciness
import com.example.ui.theme.CardStyle
import com.example.ui.theme.ColorSource
import com.example.ui.theme.ContrastLevel
import com.example.ui.theme.DensityMode
import com.example.ui.theme.HctSchemeGenerator
import com.example.ui.theme.HapticStrength
import com.example.ui.theme.LocalHabitSpacing
import com.example.ui.theme.SEED_COLOR_PRESETS
import com.example.ui.theme.ThemeConfig
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.TypographyStyle
import com.example.widget.HabitsWidgetProvider
import com.example.widget.WaterWidgetProvider
import com.example.widget.WidgetSyncHelper
import com.example.ui.theme.WallpaperConfig
import com.example.ui.theme.tabular
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    themeConfig: ThemeConfig,
    onUpdateTheme: ((ThemeConfig) -> ThemeConfig) -> Unit,
    onSetUseExactAlarms: (Boolean) -> Unit,
    onMessage: (String) -> Unit,
    onOpenAbout: () -> Unit,
    onBack: () -> Unit,
    wallpaperBusy: Boolean = false,
    onSelectWallpaper: (WallpaperConfig) -> Unit = { wp -> onUpdateTheme { it.copy(wallpaper = wp) } },
    onImportGalleryWallpaper: (Uri) -> Unit = {},
    onClearCustomWallpaper: () -> Unit = {},
    onExtractWallpaperAccent: () -> Unit = {},
    pendingRestorePreview: HabitFlowBackupManager.ValidatedBackup? = null,
    backupBusy: Boolean = false,
    onExportBackupToUri: ((Uri) -> Unit)? = null,
    onInspectBackupFromUri: ((Uri) -> Unit)? = null,
    onConfirmRestoreBackup: ((Boolean) -> Unit)? = null,
    onDismissRestorePreview: (() -> Unit)? = null,
    contentModifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val spacing = LocalHabitSpacing.current
    val context = LocalContext.current
    var previewChecked by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportBackupToUri?.invoke(uri)
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onInspectBackupFromUri?.invoke(uri)
    }

    val (hue, sat, light) = remember(themeConfig.seedColorArgb) {
        HctSchemeGenerator.argbToHsl(themeConfig.seedColorArgb)
    }
    var hexInput by remember { mutableStateOf(HctSchemeGenerator.argbToHex(themeConfig.seedColorArgb)) }
    LaunchedEffect(themeConfig.seedColorArgb) {
        hexInput = HctSchemeGenerator.argbToHex(themeConfig.seedColorArgb)
    }

    val supportsDynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = contentModifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .testTag("settings_list"),
            contentPadding = PaddingValues(
                start = spacing.screenHorizontal,
                end = spacing.screenHorizontal,
                top = 8.dp,
                bottom = 44.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Bar
            item(key = "settings_topbar") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HabitFlowGlassIconButton(
                        onClick = onBack,
                        tintColor = cs.surfaceContainer,
                        contentColor = cs.onSurface,
                        modifier = Modifier.testTag("settings_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Column {
                        Text("CUSTOMIZE & DATA", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        Text("Settings", style = MaterialTheme.typography.headlineMedium, color = cs.onSurface)
                    }
                }
            }

            if (backupBusy || wallpaperBusy) {
                item(key = "settings_busy_banner") {
                    LoadingStateCard(
                        title = if (backupBusy) "Processing offline backup…" else "Applying wallpaper…",
                        subtitle = "Your habits, routines, and preferences stay local on this device."
                    )
                }
            }

            // Spatial Glass Live Preview Card at top of Settings
            item(key = "settings_live_preview") {
                HabitCard(
                    modifier = Modifier.fillMaxWidth().testTag("settings_live_preview"),
                    useGlassWhenEnabled = true
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            CompactIconBadge(icon = Icons.Rounded.SelfImprovement, accentColor = cs.primary)
                            Column {
                                Text("LIVE PREVIEW", style = MaterialTheme.typography.labelSmall, color = cs.primary)
                                Text("Morning Meditation", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                                Text("Daily • 12d streak", style = MaterialTheme.typography.bodySmall.tabular(), color = cs.onSurfaceVariant)
                            }
                        }
                        HeroHabitCheckButton(
                            checked = previewChecked,
                            accentColor = cs.primary,
                            habitTitle = "Preview habit",
                            onToggle = { previewChecked = !previewChecked },
                            size = 44.dp
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    RefinedLinearProgress(progress = if (previewChecked) 1f else 0.72f, height = 7.dp)
                }
            }

            // GROUP 1: APPEARANCE (Typography, Shape, Density, Card Style)
            item(key = "settings_group_appearance") {
                SettingsGroupCard(icon = Icons.Rounded.Style, title = "Appearance") {
                    Text("Typography", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TypographyStyle.entries.forEach { style ->
                            val label = when (style) {
                                TypographyStyle.DEFAULT -> "Editorial"
                                TypographyStyle.GEOMETRIC -> "Geometric"
                                TypographyStyle.ROUNDED -> "Rounded"
                            }
                            FilterChip(
                                selected = themeConfig.typographyStyle == style,
                                onClick = { onUpdateTheme { it.copy(typographyStyle = style) } },
                                label = { Text(label) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }

                    GlassParamSlider(
                        label = "Corner roundness",
                        valueText = "${(themeConfig.cornerRoundness * 100).roundToInt()}%",
                        value = themeConfig.cornerRoundness,
                        onValueChange = { r -> onUpdateTheme { it.copy(cornerRoundness = r) } }
                    )

                    Text("Density", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DensityMode.entries.forEach { mode ->
                            FilterChip(
                                selected = themeConfig.densityMode == mode,
                                onClick = { onUpdateTheme { it.copy(densityMode = mode) } },
                                label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }

                    Text("Card surface style", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CardStyle.entries.forEach { style ->
                            FilterChip(
                                selected = themeConfig.cardStyle == style,
                                onClick = {
                                    onUpdateTheme {
                                        it.copy(
                                            cardStyle = style,
                                            glass = if (style == CardStyle.GLASS) it.glass.copy(enabled = true) else it.glass
                                        )
                                    }
                                },
                                label = { Text(style.name.lowercase().replaceFirstChar { it.uppercase() }) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
            }

            // GROUP 2: THEME (Light / Dark / System / AMOLED / Contrast)
            item(key = "settings_group_theme") {
                SettingsGroupCard(icon = Icons.Rounded.Palette, title = "Theme") {
                    Text("Mode", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = themeConfig.themeMode == mode,
                                onClick = { onUpdateTheme { it.copy(themeMode = mode) } },
                                label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("settings_mode_${mode.name.lowercase()}")
                            )
                        }
                    }

                    SettingsToggleRow(
                        title = "Pure-black AMOLED",
                        subtitle = "True #000000 background in dark mode",
                        checked = themeConfig.pureBlackAmoled,
                        onCheckedChange = { amoled -> onUpdateTheme { it.copy(pureBlackAmoled = amoled) } },
                        testTag = "settings_amoled_toggle"
                    )

                    Text("Contrast level", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ContrastLevel.entries.forEach { level ->
                            FilterChip(
                                selected = themeConfig.contrastLevel == level,
                                onClick = { onUpdateTheme { it.copy(contrastLevel = level) } },
                                label = { Text(level.name.lowercase().replaceFirstChar { it.uppercase() }) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
            }

            // GROUP 3: DYNAMIC & CUSTOM COLORS
            item(key = "settings_group_colors") {
                SettingsGroupCard(icon = Icons.Rounded.ColorLens, title = "Dynamic & Custom Colors") {
                    if (supportsDynamic) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = themeConfig.colorSource == ColorSource.CUSTOM,
                                onClick = { onUpdateTheme { it.copy(colorSource = ColorSource.CUSTOM) } },
                                label = { Text("Custom Palette") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                            FilterChip(
                                selected = themeConfig.colorSource == ColorSource.DYNAMIC,
                                onClick = { onUpdateTheme { it.copy(colorSource = ColorSource.DYNAMIC) } },
                                label = { Text("Dynamic Wallpaper") },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("settings_dynamic_color")
                            )
                        }
                    }

                    if (themeConfig.colorSource == ColorSource.CUSTOM || !supportsDynamic) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(SEED_COLOR_PRESETS, key = { it.name }) { preset ->
                                val selected = themeConfig.seedColorArgb == preset.argb
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(preset.color)
                                        .border(
                                            width = if (selected) 3.dp else 1.dp,
                                            color = if (selected) cs.onSurface else cs.outlineVariant,
                                            shape = CircleShape
                                        )
                                        .clickable(role = Role.Button) {
                                            onUpdateTheme {
                                                it.copy(colorSource = ColorSource.CUSTOM, seedColorArgb = preset.argb)
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(Icons.Rounded.Check, contentDescription = preset.name, tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }

                        GlassParamSlider(
                            label = "Hue",
                            valueText = "${hue.roundToInt()}°",
                            value = hue,
                            valueRange = 0f..360f,
                            onValueChange = { newH ->
                                val argb = HctSchemeGenerator.hslToArgb(newH, sat, light)
                                onUpdateTheme { it.copy(colorSource = ColorSource.CUSTOM, seedColorArgb = argb) }
                            }
                        )
                        GlassParamSlider(
                            label = "Saturation",
                            valueText = "${(sat * 100).roundToInt()}%",
                            value = sat,
                            onValueChange = { newS ->
                                val argb = HctSchemeGenerator.hslToArgb(hue, newS, light)
                                onUpdateTheme { it.copy(colorSource = ColorSource.CUSTOM, seedColorArgb = argb) }
                            }
                        )
                        GlassParamSlider(
                            label = "Lightness",
                            valueText = "${(light * 100).roundToInt()}%",
                            value = light,
                            valueRange = 0.15f..0.85f,
                            onValueChange = { newL ->
                                val argb = HctSchemeGenerator.hslToArgb(hue, sat, newL)
                                onUpdateTheme { it.copy(colorSource = ColorSource.CUSTOM, seedColorArgb = argb) }
                            }
                        )

                        OutlinedTextField(
                            value = hexInput,
                            onValueChange = { input ->
                                hexInput = input.take(7)
                                HctSchemeGenerator.parseHexToArgb(input)?.let { parsed ->
                                    onUpdateTheme { it.copy(colorSource = ColorSource.CUSTOM, seedColorArgb = parsed) }
                                }
                            },
                            label = { Text("Seed Hex Color") },
                            placeholder = { Text("#3B4CCA") },
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // GROUP 4: WALLPAPER & BACKDROP STUDIO
            item(key = "settings_group_wallpaper") {
                WallpaperSettingsSection(
                    themeConfig = themeConfig,
                    wallpaperBusy = wallpaperBusy,
                    onSelectWallpaper = onSelectWallpaper,
                    onImportGalleryPhoto = onImportGalleryWallpaper,
                    onClearCustomPhoto = onClearCustomWallpaper,
                    onExtractAccent = onExtractWallpaperAccent,
                    onUpdateTheme = onUpdateTheme
                )
            }

            // GROUP 5: SELECTIVE LIQUID GLASS
            item(key = "settings_group_glass") {
                GlassSettingsSection(
                    themeConfig = themeConfig,
                    onUpdateTheme = onUpdateTheme,
                    onMessage = onMessage
                )
            }

            // GROUP 5: NOTIFICATIONS
            item(key = "settings_group_notifications") {
                SettingsGroupCard(icon = Icons.Rounded.Alarm, title = "Notifications") {
                    SettingsToggleRow(
                        title = "Exact-time alarms (optional)",
                        subtitle = "Uses battery-friendly WorkManager by default; enable for minute-exact reminders",
                        checked = themeConfig.useExactAlarms,
                        onCheckedChange = { enable ->
                            if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !ReminderScheduler.canScheduleExactAlarms(context)) {
                                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                runCatching { context.startActivity(intent) }
                                onMessage("Grant Alarms & Reminders permission, then re-enable")
                            } else {
                                onSetUseExactAlarms(enable)
                                onMessage(if (enable) "Exact alarms enabled" else "Switched to WorkManager scheduling")
                            }
                        },
                        testTag = "settings_exact_alarm_toggle"
                    )
                }
            }

            // GROUP 6: HABIT PREFERENCES, MOTION & HAPTICS
            item(key = "settings_group_habit_prefs") {
                SettingsGroupCard(icon = Icons.Rounded.Tune, title = "Habit & Motion Preferences") {
                    OutlinedTextField(
                        value = themeConfig.userName,
                        onValueChange = { name ->
                            if (name.length <= 32) onUpdateTheme { it.copy(userName = name) }
                        },
                        label = { Text("Greeting name (optional)") },
                        placeholder = { Text("Shown on Home header") },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Motion level", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AnimationLevel.entries.forEach { level ->
                            FilterChip(
                                selected = themeConfig.animationLevel == level,
                                onClick = { onUpdateTheme { it.copy(animationLevel = level) } },
                                label = { Text(level.name.lowercase().replaceFirstChar { it.uppercase() }) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }

                    Text("Spring feel", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Bounciness.entries.forEach { b ->
                            FilterChip(
                                selected = themeConfig.bounciness == b,
                                onClick = { onUpdateTheme { it.copy(bounciness = b) } },
                                label = { Text(b.name.lowercase().replaceFirstChar { it.uppercase() }) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }

                    Text("Haptic feedback", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HapticStrength.entries.forEach { h ->
                            FilterChip(
                                selected = themeConfig.hapticStrength == h,
                                onClick = { onUpdateTheme { it.copy(hapticStrength = h) } },
                                label = { Text(h.name.lowercase().replaceFirstChar { it.uppercase() }) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }

                    TextButton(
                        onClick = { onUpdateTheme { it.copy(hasCompletedOnboarding = false) } },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Replay welcome onboarding")
                    }
                }
            }

            // GROUP 6B: ANDROID HOME SCREEN WIDGETS
            item(key = "settings_group_widgets") {
                SettingsGroupCard(icon = Icons.Rounded.Widgets, title = "Home Screen Widgets") {
                    Text(
                        text = "Add HabitFlow widgets directly to your phone's home screen to check off habits and log water in one tap without opening the app.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = {
                                WidgetSyncHelper.requestPinWidget(
                                    context = context,
                                    providerClass = HabitsWidgetProvider::class.java
                                ) { supported ->
                                    if (supported) {
                                        onMessage("Follow the launcher prompt to place Today's Habits widget")
                                    } else {
                                        onMessage("Long-press your home screen -> Widgets -> HabitFlow to add Today's Habits")
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("settings_pin_habits_widget")
                        ) {
                            Text("Today's Habits")
                        }
                        FilledTonalButton(
                            onClick = {
                                WidgetSyncHelper.requestPinWidget(
                                    context = context,
                                    providerClass = WaterWidgetProvider::class.java
                                ) { supported ->
                                    if (supported) {
                                        onMessage("Follow the launcher prompt to place Hydration widget")
                                    } else {
                                        onMessage("Long-press your home screen -> Widgets -> HabitFlow to add Hydration")
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("settings_pin_water_widget")
                        ) {
                            Text("Hydration")
                        }
                    }
                }
            }

            // GROUP 7: DATA & BACKUP (Offline JSON SAF)
            item(key = "settings_group_backup") {
                SettingsGroupCard(icon = Icons.Rounded.Backup, title = "Data & Offline Backup") {
                    Text(
                        text = "Export or import all habits, check-ins, routines, tasks, water logs, and theme preferences as a local JSON file.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { exportLauncher.launch(HabitFlowBackupManager.suggestedFileName()) },
                            enabled = !backupBusy && onExportBackupToUri != null,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("settings_export_backup_button")
                        ) {
                            Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export JSON")
                        }
                        OutlinedButton(
                            onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                            enabled = !backupBusy && onInspectBackupFromUri != null,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("settings_import_backup_button")
                        ) {
                            Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Import JSON")
                        }
                    }
                }
            }

            // GROUP 8: PRIVACY
            item(key = "settings_group_privacy") {
                SettingsGroupCard(icon = Icons.Rounded.Lock, title = "Privacy") {
                    Text(
                        text = "HabitFlow is 100% offline-first. No accounts, no analytics trackers, and no background cloud syncing. Your habits and schedules remain exclusively on your device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }

            // GROUP 9: ABOUT HABITFLOW
            item(key = "settings_group_about") {
                HabitCard(
                    modifier = Modifier.fillMaxWidth().testTag("settings_about_button"),
                    useGlassWhenEnabled = true,
                    onClick = onOpenAbout
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            CompactIconBadge(icon = Icons.Rounded.Info, accentColor = cs.primary, size = 38.dp, iconSize = 18.dp)
                            Column {
                                Text("About HabitFlow", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                                Text("Version 3.0 • Open-source licenses & credits", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                            }
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Open About", tint = cs.onSurfaceVariant)
                    }
                }
            }
        }
    }

    // Validated Backup Restore Preview Dialog
    if (pendingRestorePreview != null) {
        val summary = pendingRestorePreview.summary
        var restoreTheme by remember(pendingRestorePreview) { mutableStateOf(summary.includesThemeConfig) }

        AlertDialog(
            onDismissRequest = { onDismissRestorePreview?.invoke() },
            title = { Text("Restore Backup?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "This replaces your current local HabitFlow records atomically. Export a backup first if you want to keep today's state.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurface
                    )
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = cs.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Format v${summary.formatVersion} • ${summary.createdAtIso}", style = MaterialTheme.typography.labelSmall, color = cs.primary)
                            Text("• ${summary.habitCount} habits & ${summary.completionCount} check-ins", style = MaterialTheme.typography.bodySmall)
                            Text("• ${summary.routineCount} routine steps", style = MaterialTheme.typography.bodySmall)
                            Text("• ${summary.taskCount} tasks", style = MaterialTheme.typography.bodySmall)
                            Text("• ${summary.waterLogCount} water log entries", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    if (summary.includesThemeConfig) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { restoreTheme = !restoreTheme }
                        ) {
                            Checkbox(checked = restoreTheme, onCheckedChange = { restoreTheme = it })
                            Text("Also restore theme & appearance settings", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { onConfirmRestoreBackup?.invoke(restoreTheme) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("settings_confirm_restore_button")
                ) {
                    Text("Restore")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { onDismissRestorePreview?.invoke() },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SettingsGroupCard(
    icon: ImageVector,
    title: String,
    content: @Composable () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    HabitCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CompactIconBadge(icon = icon, accentColor = cs.primary, size = 34.dp, iconSize = 18.dp)
                Text(text = title, style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
            }
            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.55f))
            content()
        }
    }
}
