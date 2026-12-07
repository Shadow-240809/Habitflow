package com.habitflow.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToKey
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HabitFlowStartupTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun launchesAndNavigatesHabitFlow3ScreensWithoutCrash() {
        composeRule.mainClock.autoAdvance = false

        val startDeadline = System.currentTimeMillis() + 10_000L
        while (
            composeRule.onAllNodesWithTag("onboarding_next_button").fetchSemanticsNodes().isEmpty() &&
            System.currentTimeMillis() < startDeadline
        ) {
            composeRule.mainClock.advanceTimeBy(100L)
            Thread.sleep(20L)
        }

        // 1. Step through 6-step onboarding cleanly (Welcome -> Personalize -> Focus -> Appearance -> Notifications -> Finish)
        repeat(5) {
            composeRule.onNodeWithTag("onboarding_next_button").assertIsDisplayed().performClick()
            composeRule.mainClock.advanceTimeBy(450L)
        }
        composeRule.onNodeWithTag("onboarding_finish_button").assertIsDisplayed().performClick()

        // Wait for DataStore write -> Home screen transition
        val homeDeadline = System.currentTimeMillis() + 10_000L
        while (
            composeRule.onAllNodesWithTag("nav_tab_habits").fetchSemanticsNodes().isEmpty() &&
            System.currentTimeMillis() < homeDeadline
        ) {
            composeRule.mainClock.advanceTimeBy(100L)
            Thread.sleep(20L)
        }

        // 2. Verify Home Dashboard overview, Bento grid & settings actions
        composeRule.onNodeWithTag("home_overview_card").assertIsDisplayed()
        composeRule.onNodeWithTag("home_bento_hydration").assertIsDisplayed()
        composeRule.onNodeWithTag("home_settings_button").assertIsDisplayed()

        // 3. Navigate to Habits tab & switch to Monthly Insights sub-tab
        composeRule.onNodeWithTag("nav_tab_habits").performClick()
        composeRule.mainClock.advanceTimeBy(600L)
        composeRule.onNodeWithTag("habits_add_button").assertIsDisplayed()
        composeRule.onNodeWithTag("segment_monthly").performClick()
        composeRule.mainClock.advanceTimeBy(600L)
        composeRule.onNodeWithTag("monthly_analytics_list").assertIsDisplayed()

        // 4. Navigate to Routine tab
        composeRule.onNodeWithTag("nav_tab_routine").performClick()
        composeRule.mainClock.advanceTimeBy(600L)
        composeRule.onNodeWithTag("routine_add_button").assertIsDisplayed()

        // 5. Navigate to Tasks tab & toggle Reorder mode
        composeRule.onNodeWithTag("nav_tab_tasks").performClick()
        composeRule.mainClock.advanceTimeBy(600L)
        composeRule.onNodeWithTag("tasks_add_button").assertIsDisplayed()
        composeRule.onNodeWithTag("tasks_reorder_toggle").performClick()
        composeRule.mainClock.advanceTimeBy(300L)
        composeRule.onNodeWithTag("tasks_reorder_toggle").performClick()
        composeRule.mainClock.advanceTimeBy(300L)

        // 6. Navigate to Water tab & log +250 ml
        composeRule.onNodeWithTag("nav_tab_water").performClick()
        composeRule.mainClock.advanceTimeBy(600L)
        composeRule.onNodeWithTag("water_quick_250").assertIsDisplayed().performClick()
        composeRule.mainClock.advanceTimeBy(400L)
        composeRule.onNodeWithTag("water_custom_button").assertIsDisplayed()

        // 7. Return to Home -> open Settings -> verify Vitro Liquid Glass controls, Backup & About
        composeRule.onNodeWithTag("nav_tab_home").performClick()
        composeRule.mainClock.advanceTimeBy(600L)
        composeRule.onNodeWithTag("home_settings_button").performClick()
        composeRule.mainClock.advanceTimeBy(4500L)

        composeRule.onNodeWithTag("settings_list").performScrollToKey("settings_group_wallpaper")
        composeRule.mainClock.advanceTimeBy(300L)
        composeRule.onNodeWithTag("wallpaper_live_preview").assertIsDisplayed()
        composeRule.onNodeWithTag("wallpaper_art_alpine_mist").assertIsDisplayed().performClick()
        val wpDeadline = System.currentTimeMillis() + 5_000L
        while (
            composeRule.onAllNodesWithTag("wallpaper_reset_button").fetchSemanticsNodes().isEmpty() &&
            System.currentTimeMillis() < wpDeadline
        ) {
            composeRule.mainClock.advanceTimeBy(100L)
            Thread.sleep(20L)
        }
        composeRule.mainClock.advanceTimeBy(400L)
        // Selecting a wallpaper activates Reset cleanly while Selective Liquid Glass is already active by default
        composeRule.onNodeWithTag("wallpaper_reset_button").assertExists()
        composeRule.onNodeWithTag("wallpaper_cat_mesh").performClick()
        composeRule.mainClock.advanceTimeBy(300L)
        composeRule.onNodeWithTag("wallpaper_mesh_mesh_aurora").assertExists().performClick()
        composeRule.mainClock.advanceTimeBy(400L)
        composeRule.onNodeWithTag("wallpaper_extract_accent_button").assertExists().performClick()
        composeRule.mainClock.advanceTimeBy(400L)

        composeRule.onNodeWithTag("settings_list").performScrollToKey("settings_group_glass")
        composeRule.mainClock.advanceTimeBy(300L)
        composeRule.onNodeWithTag("settings_glass_toggle").assertIsDisplayed().performClick()
        composeRule.mainClock.advanceTimeBy(600L)
        composeRule.onNodeWithTag("settings_reduce_transparency").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_glass_animation_toggle").assertIsDisplayed()

        composeRule.onNodeWithTag("settings_list").performScrollToKey("settings_group_backup")
        composeRule.mainClock.advanceTimeBy(300L)
        composeRule.onNodeWithTag("settings_export_backup_button").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_import_backup_button").assertIsDisplayed()

        composeRule.onNodeWithTag("settings_list").performScrollToKey("settings_group_about")
        composeRule.mainClock.advanceTimeBy(300L)
        composeRule.onNodeWithTag("settings_about_button").performClick()
        composeRule.mainClock.advanceTimeBy(600L)
        composeRule.onNodeWithTag("about_back_button").assertIsDisplayed()
    }
}
