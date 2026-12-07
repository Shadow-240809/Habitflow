@file:OptIn(ExperimentalMaterial3Api::class)

package com.habitflow.app.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.habitflow.app.data.db.AppDatabase
import com.habitflow.app.data.db.HabitEntity
import com.habitflow.app.data.preferences.ThemePreferencesRepository
import com.habitflow.app.ui.components.HabitFlowOptionStrip
import com.habitflow.app.ui.components.HabitFlowSlider
import com.habitflow.app.ui.components.OptionStripItem
import com.habitflow.app.ui.theme.HabitFlowTheme
import com.habitflow.app.ui.theme.SEED_COLOR_PRESETS
import com.habitflow.app.ui.theme.ThemeConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Per-widget and global appearance customizer with optional Liquid Glass effect toggle,
 * translucent opacity tuning, theme switching, corner roundness, and accent glow.
 */
class WidgetConfigActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        setResult(RESULT_CANCELED)

        setContent {
            val scope = rememberCoroutineScope()
            val themeRepo = remember { ThemePreferencesRepository(applicationContext) }
            val appTheme by produceState(initialValue = ThemeConfig()) {
                value = runCatching { themeRepo.themeConfigFlow.first() }.getOrDefault(ThemeConfig())
            }
            val initial = remember { WidgetStylePrefs.load(this, appWidgetId) }
            var glassEnabled by remember { mutableStateOf(initial.glassEnabled) }
            var themeChoice by remember { mutableStateOf(initial.themeChoice) }
            var opacityPct by remember { mutableIntStateOf(initial.opacityPercent) }
            var cornerDp by remember { mutableIntStateOf(initial.cornerRadiusDp) }
            var showBorder by remember { mutableStateOf(initial.showBorder) }
            var accentArgb by remember { mutableLongStateOf(initial.accentArgb) }
            var targetHabitId by remember { mutableStateOf(initial.targetHabitId) }

            val habits by produceState<List<HabitEntity>>(initialValue = emptyList()) {
                value = withContext(Dispatchers.IO) {
                    AppDatabase.getInstance(applicationContext).habitFlowDao()
                        .getAllHabitsOnce()
                        .filter { !it.isArchived }
                }
            }

            val currentConfig = WidgetVisualConfig(
                glassEnabled = glassEnabled,
                themeChoice = themeChoice,
                opacityPercent = opacityPct,
                cornerRadiusDp = cornerDp,
                showBorder = showBorder,
                targetHabitId = targetHabitId,
                accentArgb = accentArgb
            )
            val previewBmp = remember(currentConfig) {
                WidgetStylePrefs.renderGlassShellBitmap(this, currentConfig, 640, 260)
            }

            HabitFlowTheme(config = appTheme) {
                val cs = MaterialTheme.colorScheme
                Scaffold { inner ->
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(inner)
                            .statusBarsPadding()
                            .navigationBarsPadding(),
                        contentPadding = PaddingValues(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        item {
                            Text(
                                text = if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
                                    "Widget Appearance Defaults"
                                } else {
                                    "Customize Widget"
                                },
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }

                        // Vivid wallpaper-like gradient swatch behind live widget shell preview
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(132.dp)
                                    .clip(MaterialTheme.shapes.large)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                cs.primary.copy(alpha = 0.72f),
                                                cs.tertiary.copy(alpha = 0.65f),
                                                cs.secondary.copy(alpha = 0.58f)
                                            )
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    bitmap = previewBmp.asImageBitmap(),
                                    contentDescription = "Widget preview",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(14.dp)
                                )
                                val selectedHabit = habits.firstOrNull { it.id == targetHabitId } ?: habits.firstOrNull()
                                val darkShell = WidgetStylePrefs.isDarkResolved(this@WidgetConfigActivity, themeChoice)
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = selectedHabit?.title ?: "HabitFlow Widget",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (darkShell) Color.White else Color(0xFF111827)
                                    )
                                    Text(
                                        text = if (glassEnabled) "${themeChoice.label} • $opacityPct%" else "Solid Card • 100%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (darkShell) Color.White.copy(alpha = 0.75f) else Color(0xFF374151)
                                    )
                                }
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                    Text("Liquid Glass Effect", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = if (glassEnabled) {
                                            "Translucent glass shell with top sheen & rim highlight"
                                        } else {
                                            "Clean solid opaque card background"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant
                                    )
                                }
                                Switch(checked = glassEnabled, onCheckedChange = { glassEnabled = it })
                            }
                        }

                        item {
                            Text("Widget Theme", style = MaterialTheme.typography.labelLarge)
                            Spacer(modifier = Modifier.height(6.dp))
                            HabitFlowOptionStrip(
                                items = WidgetThemeChoice.entries.map {
                                    OptionStripItem(id = it.name, label = it.label.substringBefore(" "))
                                },
                                selectedId = themeChoice.name,
                                onSelect = { themeChoice = WidgetThemeChoice.valueOf(it) }
                            )
                        }

                        if (glassEnabled) {
                            item {
                                Text("Glass Opacity ($opacityPct%)", style = MaterialTheme.typography.labelLarge)
                                HabitFlowSlider(
                                    value = opacityPct.toFloat(),
                                    onValueChange = { opacityPct = it.toInt().coerceIn(20, 100) },
                                    valueRange = 20f..100f
                                )
                            }
                        }

                        item {
                            Text("Corner Roundness (${cornerDp}dp)", style = MaterialTheme.typography.labelLarge)
                            HabitFlowSlider(
                                value = cornerDp.toFloat(),
                                onValueChange = { cornerDp = it.toInt().coerceIn(10, 32) },
                                valueRange = 10f..32f
                            )
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (glassEnabled) "Specular Rim Border" else "Card Border",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = if (glassEnabled) "Diagonal prismatic highlight rim" else "Subtle hairline outline",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant
                                    )
                                }
                                Switch(checked = showBorder, onCheckedChange = { showBorder = it })
                            }
                        }

                        item {
                            Text("Accent Glow", style = MaterialTheme.typography.labelLarge)
                            Spacer(modifier = Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(SEED_COLOR_PRESETS, key = { it.argb }) { preset ->
                                    val selected = accentArgb == preset.argb
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(preset.color)
                                            .then(
                                                if (selected) Modifier.border(2.5.dp, cs.onSurface, CircleShape)
                                                else Modifier
                                            )
                                            .clickable { accentArgb = preset.argb }
                                    )
                                }
                            }
                        }

                        if (habits.isNotEmpty() && appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                            item {
                                Text("Featured Habit (Heatmap Widget)", style = MaterialTheme.typography.labelLarge)
                                Spacer(modifier = Modifier.height(8.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(habits, key = { it.id }) { h ->
                                        val selected = h.id == targetHabitId
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(
                                                    if (selected) cs.primaryContainer
                                                    else cs.surfaceContainerHigh
                                                )
                                                .clickable {
                                                    targetHabitId = h.id
                                                    accentArgb = h.colorArgb
                                                }
                                                .padding(horizontal = 14.dp, vertical = 9.dp)
                                        ) {
                                            Text(
                                                text = h.title,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (selected) cs.onPrimaryContainer else cs.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Button(
                                onClick = {
                                    scope.launch {
                                        val saveId = if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) 0 else appWidgetId
                                        WidgetStylePrefs.save(this@WidgetConfigActivity, saveId, currentConfig)
                                        if (saveId == 0) {
                                            themeRepo.updateThemeConfig { it.copy(widgetGlassEnabled = glassEnabled) }
                                        }
                                        WidgetSyncHelper.notifyAllWidgets(applicationContext)
                                        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                                            val resultValue = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                                            setResult(RESULT_OK, resultValue)
                                        } else {
                                            setResult(RESULT_OK)
                                        }
                                        finish()
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                            ) {
                                Text("Apply Widget Style")
                            }
                        }
                    }
                }
            }
        }
    }
}
