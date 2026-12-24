package com.kancingo.app.ui.home

import java.util.Calendar

enum class TimeOfDayGreeting {
    MORNING,
    AFTERNOON,
    EVENING,
    NIGHT,
}

/**
 * Resolves a local-time Indonesian greeting for the Kancingo Home Dashboard header.
 */
object GreetingProvider {

    fun currentHourOfDay(): Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)

    fun resolve(hourOfDay: Int = currentHourOfDay()): TimeOfDayGreeting {
        val normalizedHour = ((hourOfDay % 24) + 24) % 24
        return when (normalizedHour) {
            in 4..10 -> TimeOfDayGreeting.MORNING
            in 11..14 -> TimeOfDayGreeting.AFTERNOON
            in 15..17 -> TimeOfDayGreeting.EVENING
            else -> TimeOfDayGreeting.NIGHT
        }
    }
}
