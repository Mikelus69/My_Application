package de.touchgrass.ui.profile

import de.touchgrass.data.dto.GoalType

fun formatWeight(kg: Double): String =
    if (kg % 1.0 == 0.0) kg.toInt().toString() else kg.toString().replace('.', ',')

fun GoalType.label(): String = when (this) {
    GoalType.MINUTES -> "Minuten"
    GoalType.ACTIVITIES -> "Aktivitäten"
    GoalType.KCAL -> "kcal"
}

fun goalSummary(type: GoalType, target: Int): String = "$target ${type.label()} pro Woche"

fun weightSummary(kg: Double?): String = if (kg == null) "Nicht angegeben" else "${formatWeight(kg)} kg"

fun openRequestsLabel(count: Int): String? = when (count) {
    0 -> null
    1 -> "1 offene Anfrage"
    else -> "$count offene Anfragen"
}
