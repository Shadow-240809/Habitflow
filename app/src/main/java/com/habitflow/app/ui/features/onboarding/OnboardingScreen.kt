package com.habitflow.app.ui.features.onboarding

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
import com.habitflow.app.ui.components.CompactIconBadge
import com.habitflow.app.ui.components.GeometricOnboardingArtwork
import com.habitflow.app.ui.components.HabitFlowBrandBadge
import com.habitflow.app.ui.components.MetricBadge
import com.habitflow.app.ui.components.OnboardingArtType
import com.habitflow.app.ui.components.RefinedLinearProgress
import com.habitflow.app.ui.components.SegmentedProgressStrip
import com.habitflow.app.ui.glass.HabitCard
import com.habitflow.app.ui.glass.HabitFlowGlassButton
import com.habitflow.app.ui.glass.HabitFlowGlassIconButton
import com.habitflow.app.ui.glass.HabitFlowGlassSegmentedControl
import com.habitflow.app.ui.theme.ColorSource
import com.habitflow.app.ui.theme.GlassStyleMode
import com.habitflow.app.ui.theme.HctSchemeGenerator
import com.habitflow.app.ui.theme.LocalDomainColors
import com.habitflow.app.ui.theme.LocalHabitMotion
import com.habitflow.app.ui.theme.SEED_COLOR_PRESETS
import com.habitflow.app.ui.theme.ThemeConfig
import com.habitflow.app.ui.theme.ThemeMode
import com.habitflow.app.ui.theme.TypographyStyle
import com.habitflow.app.ui.theme.WallpaperSourceType
import com.habitflow.app.ui.theme.tabular

internal val FOCUS_AREA_OPTIONS = listOf(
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

