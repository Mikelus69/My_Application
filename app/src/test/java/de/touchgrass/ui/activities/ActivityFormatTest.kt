package de.touchgrass.ui.activities

import de.touchgrass.data.dto.PointsBreakdownDto
import de.touchgrass.data.dto.Visibility
import de.touchgrass.testing.testActivity
import de.touchgrass.testing.testSports
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class ActivityFormatTest {
    @Test
    fun `Punkte-Aufschlüsselung nennt nur vergebene Boni`() {
        assertEquals("45 min · +10 · +20 neue Sportart", PointsBreakdownDto(45, 10, 20, 0, 75).describe())
        assertEquals("30 min · +10 · +50 Wochenziel", PointsBreakdownDto(30, 10, 0, 50, 90).describe())
    }

    @Test
    fun `Aktivität wird mit Datum, Uhrzeit und Zusammenfassung angezeigt`() {
        val activity = testActivity(startedAt = "2026-10-05T09:30:00+02:00")

        assertEquals("05.10.2026, 09:30 Uhr", activity.startedAtLabel())
        assertEquals("45 min · ~480 kcal · 75 Punkte", activity.summary())
    }

    @Test
    fun `Verlauf nennt die Distanz mit einer Nachkommastelle, ohne Schritte`() {
        val tracked = testActivity().copy(distanceM = 2430, steps = 3120, hasRoute = true)

        assertEquals("45 min · 2,4 km · ~480 kcal · 75 Punkte", tracked.summary())
        assertEquals("45 min · ~480 kcal · 75 Punkte", testActivity().copy(steps = 3120).summary())
    }

    @Test
    fun `Sportart wird mit Emoji angezeigt, unbekannte mit Code`() {
        assertEquals("🏃 Joggen", testSports.labelFor("RUNNING"))
        assertEquals("CURLING", testSports.labelFor("CURLING"))
    }

    @Test
    fun `Sichtbarkeit wird mit Emoji angezeigt`() {
        assertEquals(listOf("🔒 Privat", "👥 Freunde", "🌎 Öffentlich"), Visibility.entries.map { it.label() })
    }

    @Test
    fun `Kilometer mit Komma und fester Zahl an Nachkommastellen`() {
        assertEquals("2,43 km", formatKm(2430, 2))
        assertEquals("2,4 km", formatKm(2430, 1))
        assertEquals("0,00 km", formatKm(0, 2))
        assertEquals("1,00 km", formatKm(999, 2))
        assertEquals("12,3 km", formatKm(12346, 1))
        assertEquals("2,5 km", formatKm(2450, 1))
        assertEquals("2,45 km", formatKm(2445, 2))
        assertEquals("1234,6 km", formatKm(1_234_567, 1))
    }

    @Test
    fun `Schritte mit Tausenderpunkt, ein Schritt in der Einzahl`() {
        val default = Locale.getDefault()
        Locale.setDefault(Locale.US)
        try {
            assertEquals("3.120", formatCount(3120))
            assertEquals("100.000", formatCount(100000))
            assertEquals("999", formatCount(999))
            assertEquals("1.000.000", formatCount(1_000_000))
            assertEquals("3.120 Schritte", stepsLabel(3120))
            assertEquals("1 Schritt", stepsLabel(1))
            assertEquals("0 Schritte", stepsLabel(0))
        } finally {
            Locale.setDefault(default)
        }
    }
}
