package de.touchgrass.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackTest {
    private val walking = Track("🚶 Gehen", tracksRoute = true, countsSteps = true)

    @Test
    fun `ungenaue Punkte und Punkte unter 5 Metern Abstand fallen weg`() {
        val track = walking.resume()
            .withLocation(48.0, 11.0, 10f)
            .withLocation(48.1, 11.0, 10.5f)
            .withLocation(48.00003, 11.0, 5f)
            .withLocation(48.00006, 11.0, 5f)
            .withLocation(48.0001, 11.0, 5f)
            .withLocation(48.1234564, 11.9876546, null)

        assertEquals(
            listOf(listOf(listOf(48.0, 11.0), listOf(48.00006, 11.0), listOf(48.123456, 11.987655))),
            track.segments,
        )
    }

    @Test
    fun `in der Pause entstehen weder Punkte noch Schritte, Weiter beginnt einen neuen Abschnitt`() {
        val paused = walking.resume()
            .withLocation(48.0, 11.0, 5f)
            .withLocation(48.01, 11.0, 5f)
            .withStepCounter(1000f)
            .withStepCounter(1100f)
            .pause()

        val resumed = paused.withLocation(48.05, 11.0, 5f).withStepCounter(1300f).resume()
            .withLocation(48.1, 11.0, 5f)
            .withLocation(48.11, 11.0, 5f)

        assertTrue(paused.paused)
        assertNull(paused.lastStepCounter)
        assertSame(paused, paused.withLocation(48.05, 11.0, 5f))
        assertSame(paused, paused.withStepCounter(1300f))
        assertSame(paused, paused.pause())
        assertTrue(paused.newSegment().paused)
        assertEquals(paused.segments.plusElement(emptyList()), paused.newSegment().segments)
        assertFalse(resumed.paused)
        assertEquals(
            listOf(listOf(listOf(48.0, 11.0), listOf(48.01, 11.0)), listOf(listOf(48.1, 11.0), listOf(48.11, 11.0))),
            resumed.segments,
        )
        assertEquals(100, resumed.steps)
        assertEquals(3, resumed.resume().resume().segments.size)
        assertEquals(
            listOf(listOf(listOf(48.0, 11.0), listOf(48.01, 11.0)), listOf(listOf(48.01001, 11.0))),
            paused.resume().withLocation(48.01001, 11.0, 5f).segments,
        )
    }

    @Test
    fun `Schritte zählen ab dem Wert beim Start und beim Weiter`() {
        val started = walking.resume()

        val track = started
            .withStepCounter(1000f)
            .withStepCounter(1100f)
            .pause()
            .withStepCounter(1500f)
            .resume()
            .withStepCounter(2000f)
            .withStepCounter(2050f)

        assertNull(started.stepsToSend())
        assertEquals(0, started.withStepCounter(1000f).stepsToSend())
        assertEquals(150, track.steps)
        assertEquals(150, track.stepsToSend())
        assertSame(track, track.withStepCounter(2050f))
    }

    @Test
    fun `springt der Schrittzähler nach einem Neustart zurück, zählt die App ab dem neuen Wert weiter`() {
        val counted = walking.resume().withStepCounter(1000f).withStepCounter(1200f)

        val afterReboot = counted.resume().withStepCounter(50f).withStepCounter(80f)
        val afterServiceRestart = counted.resume().withStepCounter(1500f)

        assertEquals(230, afterReboot.steps)
        assertEquals(500, afterServiceRestart.steps)
    }

    @Test
    fun `Live-Distanz verbindet keine Abschnitte, gesendet werden nur Abschnitte ab 2 Punkten`() {
        val track = walking.resume()
            .withLocation(47.9, 11.0, 5f)
            .pause().resume()
            .withLocation(48.0, 11.0, 5f)
            .withLocation(48.01, 11.0, 5f)
            .pause().resume()
            .withLocation(48.1, 11.0, 5f)
            .withLocation(48.11, 11.0, 5f)
            .pause().resume()
        val onePoint = walking.withLocation(48.0, 11.0, 5f)

        assertEquals(2224, track.distanceM())
        assertEquals(
            listOf(listOf(listOf(48.0, 11.0), listOf(48.01, 11.0)), listOf(listOf(48.1, 11.0), listOf(48.11, 11.0))),
            track.route(),
        )
        assertEquals(listOf(48.0, 11.0), track.startPoint())
        assertEquals(listOf(listOf(listOf(48.0, 11.0))), onePoint.segments)
        assertEquals(0, onePoint.distanceM())
        assertNull(onePoint.route())
        assertNull(onePoint.startPoint())
    }

    @Test
    fun `höchstens 20000 Punkte, gesendet höchstens 300000 Schritte`() {
        val points = List(20_000) { listOf(48.0 + it / 10_000.0, 11.0) }
        val full = Track("🚶 Gehen", tracksRoute = true, countsSteps = true, segments = listOf(points.take(10_000), points.drop(10_000)))
        val oneMissing = full.copy(segments = listOf(points.take(10_000), points.drop(10_000).dropLast(1)))
        val poles = full.copy(segments = listOf(List(20_000) { if (it % 2 == 0) listOf(90.0, 0.0) else listOf(-90.0, 0.0) }))

        assertSame(full, full.withLocation(50.0, 11.0, 5f))
        assertEquals(20_000, oneMissing.withLocation(50.0, 11.0, 5f).segments.sumOf { it.size })
        assertEquals(300_000, full.copy(steps = 300_001).stepsToSend())
        assertEquals(299_999, full.copy(steps = 299_999).stepsToSend())
        assertEquals(Int.MAX_VALUE, poles.distanceM())
    }
}
