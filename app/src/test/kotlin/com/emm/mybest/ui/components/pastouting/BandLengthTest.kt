package com.emm.mybest.ui.components.pastouting

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.mybest.core.money.Money
import org.junit.Assert.assertEquals
import org.junit.Test

class BandLengthTest {

    @Test
    fun `an outing that spent nothing keeps half the screen for its text`() {
        assertLength(180.dp, lengthOf(spent = soles(0), highestSpent = soles(210)))
    }

    @Test
    fun `the highest spend leaves room for its tear and its tilt before the edge of the screen`() {
        assertLength(348.dp, lengthOf(spent = soles(210), highestSpent = soles(210)))
        assertLength(308.dp, lengthOf(spent = soles(210), highestSpent = soles(210), screenWidth = 320.dp))
    }

    @Test
    fun `half the highest spend ends halfway between the shortest and the longest`() {
        assertLength(264.dp, lengthOf(spent = soles(105), highestSpent = soles(210)))
    }

    @Test
    fun `a single outing is as long as the highest spend, whatever it spent`() {
        assertLength(348.dp, lengthOf(spent = soles(5), highestSpent = soles(5)))
    }

    @Test
    fun `a single outing that spent nothing is as short as any other that spent nothing`() {
        assertLength(180.dp, lengthOf(spent = soles(0), highestSpent = soles(0)))
    }

    private fun lengthOf(spent: Money, highestSpent: Money, screenWidth: Dp = 360.dp): Dp =
        bandLength(shareOfHighest(spent, highestSpent), screenWidth)

    private fun assertLength(expected: Dp, actual: Dp) = assertEquals(expected.value, actual.value, 0.01f)

    private fun soles(amount: Long) = Money(amount * Money.CENTS_PER_SOL)
}
