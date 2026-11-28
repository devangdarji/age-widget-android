package com.agewidget.android.core

import com.agewidget.android.model.UpdateCadence
import java.time.Duration
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

data class AgeParts(
    val years: Int,
    val months: Int,
    val days: Int,
    val hours: Int
) {
    fun formatSegment(value: Int, padTwoDigits: Boolean): String {
        return if (padTwoDigits && value in 0..9) {
            value.toString().padStart(2, '0')
        } else {
            value.toString()
        }
    }
}

object AgeCalculator {

    fun calculate(birth: LocalDateTime, now: LocalDateTime): AgeParts {
        if (!now.isAfter(birth)) {
            return AgeParts(0, 0, 0, 0)
        }

        var years = now.year - birth.year
        if (birth.plusYears(years.toLong()).isAfter(now)) {
            years--
        }
        var cursor = birth.plusYears(years.toLong())

        var months = (now.year - cursor.year) * 12 + (now.monthValue - cursor.monthValue)
        if (cursor.plusMonths(months.toLong()).isAfter(now)) {
            months--
        }
        cursor = cursor.plusMonths(months.toLong())

        val remainder = Duration.between(cursor, now)
        val totalHours = remainder.toHours()
        val days = (totalHours / 24L).toInt()
        val hours = (totalHours % 24L).toInt()

        return AgeParts(
            years = years.coerceAtLeast(0),
            months = months.coerceAtLeast(0),
            days = days.coerceAtLeast(0),
            hours = hours.coerceAtLeast(0)
        )
    }

    fun getMillisUntilNextUpdate(
        now: LocalDateTime,
        cadence: UpdateCadence,
        birthHour: Int
    ): Long {
        val target: LocalDateTime = when (cadence) {
            UpdateCadence.EVERY_MINUTE ->
                now.truncatedTo(ChronoUnit.MINUTES).plusMinutes(1)

            UpdateCadence.DAILY -> {
                val nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay()
                val h = birthHour.coerceIn(0, 23)
                val todayBirthHour = now.toLocalDate().atTime(h, 0)
                val nextBirthHour = if (todayBirthHour.isAfter(now)) {
                    todayBirthHour
                } else {
                    todayBirthHour.plusDays(1)
                }
                if (nextBirthHour.isBefore(nextMidnight)) nextBirthHour else nextMidnight
            }

            UpdateCadence.HOURLY ->
                now.truncatedTo(ChronoUnit.HOURS).plusHours(1)
        }

        // Add 250ms buffer so wall-clock time is strictly past the boundary when alarm fires
        val ms = Duration.between(now, target).toMillis() + 250L
        return ms.coerceIn(500L, 86_400_000L)
    }
}
