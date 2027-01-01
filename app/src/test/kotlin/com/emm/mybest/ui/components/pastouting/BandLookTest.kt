package com.emm.mybest.ui.components.pastouting

import com.emm.mybest.ui.theme.WristbandColor
import com.emm.mybest.ui.theme.WristbandWhite
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class BandLookTest {

    private val outingNumbers = 1L..20L

    @Test
    fun `the same outing always has the same color, tilt and tear`() {
        assertEquals(outingNumbers.map(BandLook::ofOuting), outingNumbers.map(BandLook::ofOuting))
    }

    @Test
    fun `the band of an outing has the color of its wristband`() {
        outingNumbers.forEach { number ->
            assertEquals(WristbandColor.ofOuting(number).fill, BandLook.ofOuting(number).color)
        }
    }

    @Test
    fun `two outings in a row neither lean nor tear alike`() {
        outingNumbers.forEach { number ->
            assertNotEquals(BandLook.ofOuting(number).tiltDegrees, BandLook.ofOuting(number + 1).tiltDegrees)
            assertNotEquals(BandLook.ofOuting(number).edgeSeed, BandLook.ofOuting(number + 1).edgeSeed)
        }
    }

    @Test
    fun `the same night at home is always white with the same tilt and cut`() {
        val friday = LocalDate(2026, 12, 18)
        val fridays = List(20) { week -> friday.plus(DatePeriod(days = 7 * week)) }

        assertEquals(fridays.map(BandLook::ofWonNight), fridays.map(BandLook::ofWonNight))
        assertEquals(setOf(WristbandWhite), fridays.map { BandLook.ofWonNight(it).color }.toSet())
    }
}
