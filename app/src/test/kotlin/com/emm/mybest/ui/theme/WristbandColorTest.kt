package com.emm.mybest.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class WristbandColorTest {

    @Test
    fun `consecutive outings never share a color`() {
        (1L..20L).forEach { number ->
            assertNotEquals(WristbandColor.ofOuting(number), WristbandColor.ofOuting(number + 1))
        }
    }

    @Test
    fun `the sixth outing repeats the color of the first`() {
        val firstFive = (1L..5L).map(WristbandColor::ofOuting)

        assertEquals(WristbandColor.entries, firstFive)
        assertEquals(WristbandColor.ofOuting(1), WristbandColor.ofOuting(6))
    }
}
