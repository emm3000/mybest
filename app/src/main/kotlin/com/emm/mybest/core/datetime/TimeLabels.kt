package com.emm.mybest.core.datetime

import kotlinx.datetime.LocalTime

private const val HOURS_ON_A_CLOCK = 12
private const val MINUTES_PER_HOUR = 60

fun LocalTime.formatHhMm(): String = "%02d:%02d".format(hour, minute)

fun formatHoursAndMinutes(minutes: Int): String {
    val hoursLabel = "${minutes / MINUTES_PER_HOUR}\u00A0h"
    val minutesLabel = "${minutes % MINUTES_PER_HOUR}\u00A0min"
    return when {
        minutes < MINUTES_PER_HOUR -> minutesLabel
        minutes % MINUTES_PER_HOUR == 0 -> hoursLabel
        else -> "$hoursLabel $minutesLabel"
    }
}

fun LocalTime.formatTwelveHourClock(): String {
    val hourOnClock = if (hour % HOURS_ON_A_CLOCK == 0) HOURS_ON_A_CLOCK else hour % HOURS_ON_A_CLOCK
    return "%d:%02d".format(hourOnClock, minute)
}
