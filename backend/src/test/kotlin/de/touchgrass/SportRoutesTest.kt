package de.touchgrass

import de.touchgrass.sports.SportDto
import io.ktor.client.call.body
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.testApplication
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SportRoutesTest {
    @BeforeTest
    fun setUp() = TestDatabase.reset()

    @Test
    fun `sports liefert alle Sportarten alphabetisch`() = testApplication {
        val client = startApp()
        val token = client.register("max_m").token

        val response = client.get("/api/sports") { bearerAuth(token) }

        assertEquals(HttpStatusCode.OK, response.status)
        val sports = response.body<List<SportDto>>()
        assertEquals(25, sports.size)
        assertEquals(SportDto("FISHING", "Angeln", "🎣", 3.7), sports.first())
        assertEquals(SportDto("RUNNING", "Joggen", "🏃", 8.0, tracksRoute = true, countsSteps = true), sports.single { it.code == "RUNNING" })
    }

    @Test
    fun `sports braucht einen Token`() = testApplication {
        val client = startApp()

        assertEquals(HttpStatusCode.Unauthorized, client.get("/api/sports").status)
    }

    @Test
    fun `Sportarten nennen, ob sie Strecke und Schritte aufzeichnen`() = testApplication {
        val client = startApp()
        val token = client.register("max_m").token

        val sports = client.get("/api/sports") { bearerAuth(token) }.body<List<SportDto>>()
        val json = client.get("/api/sports") { bearerAuth(token) }.bodyAsText()

        assertEquals(listOf("GOLFING", "HIKING", "RUNNING", "WALKING"), sports.filter { it.tracksRoute && it.countsSteps }.map { it.code }.sorted())
        assertEquals(listOf("CYCLING", "HORSE_RIDING", "ROWING", "SKIING"), sports.filter { it.tracksRoute && !it.countsSteps }.map { it.code }.sorted())
        assertEquals(emptyList(), sports.filter { !it.tracksRoute && it.countsSteps }.map { it.code })
        assertEquals(17, sports.count { !it.tracksRoute && !it.countsSteps })
        assertTrue("\"tracksRoute\":false,\"countsSteps\":false" in json)
    }
}
