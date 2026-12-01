package de.touchgrass.data

import de.touchgrass.data.dto.ChangePasswordRequest
import de.touchgrass.data.dto.CreateActivityRequest
import de.touchgrass.data.dto.FriendsDto
import de.touchgrass.data.dto.HealthDto
import de.touchgrass.data.dto.LeaderboardMetric
import de.touchgrass.data.dto.LeaderboardPeriod
import de.touchgrass.data.dto.LeaderboardScope
import de.touchgrass.data.dto.RegisterRequest
import de.touchgrass.data.dto.RouteDto
import de.touchgrass.data.dto.SendFriendRequest
import de.touchgrass.data.dto.SportDto
import de.touchgrass.data.dto.UpdateMeRequest
import de.touchgrass.data.dto.Visibility
import de.touchgrass.data.dto.WeekMetersDto
import de.touchgrass.data.dto.WeekStepsDto
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Test
import java.io.File

class SportApiTest {
    private val server = MockWebServer()
    private val api by lazy { createSportApi(server.url("/api/").toString()) }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun enqueueJson(code: Int, body: String) {
        server.enqueue(MockResponse().setResponseCode(code).setHeader("Content-Type", "application/json").setBody(body))
    }

    @Test
    fun `health ruft api-health auf und ignoriert unbekannte Felder`() = runBlocking {
        enqueueJson(200, """{"status":"ok","database":"ok","version":"spaeter"}""")

        val health = api.health()

        assertEquals(HealthDto(status = "ok", database = "ok"), health)
        assertEquals("/api/health", server.takeRequest().path)
    }

    @Test
    fun `register schickt die Daten als JSON`() = runBlocking {
        enqueueJson(201, """{"token":"t","user":{"id":1,"username":"max_m","email":"max@example.com","goalType":"MINUTES","goalTarget":150}}""")

        val response = api.register(RegisterRequest("max_m", "max@example.com", "geheim123"))

        val request = server.takeRequest()
        assertEquals("/api/auth/register", request.path)
        assertEquals("""{"username":"max_m","email":"max@example.com","password":"geheim123"}""", request.body.readUtf8())
        assertEquals("t", response.token)
        assertEquals(null, response.user.weightKg)
    }

    @Test
    fun `updateMe lässt nicht gesetzte Felder weg`() = runBlocking {
        enqueueJson(200, """{"id":1,"username":"max_m","email":"max@example.com","weightKg":78.5,"goalType":"MINUTES","goalTarget":150}""")

        api.updateMe(UpdateMeRequest(weightKg = 78.5))

        assertEquals("""{"weightKg":78.5}""", server.takeRequest().body.readUtf8())
    }

