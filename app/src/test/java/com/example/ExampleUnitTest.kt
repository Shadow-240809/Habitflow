package com.example

import com.example.data.StreakCalculator
import com.example.ui.theme.ContrastLevel
import com.example.ui.theme.HctSchemeGenerator
import org.junit.Assert.assertEquals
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
}
