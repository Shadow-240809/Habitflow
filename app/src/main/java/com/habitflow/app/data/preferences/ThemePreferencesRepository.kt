package com.habitflow.app.data.preferences

import android.content.Context
import android.os.Build
import android.provider.Settings
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.habitflow.app.ui.theme.AnimationLevel
import com.habitflow.app.ui.theme.ColorSource
import com.habitflow.app.ui.theme.ThemeConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.habitFlowDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "habitflow_theme_prefs"
)

class ThemePreferencesRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val themeConfigKey = stringPreferencesKey("theme_config_json")

    private fun defaultConfig(): ThemeConfig {
        val systemAnimScale = try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1.0f
            )
        } catch (_: Throwable) {
            1.0f
        }
        val defaultAnim = if (systemAnimScale == 0f) AnimationLevel.OFF else AnimationLevel.EXPRESSIVE
        return ThemeConfig(
            colorSource = ColorSource.CUSTOM,
            animationLevel = defaultAnim
        )
    }

    val themeConfigFlow: Flow<ThemeConfig> = context.habitFlowDataStore.data
        .catch { emit(androidx.datastore.preferences.core.emptyPreferences()) }
        .map { prefs ->
            val raw = prefs[themeConfigKey]
            if (raw.isNullOrBlank()) {
                defaultConfig()
            } else {
                runCatching { json.decodeFromString<ThemeConfig>(raw) }
                    .getOrElse { defaultConfig() }
            }
        }

    suspend fun updateThemeConfig(transform: (ThemeConfig) -> ThemeConfig) {
        context.habitFlowDataStore.edit { prefs ->
            val current = prefs[themeConfigKey]?.let {
                runCatching { json.decodeFromString<ThemeConfig>(it) }.getOrNull()
            } ?: defaultConfig()
            val updated = transform(current)
            prefs[themeConfigKey] = json.encodeToString(updated)
        }
    }

    suspend fun replaceThemeConfig(config: ThemeConfig) {
        context.habitFlowDataStore.edit { prefs ->
            prefs[themeConfigKey] = json.encodeToString(
                config.copy(hasCompletedOnboarding = true)
            )
        }
    }

    suspend fun resetToDefaults() {
        context.habitFlowDataStore.edit { prefs ->
            prefs[themeConfigKey] = json.encodeToString(
                defaultConfig().copy(hasCompletedOnboarding = true)
            )
        }
    }
}
