package de.touchgrass

import de.touchgrass.activities.RouteDto
import de.touchgrass.activities.Visibility
import de.touchgrass.plugins.ErrorResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import io.ktor.client.statement.HttpResponse
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.testApplication
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class RouteAccessTest {
    private val twoSegments = listOf(
        listOf(listOf(48.0, 11.0), listOf(48.01, 11.0)),
        listOf(listOf(48.1, 11.0), listOf(48.11, 11.0)),
    )
    private val tenKm = listOf(listOf(listOf(48.0, 11.0), listOf(48.1, 11.0)))

    @BeforeTest
    fun setUp() = TestDatabase.reset()

    private suspend fun HttpClient.route(token: String, id: Long): HttpResponse = get("/api/activities/$id/route") { bearerAuth(token) }

    @Test
    fun `eigene Strecke kommt mit allen Abschnitten zurück`() = testApplication {
        val client = startApp()
        val token = client.register("max_m").token
        val first = client.createActivity(token, activity(route = twoSegments, steps = 3120)).activity.id
        val second = client.createActivity(token, activity(route = tenKm)).activity.id

        val response = client.route(token, first)

        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals(RouteDto(twoSegments), response.body<RouteDto>())
        assertEquals(RouteDto(tenKm), client.route(token, second).body<RouteDto>())
    }

    @Test
    fun `fremde Strecke nur bei öffentlicher Aktivität oder als Freund`() = testApplication {
        val client = startApp()
        val max = client.register("max_m").token
        val lisa = client.register("lisa_k").token
        val tom = client.register("tom_b").token
        client.befriend(max, "max_m", lisa, "lisa_k")
        val ids = listOf(Visibility.PRIVATE, Visibility.FRIENDS, Visibility.PUBLIC)
            .map { client.createActivity(max, activity(visibility = it, route = twoSegments)).activity.id }

        val forLisa = ids.map { client.route(lisa, it).status }
        val forTom = ids.map { client.route(tom, it).status }

        assertEquals(listOf(HttpStatusCode.NotFound, HttpStatusCode.OK, HttpStatusCode.OK), forLisa)
        assertEquals(listOf(HttpStatusCode.NotFound, HttpStatusCode.NotFound, HttpStatusCode.OK), forTom)
        assertEquals(RouteDto(twoSegments), client.route(lisa, ids[1]).body<RouteDto>())
        assertEquals(ErrorResponse("NOT_FOUND", "Strecke nicht gefunden."), client.route(tom, ids[0]).body<ErrorResponse>())
    }

    @Test
    fun `ohne Strecke, ohne Aktivität und mit Id abc liefert 404`() = testApplication {
        val client = startApp()
        val token = client.register("max_m").token
        val withoutRoute = client.createActivity(token, activity(steps = 3120)).activity.id

        val responses = listOf(
            client.route(token, withoutRoute),
            client.route(token, 999999),
            client.get("/api/activities/abc/route") { bearerAuth(token) },
        )

        for (response in responses) {
            assertEquals(HttpStatusCode.NotFound, response.status)
            assertEquals(ErrorResponse("NOT_FOUND", "Strecke nicht gefunden."), response.body<ErrorResponse>())
        }
    }

    @Test
    fun `Strecke abrufen braucht eine Anmeldung`() = testApplication {
        val client = startApp()

        assertEquals(HttpStatusCode.Unauthorized, client.get("/api/activities/1/route").status)
    }
}
