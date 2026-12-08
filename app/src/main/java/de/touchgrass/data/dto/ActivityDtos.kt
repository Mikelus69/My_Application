package de.touchgrass.data.dto

import kotlinx.serialization.Serializable

@Serializable
data class SportDto(
    val code: String,
    val name: String,
    val emoji: String,
    val met: Double,
    val tracksRoute: Boolean = false,
    val countsSteps: Boolean = false,
)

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
    val friend: Boolean = false,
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
data class PointsBreakdownDto(val minutes: Int, val completed: Int, val newSport: Int, val weeklyGoal: Int, val total: Int)

@Serializable
data class CreateActivityResponse(
    val activity: ActivityDto,
    val pointsBreakdown: PointsBreakdownDto,
    val newAchievements: List<AchievementDto> = emptyList(),
)

@Serializable
data class RouteDto(val segments: List<List<List<Double>>>)
