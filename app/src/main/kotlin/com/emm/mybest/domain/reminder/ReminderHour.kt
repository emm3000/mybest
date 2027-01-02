package com.emm.mybest.domain.reminder

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

private const val DAYS_IN_WEEK = 7
private val FINEST_STEP_OF_A_REMINDER_TIME = 1.minutes

class ReminderHour private constructor(
    private val days: Set<DayOfWeek>,
    private val time: LocalTime,
    val period: Duration,
) {

    fun nextAfter(instant: Instant, timeZone: TimeZone): Instant {
        val today = instant.toLocalDateTime(timeZone).date
        return (0..DAYS_IN_WEEK)
            .map { offset -> today.plus(offset, DateTimeUnit.DAY) }
            .filter { date -> date.dayOfWeek in days }
            .map { date -> LocalDateTime(date, time).toInstant(timeZone) }
            .first { occurrence -> occurrence > instant }
    }

    fun withoutDrift(date: Instant, timeZone: TimeZone): Instant {
        val isOnTime = nextAfter(date - FINEST_STEP_OF_A_REMINDER_TIME, timeZone) <= date
        if (isOnTime) return date

        return nextAfter(date - period, timeZone)
    }

    companion object {
        fun everyDay(time: LocalTime): ReminderHour = ReminderHour(DayOfWeek.entries.toSet(), time, 1.days)

        fun everyWeek(day: DayOfWeek, time: LocalTime): ReminderHour = ReminderHour(setOf(day), time, DAYS_IN_WEEK.days)
    }
}
