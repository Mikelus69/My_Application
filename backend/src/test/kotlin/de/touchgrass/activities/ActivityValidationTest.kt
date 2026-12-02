package de.touchgrass.activities

import de.touchgrass.plugins.ApiException
import java.time.LocalDate
import java.time.OffsetDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class ActivityValidationTest {
    private val now = OffsetDateTime.parse("2026-10-05T12:00:00+02:00")

    private fun failingField(block: () -> Unit): String? = assertFailsWith<ApiException> { block() }.field

    private fun failure(block: () -> Unit): List<String?> = assertFailsWith<ApiException> { block() }.let { listOf(it.field, it.message) }

    @Test
    fun `Startzeit darf höchstens 5 Minuten in der Zukunft liegen`() {
        assertEquals(now.plusMinutes(5), ActivityValidation.startedAt("2026-10-05T12:05:00+02:00", now))
        assertEquals("startedAt", failingField { ActivityValidation.startedAt("2026-10-05T12:06:00+02:00", now) })
        assertEquals("startedAt", failingField { ActivityValidation.startedAt("gestern", now) })
    }

    @Test
    fun `Dauer zwischen 1 und 1440 Minuten`() {
        ActivityValidation.durationMin(1)
        ActivityValidation.durationMin(1440)
        assertEquals("durationMin", failingField { ActivityValidation.durationMin(0) })
        assertEquals("durationMin", failingField { ActivityValidation.durationMin(1441) })
    }

    @Test
    fun `Koordinaten nur zusammen und im gültigen Bereich`() {
        ActivityValidation.location(null, null)
        ActivityValidation.location(48.16, 11.6)
        assertEquals("latitude", failingField { ActivityValidation.location(48.16, null) })
        assertEquals("latitude", failingField { ActivityValidation.location(91.0, 11.6) })
        assertEquals("longitude", failingField { ActivityValidation.location(48.16, 181.0) })
    }

    @Test
    fun `Beschreibung höchstens 500 Zeichen`() {
        ActivityValidation.description("x".repeat(500))
        assertEquals("description", failingField { ActivityValidation.description("x".repeat(501)) })
    }

    @Test
    fun `Datumsfilter im Format JJJJ-MM-TT`() {
        assertEquals(LocalDate.parse("2026-10-01"), ActivityValidation.dateFilter("2026-10-01", "from"))
        assertNull(ActivityValidation.dateFilter(null, "from"))
        assertEquals("to", failingField { ActivityValidation.dateFilter("01.10.2026", "to") })
    }

    @Test
    fun `Strecke höchstens 20000 Punkte, Abschnitte ab 2 Punkten, gültige Koordinaten`() {
        val point = listOf(48.16, 11.6)
        val invalid = listOf("route", "Die Strecke enthält ungültige Koordinaten.")

        ActivityValidation.route(null)
        ActivityValidation.route(listOf(listOf(listOf(-90.0, -180.0), listOf(90.0, 180.0)), listOf(point, point)))
        ActivityValidation.route(listOf(List(20_000) { point }))
        assertEquals(
            listOf("route", "Die Strecke darf höchstens 20.000 Punkte haben."),
            failure { ActivityValidation.route(listOf(List(20_000) { point }, listOf(point))) },
        )
        assertEquals(listOf("route", "Die Strecke braucht mindestens einen Abschnitt."), failure { ActivityValidation.route(emptyList()) })
        assertEquals(
            listOf("route", "Jeder Abschnitt der Strecke braucht mindestens 2 Punkte."),
            failure { ActivityValidation.route(listOf(listOf(point, point), listOf(listOf(91.0, 11.6)))) },
        )
        assertEquals("route", failingField { ActivityValidation.route(listOf(emptyList())) })
        assertEquals(invalid, failure { ActivityValidation.route(listOf(listOf(point, listOf(91.0, 11.6)))) })
        assertEquals(invalid, failure { ActivityValidation.route(listOf(listOf(point, listOf(48.16, 181.0)))) })
        assertEquals(invalid, failure { ActivityValidation.route(listOf(listOf(point, listOf(-90.5, 11.6)))) })
        assertEquals(invalid, failure { ActivityValidation.route(listOf(listOf(point, listOf(48.16, -180.5)))) })
        assertEquals(invalid, failure { ActivityValidation.route(listOf(listOf(point, listOf(48.16, 11.6, 520.0)))) })
        assertEquals(invalid, failure { ActivityValidation.route(listOf(listOf(point, listOf(48.16)))) })
    }

    @Test
    fun `Schritte zwischen 0 und 300000`() {
        val outside = listOf("steps", "Die Schritte müssen zwischen 0 und 300.000 liegen.")

        ActivityValidation.steps(null)
        ActivityValidation.steps(0)
        ActivityValidation.steps(300_000)
        assertEquals(outside, failure { ActivityValidation.steps(-1) })
        assertEquals(outside, failure { ActivityValidation.steps(300_001) })
    }
}
