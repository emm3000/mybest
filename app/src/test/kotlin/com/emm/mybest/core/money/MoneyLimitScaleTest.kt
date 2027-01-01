package com.emm.mybest.core.money

import org.junit.Assert.assertEquals
import org.junit.Test

class MoneyLimitScaleTest {

    @Test
    fun `an amount between two steps moves to the nearest one`() {
        assertEquals(Money(120_00), MoneyLimitScale.nearestTo(Money(124_99)))
        assertEquals(Money(130_00), MoneyLimitScale.nearestTo(Money(125_00)))
    }

    @Test
    fun `an amount outside the scale moves to the closest end`() {
        assertEquals(Money(10_00), MoneyLimitScale.nearestTo(Money(50)))
        assertEquals(Money(2_000_00), MoneyLimitScale.nearestTo(Money(Long.MAX_VALUE)))
    }
}
