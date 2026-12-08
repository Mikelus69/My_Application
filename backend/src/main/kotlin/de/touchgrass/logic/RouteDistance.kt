package de.touchgrass.logic

import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

object RouteDistance {
    private const val EARTH_RADIUS_M = 6_371_000.0

    // Gegen manipulierte Anfragen: Die Summe wird bei Int.MAX_VALUE gekappt statt überzulaufen, und sqrt(a) bleibt höchstens 1, sonst gäbe asin bei fast gegenüberliegenden Punkten NaN.
    fun meters(segments: List<List<List<Double>>>): Int =
        Math.round(segments.sumOf { segment -> segment.zipWithNext { from, to -> between(from, to) }.sum() }).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()

    private fun between(from: List<Double>, to: List<Double>): Double {
        val dLat = Math.toRadians(to[0] - from[0])
        val dLon = Math.toRadians(to[1] - from[1])
        val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(from[0])) * cos(Math.toRadians(to[0])) * sin(dLon / 2).pow(2)
        return 2 * EARTH_RADIUS_M * asin(sqrt(a).coerceAtMost(1.0))
    }
}
