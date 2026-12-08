package de.touchgrass.recording

import android.Manifest
import android.annotation.SuppressLint
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.LocationManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.core.location.LocationListenerCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.location.LocationRequestCompat
import de.touchgrass.TouchGrassApp
import de.touchgrass.data.Track

const val EXTRA_ROUTE = "de.touchgrass.extra.ROUTE"
const val EXTRA_STEPS = "de.touchgrass.extra.STEPS"
const val EXTRA_STARTED_AT = "de.touchgrass.extra.STARTED_AT"

class RecordingService : Service() {
    private val trackStore by lazy { (application as TouchGrassApp).container.trackStore }
    private var locationListener: LocationListenerCompat? = null
    private var stepListener: SensorEventListener? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        // Jeder Start des Dienstes beginnt einen neuen Abschnitt, auch der Neustart, nachdem Android den Dienst beendet hat.
        // So verbindet die Strecke nie Punkte über eine Pause oder eine Lücke hinweg.
        trackStore.update(Track::newSegment)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val route = intent?.getBooleanExtra(EXTRA_ROUTE, false) == true
        val steps = intent?.getBooleanExtra(EXTRA_STEPS, false) == true
        val startedAt = intent?.getLongExtra(EXTRA_STARTED_AT, System.currentTimeMillis()) ?: System.currentTimeMillis()
        val sportLabel = trackStore.track.value?.sportLabel.orEmpty()
        ServiceCompat.startForeground(
            this,
            RECORDING_NOTIFICATION_ID,
            recordingNotification(this, sportLabel, startedAt),
            serviceTypes(RecordingParts(route, steps)),
        )
        // Die Pause hebt nur „▶ Weiter“ im Timer auf. Ein später Start nach „Stopp“, „Pause“ oder Abmelden endet deshalb sofort,
        // startForeground muss aber trotzdem vorher kommen, sonst beendet Android die App. stopSelfResult(startId) beendet einen
        // schnellen neuen Start nicht mit.
        val track = trackStore.track.value
        if (track == null || track.paused) {
            stopSelfResult(startId)
            return START_NOT_STICKY
        }
        if (route && locationListener == null) startLocation()
        if (steps && stepListener == null) startSteps()
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        stopLocation()
        stepListener?.let { getSystemService(SensorManager::class.java)?.unregisterListener(it) }
        stepListener = null
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    private fun startLocation() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) return
        val manager = getSystemService(LocationManager::class.java) ?: return
        val provider = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && LocationManagerCompat.hasProvider(manager, LocationManager.FUSED_PROVIDER)) {
            LocationManager.FUSED_PROVIDER
        } else {
            LocationManager.GPS_PROVIDER
        }
        if (!LocationManagerCompat.hasProvider(manager, provider)) return
        val request = LocationRequestCompat.Builder(5_000L).setQuality(LocationRequestCompat.QUALITY_HIGH_ACCURACY).build()
        val listener = LocationListenerCompat { location ->
            trackStore.update { it.withLocation(location.latitude, location.longitude, if (location.hasAccuracy()) location.accuracy else null) }
        }
        LocationManagerCompat.requestLocationUpdates(manager, provider, request, ContextCompat.getMainExecutor(this), listener)
        locationListener = listener
    }

    @SuppressLint("MissingPermission")
    private fun stopLocation() {
        val listener = locationListener ?: return
        getSystemService(LocationManager::class.java)?.let { LocationManagerCompat.removeUpdates(it, listener) }
        locationListener = null
    }

    private fun startSteps() {
        val manager = getSystemService(SensorManager::class.java) ?: return
        val sensor = manager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) ?: return
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                trackStore.update { it.withStepCounter(event.values[0]) }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL, 5_000_000)
        stepListener = listener
    }
}
