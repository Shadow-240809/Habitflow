package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import com.example.ui.components.CompactIconBadge
import com.example.ui.components.GeometricOnboardingArtwork
import com.example.ui.components.HabitFlowBrandBadge
import com.example.ui.components.MetricBadge
import com.example.ui.components.OnboardingArtType
import com.example.ui.components.RefinedLinearProgress
import com.example.ui.components.SegmentedProgressStrip
import com.example.ui.glass.HabitCard
import com.example.ui.glass.HabitFlowGlassButton
import com.example.ui.glass.HabitFlowGlassIconButton
import com.example.ui.glass.HabitFlowGlassSegmentedControl
import com.example.ui.theme.ColorSource
import com.example.ui.theme.GlassStyleMode
import com.example.ui.theme.HctSchemeGenerator
import com.example.ui.theme.LocalDomainColors
import com.example.ui.theme.LocalHabitMotion
import com.example.ui.theme.SEED_COLOR_PRESETS
import com.example.ui.theme.ThemeConfig
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.TypographyStyle
import com.example.ui.theme.WallpaperSourceType
import com.example.ui.theme.tabular

private val FOCUS_AREA_OPTIONS = listOf(
    "Mindfulness" to "Quiet mornings & reflection",
    "Movement" to "Strength, mobility & walks",
    "Reading" to "Daily pages & curiosity",
    "Deep Work" to "Distraction-free focus blocks",
    "Sleep" to "Consistent evening wind-down"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    themeConfig: ThemeConfig,
    onUpdateTheme: ((ThemeConfig) -> ThemeConfig) -> Unit,
    onFinish: (userName: String, focusAreas: List<String>) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val domain = LocalDomainColors.current
    val motion = LocalHabitMotion.current
    val context = LocalContext.current

    var step by rememberSaveable { mutableIntStateOf(0) }
    var userName by rememberSaveable { mutableStateOf(themeConfig.userName) }
    var selectedFocusAreas by rememberSaveable {
        mutableStateOf(themeConfig.focusAreas)
    }
    var notificationPermissionGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationPermissionGranted = granted
    }

    val totalSteps = 6

    BackHandler(enabled = step > 0) {
        step = (step - 1).coerceAtLeast(0)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // Top Bar: Back + Progress + Skip
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (step > 0) {
                    HabitFlowGlassIconButton(
                        onClick = { step-- },
                        tintColor = cs.surfaceContainer,
                        contentColor = cs.onSurface,
                        modifier = Modifier.testTag("onboarding_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Previous step"
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(48.dp))
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f).padding(horizontal = 12.dp)
                ) {
                    Text(
                        text = "Step ${step + 1} of $totalSteps",
                        style = MaterialTheme.typography.labelMedium.tabular(),
                        color = cs.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    SegmentedProgressStrip(
                        completed = step + 1,
                        total = totalSteps,
                        height = 5.dp,
                        modifier = Modifier.fillMaxWidth(0.8f)
                    )
                }

                TextButton(
                    onClick = { onFinish(userName, selectedFocusAreas) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("onboarding_skip_button")
                ) {
                    Text("Skip", style = MaterialTheme.typography.labelLarge)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Animated Step Body
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        if (motion.isOff) {
                            fadeIn(motion.fastEffectsSpec()) togetherWith fadeOut(motion.fastEffectsSpec())
                        } else {
                            val dir = if (targetState >= initialState) 1 else -1
                            (slideInHorizontally(motion.spatialSpec()) { dir * (it / 4) } + fadeIn(motion.fastEffectsSpec())) togetherWith
                                (slideOutHorizontally(motion.spatialSpec()) { -dir * (it / 4) } + fadeOut(motion.fastEffectsSpec()))
                        }
                    },
                    label = "onboarding_step_content"
                ) { currentStep ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        when (currentStep) {
                            0 -> OnboardingWelcomeStep()
                            1 -> OnboardingPersonalizeStep(
                                userName = userName,
                                onNameChange = { userName = it }
                            )
                            2 -> OnboardingFocusStep(
                                selected = selectedFocusAreas,
                                onToggle = { area ->
                                    selectedFocusAreas = if (area in selectedFocusAreas) {
                                        selectedFocusAreas - area
                                    } else {
                                        selectedFocusAreas + area
                                    }
                                }
                            )
                            3 -> OnboardingAppearanceStudioStep(
                                themeConfig = themeConfig,
                                onUpdateTheme = onUpdateTheme
                            )
                            4 -> OnboardingNotificationsStep(
                                permissionGranted = notificationPermissionGranted,
                                onRequestPermission = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        notificationPermissionGranted = true
                                    }
                                }
                            )
                            else -> OnboardingFinalSetupStep(
                                userName = userName,
                                focusCount = selectedFocusAreas.size,
                                themeConfig = themeConfig,
                                notificationsEnabled = notificationPermissionGranted,
                                domainSuccess = domain.success
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }

            // Primary Bottom Action
            Spacer(modifier = Modifier.height(8.dp))
            HabitFlowGlassButton(
                onClick = {
                    if (step < totalSteps - 1) {
                        step++
                    } else {
                        onFinish(userName, selectedFocusAreas)
                    }
                },
                shape = CircleShape,
                tintColor = cs.primary,
                contentColor = cs.onPrimary,
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag(if (step < totalSteps - 1) "onboarding_next_button" else "onboarding_finish_button")
            ) {
                Text(
                    text = when (step) {
                        0 -> "Get Started"
                        totalSteps - 1 -> "Enter HabitFlow"
                        else -> "Continue"
                    },
                    style = MaterialTheme.typography.titleSmall
                )
            }
        }
    }
}

