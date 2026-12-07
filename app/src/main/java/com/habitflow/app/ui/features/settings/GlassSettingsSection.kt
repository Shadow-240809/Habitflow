package com.habitflow.app.ui.features.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.habitflow.app.ui.components.HabitFlowSlider
import com.habitflow.app.ui.glass.GlassTier
import com.habitflow.app.ui.glass.HabitCard
import com.habitflow.app.ui.glass.HabitFlowGlassChip
import com.habitflow.app.ui.glass.HabitFlowGlassSegmentedControl
import com.habitflow.app.ui.glass.HabitFlowGlassSurface
import com.habitflow.app.ui.glass.LocalGlassHostState
import com.habitflow.app.ui.theme.AnimationLevel
import com.habitflow.app.ui.theme.CardStyle
import com.habitflow.app.ui.theme.GlassConfig
import com.habitflow.app.ui.theme.GlassPreset
import com.habitflow.app.ui.theme.GlassStyleMode
import com.habitflow.app.ui.theme.LocalDomainColors
import com.habitflow.app.ui.theme.LocalHabitMotion
import com.habitflow.app.ui.theme.ThemeConfig
import io.github.itshedimisawi.vitro.glassBackdrop
import io.github.itshedimisawi.vitro.rememberGlassBackdrop
import io.github.itshedimisawi.vitro.rememberGlassEffectState
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun GlassSettingsSection(
    themeConfig: ThemeConfig,
    onUpdateTheme: ((ThemeConfig) -> ThemeConfig) -> Unit,
    onMessage: (String) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val glass = themeConfig.glass
    val hostState = LocalGlassHostState.current
    val clipboard = LocalClipboardManager.current

    var showJsonDialog by remember { mutableStateOf(false) }
    var jsonText by remember { mutableStateOf("") }
    var jsonError by remember { mutableStateOf<String?>(null) }

    val animationsEnabled = themeConfig.animationLevel != AnimationLevel.OFF &&
        themeConfig.animationLevel != AnimationLevel.REDUCED

    HabitCard(modifier = Modifier.fillMaxWidth(), useGlassWhenEnabled = true) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = colorScheme.primary)
                Column {
                    Text(
                        text = "Liquid Glass (Vitro)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (themeConfig.isGlassActive) {
                            hostState?.effectiveTier?.label ?: "Vitro Liquid Glass active"
                        } else if (glass.reduceTransparency) {
                            "Reduce transparency active • Solid M3 surfaces"
                        } else {
                            "Paused • toggle on for selective glass refraction"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant
                    )
                }
            }
            Switch(
                checked = glass.enabled,
                onCheckedChange = { enabled ->
                    onUpdateTheme {
                        it.copy(
                            glass = it.glass.copy(enabled = enabled),
                            cardStyle = if (!enabled && it.cardStyle == CardStyle.GLASS) CardStyle.TONAL else it.cardStyle
                        )
                    }
                },
                modifier = Modifier.testTag("settings_glass_toggle")
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Accessibility: Reduce Transparency switch
        SettingsToggleRow(
            title = "Reduce transparency",
            subtitle = "Switch all surfaces to opaque Material 3 for maximum readability",
            checked = glass.reduceTransparency,
            onCheckedChange = { reduce ->
                onUpdateTheme { it.copy(glass = it.glass.copy(reduceTransparency = reduce)) }
            },
            testTag = "settings_reduce_transparency"
        )

        // Accessibility & Motion: Animation effects toggle
        SettingsToggleRow(
            title = "Animation effects",
            subtitle = "Enable interactive glass press physics and smooth spring transitions",
            checked = animationsEnabled,
            onCheckedChange = { enabled ->
                onUpdateTheme {
                    it.copy(animationLevel = if (enabled) AnimationLevel.EXPRESSIVE else AnimationLevel.OFF)
                }
            },
            testTag = "settings_glass_animation_toggle"
        )

        if (glass.enabled && !glass.reduceTransparency) {
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(12.dp))

            // Live Interactive Optical Glass Preview
            GlassLivePreviewCard(glass = glass)
            Spacer(modifier = Modifier.height(14.dp))

            // Glass Style Selector: Regular vs Clear
            Text(
                text = "Glass style",
                style = MaterialTheme.typography.labelLarge,
                color = colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            HabitFlowGlassSegmentedControl(
                options = listOf(
                    GlassStyleMode.REGULAR.name to GlassStyleMode.REGULAR.label,
                    GlassStyleMode.CLEAR.name to GlassStyleMode.CLEAR.label
                ),
                selectedId = glass.styleMode.name,
                onSelect = { id ->
                    val mode = runCatching { GlassStyleMode.valueOf(id) }.getOrDefault(GlassStyleMode.REGULAR)
                    onUpdateTheme { it.copy(glass = it.glass.copy(styleMode = mode)) }
                },
                modifier = Modifier.testTag("settings_glass_style_selector")
            )

            Spacer(modifier = Modifier.height(10.dp))

            SettingsToggleRow(
                title = "Tilt highlight",
                subtitle = "Shift specular light angle gently using phone gravity sensor",
                checked = glass.tiltHighlight,
                onCheckedChange = { tilt ->
                    onUpdateTheme { it.copy(glass = it.glass.copy(tiltHighlight = tilt)) }
                },
                testTag = "settings_tilt_highlight"
            )

            val isTonalActive = glass.preferTonalTranslucent ||
                (hostState?.effectiveTier == GlassTier.TONAL_FALLBACK)
            val tonalSubtitle = when {
                glass.preferTonalTranslucent -> "Manual ON — light translucent glass without blur shaders"
                hostState?.isAutoSteppedDown == true -> "Auto stepped down for 60 FPS — toggle off to restore full glass"
                hostState?.isPowerSaveMode == true || hostState?.isLowRamDevice == true ->
                    "Active automatically due to Battery Saver or Low-RAM mode"
                else -> "Manually switch between full liquid refraction and Tonal Translucent"
            }
            SettingsToggleRow(
                title = "Tonal Translucent (Power Saver)",
                subtitle = tonalSubtitle,
                checked = isTonalActive,
                onCheckedChange = { useTonal ->
                    if (!useTonal) {
                        hostState?.restoreFullGlass()
                    }
                    onUpdateTheme { cfg ->
                        cfg.copy(glass = cfg.glass.copy(preferTonalTranslucent = useTonal))
                    }
                },
                testTag = "settings_glass_tonal_translucent"
            )

            SettingsToggleRow(
                title = "Auto 60 FPS glass step-down",
                subtitle = "Automatically switch to Tonal Translucent on sustained frame drops (turn off for manual only)",
                checked = glass.autoStepDown60Fps,
                onCheckedChange = { autoStepDown ->
                    if (!autoStepDown) {
                        hostState?.isAutoSteppedDown = false
                        if (!glass.preferTonalTranslucent) {
                            hostState?.restoreFullGlass()
                        }
                    }
                    onUpdateTheme { it.copy(glass = it.glass.copy(autoStepDown60Fps = autoStepDown)) }
                },
                testTag = "settings_glass_auto_stepdown"
            )

            Spacer(modifier = Modifier.height(12.dp))
            Text("Presets", style = MaterialTheme.typography.labelLarge, color = colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassPreset.entries.forEach { preset ->
                    val pCfg = GlassConfig.preset(preset, glass)
                    val isPresetSelected = abs(glass.refractionStrength - pCfg.refractionStrength) < 0.03f &&
                        abs(glass.dispersion - pCfg.dispersion) < 0.03f &&
                        abs(glass.blurAmount - pCfg.blurAmount) < 0.03f &&
                        abs(glass.tintOpacity - pCfg.tintOpacity) < 0.03f
                    HabitFlowGlassChip(
                        selected = isPresetSelected,
                        onClick = {
                            onUpdateTheme { it.copy(glass = GlassConfig.preset(preset, it.glass)) }
                            onMessage("${preset.label} glass preset applied")
                        },
                        label = preset.label,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("glass_preset_${preset.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            GlassParamSlider(
                label = "Refraction strength",
                valueText = "${(glass.refractionStrength * 100).roundToInt()}%",
                value = glass.refractionStrength,
                onValueChange = { v -> onUpdateTheme { it.copy(glass = it.glass.copy(refractionStrength = v)) } }
            )
            GlassParamSlider(
                label = "Edge thickness",
                valueText = "${(glass.edgeThickness * 100).roundToInt()}%",
                value = glass.edgeThickness,
                onValueChange = { v -> onUpdateTheme { it.copy(glass = it.glass.copy(edgeThickness = v)) } }
            )
            GlassParamSlider(
                label = "Dispersion (RGB split)",
                valueText = "${(glass.dispersion * 100).roundToInt()}%",
                value = glass.dispersion,
                onValueChange = { v -> onUpdateTheme { it.copy(glass = it.glass.copy(dispersion = v)) } }
            )
            GlassParamSlider(
                label = "Blur amount",
                valueText = "${(glass.blurAmount * 100).roundToInt()}%",
                value = glass.blurAmount,
                onValueChange = { v -> onUpdateTheme { it.copy(glass = it.glass.copy(blurAmount = v)) } }
            )
            GlassParamSlider(
                label = "Tint opacity",
                valueText = "${(glass.tintOpacity * 100).roundToInt()}%",
                value = glass.tintOpacity,
                valueRange = 0.08f..0.80f,
                onValueChange = { v -> onUpdateTheme { it.copy(glass = it.glass.copy(tintOpacity = v)) } }
            )
            GlassParamSlider(
                label = "Highlight intensity",
                valueText = "${(glass.fresnelStrength * 100).roundToInt()}%",
                value = glass.fresnelStrength,
                onValueChange = { v -> onUpdateTheme { it.copy(glass = it.glass.copy(fresnelStrength = v)) } }
            )
            GlassParamSlider(
                label = "Specular glare",
                valueText = "${(glass.glareStrength * 100).roundToInt()}%",
                value = glass.glareStrength,
                onValueChange = { v -> onUpdateTheme { it.copy(glass = it.glass.copy(glareStrength = v)) } }
            )
            GlassParamSlider(
                label = "Light angle",
                valueText = "${glass.glareAngle.roundToInt()}°",
                value = glass.glareAngle,
                valueRange = 0f..360f,
                onValueChange = { v -> onUpdateTheme { it.copy(glass = it.glass.copy(glareAngle = v)) } }
            )

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val exported = glass.toJson()
                        clipboard.setText(AnnotatedString(exported))
                        jsonText = exported
                        jsonError = null
                        showJsonDialog = true
                        onMessage("Glass preset JSON copied to clipboard")
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Export JSON")
                }
                OutlinedButton(
                    onClick = {
                        jsonText = glass.toJson()
                        jsonError = null
                        showJsonDialog = true
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Import JSON")
                }
            }
        }
    }

    if (showJsonDialog) {
        AlertDialog(
            onDismissRequest = { showJsonDialog = false },
            title = { Text("Glass Preset JSON") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Copy to share your settings or paste a valid Glass JSON preset below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = jsonText,
                        onValueChange = {
                            jsonText = it
                            jsonError = null
                        },
                        minLines = 6,
                        maxLines = 10,
                        isError = jsonError != null,
                        supportingText = jsonError?.let { err -> { Text(err) } },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        GlassConfig.fromJson(jsonText)
                            .onSuccess { imported ->
                                onUpdateTheme { it.copy(glass = imported) }
                                showJsonDialog = false
                                onMessage("Glass preset imported")
                            }
                            .onFailure {
                                jsonError = "Invalid JSON format"
                            }
                    }
                ) {
                    Text("Apply JSON")
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(jsonText))
                            onMessage("Copied to clipboard")
                        }
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Copy")
                    }
                    TextButton(onClick = { showJsonDialog = false }) {
                        Text("Close")
                    }
                }
            }
        )
    }
}

