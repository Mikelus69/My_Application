package de.touchgrass.data

import de.touchgrass.data.dto.SportDto
import de.touchgrass.testing.FakeSportApi
import de.touchgrass.testing.testSports
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class CachingSportApiTest {
    private class Server : FakeSportApi() {
        var calls = 0
        var offline = false
        override suspend fun sports(): List<SportDto> {
            calls++
            if (offline) throw IOException("offline")
            return testSports
        }
    }

    @Test
    fun `Sportarten werden nur einmal beim Server geholt`() = runTest {
        val server = Server()
        val api = CachingSportApi(server)

        assertEquals(testSports, api.sports())
        assertEquals(testSports, api.sports())
        assertEquals(1, server.calls)
    }

    @Test
    fun `nach einem Fehler wird beim nächsten Mal wieder gefragt`() = runTest {
        val server = Server().apply { offline = true }
        val api = CachingSportApi(server)

        assertTrue(runCatching { api.sports() }.exceptionOrNull() is IOException)
        server.offline = false
        assertEquals(testSports, api.sports())
        assertEquals(2, server.calls)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `gleichzeitige Aufrufe teilen sich eine Anfrage`() = runTest {
        val answer = CompletableDeferred<List<SportDto>>()
        val server = object : FakeSportApi() {
            var calls = 0
            override suspend fun sports(): List<SportDto> {
                calls++
                return answer.await()
            }
        }
        val api = CachingSportApi(server)

        val first = async { api.sports() }
        val second = async { api.sports() }
        runCurrent()
        answer.complete(testSports)

        assertEquals(testSports, first.await())
        assertEquals(testSports, second.await())
        assertEquals(1, server.calls)
    }
}