@Composable
private fun OnboardingWelcomeStep() {
    val cs = MaterialTheme.colorScheme
    Spacer(modifier = Modifier.height(12.dp))
    HabitFlowBrandBadge(size = 112.dp, bouncy = true)
    Spacer(modifier = Modifier.height(8.dp))
    Text(
        text = "HabitFlow",
        style = MaterialTheme.typography.labelMedium,
        color = cs.primary
    )
    Text(
        text = "A calm workspace for daily consistency",
        style = MaterialTheme.typography.headlineLarge,
        color = cs.onSurface,
        textAlign = TextAlign.Center
    )
    Text(
        text = "Track meaningful habits, structure daily routines, stay hydrated, and organize tasks — completely offline on your device.",
        style = MaterialTheme.typography.bodyLarge,
        color = cs.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 8.dp)
    )
    Spacer(modifier = Modifier.height(4.dp))
    HabitCard(
        modifier = Modifier.fillMaxWidth(),
        useGlassWhenEnabled = true
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OnboardingValueRow("Clarity first", "See what matters today without noisy clutter.")
            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.55f))
            OnboardingValueRow("Fully customizable", "Tailor colors, typography, shape, and optional glass.")
            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.55f))
            OnboardingValueRow("Private & offline", "Your data stays on your device with JSON backup.")
        }
    }
}

@Composable
private fun OnboardingValueRow(title: String, subtitle: String) {
    val cs = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = title, style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
        Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
    }
}

