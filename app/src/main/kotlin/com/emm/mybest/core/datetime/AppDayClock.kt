package com.emm.mybest.core.datetime

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

/**
 * Maps instants to app days: the 24 hours from 05:00 to 05:00 local time that every record belongs to.
 */
class AppDayClock(
    private val clock: Clock,
    private val currentTimeZone: () -> TimeZone,
) {

    private val timeZone: TimeZone get() = currentTimeZone()

    private val resumes = MutableStateFlow(0)

    fun noticeResume() {
        resumes.update { it + 1 }
    }

    /**
     * The current instant of the clock this app day clock reads, so a caller can stamp a record and derive its
     * app day from the same moment.
     */
    fun now(): Instant = clock.now()

    fun today(): LocalDate = appDayOf(clock.now())

    fun appDayOf(instant: Instant): LocalDate {
        val local = instant.toLocalDateTime(timeZone)
        if (local.time < APP_DAY_START) return local.date.minus(1, DateTimeUnit.DAY)
        return local.date
    }

    fun localDateTimeOf(instant: Instant): LocalDateTime = instant.toLocalDateTime(timeZone)

    fun startOf(appDay: LocalDate): Instant = instantOf(appDay, APP_DAY_START)

    fun instantOf(appDay: LocalDate, time: LocalTime): Instant {
        val date = if (time < APP_DAY_START) appDay.plus(1, DateTimeUnit.DAY) else appDay
        return LocalDateTime(date, time).toInstant(timeZone)
    }

    fun observeToday(): Flow<LocalDate> {
        val startOfNextDay = { now: Instant -> startOf(appDayOf(now).plus(1, DateTimeUnit.DAY)) }
        return clock.observe(resumes, startOfNextDay).map(::appDayOf).distinctUntilChanged()
    }

    fun observeMinutes(): Flow<Instant> = clock.observe(resumes) { now ->
        Instant.fromEpochSeconds((now.epochSeconds / SECONDS_PER_MINUTE + 1) * SECONDS_PER_MINUTE)
    }

    fun observeLocalDateTime(at: List<LocalTime>): Flow<LocalDateTime> =
        clock.observe(resumes) { now -> at.nextAfter(now, timeZone) }.map(::localDateTimeOf)
}

private fun Clock.observe(resumes: StateFlow<Int>, nextAfter: (Instant) -> Instant): Flow<Instant> = flow {
    var seenResumes = resumes.value
    var current = now()
    emit(current)
    while (true) {
        val isResumed = resumes.awaitChangeWithin(nextAfter(current) - now(), seenResumes)
        if (!isResumed && now() == current) break
        seenResumes = resumes.value
        current = now()
        emit(current)
    }
}

private suspend fun Flow<Int>.awaitChangeWithin(timeout: Duration, seen: Int): Boolean =
    withTimeoutOrNull(timeout.coerceAtLeast(Duration.ZERO)) { first { it != seen } } != null

private fun List<LocalTime>.nextAfter(instant: Instant, timeZone: TimeZone): Instant {
    val date = instant.toLocalDateTime(timeZone).date
    return listOf(date, date.plus(1, DateTimeUnit.DAY))
        .flatMap { day -> map { time -> LocalDateTime(day, time).toInstant(timeZone) } }
        .filter { it > instant }
        .min()
}
