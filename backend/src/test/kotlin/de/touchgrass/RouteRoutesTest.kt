package de.touchgrass

import de.touchgrass.achievements.AchievementDto
import de.touchgrass.activities.ActivityDto
import de.touchgrass.activities.ActivityRoutesTable
import de.touchgrass.activities.CreateActivityRequest
import de.touchgrass.activities.CreateActivityResponse
import de.touchgrass.plugins.ErrorResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.testApplication
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RouteRoutesTest {
    private val twoSegments = listOf(
        listOf(listOf(48.0, 11.0), listOf(48.01, 11.0)),
        listOf(listOf(48.1, 11.0), listOf(48.11, 11.0)),
    )
    private val tenKm = listOf(listOf(listOf(48.0, 11.0), listOf(48.1, 11.0)))

    @BeforeTest
    fun setUp() = TestDatabase.reset()

    private fun storedRoutes(): Long = transaction(TestDatabase.database) { ActivityRoutesTable.selectAll().count() }

    private suspend fun HttpClient.postActivity(token: String, request: CreateActivityRequest): HttpResponse =
        post("/api/activities") { bearerAuth(token); jsonBody(request) }

    private suspend fun HttpClient.achievementProgress(token: String): Map<String, Int> =
        get("/api/achievements") { bearerAuth(token) }.body<List<AchievementDto>>().associate { it.code to it.progress }

    @Test
    fun `Anlegen mit Strecke und Schritten liefert distanceM, steps und hasRoute`() = testApplication {
        val client = startApp()
        val token = client.register("max_m").token

        val response = client.postActivity(token, activity(latitude = 48.0, longitude = 11.0, route = twoSegments, steps = 3120))
        val created = response.body<CreateActivityResponse>().activity
        val history = client.get("/api/activities") { bearerAuth(token) }.body<List<ActivityDto>>()
        val details = client.get("/api/activities/${created.id}") { bearerAuth(token) }.body<ActivityDto>()
        val onMap = client.get("/api/map/activities") { bearerAuth(token) }.body<List<ActivityDto>>()
        val stored = transaction(TestDatabase.database) { ActivityRoutesTable.selectAll().map { it[ActivityRoutesTable.segments] } }

        assertEquals(HttpStatusCode.Created, response.status)
        for (dto in listOf(created, history.single(), details, onMap.single())) {
            assertEquals(2224, dto.distanceM)
            assertEquals(3120, dto.steps)
            assertTrue(dto.hasRoute)
        }
        assertEquals(448, created.caloriesKcal)
        assertEquals(78, created.points)
        assertEquals(listOf("[[[48.0,11.0],[48.01,11.0]],[[48.1,11.0],[48.11,11.0]]]"), stored)
    }

    @Test
    fun `ohne Strecke und Schritte fehlen distanceM und steps, hasRoute ist false`() = testApplication {
        val client = startApp()
        val token = client.register("max_m").token

        val plain = client.createActivity(token).activity
        val onlySteps = client.createActivity(token, activity(steps = 0)).activity
        val json = client.get("/api/activities/${plain.id}") { bearerAuth(token) }.bodyAsText()

        assertNull(plain.distanceM)
        assertNull(plain.steps)
        assertFalse(plain.hasRoute)
        assertTrue("\"hasRoute\":false" in json)
        assertFalse("\"distanceM\"" in json)
        assertFalse("\"steps\"" in json)
        assertNull(onlySteps.distanceM)
        assertEquals(0, onlySteps.steps)
        assertFalse(onlySteps.hasRoute)
        assertEquals(0L, storedRoutes())
    }

    @Test
    fun `ungültige Strecke oder Schritte liefern 400 am Feld`() = testApplication {
        val client = startApp()
        val token = client.register("max_m").token
        val requests = listOf(
            activity(route = emptyList(), steps = -1),
            activity(route = listOf(listOf(listOf(48.0, 11.0)), listOf(listOf(91.0, 11.0), listOf(48.0, 11.0)))),
            activity(route = listOf(listOf(listOf(48.0, 11.0), listOf(48.0, 181.0)))),
            activity(route = listOf(listOf(listOf(48.0, 11.0, 520.0), listOf(48.01, 11.0)))),
            activity(steps = -1),
            activity(steps = 300_001),
        )

        val responses = requests.map { client.postActivity(token, it) }
        val history = client.get("/api/activities") { bearerAuth(token) }.body<List<ActivityDto>>()

        assertEquals(List(6) { HttpStatusCode.BadRequest }, responses.map { it.status })
        assertEquals(
            listOf(
                ErrorResponse("VALIDATION_ERROR", "Die Strecke braucht mindestens einen Abschnitt.", "route"),
                ErrorResponse("VALIDATION_ERROR", "Jeder Abschnitt der Strecke braucht mindestens 2 Punkte.", "route"),
                ErrorResponse("VALIDATION_ERROR", "Die Strecke enthält ungültige Koordinaten.", "route"),
                ErrorResponse("VALIDATION_ERROR", "Die Strecke enthält ungültige Koordinaten.", "route"),
                ErrorResponse("VALIDATION_ERROR", "Die Schritte müssen zwischen 0 und 300.000 liegen.", "steps"),
                ErrorResponse("VALIDATION_ERROR", "Die Schritte müssen zwischen 0 und 300.000 liegen.", "steps"),
            ),
            responses.map { it.body<ErrorResponse>() },
        )
        assertEquals(emptyList(), history)
        assertEquals(0L, storedRoutes())
    }

    @Test
    fun `Strecke und Schritte schalten Achievements frei`() = testApplication {
        val client = startApp()
        val token = client.register("max_m").token

        val first = client.createActivity(token, activity(route = tenKm, steps = 10_000))
        client.createActivity(token, activity(route = twoSegments, steps = 3120))
        client.createActivity(token, activity(sportCode = "YOGA", route = twoSegments))
        val progress = client.achievementProgress(token)
        repeat(2) { client.createActivity(token, activity(route = twoSegments)) }
        val laterProgress = client.achievementProgress(token)
        val poles = listOf(List(109) { if (it % 2 == 0) listOf(0.0, 0.0) else listOf(0.0, 180.0) })
        val capped = client.createActivity(token, activity(route = poles))

        assertEquals(listOf("FIRST_ACTIVITY", "DISTANCE_10", "STEPS_10000"), first.newAchievements.map { it.code })
        assertEquals(15, progress["DISTANCE_100"])
        assertEquals(13_120, progress["STEPS_100000"])
        assertEquals(20, laterProgress["DISTANCE_100"])
        assertEquals(listOf("DISTANCE_100"), capped.newAchievements.map { it.code })
    }

    @Test
    fun `Löschen der Aktivität oder des Kontos löscht die Strecke`() = testApplication {
        val client = startApp()
        val token = client.register("max_m").token
        val first = client.createActivity(token, activity(route = twoSegments)).activity.id
        client.createActivity(token, activity(route = tenKm))

        val deleted = client.delete("/api/activities/$first") { bearerAuth(token) }.status
        val afterActivity = storedRoutes()
        val deletedAccount = client.delete("/api/me") { bearerAuth(token) }.status

        assertEquals(HttpStatusCode.NoContent, deleted)
        assertEquals(1L, afterActivity)
        assertEquals(HttpStatusCode.NoContent, deletedAccount)
        assertEquals(0L, storedRoutes())
    }
}