@Composable
private fun OnboardingPersonalizeStep(
    userName: String,
    onNameChange: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Spacer(modifier = Modifier.height(8.dp))
    GeometricOnboardingArtwork(type = OnboardingArtType.PERSONAL_HORIZON, size = 152.dp)
    Text(
        text = "Make it yours",
        style = MaterialTheme.typography.headlineMedium,
        color = cs.onSurface,
        textAlign = TextAlign.Center
    )
    Text(
        text = "Add your name for a quiet daily greeting on your Home dashboard. You can change or clear this anytime in Settings.",
        style = MaterialTheme.typography.bodyMedium,
        color = cs.onSurfaceVariant,
        textAlign = TextAlign.Center
    )
    OutlinedTextField(
        value = userName,
        onValueChange = { if (it.length <= 32) onNameChange(it) },
        label = { Text("Your name (optional)") },
        placeholder = { Text("e.g., Alex") },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("onboarding_name_input")
    )
    val previewName = userName.trim()
    HabitCard(
        modifier = Modifier.fillMaxWidth(),
        useGlassWhenEnabled = true
    ) {
        Text(
            text = "DASHBOARD PREVIEW",
            style = MaterialTheme.typography.labelSmall,
            color = cs.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = if (previewName.isNotEmpty()) "Good morning, $previewName" else "Good morning",
            style = MaterialTheme.typography.headlineSmall,
            color = cs.onSurface
        )
        Text(
            text = "Ready for a steady day ahead.",
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OnboardingFocusStep(
    selected: List<String>,
    onToggle: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    GeometricOnboardingArtwork(type = OnboardingArtType.HABIT_MATRIX, size = 144.dp)
    Text(
        text = "Choose your focus areas",
        style = MaterialTheme.typography.headlineMedium,
        color = cs.onSurface,
        textAlign = TextAlign.Center
    )
    Text(
        text = "Select the areas you want to focus on. Your workspace starts completely clean so you can add your own habits anytime.",
        style = MaterialTheme.typography.bodyMedium,
        color = cs.onSurfaceVariant,
        textAlign = TextAlign.Center
    )
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        FOCUS_AREA_OPTIONS.forEach { (area, desc) ->
            val isSelected = area in selected
            Surface(
                onClick = { onToggle(area) },
                shape = MaterialTheme.shapes.medium,
                color = if (isSelected) cs.primaryContainer.copy(alpha = 0.65f) else cs.surfaceContainerLow,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isSelected) cs.primary else cs.outlineVariant.copy(alpha = 0.7f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .testTag("onboarding_focus_${area.lowercase().replace(' ', '_')}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = area,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (isSelected) cs.onPrimaryContainer else cs.onSurface
                        )
                        Text(
                            text = desc,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isSelected) cs.onPrimaryContainer.copy(alpha = 0.8f) else cs.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (isSelected) cs.primary else cs.surfaceContainerHigh,
                        modifier = Modifier.size(26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = cs.onPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OnboardingAppearanceStudioStep(
    themeConfig: ThemeConfig,
    onUpdateTheme: ((ThemeConfig) -> ThemeConfig) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val supportsDynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val (hue, sat, light) = remember(themeConfig.seedColorArgb) {
        HctSchemeGenerator.argbToHsl(themeConfig.seedColorArgb)
    }

    Text(
        text = "Customize your look",
        style = MaterialTheme.typography.headlineMedium,
        color = cs.onSurface,
        textAlign = TextAlign.Center
    )
    Text(
        text = "Dial in your palette, light or dark mode, typography, and optional Liquid Glass with live preview.",
        style = MaterialTheme.typography.bodyMedium,
        color = cs.onSurfaceVariant,
        textAlign = TextAlign.Center
    )

    // Live Preview Card (uses selective glass when user opts in!)
    HabitCard(
        modifier = Modifier.fillMaxWidth(),
        useGlassWhenEnabled = true
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CompactIconBadge(
                    icon = Icons.Rounded.SelfImprovement,
                    accentColor = cs.primary
                )
                Column {
                    Text(
                        text = "Morning Meditation",
                        style = MaterialTheme.typography.titleSmall,
                        color = cs.onSurface
                    )
                    Text(
                        text = "Daily • 07:30",
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = cs.onSurfaceVariant
                    )
                }
            }
            MetricBadge(
                label = "12d streak",
                containerColor = cs.primaryContainer,
                contentColor = cs.onPrimaryContainer
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        RefinedLinearProgress(progress = 0.75f, height = 7.dp)
    }

    // Color Source & Curated Swatches
    HabitCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Color Palette",
                style = MaterialTheme.typography.titleSmall,
                color = cs.onSurface
            )
            if (supportsDynamic) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = themeConfig.colorSource == ColorSource.CUSTOM,
                        onClick = { onUpdateTheme { it.copy(colorSource = ColorSource.CUSTOM) } },
                        label = { Text("Custom Seed") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                    FilterChip(
                        selected = themeConfig.colorSource == ColorSource.DYNAMIC,
                        onClick = { onUpdateTheme { it.copy(colorSource = ColorSource.DYNAMIC) } },
                        label = { Text("Dynamic Wallpaper") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            if (themeConfig.colorSource == ColorSource.CUSTOM || !supportsDynamic) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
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
                                        it.copy(
                                            colorSource = ColorSource.CUSTOM,
                                            seedColorArgb = preset.argb
                                        )
                                    }
                                }
                                .testTag("onboarding_color_${preset.name}"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = preset.name,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // Hue fine-tuning slider right inside onboarding for full customizability
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Custom Hue", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                        Text(
                            HctSchemeGenerator.argbToHex(themeConfig.seedColorArgb),
                            style = MaterialTheme.typography.labelMedium.tabular(),
                            color = cs.primary
                        )
                    }
                    Slider(
                        value = hue,
                        onValueChange = { newHue ->
                            val argb = HctSchemeGenerator.hslToArgb(
                                h = newHue,
                                s = sat.coerceAtLeast(0.45f),
                                l = light.coerceIn(0.38f, 0.52f)
                            )
                            onUpdateTheme { it.copy(colorSource = ColorSource.CUSTOM, seedColorArgb = argb) }
                        },
                        valueRange = 0f..360f
                    )
                }
            }

            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))

            // Theme Mode
            Text("Theme Mode", style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = themeConfig.themeMode == mode,
                        onClick = { onUpdateTheme { it.copy(themeMode = mode) } },
                        label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            // Typography Style
            Text("Typography", style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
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

            // Quick Wallpaper Backdrop selector (full studio available in Settings)
            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))
            Text("Wallpaper Backdrop", style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val quickOptions = listOf(
                    Triple("Default", WallpaperSourceType.NONE, "none"),
                    Triple("Alpine Mist", WallpaperSourceType.CURATED_ART, "alpine_mist"),
                    Triple("Botanical", WallpaperSourceType.CURATED_ART, "botanical_canopy"),
                    Triple("Nordic Aurora", WallpaperSourceType.MESH_GRADIENT, "mesh_aurora"),
                    Triple("Topographic", WallpaperSourceType.GEOMETRIC_PATTERN, "pattern_topo")
                )
                items(quickOptions, key = { "${it.second.name}_${it.third}" }) { (label, source, id) ->
                    val selected = if (source == WallpaperSourceType.NONE) {
                        themeConfig.wallpaper.sourceType == WallpaperSourceType.NONE
                    } else {
                        themeConfig.wallpaper.sourceType == source && themeConfig.wallpaper.presetId == id
                    }
                    FilterChip(
                        selected = selected,
                        onClick = {
                            onUpdateTheme { cfg ->
                                cfg.copy(
                                    wallpaper = cfg.wallpaper.copy(
                                        sourceType = source,
                                        presetId = if (source == WallpaperSourceType.NONE) cfg.wallpaper.presetId else id
                                    )
                                )
                            }
                        },
                        label = { Text(label) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("onboarding_wallpaper_$id")
                    )
                }
            }

            // Opt-in Selective Liquid Glass (OFF by default)
            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = "Selective Liquid Glass",
                        style = MaterialTheme.typography.titleSmall,
                        color = cs.onSurface
                    )
                    Text(
                        text = "Optional frosted refraction on floating navigation & overlays.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
                Switch(
                    checked = themeConfig.glass.enabled,
                    onCheckedChange = { enabled ->
                        onUpdateTheme {
                            it.copy(glass = it.glass.copy(enabled = enabled))
                        }
                    },
                    modifier = Modifier.testTag("onboarding_glass_toggle")
                )
            }
            if (themeConfig.glass.enabled) {
                HabitFlowGlassSegmentedControl(
                    options = listOf(
                        GlassStyleMode.REGULAR.name to GlassStyleMode.REGULAR.label,
                        GlassStyleMode.CLEAR.name to GlassStyleMode.CLEAR.label
                    ),
                    selectedId = themeConfig.glass.styleMode.name,
                    onSelect = { id ->
                        val mode = runCatching { GlassStyleMode.valueOf(id) }.getOrDefault(GlassStyleMode.REGULAR)
                        onUpdateTheme { it.copy(glass = it.glass.copy(styleMode = mode)) }
                    }
                )
            }
        }
    }
}