    @Test
    fun `changePassword akzeptiert 204 ohne Inhalt`() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(204))

        api.changePassword(ChangePasswordRequest("alt12345", "neu12345"))

        assertEquals("PUT", server.takeRequest().method)
    }

    @Test
    fun `apiCall übersetzt die Fehlerantwort des Servers`() = runBlocking {
        enqueueJson(409, """{"error":"USERNAME_TAKEN","message":"Dieser Benutzername ist schon vergeben.","field":"username"}""")

        val error = runCatching { apiCall { api.register(RegisterRequest("max_m", "max@example.com", "geheim123")) } }
            .exceptionOrNull() as ApiException

        assertEquals("USERNAME_TAKEN", error.code)
        assertEquals("Dieser Benutzername ist schon vergeben.", error.message)
        assertEquals("username", error.field)
    }

    @Test
    fun `apiCall meldet einen nicht erreichbaren Server`() = runBlocking {
        server.shutdown()

        val error = runCatching { apiCall { api.health() } }.exceptionOrNull() as ApiException

        assertEquals("NETWORK", error.code)
        assertEquals("Server nicht erreichbar", error.message)
    }

    @Test
    fun `createActivity schickt Pflichtfelder und lässt Standardwerte weg`() = runBlocking {
        enqueueJson(201, """{"activity":{"id":1,"username":"max_m","mine":true,"sportCode":"RUNNING","startedAt":"2026-10-05T09:30:00+02:00","durationMin":45,"caloriesKcal":480,"points":75,"visibility":"PRIVATE"},"pointsBreakdown":{"minutes":45,"completed":10,"newSport":20,"weeklyGoal":0,"total":75}}""")

        val response = api.createActivity(CreateActivityRequest("RUNNING", "2026-10-05T09:30:00+02:00", 45))

        val request = server.takeRequest()
        assertEquals("/api/activities", request.path)
        assertEquals("""{"sportCode":"RUNNING","startedAt":"2026-10-05T09:30:00+02:00","durationMin":45}""", request.body.readUtf8())
        assertEquals(75, response.pointsBreakdown.total)
    }

    @Test
    fun `activities lässt leere Filter weg`() = runBlocking {
        enqueueJson(200, "[]")
        enqueueJson(200, "[]")

        api.activities()
        api.activities(sport = "RUNNING", from = "2026-10-01")

        assertEquals("/api/activities", server.takeRequest().path)
        assertEquals("/api/activities?sport=RUNNING&from=2026-10-01", server.takeRequest().path)
    }

    @Test
    fun `deleteActivity setzt die ID in den Pfad`() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(204))

        api.deleteActivity(42)

        val request = server.takeRequest()
        assertEquals("DELETE", request.method)
        assertEquals("/api/activities/42", request.path)
    }

    @Test
    fun `mapActivities liest Aktivitäten mit Standort`() = runBlocking {
        enqueueJson(200, """[{"id":7,"username":"lisa","mine":false,"sportCode":"CYCLING","startedAt":"2026-10-05T09:30:00+02:00","durationMin":60,"caloriesKcal":560,"points":90,"latitude":52.52,"longitude":13.405,"visibility":"PUBLIC"}]""")

        val activities = api.mapActivities()

        assertEquals("/api/map/activities", server.takeRequest().path)
        assertEquals(52.52, activities.single().latitude)
        assertEquals(13.405, activities.single().longitude)
    }

    @Test
    fun `achievements liest freigeschaltete und gesperrte`() = runBlocking {
        enqueueJson(200, """[{"code":"FIRST_ACTIVITY","name":"Erste Schritte","description":"Erste Aktivität eingetragen","emoji":"🥉","threshold":1,"progress":1,"unlockedAt":"2026-10-05T10:18:00+02:00"},{"code":"RUNNER_10","name":"Läufer","description":"10 Laufaktivitäten","emoji":"🏃","threshold":10,"progress":7}]""")

        val achievements = api.achievements()

        assertEquals("/api/achievements", server.takeRequest().path)
        assertEquals("2026-10-05T10:18:00+02:00", achievements[0].unlockedAt)
        assertEquals(null, achievements[1].unlockedAt)
        assertEquals(7, achievements[1].progress)
    }

    @Test
    fun `leaderboard schickt Zeitraum und Wertung als Parameter`() = runBlocking {
        enqueueJson(200, """{"period":"MONTH","metric":"MINUTES","entries":[{"rank":1,"username":"lisa","value":96}]}""")

        val board = api.leaderboard(LeaderboardPeriod.MONTH, LeaderboardMetric.MINUTES)

        assertEquals("/api/leaderboard?period=MONTH&metric=MINUTES&scope=ALL", server.takeRequest().path)
        assertEquals(96, board.entries.single().value)
        assertEquals(null, board.me)
    }

    @Test
    fun `stats liest Woche, Wochenminuten, Sportarten und Monats-kcal`() = runBlocking {
        enqueueJson(200, """{"thisWeek":{"activities":3,"minutes":156,"kcal":1420},"minutesPerWeek":[{"weekStart":"2026-10-05","minutes":156}],"activitiesPerSport":[{"sportCode":"RUNNING","count":12}],"kcalPerMonth":[{"month":"2026-10","kcal":1420}]}""")

        val stats = api.stats()

        assertEquals("/api/stats", server.takeRequest().path)
        assertEquals(156, stats.thisWeek.minutes)
        assertEquals("2026-10-05", stats.minutesPerWeek.single().weekStart)
        assertEquals(12, stats.activitiesPerSport.single().count)
        assertEquals("2026-10", stats.kcalPerMonth.single().month)
    }

    @Test
    fun `httpClient übernimmt die Interceptoren und wartet bis zu zwei Minuten auf den Server`() {
        val interceptor = Interceptor { chain -> chain.proceed(chain.request()) }

        val client = httpClient(interceptor)

        assertEquals(listOf(interceptor), client.interceptors)
        assertEquals(120_000, client.readTimeoutMillis)
    }

    @Test
    fun `Bilder haben eine eigene Warteschlange, aber dasselbe Login und dieselben Verbindungen`() {
        val interceptor = Interceptor { chain -> chain.proceed(chain.request()) }
        val apiClient = httpClient(interceptor)

        val images = imageClient(apiClient)

        assertNotSame(apiClient.dispatcher, images.dispatcher)
        assertSame(apiClient.connectionPool, images.connectionPool)
        assertEquals(listOf(interceptor), images.interceptors)
        assertEquals(120_000, images.readTimeoutMillis)
    }

    @Test
    fun `Freunde-Aufrufe nutzen die Pfade aus der API-Doku`() = runBlocking {
        repeat(5) { enqueueJson(200, """{"friends":["lisa_k"],"incoming":["tom_b"],"outgoing":[]}""") }

        val friends = api.friends()
        api.sendFriendRequest(SendFriendRequest("lisa_k"))
        api.acceptFriendRequest("tom_b")
        api.deleteFriendRequest("tom_b")
        api.removeFriend("lisa_k")

        val requests = List(5) { server.takeRequest() }
        assertEquals(FriendsDto(listOf("lisa_k"), listOf("tom_b"), emptyList()), friends)
        assertEquals(
            listOf(
                "GET /api/friends",
                "POST /api/friends/requests",
                "POST /api/friends/requests/tom_b/accept",
                "DELETE /api/friends/requests/tom_b",
                "DELETE /api/friends/lisa_k",
            ),
            requests.map { "${it.method} ${it.path}" },
        )
        assertEquals("""{"username":"lisa_k"}""", requests[1].body.readUtf8())
    }

    @Test
    fun `leaderboard schickt die Auswahl mit`() = runBlocking {
        enqueueJson(200, """{"period":"WEEK","metric":"POINTS","entries":[]}""")

        api.leaderboard(LeaderboardPeriod.WEEK, LeaderboardMetric.POINTS, LeaderboardScope.FRIENDS)

        assertEquals("/api/leaderboard?period=WEEK&metric=POINTS&scope=FRIENDS", server.takeRequest().path)
    }

    @Test
    fun `Aktivitäten von Freunden kommen mit friend und FRIENDS an`() = runBlocking {
        enqueueJson(
            200,
            """[{"id":7,"username":"lisa_k","mine":false,"friend":true,"sportCode":"RUNNING","startedAt":"2026-11-02T09:00:00+01:00","durationMin":30,"caloriesKcal":300,"points":60,"visibility":"FRIENDS"}]""",
        )

        val activity = api.mapActivities().single()

        assertEquals(true, activity.friend)
        assertEquals(Visibility.FRIENDS, activity.visibility)
    }

    @Test
    fun `uploadPhotoFile schickt das JPEG per PUT und liest photoVersion`() = runBlocking {
        enqueueJson(
            200,
            """{"id":7,"username":"max_m","mine":true,"sportCode":"RUNNING","startedAt":"2026-11-18T09:00:00+01:00","durationMin":30,"caloriesKcal":300,"points":60,"visibility":"PRIVATE","photoVersion":3}""",
        )
        val bytes = ByteArray(256) { it.toByte() }
        val file = File.createTempFile("foto", ".jpg").apply { deleteOnExit(); writeBytes(bytes) }

        val activity = api.uploadPhotoFile(7, file)

        val request = server.takeRequest()
        assertEquals("PUT /api/activities/7/photo", "${request.method} ${request.path}")
        assertEquals("image/jpeg", request.getHeader("Content-Type"))
        assertArrayEquals(bytes, request.body.readByteArray())
        assertEquals(3L, activity.photoVersion)
    }

    @Test
    fun `deletePhoto entfernt das Foto per DELETE`() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(204))

        api.deletePhoto(7)

        val request = server.takeRequest()
        assertEquals("DELETE /api/activities/7/photo", "${request.method} ${request.path}")
    }

    @Test
    fun `createActivity schickt Strecke und Schritte mit`() = runBlocking {
        enqueueJson(201, """{"activity":{"id":1,"username":"max_m","mine":true,"sportCode":"RUNNING","startedAt":"2026-10-05T09:30:00+02:00","durationMin":45,"caloriesKcal":480,"points":75,"visibility":"PRIVATE","distanceM":150,"steps":3120,"hasRoute":true},"pointsBreakdown":{"minutes":45,"completed":10,"newSport":20,"weeklyGoal":0,"total":75}}""")

        api.createActivity(
            CreateActivityRequest(
                "RUNNING",
                "2026-10-05T09:30:00+02:00",
                45,
                route = listOf(listOf(listOf(48.1642, 11.6056), listOf(48.1651, 11.6071))),
                steps = 3120,
            ),
        )

        val request = server.takeRequest()
        assertEquals("POST /api/activities", "${request.method} ${request.path}")
        assertEquals(
            """{"sportCode":"RUNNING","startedAt":"2026-10-05T09:30:00+02:00","durationMin":45,"route":[[[48.1642,11.6056],[48.1651,11.6071]]],"steps":3120}""",
            request.body.readUtf8(),
        )
    }

    @Test
    fun `route lädt die Abschnitte einer Aktivität`() = runBlocking {
        enqueueJson(200, """{"segments":[[[48.1642,11.6056],[48.1651,11.6071]],[[48.1702,11.6123],[48.171,11.614]]]}""")

        val route = api.route(7)

        val request = server.takeRequest()
        assertEquals("GET /api/activities/7/route", "${request.method} ${request.path}")
        assertEquals(
            RouteDto(
                listOf(
                    listOf(listOf(48.1642, 11.6056), listOf(48.1651, 11.6071)),
                    listOf(listOf(48.1702, 11.6123), listOf(48.171, 11.614)),
                ),
            ),
            route,
        )
    }

    @Test
    fun `Aktivität, Sportart und Statistik lesen die Felder für Strecke und Schritte`() = runBlocking {
        enqueueJson(
            200,
            """[{"id":7,"username":"max_m","mine":true,"sportCode":"RUNNING","startedAt":"2026-10-05T09:30:00+02:00","durationMin":45,"caloriesKcal":480,"points":75,"visibility":"PRIVATE","distanceM":2430,"steps":3120,"hasRoute":true},{"id":8,"username":"max_m","mine":true,"sportCode":"YOGA","startedAt":"2026-10-06T18:00:00+02:00","durationMin":30,"caloriesKcal":94,"points":40,"visibility":"PRIVATE","hasRoute":false}]""",
        )
        enqueueJson(200, """[{"code":"RUNNING","name":"Joggen","emoji":"🏃","met":8.0,"tracksRoute":true,"countsSteps":true},{"code":"YOGA","name":"Yoga","emoji":"🧘","met":2.5,"tracksRoute":false,"countsSteps":false}]""")
        enqueueJson(
            200,
            """{"thisWeek":{"activities":2,"minutes":75,"kcal":574},"minutesPerWeek":[{"weekStart":"2026-10-05","minutes":75}],"activitiesPerSport":[{"sportCode":"RUNNING","count":1},{"sportCode":"YOGA","count":1}],"kcalPerMonth":[{"month":"2026-10","kcal":574}],"metersPerWeek":[{"weekStart":"2026-10-05","meters":2430}],"stepsPerWeek":[{"weekStart":"2026-10-05","steps":3120}]}""",
        )

        val activities = api.activities()
        val sports = api.sports()
        val stats = api.stats()

        assertEquals(listOf(2430, null), activities.map { it.distanceM })
        assertEquals(listOf(3120, null), activities.map { it.steps })
        assertEquals(listOf(true, false), activities.map { it.hasRoute })
        assertEquals(
            listOf(SportDto("RUNNING", "Joggen", "🏃", 8.0, tracksRoute = true, countsSteps = true), SportDto("YOGA", "Yoga", "🧘", 2.5)),
            sports,
        )
        assertEquals(listOf(WeekMetersDto("2026-10-05", 2430)), stats.metersPerWeek)
        assertEquals(listOf(WeekStepsDto("2026-10-05", 3120)), stats.stepsPerWeek)
    }
}