@Composable
internal fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String = ""
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier
        )
    }
}

@Composable
internal fun GlassParamSlider(
    label: String,
    valueText: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHighest) {
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
        HabitFlowSlider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange
        )
    }
}

@Composable
private fun GlassLivePreviewCard(glass: GlassConfig) {
    val cs = MaterialTheme.colorScheme
    val domain = LocalDomainColors.current
    val motion = LocalHabitMotion.current
    val previewBackdrop = rememberGlassBackdrop()
    val previewState = rememberGlassEffectState()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(114.dp)
            .clip(RoundedCornerShape(20.dp)),
        contentAlignment = Alignment.Center
    ) {
        // Chromatic geometric scene behind the lens so refraction, dispersion & blur are immediately visible
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .glassBackdrop(previewBackdrop)
        ) {
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        cs.primaryContainer,
                        cs.tertiaryContainer,
                        cs.secondaryContainer
                    )
                )
            )
            val stripeCount = 6
            val step = size.width / stripeCount
            for (i in 0 until stripeCount) {
                if (i % 2 == 0) {
                    drawLine(
                        color = cs.primary.copy(alpha = 0.28f),
                        start = Offset(i * step + 10f, 0f),
                        end = Offset(i * step - 24f, size.height),
                        strokeWidth = 14.dp.toPx()
                    )
                }
            }
            drawCircle(
                color = domain.streakFire.copy(alpha = 0.65f),
                radius = size.height * 0.34f,
                center = Offset(size.width * 0.22f, size.height * 0.50f)
            )
            drawCircle(
                color = domain.hydration.copy(alpha = 0.65f),
                radius = size.height * 0.38f,
                center = Offset(size.width * 0.78f, size.height * 0.48f)
            )
        }

        HabitFlowGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            shape = RoundedCornerShape(18.dp),
            tintColor = cs.surfaceContainerLow,
            backdropOverride = previewBackdrop,
            interactive = !motion.isReducedOrOff,
            elevated = true,
            glassState = previewState,
            ensureReadableScrim = true,
            onClick = {}
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${glass.styleMode.label} Liquid Glass",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface
                    )
                    Text(
                        text = "Refraction ${(glass.refractionStrength * 100).roundToInt()}% • Prism ${(glass.dispersion * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = cs.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
