package com.habitflow.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.text.TextStyle
import com.habitflow.app.ui.components.HabitIconCatalog
import com.habitflow.app.ui.components.HabitIconCategory
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Centralized 4dp / 8dp spacing, layout, and touch-target tokens for HabitFlow 3.0.
 */
@Immutable
data class HabitSpacing(
    val xxs: Dp = 4.dp,
    val xs: Dp = 8.dp,
    val sm: Dp = 12.dp,
    val md: Dp = 16.dp,
    val lg: Dp = 20.dp,
    val xl: Dp = 24.dp,
    val xxl: Dp = 32.dp,
    val screenHorizontal: Dp = 20.dp,
    val sectionGap: Dp = 24.dp,
    val cardPadding: Dp = 18.dp,
    val itemGap: Dp = 12.dp,
    val touchTargetMin: Dp = 48.dp,
    val bottomNavClearance: Dp = 104.dp
) {
    companion object {
        val Comfortable = HabitSpacing(
            cardPadding = 18.dp,
            itemGap = 12.dp,
            sectionGap = 24.dp
        )
        val Compact = HabitSpacing(
            cardPadding = 14.dp,
            itemGap = 8.dp,
            sectionGap = 18.dp
        )
    }
}

val LocalHabitSpacing = compositionLocalOf { HabitSpacing.Comfortable }

/**
 * Enforces tabular numerals (`tnum`) so streaks, clocks, percentages, and hydration values
 * align cleanly and never jitter horizontally during animated updates.
 */
fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")

/**
 * Semantic habit categories derived cleanly from each habit's iconKey without requiring
 * destructive Room schema changes. Preserves full compatibility with Room v30.
 */
enum class HabitCategory(val label: String, val iconKeys: Set<String>) {
    ALL("All", emptySet()),
    MINDFULNESS("Mindfulness", setOf("meditate", "spa", "sleep")),
    MOVEMENT("Movement", setOf("fitness", "run", "water")),
    LEARNING("Learning", setOf("book", "code", "music")),
    FOCUS("Daily Rhythm", setOf("sun", "spark", "target"));

    companion object {
        fun forIconKey(iconKey: String): HabitCategory {
            val normalized = iconKey.lowercase()
            entries.firstOrNull { it != ALL && normalized in it.iconKeys }?.let { return it }
            return when (HabitIconCatalog.categoryForKey(iconKey)) {
                HabitIconCategory.MIND, HabitIconCategory.NATURE -> MINDFULNESS
                HabitIconCategory.FITNESS, HabitIconCategory.FOOD -> MOVEMENT
                HabitIconCategory.STUDY, HabitIconCategory.TECH, HabitIconCategory.ART -> LEARNING
                HabitIconCategory.WORK, HabitIconCategory.HOME, HabitIconCategory.SOCIAL, HabitIconCategory.FINANCE -> FOCUS
            }
        }
    }
}
