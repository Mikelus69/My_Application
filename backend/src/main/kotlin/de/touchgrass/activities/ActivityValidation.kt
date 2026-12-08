package de.touchgrass.activities

import de.touchgrass.plugins.validationError
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.format.DateTimeParseException

object ActivityValidation {
    const val MAX_ROUTE_POINTS: Int = 20_000
    const val MAX_STEPS: Int = 300_000

    fun startedAt(value: String, now: OffsetDateTime): OffsetDateTime {
        val parsed = try {
            OffsetDateTime.parse(value)
        } catch (e: DateTimeParseException) {
            validationError("startedAt", "Bitte Datum und Uhrzeit angeben.")
        }
        if (parsed.isAfter(now.plusMinutes(5))) {
            validationError("startedAt", "Die Aktivität darf nicht in der Zukunft liegen.")
        }
        return parsed
    }

    fun durationMin(value: Int) {
        if (value !in 1..1440) {
            validationError("durationMin", "Die Dauer muss zwischen 1 und 1440 Minuten liegen.")
        }
    }

    fun location(latitude: Double?, longitude: Double?) {
        if ((latitude == null) != (longitude == null)) {
            validationError("latitude", "Breite und Länge nur zusammen angeben.")
        }
        if (latitude != null && latitude !in -90.0..90.0) {
            validationError("latitude", "Die Breite muss zwischen -90 und 90 liegen.")
        }
        if (longitude != null && longitude !in -180.0..180.0) {
            validationError("longitude", "Die Länge muss zwischen -180 und 180 liegen.")
        }
    }

    fun description(value: String?) {
        if (value != null && value.length > 500) {
            validationError("description", "Die Beschreibung darf höchstens 500 Zeichen haben.")
        }
    }

    fun route(segments: List<List<List<Double>>>?) {
        if (segments == null) return
        if (segments.isEmpty()) {
            validationError("route", "Die Strecke braucht mindestens einen Abschnitt.")
        }
        if (segments.sumOf { it.size } > MAX_ROUTE_POINTS) {
            validationError("route", "Die Strecke darf höchstens 20.000 Punkte haben.")
        }
        if (segments.any { it.size < 2 }) {
            validationError("route", "Jeder Abschnitt der Strecke braucht mindestens 2 Punkte.")
        }
        if (segments.any { segment -> segment.any { it.size != 2 || it[0] !in -90.0..90.0 || it[1] !in -180.0..180.0 } }) {
            validationError("route", "Die Strecke enthält ungültige Koordinaten.")
        }
    }

    fun steps(value: Int?) {
        if (value != null && value !in 0..MAX_STEPS) {
            validationError("steps", "Die Schritte müssen zwischen 0 und 300.000 liegen.")
        }
    }

    fun dateFilter(value: String?, field: String): LocalDate? = value?.let {
        try {
            LocalDate.parse(it)
        } catch (e: DateTimeParseException) {
            validationError(field, "Datum bitte im Format JJJJ-MM-TT angeben.")
        }
    }
}
