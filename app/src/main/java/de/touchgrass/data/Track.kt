package de.touchgrass.data

import kotlinx.serialization.Serializable
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

private const val MAX_ACCURACY_M = 25f
private const val MIN_DISTANCE_M = 5.0
private const val MAX_POINTS = 20_000
private const val MAX_STEPS = 300_000
private const val EARTH_RADIUS_M = 6_371_000.0

@Serializable
data class Track(
    val sportLabel: String,
    val tracksRoute: Boolean,
    val countsSteps: Boolean,
    val segments: List<List<List<Double>>> = emptyList(),
    val steps: Int? = null,
    val lastStepCounter: Float? = null,
    val paused: Boolean = false,
) {
    fun newSegment(): Track = if (segments.lastOrNull()?.isEmpty() == true) this else copy(segments = segments.plusElement(emptyList()))

    fun resume(): Track = copy(paused = false).newSegment()

    fun pause(): Track = if (paused) this else copy(paused = true, lastStepCounter = null)

    fun withLocation(latitude: Double, longitude: Double, accuracyM: Float?): Track {
        if (paused || (accuracyM != null && accuracyM > MAX_ACCURACY_M) || segments.sumOf { it.size } >= MAX_POINTS) return this
        val point = listOf(roundedDegrees(latitude), roundedDegrees(longitude))
        val last = segments.lastOrNull()?.lastOrNull()
        if (last != null && metersBetween(last, point) < MIN_DISTANCE_M) return this
        val segment = segments.lastOrNull().orEmpty().plusElement(point)
        return copy(segments = segments.dropLast(1).plusElement(segment))
    }

    fun withStepCounter(counter: Float): Track {
        val last = lastStepCounter
        return when {
            paused || counter == last -> this
            // Nach einem Neustart des Handys beginnt der Schrittzähler wieder bei 0.
            last == null || counter < last -> copy(steps = steps ?: 0, lastStepCounter = counter)
            else -> copy(steps = (steps ?: 0) + (counter - last).toInt(), lastStepCounter = counter)
        }
    }

    fun route(): List<List<List<Double>>>? = segments.filter { it.size >= 2 }.ifEmpty { null }

    fun distanceM(): Int =
        Math.round(segments.sumOf { segment -> segment.zipWithNext(::metersBetween).sum() }).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()

    fun startPoint(): List<Double>? = route()?.first()?.first()

    fun stepsToSend(): Int? = steps?.let { minOf(it, MAX_STEPS) }
}

// Sechs Nachkommastellen sind etwa 11 cm genau, so braucht ein Punkt rund 20 Byte JSON.
private fun roundedDegrees(value: Double): Double = Math.round(value * 1_000_000.0) / 1_000_000.0

private fun metersBetween(from: List<Double>, to: List<Double>): Double {
    val dLat = Math.toRadians(to[0] - from[0])
    val dLon = Math.toRadians(to[1] - from[1])
    val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(from[0])) * cos(Math.toRadians(to[0])) * sin(dLon / 2).pow(2)
    return 2 * EARTH_RADIUS_M * asin(sqrt(a).coerceAtMost(1.0))
}
