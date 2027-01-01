package com.emm.mybest.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WristbandTypeTest {

    @Test
    fun `a longer number gets a narrower font width`() {
        val widths = listOf("S/ 80", "S/ 120", "S/ 1,250", "S/ 1,234.50").map { WristbandType.numberWidth(it.length) }

        assertTrue("widths were $widths", widths.zipWithNext().all { (shorter, longer) -> longer < shorter })
    }

    @Test
    fun `one more character never widens the font`() {
        val widths = (1..14).map(WristbandType::numberWidth)

        assertEquals(widths.sortedDescending(), widths)
    }
}
