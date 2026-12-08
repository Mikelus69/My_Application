package de.touchgrass.ui.activities

import de.touchgrass.data.dto.ActivityDto
import de.touchgrass.data.dto.PointsBreakdownDto
import de.touchgrass.data.dto.SportDto
import de.touchgrass.data.dto.Visibility
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateFormat = DateTimeFormatter.ofPattern("dd.MM.yyyy")
private val timeFormat = DateTimeFormatter.ofPattern("HH:mm")

fun formatDate(date: LocalDate): String = date.format(dateFormat)

fun formatTime(time: LocalTime): String = time.format(timeFormat)

fun ActivityDto.startedAtLabel(): String {
    val startedAt = OffsetDateTime.parse(startedAt)
    return "${formatDate(startedAt.toLocalDate())}, ${formatTime(startedAt.toLocalTime())} Uhr"
}

fun ActivityDto.summary(): String =
    listOfNotNull("$durationMin min", distanceM?.let { formatKm(it, 1) }, "~$caloriesKcal kcal", "$points Punkte").joinToString(" · ")

fun PointsBreakdownDto.describe(): String = buildList {
    add("$minutes min")
    add("+$completed")
    if (newSport > 0) add("+$newSport neue Sportart")
    if (weeklyGoal > 0) add("+$weeklyGoal Wochenziel")
}.joinToString(" · ")

fun SportDto.label(): String = "$emoji $name"

fun List<SportDto>.labelFor(code: String): String = firstOrNull { it.code == code }?.label() ?: code

fun Visibility.label(): String = when (this) {
    Visibility.PRIVATE -> "🔒 Privat"
    Visibility.FRIENDS -> "👥 Freunde"
    Visibility.PUBLIC -> "🌎 Öffentlich"
}

fun formatKm(meters: Int, decimals: Int): String =
    BigDecimal(meters).movePointLeft(3).setScale(decimals, RoundingMode.HALF_UP).toPlainString().replace('.', ',') + " km"

fun formatCount(value: Int): String = "%,d".format(Locale.GERMANY, value)

fun stepsLabel(steps: Int): String = if (steps == 1) "1 Schritt" else "${formatCount(steps)} Schritte"
