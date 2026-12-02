package de.touchgrass.testing

import de.touchgrass.data.SportApi
import de.touchgrass.data.TimerState
import de.touchgrass.data.TimerStore
import de.touchgrass.data.TokenStore
import de.touchgrass.data.dto.AchievementDto
import de.touchgrass.data.dto.ActivityDto
import de.touchgrass.data.dto.AuthResponse
import de.touchgrass.data.dto.ChangePasswordRequest
import de.touchgrass.data.dto.CreateActivityRequest
import de.touchgrass.data.dto.CreateActivityResponse
import de.touchgrass.data.dto.FriendsDto
import de.touchgrass.data.dto.GoalType
import de.touchgrass.data.dto.HealthDto
import de.touchgrass.data.dto.LeaderboardDto
import de.touchgrass.data.dto.LeaderboardMetric
import de.touchgrass.data.dto.LeaderboardPeriod
import de.touchgrass.data.dto.LeaderboardScope
import de.touchgrass.data.dto.LoginRequest
import de.touchgrass.data.dto.MonthKcalDto
import de.touchgrass.data.dto.ProgressDto
import de.touchgrass.data.dto.RegisterRequest
import de.touchgrass.data.dto.RouteDto
import de.touchgrass.data.dto.SendFriendRequest
import de.touchgrass.data.dto.SportCountDto
import de.touchgrass.data.dto.SportDto
import de.touchgrass.data.dto.StatsDto
import de.touchgrass.data.dto.UpdateMeRequest
import de.touchgrass.data.dto.UserDto
import de.touchgrass.data.dto.Visibility
import de.touchgrass.data.dto.WeekMinutesDto
import de.touchgrass.data.dto.WeekSummaryDto
import de.touchgrass.recording.Recorder
import de.touchgrass.recording.RecordingAccess
import de.touchgrass.ui.photo.PhotoPreparer
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import retrofit2.HttpException
import retrofit2.Response
import java.io.File
import java.time.LocalDate
import java.time.YearMonth

open class FakeSportApi : SportApi {
    override suspend fun health(): HealthDto = notExpected("health")
    override suspend fun register(body: RegisterRequest): AuthResponse = notExpected("register")
    override suspend fun login(body: LoginRequest): AuthResponse = notExpected("login")
    override suspend fun me(): UserDto = notExpected("me")
    override suspend fun updateMe(body: UpdateMeRequest): UserDto = notExpected("updateMe")
    override suspend fun changePassword(body: ChangePasswordRequest): Unit = notExpected("changePassword")
    override suspend fun deleteMe(): Unit = notExpected("deleteMe")
    override suspend fun sports(): List<SportDto> = notExpected("sports")
    override suspend fun createActivity(body: CreateActivityRequest): CreateActivityResponse = notExpected("createActivity")
    override suspend fun activities(sport: String?, from: String?, to: String?): List<ActivityDto> = notExpected("activities")
    override suspend fun activity(id: Long): ActivityDto = notExpected("activity")
    override suspend fun deleteActivity(id: Long): Unit = notExpected("deleteActivity")
    override suspend fun uploadPhoto(id: Long, photo: RequestBody): ActivityDto = notExpected("uploadPhoto")
    override suspend fun deletePhoto(id: Long): Unit = notExpected("deletePhoto")
    override suspend fun route(id: Long): RouteDto = notExpected("route")
    override suspend fun mapActivities(): List<ActivityDto> = notExpected("mapActivities")
    override suspend fun achievements(): List<AchievementDto> = notExpected("achievements")
    override suspend fun progress(): ProgressDto = notExpected("progress")
    override suspend fun leaderboard(period: LeaderboardPeriod, metric: LeaderboardMetric, scope: LeaderboardScope): LeaderboardDto =
        notExpected("leaderboard")
    override suspend fun stats(): StatsDto = notExpected("stats")
    override suspend fun friends(): FriendsDto = notExpected("friends")
    override suspend fun sendFriendRequest(body: SendFriendRequest): FriendsDto = notExpected("sendFriendRequest")
    override suspend fun acceptFriendRequest(username: String): FriendsDto = notExpected("acceptFriendRequest")
    override suspend fun deleteFriendRequest(username: String): FriendsDto = notExpected("deleteFriendRequest")
    override suspend fun removeFriend(username: String): FriendsDto = notExpected("removeFriend")

    private fun notExpected(name: String): Nothing = error("$name() wird in diesem Test nicht erwartet")
}

