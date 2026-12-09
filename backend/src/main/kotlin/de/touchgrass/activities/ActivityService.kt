package de.touchgrass.activities

import de.touchgrass.achievements.AchievementService
import de.touchgrass.friends.FriendshipRepository
import de.touchgrass.logic.BerlinTime
import de.touchgrass.logic.Calories
import de.touchgrass.logic.Points
import de.touchgrass.logic.RouteDistance
import de.touchgrass.logic.WeekTotals
import de.touchgrass.logic.WeeklyGoal
import de.touchgrass.plugins.ApiException
import de.touchgrass.plugins.validationError
import de.touchgrass.sports.SportRepository
import de.touchgrass.users.UserRepository
import io.ktor.http.HttpStatusCode
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import java.sql.Connection
import java.time.Clock
import java.time.OffsetDateTime

class ActivityService(
    private val database: Database,
    private val activities: ActivityRepository,
    private val sports: SportRepository,
    private val users: UserRepository,
    private val achievements: AchievementService,
    private val friendships: FriendshipRepository,
    private val clock: Clock = Clock.systemUTC(),
) {
    // Eine Transaktion: Scheitert ein Schritt, bleibt nichts gespeichert. Die Sperre auf die Person lässt ein gleichzeitiges
    // zweites Anlegen warten, mit READ COMMITTED sieht es danach die erste Aktivität und vergibt keinen Bonus doppelt.
    fun create(userId: Long, request: CreateActivityRequest): CreateActivityResponse =
        transaction(database, Connection.TRANSACTION_READ_COMMITTED) {
            val user = users.findByIdForUpdate(userId) ?: throw ApiException(HttpStatusCode.Unauthorized, "UNAUTHORIZED", "Bitte melde dich an.")
            val sport = sports.find(request.sportCode) ?: validationError("sportCode", "Unbekannte Sportart.")
            val startedAt = ActivityValidation.startedAt(request.startedAt, OffsetDateTime.now(clock))
            ActivityValidation.durationMin(request.durationMin)
            ActivityValidation.location(request.latitude, request.longitude)
            val description = request.description?.trim()?.takeIf { it.isNotEmpty() }
            ActivityValidation.description(description)
            // Ob die Sportart Strecke oder Schritte aufzeichnet, entscheidet die App beim Start. So bleibt eine spätere Änderung der Zuordnung für ältere Apps unschädlich.
            ActivityValidation.route(request.route)
            ActivityValidation.steps(request.steps)
            val distanceM = request.route?.let(RouteDistance::meters)

            val kcal = Calories.estimate(sport.met, user.weightKg, request.durationMin)
            val week = activities.inRange(userId, BerlinTime.weekOf(startedAt))
            val before = WeekTotals(week.sumOf { it.durationMin }, week.size, week.sumOf { it.caloriesKcal })
            val goalBonus = WeeklyGoal.bonusEarned(
                user.goalType,
                user.goalTarget,
                before,
                before.plusActivity(request.durationMin, kcal),
                bonusAlreadyGiven = week.any { it.goalBonus },
            )
            val breakdown = Points.calculate(request.durationMin, !activities.hasSport(userId, sport.code), goalBonus)

            val id = activities.insert(
                NewActivity(
                    userId = userId,
                    sportCode = sport.code,
                    startedAt = startedAt,
                    durationMin = request.durationMin,
                    caloriesKcal = kcal,
                    points = breakdown.total,
                    goalBonus = goalBonus,
                    latitude = request.latitude,
                    longitude = request.longitude,
                    description = description,
                    visibility = request.visibility,
                    distanceM = distanceM,
                    steps = request.steps,
                    route = request.route,
                )
            )
            CreateActivityResponse(activities.findById(id)!!.toDto(viewerId = userId), breakdown, achievements.unlockNew(userId))
        }

    fun list(userId: Long, sportCode: String?, from: String?, to: String?): List<ActivityDto> {
        val fromDate = ActivityValidation.dateFilter(from, "from")
        val toDate = ActivityValidation.dateFilter(to, "to")
        return activities.list(
            userId,
            sportCode,
            fromDate?.let(BerlinTime::startOfDay),
            toDate?.let { BerlinTime.startOfDay(it.plusDays(1)) },
        ).map { it.toDto(viewerId = userId) }
    }

    fun map(userId: Long): List<ActivityDto> {
        val friendIds = friendships.friendIds(userId)
        return activities.forMap(userId, friendIds).map { it.toDto(viewerId = userId, friendIds) }
    }

    fun get(userId: Long, id: Long): ActivityDto {
        val friendIds = friendships.friendIds(userId)
        val activity = activities.findVisible(id, userId, friendIds) ?: throw notFound()
        return activity.toDto(viewerId = userId, friendIds)
    }

    fun photo(userId: Long, id: Long): ByteArray =
        activities.findVisiblePhoto(id, userId, friendships.friendIds(userId))
            ?: throw ApiException(HttpStatusCode.NotFound, "NOT_FOUND", "Foto nicht gefunden.")

    fun route(userId: Long, id: Long): RouteDto =
        activities.findVisibleRoute(id, userId, friendships.friendIds(userId))?.let(::RouteDto)
            ?: throw ApiException(HttpStatusCode.NotFound, "NOT_FOUND", "Strecke nicht gefunden.")

    fun delete(userId: Long, id: Long) {
        ownActivity(userId, id)
        activities.delete(id)
    }

    fun uploadPhoto(userId: Long, id: Long, jpeg: ByteArray): ActivityDto {
        val activity = ownActivity(userId, id)
        PhotoRules.validate(jpeg)
        return activity.copy(photoVersion = activities.savePhoto(id, jpeg)).toDto(viewerId = userId)
    }

    fun deletePhoto(userId: Long, id: Long) {
        ownActivity(userId, id)
        activities.deletePhoto(id)
    }

    private fun ownActivity(userId: Long, id: Long): ActivityRecord {
        val activity = activities.findById(id) ?: throw notFound()
        if (activity.userId != userId) {
            throw ApiException(HttpStatusCode.Forbidden, "FORBIDDEN", "Das ist nicht deine Aktivität.")
        }
        return activity
    }

    private fun notFound() = ApiException(HttpStatusCode.NotFound, "NOT_FOUND", "Aktivität nicht gefunden.")

    private fun ActivityRecord.toDto(viewerId: Long, friendIds: Set<Long> = emptySet()) = ActivityDto(
        id = id,
        username = username,
        mine = userId == viewerId,
        friend = userId in friendIds,
        sportCode = sportCode,
        startedAt = BerlinTime.format(startedAt),
        durationMin = durationMin,
        caloriesKcal = caloriesKcal,
        points = points,
        latitude = latitude,
        longitude = longitude,
        description = description,
        visibility = visibility,
        photoVersion = photoVersion,
        distanceM = distanceM,
        steps = steps,
        hasRoute = distanceM != null,
    )
}
