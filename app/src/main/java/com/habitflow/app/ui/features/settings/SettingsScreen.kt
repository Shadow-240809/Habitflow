@file:OptIn(ExperimentalLayoutApi::class)
package com.habitflow.app.ui.features.settings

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
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.habitflow.app.data.HabitTimeFormatter
import com.habitflow.app.data.backup.HabitFlowBackupManager
import com.habitflow.app.data.db.HabitEntity
import com.habitflow.app.notification.ReminderScheduler
import com.habitflow.app.ui.HabitWithStats
import com.habitflow.app.ui.components.CompactIconBadge
import com.habitflow.app.ui.components.EditorialScreenHeader
import com.habitflow.app.ui.components.ExpressiveWavyLinearProgressIndicator
import com.habitflow.app.ui.components.HabitFlowOptionStrip
import com.habitflow.app.ui.components.HeroHabitCheckButton
import com.habitflow.app.ui.components.LoadingStateCard
import com.habitflow.app.ui.components.MetricBadge
import com.habitflow.app.ui.components.OptionStripItem
import com.habitflow.app.ui.features.habits.ArchivedHabitsDialog
import com.habitflow.app.ui.glass.HabitCard
import com.habitflow.app.ui.glass.HabitFlowGlassChip
import com.habitflow.app.ui.glass.HabitFlowGlassIconButton
import com.habitflow.app.ui.glass.habitFlowScrollEdgeEffect
import com.habitflow.app.ui.theme.AnimationLevel
import com.habitflow.app.ui.theme.Bounciness
import com.habitflow.app.ui.theme.CardStyle
import com.habitflow.app.ui.theme.ColorSource
import com.habitflow.app.ui.theme.ContrastLevel
import com.habitflow.app.ui.theme.DensityMode
import com.habitflow.app.ui.theme.HctSchemeGenerator
import com.habitflow.app.ui.theme.HapticStrength
import com.habitflow.app.ui.theme.LocalHabitSpacing
import com.habitflow.app.ui.theme.SEED_COLOR_PRESETS
import com.habitflow.app.ui.theme.ThemeConfig
import com.habitflow.app.ui.theme.ThemeMode
import com.habitflow.app.ui.theme.TypographyStyle
import com.habitflow.app.widget.HabitsWidgetProvider
import com.habitflow.app.widget.HeatmapWidgetProvider
import com.habitflow.app.widget.StatsWidgetProvider
import com.habitflow.app.widget.TodosWidgetProvider
import com.habitflow.app.widget.WaterWidgetProvider
import com.habitflow.app.widget.WidgetConfigActivity
import com.habitflow.app.widget.WidgetStylePrefs
import com.habitflow.app.widget.WidgetSyncHelper
import com.habitflow.app.widget.WidgetThemeChoice
import com.habitflow.app.ui.theme.WallpaperConfig
import com.habitflow.app.ui.theme.tabular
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
    archivedHabits: List<HabitWithStats> = emptyList(),
    onUnarchiveHabit: (HabitEntity) -> Unit = {},
    onImportThirdPartyUri: ((Uri) -> Unit)? = null,
    onConfigureAutoBackup: ((String, Uri?) -> Unit)? = null,
    contentModifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val spacing = LocalHabitSpacing.current
    val context = LocalContext.current
    var previewChecked by remember { mutableStateOf(false) }
    var showArchivedDialog by remember { mutableStateOf(false) }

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

    val externalImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportThirdPartyUri?.invoke(uri)
    }

    val autoBackupFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            val freq = if (themeConfig.autoBackupFrequency == "OFF") "DAILY" else themeConfig.autoBackupFrequency
            onConfigureAutoBackup?.invoke(freq, uri)
        }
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
            // Shared page header
            item(key = "settings_topbar") {
                EditorialScreenHeader(
                    eyebrow = "Customize and data",
                    title = "Settings",
                    leading = {
                        HabitFlowGlassIconButton(
                            onClick = onBack,
                            tintColor = cs.surfaceContainer,
                            contentColor = cs.onSurface,
                            modifier = Modifier.testTag("settings_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                    }
                )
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
                    ExpressiveWavyLinearProgressIndicator(
                        progress = if (previewChecked) 1f else 0.72f,
                        color = cs.primary,
                        trackColor = cs.surfaceContainerHighest.copy(alpha = 0.7f),
                        strokeWidth = 6.dp,
                        wavelength = 26.dp
                    )
                }
            }

            // GROUP 1: APPEARANCE (Typography, Shape, Density, Card Style)
            item(key = "settings_group_appearance") {
                SettingsGroupCard(icon = Icons.Rounded.Style, title = "Appearance") {
                    Text("Typography", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                    HabitFlowOptionStrip(
                        items = TypographyStyle.entries.map { style ->
                            val label = when (style) {
                                TypographyStyle.DEFAULT -> "Editorial"
                                TypographyStyle.GEOMETRIC -> "Geometric"
                                TypographyStyle.ROUNDED -> "Rounded"
                            }
                            OptionStripItem(id = style.name, label = label)
                        },
                        selectedId = themeConfig.typographyStyle.name,
                        onSelect = { id ->
                            val chosen = TypographyStyle.valueOf(id)
                            onUpdateTheme { it.copy(typographyStyle = chosen) }
                        }
                    )

                    GlassParamSlider(
                        label = "Corner roundness",
                        valueText = "${(themeConfig.cornerRoundness * 100).roundToInt()}%",
                        value = themeConfig.cornerRoundness,
                        onValueChange = { r -> onUpdateTheme { it.copy(cornerRoundness = r) } }
                    )

                    Text("Density", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                    HabitFlowOptionStrip(
                        items = DensityMode.entries.map { mode ->
                            OptionStripItem(
                                id = mode.name,
                                label = mode.name.lowercase().replaceFirstChar { it.uppercase() }
                            )
                        },
                        selectedId = themeConfig.densityMode.name,
                        onSelect = { id ->
                            val chosen = DensityMode.valueOf(id)
                            onUpdateTheme { it.copy(densityMode = chosen) }
                        }
                    )

                    Text("Card surface style", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                    HabitFlowOptionStrip(
                        items = CardStyle.entries.map { style ->
                            OptionStripItem(
                                id = style.name,
                                label = style.name.lowercase().replaceFirstChar { it.uppercase() }
                            )
                        },
                        selectedId = themeConfig.cardStyle.name,
                        onSelect = { id ->
                            val chosen = CardStyle.valueOf(id)
                            onUpdateTheme {
                                it.copy(
                                    cardStyle = chosen,
                                    glass = if (chosen == CardStyle.GLASS) it.glass.copy(enabled = true) else it.glass
                                )
                            }
                        }
                    )
                }
            }

            // GROUP 2: THEME (Light / Dark / System / AMOLED / Contrast)
            item(key = "settings_group_theme") {
                SettingsGroupCard(icon = Icons.Rounded.Palette, title = "Theme") {
                    Text("Mode", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                    HabitFlowOptionStrip(
                        items = ThemeMode.entries.map { mode ->
                            OptionStripItem(
                                id = mode.name,
                                label = mode.name.lowercase().replaceFirstChar { it.uppercase() },
                                tag = "settings_mode_${mode.name.lowercase()}"
                            )
                        },
                        selectedId = themeConfig.themeMode.name,
                        onSelect = { id ->
                            val chosen = ThemeMode.valueOf(id)
                            onUpdateTheme { it.copy(themeMode = chosen) }
                        }
                    )

                    SettingsToggleRow(
                        title = "Pure-black AMOLED",
                        subtitle = "True #000000 background in dark mode",
                        checked = themeConfig.pureBlackAmoled,
                        onCheckedChange = { amoled -> onUpdateTheme { it.copy(pureBlackAmoled = amoled) } },
                        testTag = "settings_amoled_toggle"
                    )

                    Text("Contrast level", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                    HabitFlowOptionStrip(
                        items = ContrastLevel.entries.map { level ->
                            OptionStripItem(
                                id = level.name,
                                label = level.name.lowercase().replaceFirstChar { it.uppercase() }
                            )
                        },
                        selectedId = themeConfig.contrastLevel.name,
                        onSelect = { id ->
                            val chosen = ContrastLevel.valueOf(id)
                            onUpdateTheme { it.copy(contrastLevel = chosen) }
                        }
                    )
                }
            }

            // GROUP 3: DYNAMIC & CUSTOM COLORS
            item(key = "settings_group_colors") {
                SettingsGroupCard(icon = Icons.Rounded.ColorLens, title = "Dynamic & Custom Colors") {
                    if (supportsDynamic) {
                        HabitFlowOptionStrip(
                            items = listOf(
                                OptionStripItem(id = ColorSource.CUSTOM.name, label = "Custom Palette"),
                                OptionStripItem(
                                    id = ColorSource.DYNAMIC.name,
                                    label = "Dynamic Wallpaper",
                                    tag = "settings_dynamic_color"
                                )
                            ),
                            selectedId = themeConfig.colorSource.name,
                            onSelect = { id ->
                                val chosen = ColorSource.valueOf(id)
                                onUpdateTheme { it.copy(colorSource = chosen) }
                            }
                        )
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
                    HabitFlowOptionStrip(
                        items = AnimationLevel.entries.map { level ->
                            OptionStripItem(
                                id = level.name,
                                label = level.name.lowercase().replaceFirstChar { it.uppercase() }
                            )
                        },
                        selectedId = themeConfig.animationLevel.name,
                        onSelect = { id ->
                            val chosen = AnimationLevel.valueOf(id)
                            onUpdateTheme { it.copy(animationLevel = chosen) }
                        }
                    )

                    Text("Spring feel", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                    HabitFlowOptionStrip(
                        items = Bounciness.entries.map { b ->
                            OptionStripItem(
                                id = b.name,
                                label = b.name.lowercase().replaceFirstChar { it.uppercase() }
                            )
                        },
                        selectedId = themeConfig.bounciness.name,
                        onSelect = { id ->
                            val chosen = Bounciness.valueOf(id)
                            onUpdateTheme { it.copy(bounciness = chosen) }
                        }
                    )

                    Text("Haptic feedback", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                    HabitFlowOptionStrip(
                        items = HapticStrength.entries.map { h ->
                            OptionStripItem(
                                id = h.name,
                                label = h.name.lowercase().replaceFirstChar { it.uppercase() }
                            )
                        },
                        selectedId = themeConfig.hapticStrength.name,
                        onSelect = { id ->
                            val chosen = HapticStrength.valueOf(id)
                            onUpdateTheme { it.copy(hapticStrength = chosen) }
                        }
                    )

                    TextButton(
                        onClick = { onUpdateTheme { it.copy(hasCompletedOnboarding = false) } },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Replay welcome onboarding")
                    }
                }
            }

            // GROUP 6A: STREAK LOGIC, TIME CUTOFF & FEEDBACK CUSTOMIZATION
            item(key = "settings_group_streak_logic") {
                SettingsGroupCard(icon = Icons.Rounded.Schedule, title = "Time Logic & Streak Engine") {
                    Text("Day cutoff hour (night owls)", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items((0..6).toList(), key = { it }) { cutoff ->
                            HabitFlowGlassChip(
                                selected = themeConfig.dayCutoffHour == cutoff,
                                onClick = { onUpdateTheme { it.copy(dayCutoffHour = cutoff) } },
                                label = HabitTimeFormatter.formatCutoffLabel(cutoff)
                            )
                        }
                    }
                    Text(
                        text = if (themeConfig.dayCutoffHour == 0) {
                            "Your new day starts right at midnight."
                        } else {
                            "Check-ins before ${HabitTimeFormatter.formatCutoffLabel(themeConfig.dayCutoffHour)} count toward the previous day."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )

                    Text("Week starts on", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                    HabitFlowOptionStrip(
                        items = listOf(
                            OptionStripItem("1", "Monday"),
                            OptionStripItem("6", "Saturday"),
                            OptionStripItem("7", "Sunday")
                        ),
                        selectedId = themeConfig.weekStartDay.toString(),
                        onSelect = { id ->
                            val dow = id.toIntOrNull() ?: 1
                            onUpdateTheme { it.copy(weekStartDay = dow) }
                        }
                    )

                    Text("Daily Focus goal", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                    HabitFlowOptionStrip(
                        items = listOf(30, 60, 90, 120).map { m -> OptionStripItem(m.toString(), "${m}m") },
                        selectedId = themeConfig.dailyFocusGoalMinutes.toString(),
                        onSelect = { id ->
                            val mins = id.toIntOrNull() ?: 60
                            onUpdateTheme { it.copy(dailyFocusGoalMinutes = mins) }
                        }
                    )

                    SettingsToggleRow(
                        title = "Second Chances",
                        subtitle = "Earn 1 forgiving skip per 30 consecutive days (max 3)",
                        checked = themeConfig.secondChancesEnabled,
                        onCheckedChange = { enabled -> onUpdateTheme { it.copy(secondChancesEnabled = enabled) } }
                    )
                    SettingsToggleRow(
                        title = "Celebration confetti",
                        subtitle = "Burst confetti when completing all habits on a day",
                        checked = themeConfig.showConfetti,
                        onCheckedChange = { enabled -> onUpdateTheme { it.copy(showConfetti = enabled) } }
                    )
                    SettingsToggleRow(
                        title = "Completion chime sound",
                        subtitle = "Subtle audio feedback when checking off habits",
                        checked = themeConfig.playCompletionSound,
                        onCheckedChange = { enabled -> onUpdateTheme { it.copy(playCompletionSound = enabled) } }
                    )
                    SettingsToggleRow(
                        title = "Daily motivation quote",
                        subtitle = "Show curated focus quote strip at the top of Home",
                        checked = themeConfig.showDailyQuotes,
                        onCheckedChange = { enabled -> onUpdateTheme { it.copy(showDailyQuotes = enabled) } }
                    )
                    SettingsToggleRow(
                        title = "Compact habit cards",
                        subtitle = "Hide inline steppers/sub-step pills for denser scanning",
                        checked = themeConfig.compactHabitCards,
                        onCheckedChange = { enabled -> onUpdateTheme { it.copy(compactHabitCards = enabled) } }
                    )
                    SettingsToggleRow(
                        title = "7-day pills on habit cards",
                        subtitle = "Show interactive week check-in dots directly inside each card",
                        checked = themeConfig.showWeekStripOnCards,
                        onCheckedChange = { enabled -> onUpdateTheme { it.copy(showWeekStripOnCards = enabled) } }
                    )

                    if (archivedHabits.isNotEmpty()) {
                        FilledTonalButton(
                            onClick = { showArchivedDialog = true },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Archive, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Manage Archived Habits (${archivedHabits.size})")
                        }
                    }
                }
            }

            // GROUP 6B: ANDROID HOME SCREEN WIDGETS (with optional Liquid Glass toggle & theme)
            item(key = "settings_group_widgets") {
                var widgetStyle by remember { mutableStateOf(WidgetStylePrefs.loadGlobal(context)) }
                LaunchedEffect(themeConfig.widgetGlassEnabled) {
                    val synced = WidgetStylePrefs.loadGlobal(context).copy(glassEnabled = themeConfig.widgetGlassEnabled)
                    widgetStyle = synced
                }

                SettingsGroupCard(icon = Icons.Rounded.Widgets, title = "Home Screen Widgets") {
                    Text(
                        text = "Pin interactive HabitFlow widgets directly to your home screen and choose whether widgets use translucent Liquid Glass or solid Material surfaces.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )

                    SettingsToggleRow(
                        title = "Widget glass effect",
                        subtitle = if (widgetStyle.glassEnabled) {
                            "Frosted translucent shell, top specular sheen & rim border"
                        } else {
                            "Clean solid opaque widget card surfaces"
                        },
                        checked = widgetStyle.glassEnabled,
                        onCheckedChange = { enabled ->
                            val updated = widgetStyle.copy(glassEnabled = enabled)
                            widgetStyle = updated
                            WidgetStylePrefs.save(context, 0, updated)
                            onUpdateTheme { it.copy(widgetGlassEnabled = enabled) }
                            WidgetSyncHelper.notifyAllWidgets(context)
                        },
                        testTag = "settings_widget_glass_toggle"
                    )

                    Text("Widget theme", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                    HabitFlowOptionStrip(
                        items = WidgetThemeChoice.entries.map {
                            OptionStripItem(id = it.name, label = it.label.substringBefore(" "))
                        },
                        selectedId = widgetStyle.themeChoice.name,
                        onSelect = { id ->
                            val chosen = WidgetThemeChoice.valueOf(id)
                            val updated = widgetStyle.copy(themeChoice = chosen)
                            widgetStyle = updated
                            WidgetStylePrefs.save(context, 0, updated)
                            WidgetSyncHelper.notifyAllWidgets(context)
                        }
                    )

                    if (widgetStyle.glassEnabled) {
                        GlassParamSlider(
                            label = "Widget glass opacity",
                            valueText = "${widgetStyle.opacityPercent}%",
                            value = widgetStyle.opacityPercent.toFloat(),
                            valueRange = 25f..100f,
                            onValueChange = { pct ->
                                val clamped = pct.toInt().coerceIn(25, 100)
                                val updated = widgetStyle.copy(opacityPercent = clamped)
                                widgetStyle = updated
                                WidgetStylePrefs.save(context, 0, updated)
                                WidgetSyncHelper.notifyAllWidgets(context)
                            }
                        )
                    }

                    SettingsToggleRow(
                        title = "Widget border outline",
                        subtitle = if (widgetStyle.glassEnabled) "Prismatic specular edge highlight" else "Subtle hairline outline",
                        checked = widgetStyle.showBorder,
                        onCheckedChange = { borderOn ->
                            val updated = widgetStyle.copy(showBorder = borderOn)
                            widgetStyle = updated
                            WidgetStylePrefs.save(context, 0, updated)
                            WidgetSyncHelper.notifyAllWidgets(context)
                        }
                    )

                    OutlinedButton(
                        onClick = {
                            context.startActivity(Intent(context, WidgetConfigActivity::class.java))
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("settings_open_widget_customizer")
                    ) {
                        Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open Live Widget Customizer")
                    }

                    val widgetSpecs = listOf(
                        Triple("Today's Habits", HabitsWidgetProvider::class.java, "settings_pin_habits_widget"),
                        Triple("Hydration", WaterWidgetProvider::class.java, "settings_pin_water_widget"),
                        Triple("Streak Stats", StatsWidgetProvider::class.java, "settings_pin_stats_widget"),
                        Triple("Activity Heatmap", HeatmapWidgetProvider::class.java, "settings_pin_heatmap_widget"),
                        Triple("Tasks Checklist", TodosWidgetProvider::class.java, "settings_pin_todos_widget")
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        widgetSpecs.forEach { (label, providerCls, tag) ->
                            FilledTonalButton(
                                onClick = {
                                    WidgetSyncHelper.requestPinWidget(
                                        context = context,
                                        providerClass = providerCls
                                    ) { supported ->
                                        if (supported) {
                                            onMessage("Follow the launcher prompt to place $label widget")
                                        } else {
                                            onMessage("Long-press home screen -> Widgets -> HabitFlow -> $label")
                                        }
                                    }
                                },
                                modifier = Modifier.heightIn(min = 48.dp).testTag(tag)
                            ) {
                                Text(label)
                            }
                        }
                    }
                }
            }

            // GROUP 7: DATA & BACKUP (Offline JSON SAF + Importer + Auto-Backup)
            item(key = "settings_group_backup") {
                SettingsGroupCard(icon = Icons.Rounded.Backup, title = "Data & Offline Backup") {
                    Text(
                        text = "Export or restore full HabitFlow JSON snapshots, import CSV/ZIP exports from Loop, HabitKit, or HabitBull, or schedule automatic local backups.",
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

                    OutlinedButton(
                        onClick = { externalImportLauncher.launch(arrayOf("*/*")) },
                        enabled = !backupBusy && onImportThirdPartyUri != null,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Import CSV / Loop ZIP / HabitKit JSON")
                    }

                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))
                    Text("Automatic local folder backups", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                    HabitFlowOptionStrip(
                        items = listOf(
                            OptionStripItem("OFF", "Off"),
                            OptionStripItem("DAILY", "Daily"),
                            OptionStripItem("WEEKLY", "Weekly")
                        ),
                        selectedId = themeConfig.autoBackupFrequency,
                        onSelect = { freq ->
                            if (freq != "OFF" && themeConfig.autoBackupFolderUri.isBlank()) {
                                onMessage("Choose a backup folder first")
                                autoBackupFolderLauncher.launch(null)
                            } else {
                                onConfigureAutoBackup?.invoke(freq, null)
                            }
                        }
                    )
                    OutlinedButton(
                        onClick = { autoBackupFolderLauncher.launch(null) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp)
                    ) {
                        Text(
                            if (themeConfig.autoBackupFolderUri.isBlank()) "Select Auto-Backup Folder"
                            else "Change Auto-Backup Folder (Configured)"
                        )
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

    if (showArchivedDialog) {
        ArchivedHabitsDialog(
            archivedHabits = archivedHabits,
            onUnarchive = {
                onUnarchiveHabit(it)
                if (archivedHabits.size <= 1) showArchivedDialog = false
            },
            onDismiss = { showArchivedDialog = false }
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
    HabitCard(modifier = Modifier.fillMaxWidth(), useGlassWhenEnabled = true) {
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
