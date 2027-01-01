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
    fun `formats a length of time without the part that is zero`() {
        assertEquals("4\u00A0h 17\u00A0min", formatHoursAndMinutes(257))
        assertEquals("2\u00A0h", formatHoursAndMinutes(120))
        assertEquals("59\u00A0min", formatHoursAndMinutes(59))
    }

    @Test
    fun `formats the time as read on a twelve hour clock`() {
        assertEquals("2:00", LocalTime(2, 0).formatTwelveHourClock())
        assertEquals("6:30", LocalTime(18, 30).formatTwelveHourClock())
        assertEquals("12:30", LocalTime(0, 30).formatTwelveHourClock())
    }
}
