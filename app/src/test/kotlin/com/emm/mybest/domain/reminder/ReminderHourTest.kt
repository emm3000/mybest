package com.emm.mybest.domain.reminder

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Instant

private val LIMA = TimeZone.of("America/Lima")
private val MADRID = TimeZone.of("Europe/Madrid")
private val NEW_YORK = TimeZone.of("America/New_York")
private val EVENING = LocalTime(19, 0)
private val FRIDAY_EVENING = ReminderHour.everyWeek(DayOfWeek.FRIDAY, EVENING)
private val SATURDAY_EVENING = ReminderHour.everyWeek(DayOfWeek.SATURDAY, EVENING)
private val EVERY_MID_MORNING = ReminderHour.everyDay(LocalTime(10, 0))
private val FRIDAY_MID_MORNING = ReminderHour.everyWeek(DayOfWeek.FRIDAY, LocalTime(10, 0))

class ReminderHourTest {

    private fun ReminderHour.nextAfter(local: LocalDateTime) = nextAfter(local.toInstant(LIMA), LIMA)

    private fun lima(day: Int, hour: Int) = LocalDateTime(2026, 10, day, hour, 0).toInstant(LIMA)

    @Test
    fun `is found in the given time zone`() {
        assertEquals(lima(23, 19), FRIDAY_EVENING.nextAfter(LocalDateTime(2026, 10, 23, 18, 0)))
    }

    @Test
    fun `thursday evening reminds on friday`() {
        assertEquals(lima(23, 19), FRIDAY_EVENING.nextAfter(LocalDateTime(2026, 10, 22, 20, 0)))
    }

    @Test
    fun `friday before the time reminds the same day`() {
        assertEquals(lima(23, 19), FRIDAY_EVENING.nextAfter(LocalDateTime(2026, 10, 23, 18, 0)))
    }

    @Test
    fun `friday after the time reminds on saturday for the saturday reminder`() {
        assertEquals(lima(24, 19), SATURDAY_EVENING.nextAfter(LocalDateTime(2026, 10, 23, 20, 0)))
    }

    @Test
    fun `saturday after the time reminds on the next friday`() {
        assertEquals(lima(30, 19), FRIDAY_EVENING.nextAfter(LocalDateTime(2026, 10, 24, 20, 0)))
    }

    @Test
    fun `daily reminder before the time reminds the same day`() {
        assertEquals(lima(23, 10), EVERY_MID_MORNING.nextAfter(LocalDateTime(2026, 10, 23, 9, 0)))
    }

    @Test
    fun `daily reminder after the time reminds the next day`() {
        assertEquals(lima(24, 10), EVERY_MID_MORNING.nextAfter(LocalDateTime(2026, 10, 23, 11, 0)))
    }

    @Test
    fun `exactly at the time reminds at the next occurrence`() {
        assertEquals(lima(24, 10), EVERY_MID_MORNING.nextAfter(LocalDateTime(2026, 10, 23, 10, 0)))
    }

    @Test
    fun `a single day exactly at the time reminds a week later`() {
        assertEquals(lima(30, 19), FRIDAY_EVENING.nextAfter(LocalDateTime(2026, 10, 23, 19, 0)))
    }

    @Test
    fun `daily keeps the local hour across the spring change in Madrid`() {
        assertEquals(
            Instant.parse("2027-03-28T08:00:00Z"),
            EVERY_MID_MORNING.nextAfter(Instant.parse("2027-03-27T09:00:00Z"), MADRID),
        )
    }

    @Test
    fun `daily keeps the local hour across the autumn change in Madrid`() {
        assertEquals(
            Instant.parse("2026-10-25T09:00:00Z"),
            EVERY_MID_MORNING.nextAfter(Instant.parse("2026-10-24T08:00:00Z"), MADRID),
        )
    }

    @Test
    fun `daily keeps the local hour across the spring change in New York`() {
        assertEquals(
            Instant.parse("2027-03-14T14:00:00Z"),
            EVERY_MID_MORNING.nextAfter(Instant.parse("2027-03-13T15:00:00Z"), NEW_YORK),
        )
    }

    @Test
    fun `daily keeps the local hour across the autumn change in New York`() {
        assertEquals(
            Instant.parse("2026-11-01T15:00:00Z"),
            EVERY_MID_MORNING.nextAfter(Instant.parse("2026-10-31T14:00:00Z"), NEW_YORK),
        )
    }

    @Test
    fun `weekly keeps the local hour across the spring change in Madrid`() {
        assertEquals(
            Instant.parse("2027-04-02T08:00:00Z"),
            FRIDAY_MID_MORNING.nextAfter(Instant.parse("2027-03-26T09:00:00Z"), MADRID),
        )
    }

    @Test
    fun `weekly keeps the local hour across the autumn change in Madrid`() {
        assertEquals(
            Instant.parse("2026-10-30T09:00:00Z"),
            FRIDAY_MID_MORNING.nextAfter(Instant.parse("2026-10-23T08:00:00Z"), MADRID),
        )
    }

