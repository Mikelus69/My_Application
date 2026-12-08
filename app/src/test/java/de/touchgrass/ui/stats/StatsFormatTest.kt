package de.touchgrass.ui.stats

import de.touchgrass.data.dto.WeekMetersDto
import de.touchgrass.data.dto.WeekSummaryDto
import de.touchgrass.testing.testSports
import org.junit.Assert.assertEquals
import org.junit.Test

class StatsFormatTest {
    @Test
    fun `Wochenzusammenfassung in Einzahl und Mehrzahl`() {
        assertEquals("3 Aktivitäten · 156 min · ~1420 kcal", WeekSummaryDto(3, 156, 1420).label())
        assertEquals("1 Aktivität · 30 min · ~280 kcal", WeekSummaryDto(1, 30, 280).label())
    }

    @Test
    fun `Wochen als Kalenderwoche, Monate als Kurzname`() {
        assertEquals("KW 34", weekLabel("2026-08-17"))
        assertEquals("KW 41", weekLabel("2026-10-05"))
        assertEquals("Mär", monthLabel("2026-03"))
        assertEquals("Dez", monthLabel("2025-12"))
    }

    @Test
    fun `Sportart als Emoji, unbekannte als Code`() {
        assertEquals("🏃", testSports.emojiFor("RUNNING"))
        assertEquals("CURLING", testSports.emojiFor("CURLING"))
    }

    @Test
    fun `Achsenschritte sind runde Zahlen`() {
        assertEquals(1.0, axisStep(0), 0.0)
        assertEquals(1.0, axisStep(3), 0.0)
        assertEquals(5.0, axisStep(10), 0.0)
        assertEquals(10.0, axisStep(40), 0.0)
        assertEquals(50.0, axisStep(156), 0.0)
        assertEquals(500.0, axisStep(1420), 0.0)
    }

    @Test
    fun `Kilometer pro Woche mit einer Nachkommastelle`() {
        val weeks = listOf(2430, 2450, 0, 12346, 49, 50, Int.MAX_VALUE).map { WeekMetersDto("2026-10-05", it) }

        assertEquals(listOf(2.4, 2.5, 0.0, 12.3, 0.0, 0.1, 2147483.6), kmPerWeek(weeks))
        assertEquals(0.1, axisStep(listOf(0.0, 0.4), 1), 1e-9)
        assertEquals(0.5, axisStep(listOf(1.5), 1), 1e-9)
        assertEquals(1.0, axisStep(listOf(2.4), 1), 1e-9)
        assertEquals(5.0, axisStep(listOf(12.3), 1), 1e-9)
        assertEquals(50.0, axisStep(listOf(0, 156), 0), 0.0)
    }
}
