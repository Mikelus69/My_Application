package de.touchgrass.ui.map

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import de.touchgrass.data.ApiException
import de.touchgrass.data.SportApi
import de.touchgrass.data.apiCall
import de.touchgrass.data.dto.RouteDto
import de.touchgrass.ui.UiState
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import org.maplibre.compose.camera.CameraPosition
import org.maplibre.compose.camera.rememberCameraState
import org.maplibre.compose.expressions.dsl.const
import org.maplibre.compose.expressions.value.LineCap
import org.maplibre.compose.expressions.value.LineJoin
import org.maplibre.compose.layers.CircleLayer
import org.maplibre.compose.layers.LineLayer
import org.maplibre.compose.map.GestureOptions
import org.maplibre.compose.map.MapOptions
import org.maplibre.compose.map.MaplibreMap
import org.maplibre.compose.map.RenderOptions
import org.maplibre.compose.sources.GeoJsonData
import org.maplibre.compose.sources.rememberGeoJsonSource
import org.maplibre.compose.style.BaseStyle
import org.maplibre.spatialk.geojson.BoundingBox
import org.maplibre.spatialk.geojson.Feature
import org.maplibre.spatialk.geojson.FeatureCollection
import org.maplibre.spatialk.geojson.LineString
import org.maplibre.spatialk.geojson.Point
import org.maplibre.spatialk.geojson.Position

const val ROUTE_FAILED = "Strecke konnte nicht geladen werden."

suspend fun SportApi.routeState(id: Long): UiState<RouteDto> =
    try {
        UiState.Content(apiCall { route(id) })
    } catch (e: ApiException) {
        UiState.Error(ROUTE_FAILED)
    }

fun RouteDto.lines(): FeatureCollection<LineString, JsonObject?> =
    FeatureCollection(
        segments.filter { it.size >= 2 }.map { segment ->
            Feature(geometry = LineString(segment.map { Position(longitude = it[1], latitude = it[0]) }), properties = null)
        }
    )

fun RouteDto.boundingBox(): BoundingBox? {
    val points = segments.flatten()
    if (points.isEmpty()) return null
    return BoundingBox(
        west = points.minOf { it[1] },
        south = points.minOf { it[0] },
        east = points.maxOf { it[1] },
        north = points.maxOf { it[0] },
    )
}

fun RouteDto.startPoint(): GeoPoint? = segments.firstOrNull { it.isNotEmpty() }?.first()?.let { GeoPoint(it[0], it[1]) }

fun RouteDto.endPoint(): GeoPoint? = segments.lastOrNull { it.isNotEmpty() }?.last()?.let { GeoPoint(it[0], it[1]) }

@Composable
fun RouteSection(route: UiState<RouteDto>?) {
    when (route) {
        null -> {}
        UiState.Loading -> Box(Modifier.fillMaxWidth().aspectRatio(4f / 3f).background(MaterialTheme.colorScheme.surfaceVariant))
        is UiState.Error -> Text(route.message, color = MaterialTheme.colorScheme.error)
        is UiState.Content -> RouteMap(route.data)
    }
}

private class MapLifecycle : LifecycleOwner {
    val registry = LifecycleRegistry(this)
    override val lifecycle: Lifecycle get() = registry
}

@Composable
private fun RouteMap(route: RouteDto) {
    val bounds = route.boundingBox() ?: return
    val start = route.startPoint() ?: return
    val end = route.endPoint() ?: return
    val scope = rememberCoroutineScope()
    val cameraState = rememberCameraState(firstPosition = CameraPosition(target = start.toPosition(), zoom = 14.0))
    val color = MaterialTheme.colorScheme.primary
    val lineData = remember(route) { GeoJsonData.Features(route.lines()) }
    val startData = remember(start) { GeoJsonData.Features(Point(start.toPosition())) }
    val endData = remember(end) { GeoJsonData.Features(Point(end.toPosition())) }
    val parent = LocalLifecycleOwner.current.lifecycle
    val mapLifecycle = remember { MapLifecycle() }
    DisposableEffect(parent) {
        val follow = LifecycleEventObserver { _, event ->
            if (mapLifecycle.registry.currentState != Lifecycle.State.DESTROYED) mapLifecycle.registry.handleLifecycleEvent(event)
        }
        parent.addObserver(follow)
        onDispose { parent.removeObserver(follow) }
    }
    CompositionLocalProvider(LocalLifecycleOwner provides mapLifecycle) {
        Box(Modifier.fillMaxWidth().aspectRatio(4f / 3f)) {
            MaplibreMap(
                modifier = Modifier.matchParentSize(),
                baseStyle = BaseStyle.Uri(MAP_STYLE_URL),
                cameraState = cameraState,
                options = MapOptions(
                    renderOptions = RenderOptions(renderMode = RenderOptions.RenderMode.TextureView),
                    gestureOptions = GestureOptions.AllDisabled,
                ),
                // Der Ausschnitt kommt erst nach dem Laden, weil newLatLngBounds die Größe der Karte braucht.
                onMapLoadFinished = { scope.launch { cameraState.animateTo(boundingBox = bounds, padding = PaddingValues(24.dp)) } },
            ) {
                LineLayer(
                    id = "route-line",
                    source = rememberGeoJsonSource(lineData),
                    color = const(color),
                    width = const(4.dp),
                    cap = const(LineCap.Round),
                    join = const(LineJoin.Round),
                )
                CircleLayer(
                    id = "route-start",
                    source = rememberGeoJsonSource(startData),
                    color = const(Color.White),
                    radius = const(6.dp),
                    strokeColor = const(color),
                    strokeWidth = const(3.dp),
                )
                CircleLayer(
                    id = "route-end",
                    source = rememberGeoJsonSource(endData),
                    color = const(color),
                    radius = const(6.dp),
                    strokeColor = const(Color.White),
                    strokeWidth = const(2.dp),
                )
            }
            // Beim Start verbietet MapLibre den Eltern das Abfangen, die erste Wischgeste ginge an die starre Karte statt an Details oder Fenster. Die leeren Flächen nehmen der Karte die Berührungen ab, ohne sie zu verbrauchen; frei bleibt die Ecke mit dem „i“ der Quellenangabe.
            Box(Modifier.matchParentSize().padding(bottom = 48.dp).pointerInput(Unit) {})
            Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(48.dp).padding(end = 48.dp).pointerInput(Unit) {})
        }
    }
    // MapLibre Compose gibt eine Karte nur bei ON_DESTROY ihres LifecycleOwner frei; im Fenster ist das die weiterlaufende Activity. Effekte enden in umgekehrter Reihenfolge, die Karte hört dieses Ende also noch.
    DisposableEffect(mapLifecycle) {
        onDispose {
            if (mapLifecycle.registry.currentState.isAtLeast(Lifecycle.State.CREATED)) {
                mapLifecycle.registry.currentState = Lifecycle.State.DESTROYED
            }
        }
    }
}
