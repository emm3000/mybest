package com.emm.mybest.core.datetime

import kotlinx.datetime.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

class TimeLabelsTest {

    @Test
    fun `formats hours and minutes with two digits`() {
        assertEquals("01:05", LocalTime(1, 5).formatHhMm())
        assertEquals("23:30", LocalTime(23, 30).formatHhMm())
    }

    @Test
    fun `formats the time as read on a twelve hour clock`() {
        assertEquals("2:00", LocalTime(2, 0).formatTwelveHourClock())
        assertEquals("6:30", LocalTime(18, 30).formatTwelveHourClock())
        assertEquals("12:30", LocalTime(0, 30).formatTwelveHourClock())
    }
}
