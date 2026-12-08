package de.touchgrass.recording

import de.touchgrass.data.Track
import de.touchgrass.data.dto.SportDto
import de.touchgrass.testing.recordingSports
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecorderTest {
    private val all = RecordingAccess(fineLocation = true, activityRecognition = true, notifications = true, stepCounter = true)

    @Test
    fun `aufgezeichnet wird nur, was Sportart, Berechtigung und Sensor erlauben`() {
        val running = Track("🏃 Joggen", tracksRoute = true, countsSteps = true)
        val cycling = Track("🚴 Radfahren", tracksRoute = true, countsSteps = false)

        assertEquals(RecordingParts(route = true, steps = true), recordingParts(running, all))
        assertEquals(RecordingParts(route = true, steps = true), recordingParts(running, all.copy(notifications = false)))
        assertEquals(RecordingParts(route = false, steps = true), recordingParts(running, all.copy(fineLocation = false)))
        assertEquals(RecordingParts(route = true, steps = false), recordingParts(running, all.copy(activityRecognition = false)))
        assertEquals(RecordingParts(route = true, steps = false), recordingParts(running, all.copy(stepCounter = false)))
        assertEquals(RecordingParts(route = true, steps = false), recordingParts(cycling, all))
        assertTrue(recordingParts(cycling, RecordingAccess(fineLocation = true)).any)
        assertFalse(recordingParts(running, RecordingAccess(notifications = true)).any)
    }

    @Test
    fun `der Dienst bekommt die Typen Standort und Gesundheit passend zu den Teilen`() {
        assertEquals(8, serviceTypes(RecordingParts(route = true, steps = false)))
        assertEquals(256, serviceTypes(RecordingParts(route = false, steps = true)))
        assertEquals(264, serviceTypes(RecordingParts(route = true, steps = true)))
        assertEquals(0, serviceTypes(RecordingParts(route = false, steps = false)))
    }

    @Test
    fun `beim Start fragt die App nur nach dem Nötigen`() {
        val (cycling, running, yoga) = recordingSports
        val stepsOnly = SportDto("STEPS", "Nur Schritte", "👣", 3.0, countsSteps = true)
        val location = listOf("android.permission.ACCESS_FINE_LOCATION", "android.permission.ACCESS_COARSE_LOCATION")
        val activity = "android.permission.ACTIVITY_RECOGNITION"
        val notifications = "android.permission.POST_NOTIFICATIONS"

        assertEquals(location + activity + notifications, recordingPermissions(running, stepCounter = true, sdkInt = 33))
        assertEquals(location + activity, recordingPermissions(running, stepCounter = true, sdkInt = 32))
        assertEquals(location + activity, recordingPermissions(running, stepCounter = true, sdkInt = 29))
        assertEquals(location, recordingPermissions(running, stepCounter = true, sdkInt = 28))
        assertEquals(location, recordingPermissions(running, stepCounter = true, sdkInt = 26))
        assertEquals(location + notifications, recordingPermissions(running, stepCounter = false, sdkInt = 33))
        assertEquals(location + notifications, recordingPermissions(cycling, stepCounter = true, sdkInt = 33))
        assertEquals(listOf(activity, notifications), recordingPermissions(stepsOnly, stepCounter = true, sdkInt = 33))
        assertEquals(emptyList<String>(), recordingPermissions(stepsOnly, stepCounter = false, sdkInt = 33))
        assertEquals(emptyList<String>(), recordingPermissions(yoga, stepCounter = true, sdkInt = 33))
        assertEquals(emptyList<String>(), recordingPermissions(null, stepCounter = true, sdkInt = 33))
    }
}
