package de.touchgrass.ui.record

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import de.touchgrass.data.dto.Visibility
import de.touchgrass.ui.activities.formatCount
import de.touchgrass.ui.activities.formatDate
import de.touchgrass.ui.activities.formatKm
import de.touchgrass.ui.activities.formatTime
import de.touchgrass.ui.activities.label
import de.touchgrass.ui.components.FormField
import de.touchgrass.ui.components.SportPicker
import de.touchgrass.ui.components.WheelPicker
import de.touchgrass.ui.photo.PhotoPickers
import de.touchgrass.ui.photo.rememberPhotoPickers
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

@Composable
fun RecordScreen(viewModel: RecordViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val pickers = rememberPhotoPickers(onPicked = viewModel::onPhotoPicked, onError = viewModel::onPhotoError)
    var pickDate by remember { mutableStateOf(false) }
    var pickTime by remember { mutableStateOf(false) }
    var confirmDiscard by remember { mutableStateOf(false) }
    LaunchedEffect(state.discarded) { if (state.discarded) onBack() }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TextButton(onClick = onBack) { Text("← Zurück") }
        Text("Aktivität eintragen", style = MaterialTheme.typography.headlineMedium)
        state.savedMessage?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

        state.sportsError?.let {
            Text(it, color = MaterialTheme.colorScheme.error)
            TextButton(onClick = viewModel::loadSports) { Text("Erneut versuchen") }
        }
        SportPicker(
            sports = state.sports,
            selectedCode = state.sportCode,
            onSelect = { code -> if (code != null) viewModel.onSportChange(code) },
            error = state.fieldErrors["sportCode"],
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { pickDate = true }) { Text("📅 ${formatDate(state.date)}") }
            OutlinedButton(onClick = { pickTime = true }) { Text("🕘 ${formatTime(state.time)} Uhr") }
        }
        state.fieldErrors["startedAt"]?.let { Text(it, color = MaterialTheme.colorScheme.error) }

        FormField(state.duration, viewModel::onDurationChange, "Dauer in Minuten", state.fieldErrors["durationMin"], KeyboardType.Number)
        state.distanceM?.let { Text("📍 Strecke: ${formatKm(it, 2)}") }
        state.fieldErrors["route"]?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        state.steps?.let { Text("👟 Schritte: ${formatCount(it)}") }
        state.fieldErrors["steps"]?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        LocationPicker(
            location = state.location,
            error = state.fieldErrors["latitude"] ?: state.fieldErrors["longitude"],
            onLocationChange = viewModel::onLocationChange,
        )
        OutlinedTextField(
            value = state.description,
            onValueChange = viewModel::onDescriptionChange,
            label = { Text("Beschreibung (freiwillig)") },
            isError = state.fieldErrors["description"] != null,
            supportingText = state.fieldErrors["description"]?.let { { Text(it) } },
            minLines = 2,
            modifier = Modifier.fillMaxWidth(),
        )
        PhotoField(
            photoPath = state.photoPath,
            busy = state.photoBusy,
            enabled = !state.saving,
            error = state.fieldErrors["photo"],
            pickers = pickers,
            onRemove = viewModel::removePhoto,
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Visibility.entries.forEach { visibility ->
                FilterChip(
                    selected = state.visibility == visibility,
                    onClick = { viewModel.onVisibilityChange(visibility) },
                    label = { Text(visibility.label()) },
                )
            }
        }

        Button(onClick = viewModel::save, enabled = !state.saving && !state.photoBusy, modifier = Modifier.fillMaxWidth()) {
            Text(if (state.saving) "Speichern …" else "Speichern")
        }
        if (state.fromTimer) {
            TextButton(
                onClick = { confirmDiscard = true },
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Verwerfen") }
        }
    }

    if (pickDate) {
        DateDialog(state.date, onDismiss = { pickDate = false }, onPicked = { pickDate = false; viewModel.onDateChange(it) })
    }
    if (pickTime) {
        TimeDialog(state.time, onDismiss = { pickTime = false }, onPicked = { pickTime = false; viewModel.onTimeChange(it) })
    }
    if (confirmDiscard) {
        AlertDialog(
            onDismissRequest = { confirmDiscard = false },
            title = { Text("Aktivität verwerfen?") },
            text = { Text("Der Timer wird zurückgesetzt, die gemessene Zeit geht verloren.") },
            confirmButton = { TextButton(onClick = { confirmDiscard = false; viewModel.discard() }) { Text("Verwerfen") } },
            dismissButton = { TextButton(onClick = { confirmDiscard = false }) { Text("Abbrechen") } },
        )
    }
    if (state.newAchievements.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = viewModel::onAchievementsSeen,
            title = { Text(if (state.newAchievements.size == 1) "Neues Achievement!" else "Neue Achievements!") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.newAchievements.forEach { Text("${it.emoji} ${it.name} – ${it.description}") }
                }
            },
            confirmButton = { TextButton(onClick = viewModel::onAchievementsSeen) { Text("Super!") } },
        )
    }
}

@Composable
private fun PhotoField(
    photoPath: String?,
    busy: Boolean,
    enabled: Boolean,
    error: String?,
    pickers: PhotoPickers,
    onRemove: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Foto (freiwillig)")
        when {
            busy -> CircularProgressIndicator()
            photoPath != null -> {
                AsyncImage(
                    model = File(photoPath),
                    contentDescription = "Gewähltes Foto",
                    modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f),
                    placeholder = ColorPainter(MaterialTheme.colorScheme.surfaceVariant),
                    error = ColorPainter(MaterialTheme.colorScheme.surfaceVariant),
                    contentScale = ContentScale.Fit,
                )
                TextButton(onClick = onRemove, enabled = enabled) { Text("Entfernen") }
            }
            else -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = pickers.openGallery, enabled = enabled) { Text("🖼️ Galerie") }
                OutlinedButton(onClick = pickers.openCamera, enabled = enabled) { Text("📷 Kamera") }
            }
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateDialog(initial: LocalDate, onDismiss: () -> Unit, onPicked: (LocalDate) -> Unit) {
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = initial.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                pickerState.selectedDateMillis?.let { onPicked(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                    ?: onDismiss()
            }) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Abbrechen") } },
    ) {
        DatePicker(state = pickerState)
    }
}

@Composable
private fun TimeDialog(initial: LocalTime, onDismiss: () -> Unit, onPicked: (LocalTime) -> Unit) {
    var hour by remember { mutableIntStateOf(initial.hour) }
    var minute by remember { mutableIntStateOf(initial.minute) }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = { onPicked(LocalTime.of(hour, minute)) }) { Text("OK") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Abbrechen") } },
        text = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                WheelPicker(count = 24, initial = initial.hour, label = "Stunde", onChange = { hour = it })
                Text(":", style = MaterialTheme.typography.displayMedium, modifier = Modifier.clearAndSetSemantics {})
                WheelPicker(count = 60, initial = initial.minute, label = "Minute", onChange = { minute = it })
            }
        },
    )
}
