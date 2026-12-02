package de.touchgrass.ui.stats

import de.touchgrass.data.dto.SportDto
import de.touchgrass.data.dto.StatsDto
import de.touchgrass.testing.FakeSportApi
import de.touchgrass.testing.Gate
import de.touchgrass.testing.MainDispatcherRule
import de.touchgrass.testing.testSports
import de.touchgrass.testing.testStats
import de.touchgrass.ui.UiState
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.io.IOException

class StatsViewModelTest {
    @get:Rule
    val mainRule = MainDispatcherRule()

    @Test
    fun `lädt Statistik und Sportarten`() {
        val viewModel = StatsViewModel(object : FakeSportApi() {
            override suspend fun stats(): StatsDto = testStats
            override suspend fun sports(): List<SportDto> = testSports
        })

        viewModel.refresh()

        assertEquals(UiState.Content(StatsContent(testStats, testSports)), viewModel.state.value)
    }

    @Test
    fun `Statistik und Sportarten werden gleichzeitig geladen`() {
        val gate = Gate()
        val viewModel = StatsViewModel(object : FakeSportApi() {
            override suspend fun stats() = gate.pass("stats", testStats)
            override suspend fun sports() = gate.pass("sports", testSports)
        })

        viewModel.refresh()
        assertEquals(setOf("stats", "sports"), gate.started)

        gate.open()
        assertEquals(UiState.Content(StatsContent(testStats, testSports)), viewModel.state.value)
    }

    @Test
    fun `nicht erreichbarer Server wird angezeigt`() = runTest {
        val viewModel = StatsViewModel(object : FakeSportApi() {
            override suspend fun stats(): StatsDto = throw IOException("offline")
        })

        viewModel.refresh()

        assertEquals(UiState.Error("Server nicht erreichbar"), viewModel.state.value)
    }
}
