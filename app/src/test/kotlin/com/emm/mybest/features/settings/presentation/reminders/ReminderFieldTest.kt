package com.emm.mybest.features.settings.presentation.reminders

import com.emm.mybest.domain.models.Setup
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

class ReminderFieldTest {

    private val setup = Setup(weighInDay = DayOfWeek.MONDAY, weighInReminderTime = LocalTime(7, 0))

    @Test
    fun `the weigh-in day has no time of its own`() {
        assertEquals(null, ReminderField.WEIGH_IN_DAY.timeIn(setup))
    }

    @Test
    fun `giving the weigh-in day a time changes nothing`() {
        assertEquals(setup, ReminderField.WEIGH_IN_DAY.withTime(setup, LocalTime(8, 0)))
    }
}
