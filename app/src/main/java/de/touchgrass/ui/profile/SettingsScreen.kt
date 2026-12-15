package de.touchgrass.ui.profile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.touchgrass.ui.components.LoadingIndicator

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    onOpenGoal: () -> Unit,
    onOpenWeight: () -> Unit,
    onOpenPassword: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var confirmDelete by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TextButton(onClick = onBack) { Text("← Zurück") }
        Text("Einstellungen", style = MaterialTheme.typography.headlineMedium)
        if (state.loading) {
            LoadingIndicator()
            return@Column
        }
        state.loadError?.let {
            Text(it, color = MaterialTheme.colorScheme.error)
            TextButton(onClick = viewModel::load) { Text("Erneut versuchen") }
            return@Column
        }
        state.message?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

        state.saved?.let { saved ->
            Text("Training", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            ListItem(
                headlineContent = { Text("Wochenziel") },
                supportingContent = { Text(goalSummary(saved.goalType, saved.goalTarget)) },
                trailingContent = { Text("›") },
                modifier = Modifier.clickable {
                    viewModel.startEditing()
                    onOpenGoal()
                },
            )
            ListItem(
                headlineContent = { Text("Körpergewicht") },
                supportingContent = { Text(weightSummary(saved.weightKg)) },
                trailingContent = { Text("›") },
                modifier = Modifier.clickable {
                    viewModel.startEditing()
                    onOpenWeight()
                },
            )

            Text("Konto", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            ListItem(
                headlineContent = { Text("Passwort ändern") },
                trailingContent = { Text("›") },
                modifier = Modifier.clickable {
                    viewModel.startEditing()
                    onOpenPassword()
                },
            )
            ListItem(
                headlineContent = { Text("Abmelden") },
                modifier = Modifier.clickable(onClick = viewModel::logOut),
            )

            Spacer(Modifier.height(16.dp))
            ListItem(
                headlineContent = { Text("Konto löschen", color = MaterialTheme.colorScheme.error) },
                modifier = Modifier.clickable { confirmDelete = true },
            )
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Konto löschen?") },
            text = { Text("Dein Konto und alle deine Daten werden endgültig gelöscht.") },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; viewModel.deleteAccount() }) { Text("Löschen") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Abbrechen") }
            },
        )
    }
}
