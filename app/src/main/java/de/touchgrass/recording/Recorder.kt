package de.touchgrass.recording

import android.Manifest
import android.content.pm.ServiceInfo
import android.os.Build
import de.touchgrass.data.TimerState
import de.touchgrass.data.Track
import de.touchgrass.data.dto.SportDto

data class RecordingAccess(
    val fineLocation: Boolean = false,
    val activityRecognition: Boolean = false,
    val notifications: Boolean = false,
    val stepCounter: Boolean = false,
)

data class RecordingParts(val route: Boolean, val steps: Boolean) {
    val any: Boolean get() = route || steps
}

interface Recorder {
    fun access(): RecordingAccess
    fun start(timer: TimerState)
    fun stop()
}

fun recordingParts(track: Track, access: RecordingAccess): RecordingParts =
    RecordingParts(
        route = track.tracksRoute && access.fineLocation,
        steps = track.countsSteps && access.activityRecognition && access.stepCounter,
    )

fun serviceTypes(parts: RecordingParts): Int =
    (if (parts.route) ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION else 0) or
        (if (parts.steps) ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH else 0)

// Die Android-Version kommt als Parameter, damit die Regel im JVM-Test läuft. Dort ist Build.VERSION.SDK_INT immer 0.
fun recordingPermissions(sport: SportDto?, stepCounter: Boolean, sdkInt: Int): List<String> {
    if (sport == null) return emptyList()
    val steps = sport.countsSteps && stepCounter
    return buildList {
        if (sport.tracksRoute) {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
        if (steps && sdkInt >= Build.VERSION_CODES.Q) add(Manifest.permission.ACTIVITY_RECOGNITION)
        if ((sport.tracksRoute || steps) && sdkInt >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
    }
}
