package de.touchgrass.ui.record

import de.touchgrass.data.Track
import de.touchgrass.data.dto.SportDto
import de.touchgrass.recording.RecordingAccess
import de.touchgrass.testing.recordingSports
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RecordingFormatTest {
    @Test
    fun `vor dem Start steht, was die Sportart aufzeichnet`() {
        val (cycling, running, yoga) = recordingSports

        assertEquals("📍 Strecke und 👟 Schritte werden aufgezeichnet", running.recordingLabel())
        assertEquals("📍 Strecke wird aufgezeichnet", cycling.recordingLabel())
        assertEquals("👟 Schritte werden aufgezeichnet", SportDto("STEPS", "Nur Schritte", "👣", 3.0, countsSteps = true).recordingLabel())
        assertNull(yoga.recordingLabel())
    }

    @Test
    fun `Hinweise nennen, was fehlt`() {
        val running = Track("🏃 Joggen", tracksRoute = true, countsSteps = true)
        val cycling = Track("🚴 Radfahren", tracksRoute = true, countsSteps = false)
        val all = RecordingAccess(fineLocation = true, activityRecognition = true, notifications = true, stepCounter = true)

        assertEquals(emptyList<String>(), recordingHints(running, all))
        assertEquals(
            listOf("Ohne genauen Standort keine Strecke.", "Dieses Handy hat keinen Schrittzähler."),
            recordingHints(running, all.copy(fineLocation = false, stepCounter = false)),
        )
        assertEquals(listOf("Ohne „Körperliche Aktivität“ keine Schritte."), recordingHints(running, all.copy(activityRecognition = false)))
        assertEquals(
            listOf("Ohne „Körperliche Aktivität“ keine Schritte.", "Ohne Benachrichtigungen siehst du die Aufzeichnung nicht in der Statusleiste."),
            recordingHints(running, all.copy(activityRecognition = false, notifications = false)),
        )
        assertEquals(
            listOf(NO_FINE_LOCATION, NO_ACTIVITY_RECOGNITION),
            recordingHints(running, all.copy(fineLocation = false, activityRecognition = false, notifications = false)),
        )
        assertEquals(emptyList<String>(), recordingHints(cycling, all.copy(activityRecognition = false, stepCounter = false)))
        assertEquals(listOf(NO_FINE_LOCATION), recordingHints(cycling, RecordingAccess()))
    }

    @Test
    fun `Energiesparmodus erscheint als Hinweis, wenn eine Strecke aufgezeichnet wird`() {
        val running = Track("🏃 Joggen", tracksRoute = true, countsSteps = true)
        val cycling = Track("🚴 Radfahren", tracksRoute = true, countsSteps = false)
        val all = RecordingAccess(fineLocation = true, activityRecognition = true, notifications = true, stepCounter = true)

        assertEquals(
            listOf("Im Energiesparmodus wird die Strecke ungenau, solange der Bildschirm aus ist."),
            recordingHints(cycling, all.copy(batterySaver = true)),
        )
        assertEquals(listOf(BATTERY_SAVER), recordingHints(running, all.copy(batterySaver = true)))
        assertEquals(emptyList<String>(), recordingHints(cycling, all))
    }

    @Test
    fun `ohne Strecke kein Hinweis zum Energiesparmodus`() {
        val stepsOnly = Track("👣 Nur Schritte", tracksRoute = false, countsSteps = true)
        val cycling = Track("🚴 Radfahren", tracksRoute = true, countsSteps = false)
        val all = RecordingAccess(fineLocation = true, activityRecognition = true, notifications = true, stepCounter = true, batterySaver = true)

        assertEquals(emptyList<String>(), recordingHints(stepsOnly, all))
        assertEquals(listOf(NO_FINE_LOCATION), recordingHints(cycling, all.copy(fineLocation = false)))
    }

    @Test
    fun `Hinweis zum Energiesparmodus steht vor denen zu Schritten und Benachrichtigungen`() {
        val running = Track("🏃 Joggen", tracksRoute = true, countsSteps = true)
        val all = RecordingAccess(fineLocation = true, activityRecognition = true, notifications = true, stepCounter = true, batterySaver = true)

        assertEquals(
            listOf(BATTERY_SAVER, NO_STEP_COUNTER, NO_NOTIFICATIONS),
            recordingHints(running, all.copy(stepCounter = false, notifications = false)),
        )
        assertEquals(
            listOf(BATTERY_SAVER, NO_ACTIVITY_RECOGNITION, NO_NOTIFICATIONS),
            recordingHints(running, all.copy(activityRecognition = false, notifications = false)),
        )
    }
}
