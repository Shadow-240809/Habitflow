package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.CompactIconBadge
import com.example.ui.components.GeometricOnboardingArtwork
import com.example.ui.components.MetricBadge
import com.example.ui.components.OnboardingArtType
import com.example.ui.glass.HabitCard
import com.example.ui.glass.HabitFlowGlassIconButton
import com.example.ui.glass.habitFlowScrollEdgeEffect
import com.example.ui.theme.LocalDomainColors
import com.example.ui.theme.LocalHabitSpacing

@Composable
fun AboutScreen(
    onBack: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val domain = LocalDomainColors.current
    val spacing = LocalHabitSpacing.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .habitFlowScrollEdgeEffect(bottom = 28.dp),
            contentPadding = PaddingValues(
                start = spacing.screenHorizontal,
                end = spacing.screenHorizontal,
                top = 8.dp,
                bottom = 44.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "about_top") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HabitFlowGlassIconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("about_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Column {
                        Text("VERSION 3.0", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        Text("About HabitFlow", style = MaterialTheme.typography.headlineMedium, color = cs.onSurface)
                    }
                }
            }

            item(key = "about_brand") {
                HabitCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        GeometricOnboardingArtwork(type = OnboardingArtType.WELCOME_RHYTHM, size = 76.dp)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("HabitFlow", style = MaterialTheme.typography.titleLarge, color = cs.onSurface)
                            Text(
                                text = "An offline-first habit, routine, task, and hydration companion crafted with Kotlin, Jetpack Compose, Material 3, and Vitro Liquid Glass.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item(key = "about_pillars") {
                HabitCard(modifier = Modifier.fillMaxWidth()) {
                    Text("DESIGN PRINCIPLES", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                    Text("Built for calm daily focus", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                    Spacer(modifier = Modifier.height(12.dp))
                    PillarRow(
                        icon = Icons.Rounded.OfflinePin,
                        accentColor = domain.success,
                        title = "100% Offline-First",
                        subtitle = "All habits, routines, tasks, and hydration logs stay locally on your device in Room & DataStore."
                    )
                    HorizontalDivider(
                        color = cs.outlineVariant.copy(alpha = 0.5f),
                        modifier = Modifier.padding(vertical = 10.dp)
                    )
                    PillarRow(
                        icon = Icons.Rounded.AutoAwesome,
                        accentColor = cs.primary,
                        title = "Selective Liquid Glass",
                        subtitle = "Vitro AGSL shaders elevate floating navigation, controls, and sheets while keeping core content crisp."
                    )
                    HorizontalDivider(
                        color = cs.outlineVariant.copy(alpha = 0.5f),
                        modifier = Modifier.padding(vertical = 10.dp)
                    )
                    PillarRow(
                        icon = Icons.Rounded.Lock,
                        accentColor = cs.tertiary,
                        title = "Privacy & Accessibility",
                        subtitle = "No accounts or tracking, full TalkBack semantics, tabular numerals, and reduced-motion fallbacks."
                    )
                }
            }

            item(key = "about_credits_header") {
                Text(
                    text = "Open-Source Credits",
                    style = MaterialTheme.typography.titleMedium,
                    color = cs.onSurface
                )
            }

            item(key = "credit_vitro") {
                CreditCard(
                    title = "Vitro Liquid Glass",
                    license = "Apache 2.0",
                    description = "AGSL refractive Liquid Glass shaders, optical lens dispersion, and interactive glass containers for Jetpack Compose."
                )
            }

            item(key = "credit_material") {
                CreditCard(
                    title = "Material 3 Expressive & Color Utilities",
                    license = "Apache 2.0",
                    description = "HCT tonal palette generation, color harmonization, dynamic wallpaper colors, and expressive spring motion."
                )
            }

            item(key = "credit_jetpack") {
                CreditCard(
                    title = "Android Jetpack (Compose, Room, DataStore, WorkManager)",
                    license = "Apache 2.0",
                    description = "Local offline persistence, adaptive edge-to-edge layouts, and battery-friendly reminder scheduling."
                )
            }
        }
    }
}

@Composable
private fun CreditCard(
    title: String,
    license: String,
    description: String
) {
    val cs = MaterialTheme.colorScheme
    HabitCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = cs.onSurface, modifier = Modifier.weight(1f))
            MetricBadge(label = license, containerColor = cs.primaryContainer, contentColor = cs.onPrimaryContainer)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(description, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
    }
}

@Composable
private fun PillarRow(
    icon: ImageVector,
    accentColor: androidx.compose.ui.graphics.Color,
    title: String,
    subtitle: String
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CompactIconBadge(icon = icon, accentColor = accentColor, size = 34.dp, iconSize = 17.dp)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        }
    }
}
