package de.touchgrass.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.touchgrass.data.dto.GoalType
import de.touchgrass.ui.components.FormField

@Composable
fun WeeklyGoalScreen(viewModel: SettingsViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.done) {
        if (state.done) {
            viewModel.onDoneHandled()
            onBack()
        }
    }

    SettingsPage("Wochenziel", state.error, onBack) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GoalType.entries.forEach { type ->
                FilterChip(
                    selected = state.goalType == type,
                    onClick = { viewModel.onGoalTypeChange(type) },
                    label = { Text(type.label()) },
                )
            }
        }
        FormField(state.goalTarget, viewModel::onGoalTargetChange, "${state.goalType.label()} pro Woche", state.fieldErrors["goalTarget"], KeyboardType.Number)
        Button(onClick = viewModel::saveGoal, modifier = Modifier.fillMaxWidth()) { Text("Speichern") }
    }
}

@Composable
fun WeightScreen(viewModel: SettingsViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.done) {
        if (state.done) {
            viewModel.onDoneHandled()
            onBack()
        }
    }

    SettingsPage("Körpergewicht", state.error, onBack) {
        FormField(state.weight, viewModel::onWeightChange, "Körpergewicht in kg (freiwillig)", state.fieldErrors["weightKg"], KeyboardType.Decimal)
        Text(
            "Damit wird die kcal-Schätzung genauer.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(onClick = viewModel::saveWeight, modifier = Modifier.fillMaxWidth()) { Text("Speichern") }
    }
}

@Composable
fun PasswordScreen(viewModel: SettingsViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.done) {
        if (state.done) {
            viewModel.onDoneHandled()
            onBack()
        }
    }

    SettingsPage("Passwort ändern", state.error, onBack) {
        FormField(state.oldPassword, viewModel::onOldPasswordChange, "Bisheriges Passwort", state.fieldErrors["oldPassword"], isPassword = true)
        FormField(state.newPassword, viewModel::onNewPasswordChange, "Neues Passwort (mind. 8 Zeichen)", state.fieldErrors["newPassword"], isPassword = true)
        Button(onClick = viewModel::changePassword, modifier = Modifier.fillMaxWidth()) { Text("Passwort ändern") }
    }
}

@Composable
private fun SettingsPage(title: String, error: String?, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TextButton(onClick = onBack) { Text("← Zurück") }
        Text(title, style = MaterialTheme.typography.headlineMedium)
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        content()
    }
}
