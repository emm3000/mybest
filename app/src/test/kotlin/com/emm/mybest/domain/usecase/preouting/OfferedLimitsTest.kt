package com.emm.mybest.domain.usecase.preouting

import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.models.Limits
import kotlinx.datetime.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

private val LIMITS = Limits(Money(150_00), drinks = 4, returnTime = LocalTime(1, 30))

class OfferedLimitsTest {

    @Test
    fun `return times go from 18_00 to 04_30 in steps of 30 minutes`() {
        val times = OfferedLimits.returnTimes

        assertEquals(22, times.size)
        assertEquals(listOf(LocalTime(18, 0), LocalTime(18, 30), LocalTime(19, 0)), times.take(3))
        assertEquals(listOf(LocalTime(23, 30), LocalTime(0, 0), LocalTime(0, 30)), times.subList(11, 14))
        assertEquals(LocalTime(4, 30), times.last())
    }

    @Test
    fun `a step moves the return time and stops at 18_00 and 04_30`() {
        assertEquals(LocalTime(2, 0), OfferedLimits.stepReturnTime(LIMITS, 1).returnTime)
        assertEquals(LocalTime(1, 0), OfferedLimits.stepReturnTime(LIMITS, -1).returnTime)
        assertEquals(LocalTime(4, 30), stepFrom(LocalTime(4, 30), 1))
        assertEquals(LocalTime(18, 0), stepFrom(LocalTime(18, 0), -1))
    }

    @Test
    fun `drinks go from 0 to 10`() {
        assertEquals(5, OfferedLimits.stepDrinks(LIMITS, 1).drinks)
        assertEquals(0, OfferedLimits.stepDrinks(LIMITS.copy(drinks = 0), -1).drinks)
        assertEquals(10, OfferedLimits.stepDrinks(LIMITS.copy(drinks = 10), 1).drinks)
    }

    @Test
    fun `each limit moves to the nearest value offered`() {
        val stored = Limits(Money(84_50), drinks = 14, returnTime = LocalTime(4, 59))

        assertEquals(Limits(Money(80_00), drinks = 10, returnTime = LocalTime(4, 30)), OfferedLimits.nearestTo(stored))
    }

    @Test
    fun `a return time halfway between two moves to the earlier one`() {
        assertEquals(LocalTime(23, 30), OfferedLimits.nearestTo(LIMITS.copy(returnTime = LocalTime(23, 45))).returnTime)
        assertEquals(LocalTime(0, 0), OfferedLimits.nearestTo(LIMITS.copy(returnTime = LocalTime(23, 46))).returnTime)
    }

    private fun stepFrom(time: LocalTime, step: Int): LocalTime =
        OfferedLimits.stepReturnTime(LIMITS.copy(returnTime = time), step).returnTime
}