class FakeTokenStore(initial: String? = null) : TokenStore {
    private val current = MutableStateFlow(initial)
    override val token: Flow<String?> = current
    override suspend fun save(token: String) { current.value = token }
    override suspend fun clear() { current.value = null }
}

class FakeTimerStore(initial: TimerState? = null) : TimerStore {
    val current = MutableStateFlow(initial)
    override val state: Flow<TimerState?> = current
    override suspend fun save(state: TimerState) { current.value = state }
    override suspend fun clear() { current.value = null }
}

class FakePhotoPreparer(private val block: suspend (String) -> File) : PhotoPreparer {
    override suspend fun prepare(source: String): File = block(source)
}

class FakeRecorder(
    var granted: RecordingAccess = RecordingAccess(fineLocation = true, activityRecognition = true, notifications = true, stepCounter = true),
) : Recorder {
    val started = mutableListOf<TimerState>()
    var stops = 0
    override fun access(): RecordingAccess = granted
    override fun start(timer: TimerState) { started += timer }
    override fun stop() { stops++ }
}

/** Hält die Antworten der Fake-API zurück, bis der Test [open] aufruft, und merkt sich, welche Aufrufe schon laufen. */
class Gate {
    val started = mutableSetOf<String>()
    private val opened = CompletableDeferred<Unit>()

    suspend fun <T> pass(call: String, answer: T): T {
        started += call
        opened.await()
        return answer
    }

    fun open() {
        opened.complete(Unit)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(val dispatcher: TestDispatcher = UnconfinedTestDispatcher()) : TestWatcher() {
    override fun starting(description: Description) = Dispatchers.setMain(dispatcher)
    override fun finished(description: Description) = Dispatchers.resetMain()
}

fun httpError(code: Int, json: String): HttpException =
    HttpException(Response.error<Any>(code, json.toResponseBody("application/json".toMediaType())))

val testUser = UserDto(
    id = 1,
    username = "max_m",
    email = "max@example.com",
    weightKg = null,
    goalType = GoalType.MINUTES,
    goalTarget = 150,
)

val testSports = listOf(
    SportDto("CYCLING", "Radfahren", "🚴", 7.0),
    SportDto("RUNNING", "Joggen", "🏃", 8.0),
)

val recordingSports = listOf(
    SportDto("CYCLING", "Radfahren", "🚴", 7.0, tracksRoute = true),
    SportDto("RUNNING", "Joggen", "🏃", 8.0, tracksRoute = true, countsSteps = true),
    SportDto("YOGA", "Yoga", "🧘", 2.5),
)

fun testActivity(id: Long = 42, sportCode: String = "RUNNING", startedAt: String = "2026-10-05T09:30:00+02:00") = ActivityDto(
    id = id,
    username = "max_m",
    mine = true,
    sportCode = sportCode,
    startedAt = startedAt,
    durationMin = 45,
    caloriesKcal = 480,
    points = 75,
    visibility = Visibility.PRIVATE,
)

fun testAchievement(code: String = "FIRST_ACTIVITY", progress: Int = 1, threshold: Int = 1, unlockedAt: String? = "2026-10-05T10:18:00+02:00") =
    AchievementDto(
        code = code,
        name = "Erste Schritte",
        description = "Erste Aktivität eingetragen",
        emoji = "🥉",
        threshold = threshold,
        progress = progress,
        unlockedAt = unlockedAt,
    )

val testStats = StatsDto(
    thisWeek = WeekSummaryDto(activities = 3, minutes = 156, kcal = 1420),
    minutesPerWeek = listOf(0, 30, 60, 0, 45, 90, 120, 156).mapIndexed { week, minutes ->
        WeekMinutesDto(LocalDate.parse("2026-08-17").plusWeeks(week.toLong()).toString(), minutes)
    },
    activitiesPerSport = listOf(SportCountDto("RUNNING", 5), SportCountDto("CYCLING", 2)),
    kcalPerMonth = listOf(0, 0, 400, 900, 1300, 1420).mapIndexed { month, kcal ->
        MonthKcalDto(YearMonth.of(2026, 5).plusMonths(month.toLong()).toString(), kcal)
    },
)

val testRoute = RouteDto(
    listOf(
        listOf(listOf(48.0, 11.0), listOf(48.01, 11.0)),
        listOf(listOf(48.1, 11.0), listOf(48.11, 11.02)),
    ),
)
