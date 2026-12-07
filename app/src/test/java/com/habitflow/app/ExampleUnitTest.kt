package com.habitflow.app

import com.habitflow.app.data.StreakCalculator
import com.habitflow.app.ui.theme.ContrastLevel
import com.habitflow.app.ui.theme.GlassConfig
import com.habitflow.app.ui.theme.HctSchemeGenerator
import com.habitflow.app.widget.WaterWidgetProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun dailyStreakCalculatesConsecutiveDays() {
        val today = "2026-12-05"
        val dates = setOf("2026-12-05", "2026-12-04", "2026-12-03", "2026-12-01")
        val info = StreakCalculator.calculateStreak(dates, 7, today)
        assertEquals(3, info.currentStreak)
        assertEquals(3, info.bestStreak)
    }

    @Test
    fun hctHexRoundTripWorks() {
        val argb = HctSchemeGenerator.parseHexToArgb("#006874")
        assertEquals(0xFF006874L, argb)
        assertEquals("#006874", HctSchemeGenerator.argbToHex(argb!!))
        val scheme = HctSchemeGenerator.generateColorScheme(argb, darkTheme = false, ContrastLevel.STANDARD, false)
        assertTrue(scheme.primary.alpha == 1f)
    }

    @Test
    fun glassAutoStepDownRoundTripsInJson() {
        assertTrue(GlassConfig().autoStepDown60Fps)
        val disabled = GlassConfig(autoStepDown60Fps = false)
        val parsed = GlassConfig.fromJson(disabled.toJson()).getOrThrow()
        assertFalse(parsed.autoStepDown60Fps)
    }

    @Test
    fun waterWidgetSummaryComputesProgressAndGoalReached() {
        val partial = WaterWidgetProvider.summarizeHydration(consumedMl = 1250, goalMl = 2500)
        assertEquals("1250 ml", partial.valueText)
        assertEquals("1250 / 2500 ml", partial.statusText)
        assertEquals(50, partial.percent)
        assertFalse(partial.goalReached)

        val complete = WaterWidgetProvider.summarizeHydration(consumedMl = 3000, goalMl = 2500)
        assertEquals("3000 ml", complete.valueText)
        assertEquals("Goal reached", complete.statusText)
        assertEquals(100, complete.percent)
        assertTrue(complete.goalReached)
    }
}
