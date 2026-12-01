package de.touchgrass.recording

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import de.touchgrass.MainActivity
import de.touchgrass.R

const val RECORDING_CHANNEL = "recording"
const val RECORDING_NOTIFICATION_ID = 1
const val EXTRA_OPEN_TIMER = "de.touchgrass.extra.OPEN_TIMER"

fun recordingNotification(context: Context, sportLabel: String, startedAt: Long): Notification {
    NotificationManagerCompat.from(context).createNotificationChannel(
        NotificationChannelCompat.Builder(RECORDING_CHANNEL, NotificationManagerCompat.IMPORTANCE_LOW)
            .setName("Aufzeichnung")
            .build(),
    )
    val openTimer = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java)
            .putExtra(EXTRA_OPEN_TIMER, true)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
    return NotificationCompat.Builder(context, RECORDING_CHANNEL)
        .setSmallIcon(R.drawable.ic_recording)
        .setContentTitle("TouchGrass zeichnet auf")
        .setContentText(sportLabel)
        .setUsesChronometer(true)
        .setWhen(startedAt)
        .setShowWhen(true)
        .setOngoing(true)
        .setOnlyAlertOnce(true)
        .setCategory(NotificationCompat.CATEGORY_WORKOUT)
        .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        .setContentIntent(openTimer)
        .build()
}
