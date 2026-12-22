package de.touchgrass.ui.record

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.PowerManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.touchgrass.ui.activities.formatKm
import de.touchgrass.ui.activities.stepsLabel
import de.touchgrass.ui.components.SportPicker
import java.time.Duration

@Composable
fun TimerScreen(viewModel: TimerViewModel, onOpenForm: () -> Unit, onRecordManually: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val timer = state.timer
    val now = rememberNow(ticking = timer?.isPaused == false)
    // Das Ergebnis der Anfrage zählt nicht: start() prüft selbst, was erlaubt ist, und der Timer startet in jedem Fall.
    val requestPermissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { viewModel.start() }
    // Zurück aus den Einstellungen: Hinweise und Live-Werte passen sofort, den Dienst startet MainActivity.onResume mit den neuen Berechtigungen.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshAccess() }
    val context = LocalContext.current
    // Den Energiesparmodus stellt man meist über die Schnellleiste um, dabei kommt kein ON_RESUME.
    LifecycleStartEffect(context, viewModel) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(receiverContext: Context, intent: Intent) = viewModel.refreshAccess()
        }
        ContextCompat.registerReceiver(context, receiver, IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED)
        onStopOrDispose { context.unregisterReceiver(receiver) }
    }
    LaunchedEffect(state.openForm) {
        if (state.openForm) {
            viewModel.onFormOpened()
            onOpenForm()
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Aktivität", style = MaterialTheme.typography.headlineMedium)
        state.sportsError?.let {
            Text(it, color = MaterialTheme.colorScheme.error)
            TextButton(onClick = viewModel::loadSports) { Text("Erneut versuchen") }
        }
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

        SportPicker(
            sports = state.sports,
            selectedCode = state.sportCode,
            onSelect = { code -> if (code != null) viewModel.onSportChange(code) },
            enabled = timer == null,
        )
        state.recordingLabel?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }

        Text(formatElapsed(timer?.elapsed(now) ?: Duration.ZERO), style = MaterialTheme.typography.displayLarge)
        val track = state.track
        val parts = state.parts
        if (timer != null && track != null && parts != null) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (parts.route) {
                    val distance = remember(track) { track.distanceM() }
                    Text("📍 ${formatKm(distance, 2)}", style = MaterialTheme.typography.titleLarge)
                }
                if (parts.steps) Text("👟 ${stepsLabel(track.steps ?: 0)}", style = MaterialTheme.typography.titleLarge)
                state.hints.forEach { Text(it, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center) }
            }
        }

        if (timer == null) {
            Button(onClick = {
                val permissions = viewModel.permissionsForStart(Build.VERSION.SDK_INT)
                if (permissions.isEmpty()) viewModel.start() else requestPermissions.launch(permissions.toTypedArray())
            }) { Text("▶ Start") }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (timer.isPaused) {
                    Button(onClick = viewModel::resume) { Text("▶ Weiter") }
                } else {
                    OutlinedButton(onClick = viewModel::pause) { Text("⏸ Pause") }
                }
                Button(onClick = viewModel::stop) { Text("⏹ Stopp") }
            }
        }

        TextButton(onClick = onRecordManually) { Text("Ohne Timer nachtragen") }
    }

    if (state.batterySaverWarning) {
        AlertDialog(
            onDismissRequest = viewModel::onBatterySaverSeen,
            title = { Text("Energiesparmodus ist an") },
            text = { Text(BATTERY_SAVER) },
            confirmButton = { TextButton(onClick = viewModel::onBatterySaverSeen) { Text("OK") } },
            titleContentColor = MaterialTheme.colorScheme.error,
        )
    }
}
