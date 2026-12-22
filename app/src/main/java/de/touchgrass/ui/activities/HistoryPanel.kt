package de.touchgrass.ui.activities

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import de.touchgrass.data.photoUrl
import de.touchgrass.ui.UiState
import de.touchgrass.ui.components.LoadingIndicator
import de.touchgrass.ui.components.SportPicker

@Composable
fun HistoryPanel(viewModel: HistoryViewModel, onOpen: (Long) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.refresh() }

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Verlauf", style = MaterialTheme.typography.headlineMedium)
        SportPicker(
            sports = state.sports,
            selectedCode = state.sportFilter,
            onSelect = viewModel::onSportFilterChange,
            allLabel = "Alle Sportarten",
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Period.entries.forEach { period ->
                FilterChip(selected = state.period == period, onClick = { viewModel.onPeriodChange(period) }, label = { Text(period.label) })
            }
        }
        HorizontalDivider()
        when (val activities = state.activities) {
            UiState.Loading -> LoadingIndicator()
            is UiState.Error -> {
                Text(activities.message, color = MaterialTheme.colorScheme.error)
                TextButton(onClick = viewModel::refresh) { Text("Erneut versuchen") }
            }
            is UiState.Content -> if (activities.data.isEmpty()) {
                Text("Noch keine Aktivitäten in diesem Zeitraum.")
            } else {
                LazyColumn {
                    items(activities.data, key = { it.id }) { activity ->
                        ListItem(
                            overlineContent = { Text(activity.startedAtLabel()) },
                            headlineContent = { Text(state.sports.labelFor(activity.sportCode)) },
                            supportingContent = { Text(activity.summary()) },
                            leadingContent = activity.photoUrl()?.let { url -> { PhotoThumbnail(url) } },
                            modifier = Modifier.clickable { onOpen(activity.id) },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PhotoThumbnail(url: String) {
    AsyncImage(
        model = url,
        contentDescription = null,
        modifier = Modifier.size(56.dp).clip(RoundedCornerShape(8.dp)),
        placeholder = ColorPainter(MaterialTheme.colorScheme.surfaceVariant),
        error = ColorPainter(MaterialTheme.colorScheme.surfaceVariant),
        contentScale = ContentScale.Crop,
    )
}
