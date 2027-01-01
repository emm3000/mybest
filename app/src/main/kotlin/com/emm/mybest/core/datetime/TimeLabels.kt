package com.emm.mybest.core.datetime

import kotlinx.datetime.LocalTime

private const val HOURS_ON_A_CLOCK = 12

fun LocalTime.formatHhMm(): String = "%02d:%02d".format(hour, minute)

fun LocalTime.formatTwelveHourClock(): String {
    val hourOnClock = if (hour % HOURS_ON_A_CLOCK == 0) HOURS_ON_A_CLOCK else hour % HOURS_ON_A_CLOCK
    return "%d:%02d".format(hourOnClock, minute)
}
