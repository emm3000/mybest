package com.emm.mybest.ui.components.ticket

import com.emm.mybest.core.money.Money
import org.junit.Assert.assertEquals
import org.junit.Test

class MoneyDialTest {

    @Test
    fun `each notch moves the amount by ten soles`() {
        val dial = MoneyDial(soles(120))

        dial.turnBy(1f)
        assertEquals(soles(130), dial.money)

        dial.turnBy(-3f)
        assertEquals(soles(100), dial.money)
    }

    @Test
    fun `part of a notch shows the nearest step`() {
        val dial = MoneyDial(soles(120))

        dial.turnBy(0.4f)
        assertEquals(soles(120), dial.money)

        dial.turnBy(0.2f)
        assertEquals(soles(130), dial.money)
    }

    @Test
    fun `the dial stops at two thousand soles and reports the turn it used`() {
        val dial = MoneyDial(soles(1_990))

        assertEquals(1f, dial.turnBy(5f))
        assertEquals(soles(2_000), dial.money)
        assertEquals(0f, dial.turnBy(1f))
    }

    @Test
    fun `the dial stops at ten soles and reports the turn it used`() {
        val dial = MoneyDial(soles(20))

        assertEquals(-1f, dial.turnBy(-5f))
        assertEquals(soles(10), dial.money)
        assertEquals(0f, dial.turnBy(-1f))
    }

    @Test
    fun `an amount between two steps starts at the nearest one`() {
        assertEquals(soles(120), MoneyDial(Money(12_450)).money)
        assertEquals(soles(130), MoneyDial(Money(12_550)).money)
    }

    @Test
    fun `an amount outside the dial starts at the closest end`() {
        assertEquals(soles(10), MoneyDial(Money.ZERO).money)
        assertEquals(soles(2_000), MoneyDial(soles(5_000)).money)
    }

    @Test
    fun `a chosen amount lands on the nearest step inside the dial`() {
        val dial = MoneyDial(soles(120))

        dial.turnTo(soles(254))
        assertEquals(soles(250), dial.money)

        dial.turnTo(soles(3_000))
        assertEquals(soles(2_000), dial.money)
    }

    private fun soles(amount: Long) = Money(amount * Money.CENTS_PER_SOL)
}