@Composable
private fun OnboardingNotificationsStep(
    permissionGranted: Boolean,
    onRequestPermission: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val domain = LocalDomainColors.current

    Spacer(modifier = Modifier.height(8.dp))
    GeometricOnboardingArtwork(type = OnboardingArtType.QUIET_REMINDERS, size = 152.dp)
    Text(
        text = "Gentle on-device reminders",
        style = MaterialTheme.typography.headlineMedium,
        color = cs.onSurface,
        textAlign = TextAlign.Center
    )
    Text(
        text = "Enable optional reminders for specific habits and routines. Notifications are scheduled locally — no push servers, no noise.",
        style = MaterialTheme.typography.bodyMedium,
        color = cs.onSurfaceVariant,
        textAlign = TextAlign.Center
    )

    HabitCard(
        modifier = Modifier.fillMaxWidth(),
        useGlassWhenEnabled = true
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CompactIconBadge(
                icon = if (permissionGranted) Icons.Rounded.Check else Icons.Rounded.NotificationsActive,
                accentColor = if (permissionGranted) domain.success else cs.primary
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (permissionGranted) "Reminders ready" else "Allow notifications",
                    style = MaterialTheme.typography.titleSmall,
                    color = cs.onSurface
                )
                Text(
                    text = if (permissionGranted) {
                        "You can configure per-habit & routine times anytime."
                    } else {
                        "Tap below to allow gentle scheduled reminders."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }
        }
        if (!permissionGranted) {
            Spacer(modifier = Modifier.height(14.dp))
            FilledTonalButton(
                onClick = onRequestPermission,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("onboarding_allow_notifications")
            ) {
                Text("Enable Reminders")
            }
        }
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = cs.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = cs.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "100% offline-first. All habits, logs, and reminders stay privately on your phone.",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun OnboardingFinalSetupStep(
    userName: String,
    focusCount: Int,
    themeConfig: ThemeConfig,
    notificationsEnabled: Boolean,
    domainSuccess: Color
) {
    val cs = MaterialTheme.colorScheme
    Spacer(modifier = Modifier.height(10.dp))
    GeometricOnboardingArtwork(type = OnboardingArtType.READY_COMPASS, size = 156.dp)
    Text(
        text = if (userName.isNotBlank()) "You're all set, ${userName.trim()}" else "You're all set",
        style = MaterialTheme.typography.headlineMedium,
        color = cs.onSurface,
        textAlign = TextAlign.Center
    )
    Text(
        text = "Your calm, customizable daily system is ready. Everything can be refined anytime in Settings.",
        style = MaterialTheme.typography.bodyMedium,
        color = cs.onSurfaceVariant,
        textAlign = TextAlign.Center
    )

    HabitCard(
        modifier = Modifier.fillMaxWidth(),
        useGlassWhenEnabled = true
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SummaryRow("Focus areas", if (focusCount > 0) "$focusCount selected" else "Clean slate")
            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))
            SummaryRow(
                "Appearance",
                "${themeConfig.themeMode.name.lowercase().replaceFirstChar { it.uppercase() }} • " +
                    if (themeConfig.colorSource == ColorSource.DYNAMIC) "Dynamic" else "Custom"
            )
            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))
            SummaryRow("Liquid Glass", if (themeConfig.glass.enabled) "Selective (Active)" else "Off (Minimal M3)")
            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))
            SummaryRow(
                "Reminders",
                if (notificationsEnabled) "Ready" else "Muted for now",
                valueColor = if (notificationsEnabled) domainSuccess else cs.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SummaryRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = valueColor
        )
    }
}
