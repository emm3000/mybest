package com.emm.mybest.ui.components.ticket

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WeekPunchesTest {

    @Test
    fun `seven done days in a row never touch on a narrow ticket`() {
        val diameter = markDiameter(width = 58f, height = 10f)

        val betweenCenters = (58f - diameter) / 6
        assertTrue("$diameter wide every $betweenCenters", diameter <= betweenCenters - 1f)
    }

    @Test
    fun `the marks keep their full size when the ticket is wide enough`() {
        assertEquals(10f, markDiameter(width = 89f, height = 10f), 0f)
    }
}
