package com.emm.mybest.domain.reminder

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import org.junit.Assert.assertEquals
import org.junit.Test

private val LIMA = TimeZone.of("America/Lima")
private val EVENING = LocalTime(19, 0)
private val FRIDAY_EVENING = ReminderHour.everyWeek(DayOfWeek.FRIDAY, EVENING)
private val SATURDAY_EVENING = ReminderHour.everyWeek(DayOfWeek.SATURDAY, EVENING)
private val EVERY_MID_MORNING = ReminderHour.everyDay(LocalTime(10, 0))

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
}
