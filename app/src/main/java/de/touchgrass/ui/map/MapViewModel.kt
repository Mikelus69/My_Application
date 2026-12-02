package de.touchgrass.ui.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.touchgrass.data.ApiException
import de.touchgrass.data.SportApi
import de.touchgrass.data.apiCall
import de.touchgrass.data.dto.ActivityDto
import de.touchgrass.data.dto.RouteDto
import de.touchgrass.data.dto.SportDto
import de.touchgrass.ui.UiState
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.maplibre.compose.camera.CameraPosition

data class MapContent(val activities: List<ActivityDto>, val sports: List<SportDto>)

data class SheetRoute(val activityId: Long, val route: UiState<RouteDto>)

class MapViewModel(private val api: SportApi) : ViewModel() {
    private val _state = MutableStateFlow<UiState<MapContent>>(UiState.Loading)
    val state: StateFlow<UiState<MapContent>> = _state.asStateFlow()

    private val _route = MutableStateFlow<SheetRoute?>(null)
    val route: StateFlow<SheetRoute?> = _route.asStateFlow()

    fun refresh() {
        viewModelScope.launch {
            _state.value = try {
                coroutineScope {
                    val activities = async { apiCall { api.mapActivities() } }
                    val sports = async { apiCall { api.sports() } }
                    UiState.Content(MapContent(activities.await(), sports.await()))
                }
            } catch (e: ApiException) {
                UiState.Error(e.message)
            }
        }
    }

    fun loadRoute(activityId: Long) {
        _route.value = SheetRoute(activityId, UiState.Loading)
        viewModelScope.launch {
            val result = api.routeState(activityId)
            if (_route.value?.activityId == activityId) _route.value = SheetRoute(activityId, result)
        }
    }

    fun clearRoute() {
        _route.value = null
    }
}

/** Die Liste kommt neueste zuerst, also steht die letzte eigene Aktivität vorne. */
fun startPosition(activities: List<ActivityDto>): CameraPosition =
    activities.firstNotNullOfOrNull { if (it.mine) it.geoPoint() else null }
        ?.let { CameraPosition(target = it.toPosition(), zoom = 13.0) }
        ?: GERMANY
