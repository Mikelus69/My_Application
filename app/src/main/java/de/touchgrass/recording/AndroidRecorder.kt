package de.touchgrass.recording

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Build
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import de.touchgrass.data.TimerState
import de.touchgrass.data.TrackStore

class AndroidRecorder(private val context: Context, private val tracks: TrackStore) : Recorder {
    override fun access(): RecordingAccess = RecordingAccess(
        fineLocation = granted(Manifest.permission.ACCESS_FINE_LOCATION),
        activityRecognition = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || granted(Manifest.permission.ACTIVITY_RECOGNITION),
        notifications = NotificationManagerCompat.from(context).areNotificationsEnabled(),
        stepCounter = context.getSystemService(SensorManager::class.java)?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) != null,
        batterySaver = batterySaver(),
    )

    override fun start(timer: TimerState) {
        val track = tracks.track.value?.takeUnless { it.paused } ?: return
        val parts = recordingParts(track, access())
        if (!parts.any) return
        val intent = Intent(context, RecordingService::class.java)
            .putExtra(EXTRA_ROUTE, parts.route)
            .putExtra(EXTRA_STEPS, parts.steps)
            .putExtra(EXTRA_STARTED_AT, timer.startedAt.plus(timer.pausedTotal).toEpochMilli())
        try {
            ContextCompat.startForegroundService(context, intent)
        } catch (e: IllegalStateException) {
            Log.w("TouchGrass", "Aufzeichnung nicht gestartet", e)
        }
    }

    override fun stop() {
        context.stopService(Intent(context, RecordingService::class.java))
    }

    private fun granted(permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    private fun batterySaver(): Boolean {
        val power = context.getSystemService(PowerManager::class.java) ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) power.locationPowerSaveMode else PowerManager.LOCATION_MODE_NO_CHANGE
        return batterySaverLimitsLocation(power.isPowerSaveMode, mode, Build.VERSION.SDK_INT)
    }
}
