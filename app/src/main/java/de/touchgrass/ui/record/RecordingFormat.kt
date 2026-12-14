package de.touchgrass.ui.record

import de.touchgrass.data.Track
import de.touchgrass.data.dto.SportDto
import de.touchgrass.recording.RecordingAccess
import de.touchgrass.recording.recordingParts

const val NO_FINE_LOCATION = "Ohne genauen Standort keine Strecke."
const val BATTERY_SAVER = "Im Energiesparmodus wird die Strecke ungenau, solange der Bildschirm aus ist."
const val NO_STEP_COUNTER = "Dieses Handy hat keinen Schrittzähler."
const val NO_ACTIVITY_RECOGNITION = "Ohne „Körperliche Aktivität“ keine Schritte."
const val NO_NOTIFICATIONS = "Ohne Benachrichtigungen siehst du die Aufzeichnung nicht in der Statusleiste."

fun SportDto.recordingLabel(): String? = when {
    tracksRoute && countsSteps -> "📍 Strecke und 👟 Schritte werden aufgezeichnet"
    tracksRoute -> "📍 Strecke wird aufgezeichnet"
    countsSteps -> "👟 Schritte werden aufgezeichnet"
    else -> null
}

fun recordingHints(track: Track, access: RecordingAccess): List<String> {
    val parts = recordingParts(track, access)
    return buildList {
        if (track.tracksRoute && !access.fineLocation) add(NO_FINE_LOCATION)
        if (parts.route && access.batterySaver) add(BATTERY_SAVER)
        if (track.countsSteps && !access.stepCounter) add(NO_STEP_COUNTER)
        if (track.countsSteps && access.stepCounter && !access.activityRecognition) add(NO_ACTIVITY_RECOGNITION)
        if (parts.any && !access.notifications) add(NO_NOTIFICATIONS)
    }
}
