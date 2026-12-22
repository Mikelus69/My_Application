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
    fun `Energiesparmodus steht nicht unter den Hinweisen, dafür gibt es ein Popup`() {
        val running = Track("🏃 Joggen", tracksRoute = true, countsSteps = true)
        val all = RecordingAccess(fineLocation = true, activityRecognition = true, notifications = true, stepCounter = true, batterySaver = true)

        assertEquals(emptyList<String>(), recordingHints(running, all))
        assertEquals(listOf(NO_STEP_COUNTER, NO_NOTIFICATIONS), recordingHints(running, all.copy(stepCounter = false, notifications = false)))
    }
}
