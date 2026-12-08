package de.touchgrass.activities

import de.touchgrass.achievements.AchievementDto
import de.touchgrass.logic.PointsBreakdown
import kotlinx.serialization.Serializable

@Serializable
enum class Visibility { PRIVATE, FRIENDS, PUBLIC }

@Serializable
data class CreateActivityRequest(
    val sportCode: String,
    val startedAt: String,
    val durationMin: Int,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val description: String? = null,
    val visibility: Visibility = Visibility.PRIVATE,
    val route: List<List<List<Double>>>? = null,
    val steps: Int? = null,
)

@Serializable
data class ActivityDto(
    val id: Long,
    val username: String,
    val mine: Boolean,
    val friend: Boolean,
    val sportCode: String,
    val startedAt: String,
    val durationMin: Int,
    val caloriesKcal: Int,
    val points: Int,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val description: String? = null,
    val visibility: Visibility,
    val photoVersion: Long? = null,
    val distanceM: Int? = null,
    val steps: Int? = null,
    val hasRoute: Boolean = false,
)

@Serializable
data class CreateActivityResponse(
    val activity: ActivityDto,
    val pointsBreakdown: PointsBreakdown,
    val newAchievements: List<AchievementDto>,
)

@Serializable
data class RouteDto(val segments: List<List<List<Double>>>)
