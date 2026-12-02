package de.touchgrass.ui.map

import de.touchgrass.data.dto.ActivityDto
import de.touchgrass.data.dto.RouteDto
import de.touchgrass.data.dto.SportDto
import de.touchgrass.testing.FakeSportApi
import de.touchgrass.testing.Gate
import de.touchgrass.testing.MainDispatcherRule
import de.touchgrass.testing.httpError
import de.touchgrass.testing.testActivity
import de.touchgrass.testing.testRoute
import de.touchgrass.testing.testSports
import de.touchgrass.ui.UiState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import java.io.IOException

class MapViewModelTest {
    @get:Rule
    val mainRule = MainDispatcherRule()

    @Test
    fun `lädt Aktivitäten für die Karte und die Sportarten`() {
        val activities = listOf(testActivity(id = 1).copy(latitude = 48.1642, longitude = 11.6056))
        val api = object : FakeSportApi() {
            override suspend fun mapActivities(): List<ActivityDto> = activities
            override suspend fun sports(): List<SportDto> = testSports
        }
        val viewModel = MapViewModel(api)
        assertEquals(UiState.Loading, viewModel.state.value)

        viewModel.refresh()

        assertEquals(UiState.Content(MapContent(activities, testSports)), viewModel.state.value)
    }

    @Test
    fun `Aktivitäten und Sportarten werden gleichzeitig geladen`() {
        val gate = Gate()
        val viewModel = MapViewModel(object : FakeSportApi() {
            override suspend fun mapActivities() = gate.pass("mapActivities", emptyList<ActivityDto>())
            override suspend fun sports() = gate.pass("sports", testSports)
        })

        viewModel.refresh()
        assertEquals(setOf("mapActivities", "sports"), gate.started)

        gate.open()
        assertEquals(UiState.Content(MapContent(emptyList(), testSports)), viewModel.state.value)
    }

    @Test
    fun `nicht erreichbarer Server wird angezeigt`() = runTest {
        val api = object : FakeSportApi() {
            override suspend fun mapActivities(): List<ActivityDto> = throw IOException("kein Netz")
        }
        val viewModel = MapViewModel(api)

        viewModel.refresh()

        assertEquals(UiState.Error("Server nicht erreichbar"), viewModel.state.value)
    }

    @Test
    fun `Karten-Fenster lädt die Strecke der angetippten Aktivität und vergisst sie beim Schließen`() {
        val loading = mapOf(7L to CompletableDeferred<RouteDto>(), 8L to CompletableDeferred<RouteDto>(), 9L to CompletableDeferred<RouteDto>())
        val api = object : FakeSportApi() {
            override suspend fun route(id: Long): RouteDto = loading.getValue(id).await()
        }
        val viewModel = MapViewModel(api)

        viewModel.loadRoute(8)
        viewModel.loadRoute(7)
        val whileLoading = viewModel.route.value
        loading.getValue(7).complete(testRoute)
        loading.getValue(8).complete(RouteDto(emptyList()))
        val loaded = viewModel.route.value
        viewModel.clearRoute()
        val closed = viewModel.route.value
        viewModel.loadRoute(9)
        viewModel.clearRoute()
        loading.getValue(9).complete(testRoute)

        assertEquals(SheetRoute(7, UiState.Loading), whileLoading)
        assertEquals(SheetRoute(7, UiState.Content(testRoute)), loaded)
        assertNull(closed)
        assertNull(viewModel.route.value)
    }

    @Test
    fun `scheitert das Laden im Karten-Fenster, erscheint der Hinweis`() {
        val api = object : FakeSportApi() {
            override suspend fun route(id: Long): RouteDto =
                if (id == 7L) throw IOException("kein Netz") else throw httpError(404, """{"error":"NOT_FOUND","message":"Strecke nicht gefunden."}""")
        }
        val viewModel = MapViewModel(api)

        viewModel.loadRoute(7)
        val offline = viewModel.route.value
        viewModel.loadRoute(8)

        assertEquals(SheetRoute(7, UiState.Error("Strecke konnte nicht geladen werden.")), offline)
        assertEquals(SheetRoute(8, UiState.Error("Strecke konnte nicht geladen werden.")), viewModel.route.value)
    }
}