    @Test
    fun `weekly keeps the local hour across the spring change in New York`() {
        assertEquals(
            Instant.parse("2027-03-19T14:00:00Z"),
            FRIDAY_MID_MORNING.nextAfter(Instant.parse("2027-03-12T15:00:00Z"), NEW_YORK),
        )
    }

    @Test
    fun `weekly keeps the local hour across the autumn change in New York`() {
        assertEquals(
            Instant.parse("2026-11-06T15:00:00Z"),
            FRIDAY_MID_MORNING.nextAfter(Instant.parse("2026-10-30T14:00:00Z"), NEW_YORK),
        )
    }

    @Test
    fun `an hour inside the repeated hour of Madrid is not repeated`() {
        assertEquals(
            Instant.parse("2026-10-26T01:30:00Z"),
            ReminderHour.everyDay(LocalTime(2, 30)).nextAfter(Instant.parse("2026-10-25T00:30:00Z"), MADRID),
        )
    }

    @Test
    fun `an hour inside the repeated hour of New York is not repeated`() {
        assertEquals(
            Instant.parse("2026-11-02T06:30:00Z"),
            ReminderHour.everyDay(LocalTime(1, 30)).nextAfter(Instant.parse("2026-11-01T05:45:00Z"), NEW_YORK),
        )
    }

    @Test
    fun `a date on the hour is kept`() {
        assertEquals(
            Instant.parse("2026-10-23T15:00:00Z"),
            EVERY_MID_MORNING.withoutDrift(Instant.parse("2026-10-23T15:00:00Z"), LIMA),
        )
    }

    @Test
    fun `a date 59 seconds after the hour is kept`() {
        assertEquals(
            Instant.parse("2026-10-23T15:00:59Z"),
            EVERY_MID_MORNING.withoutDrift(Instant.parse("2026-10-23T15:00:59Z"), LIMA),
        )
    }

    @Test
    fun `a date 60 seconds after the hour goes back to it`() {
        assertEquals(
            Instant.parse("2026-10-23T15:00:00Z"),
            EVERY_MID_MORNING.withoutDrift(Instant.parse("2026-10-23T15:01:00Z"), LIMA),
        )
    }

    @Test
    fun `a daily date hours late goes back to the hour of that day`() {
        assertEquals(
            Instant.parse("2026-10-23T15:00:00Z"),
            EVERY_MID_MORNING.withoutDrift(Instant.parse("2026-10-23T20:00:00Z"), LIMA),
        )
    }

    @Test
    fun `a daily date before the hour goes to the first hour since the last run`() {
        assertEquals(
            Instant.parse("2026-10-23T15:00:00Z"),
            EVERY_MID_MORNING.withoutDrift(Instant.parse("2026-10-24T14:00:00Z"), LIMA),
        )
    }

    @Test
    fun `a weekly date two days late goes back to its day`() {
        assertEquals(
            Instant.parse("2026-10-30T15:00:00Z"),
            FRIDAY_MID_MORNING.withoutDrift(Instant.parse("2026-11-01T18:00:00Z"), LIMA),
        )
    }

    @Test
    fun `a date held after an early run goes back to the hour of that day`() {
        assertEquals(
            Instant.parse("2026-10-23T15:00:00Z"),
            EVERY_MID_MORNING.withoutDrift(Instant.parse("2026-10-23T15:05:00Z"), LIMA),
        )
    }

    @Test
    fun `a daily date one hour early after the autumn change goes to that day in Madrid`() {
        assertEquals(
            Instant.parse("2026-10-25T09:00:00Z"),
            EVERY_MID_MORNING.withoutDrift(Instant.parse("2026-10-25T08:00:00Z"), MADRID),
        )
    }

    @Test
    fun `a daily date one hour early after the autumn change goes to that day in New York`() {
        assertEquals(
            Instant.parse("2026-11-01T15:00:00Z"),
            EVERY_MID_MORNING.withoutDrift(Instant.parse("2026-11-01T14:00:00Z"), NEW_YORK),
        )
    }

    @Test
    fun `a daily date one hour late after the spring change goes back in Madrid`() {
        assertEquals(
            Instant.parse("2027-03-28T08:00:00Z"),
            EVERY_MID_MORNING.withoutDrift(Instant.parse("2027-03-28T09:00:00Z"), MADRID),
        )
    }

    @Test
    fun `a daily date one hour late after the spring change goes back in New York`() {
        assertEquals(
            Instant.parse("2027-03-14T14:00:00Z"),
            EVERY_MID_MORNING.withoutDrift(Instant.parse("2027-03-14T15:00:00Z"), NEW_YORK),
        )
    }

    @Test
    fun `a weekly date one hour early after the autumn change goes to its day`() {
        assertEquals(
            Instant.parse("2026-10-30T09:00:00Z"),
            FRIDAY_MID_MORNING.withoutDrift(Instant.parse("2026-10-30T08:00:00Z"), MADRID),
        )
    }

    @Test
    fun `a weekly date one hour late after the spring change goes back`() {
        assertEquals(
            Instant.parse("2027-04-02T08:00:00Z"),
            FRIDAY_MID_MORNING.withoutDrift(Instant.parse("2027-04-02T09:00:00Z"), MADRID),
        )
    }
}
