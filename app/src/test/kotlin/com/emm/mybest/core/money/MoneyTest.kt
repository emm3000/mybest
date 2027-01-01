package com.emm.mybest.core.money

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MoneyTest {
    @Test
    fun plusAddsCents() {
        assertEquals(Money(350), Money(100) + Money(250))
    }

    @Test
    fun minusSubtractsCents() {
        assertEquals(Money(-150), Money(100) - Money(250))
    }

    @Test
    fun timesMultipliesCentsByCount() {
        assertEquals(Money(750), Money(250) * 3)
    }

    @Test
    fun compareToOrdersByCents() {
        assertTrue(Money(100) < Money(250))
        assertTrue(Money(250) > Money(100))
    }

    @Test
    fun isNegativeIsTrueOnlyBelowZero() {
        assertTrue(Money(-1).isNegative)
        assertFalse(Money(0).isNegative)
        assertFalse(Money(1).isNegative)
    }

    @Test
    fun zeroHasNoCents() {
        assertEquals(0L, Money.ZERO.cents)
    }

    @Test
    fun formatPenGroupsThousandsWithTwoDecimals() {
        assertEquals("S/ 1,234.50", Money(123450).formatPen())
    }

    @Test
    fun formatPenShowsZero() {
        assertEquals("S/ 0.00", Money(0).formatPen())
    }

    @Test
    fun formatPenPutsSignBeforeSymbol() {
        assertEquals("-S/ 5.00", Money(-500).formatPen())
    }

    @Test
    fun `an amount without cents prints only its soles`() {
        assertEquals("S/ 120", Money(12_000).formatPenWithoutZeroCents())
        assertEquals("S/ 2,000", Money(200_000).formatPenWithoutZeroCents())
    }

    @Test
    fun `an amount with cents prints them with two decimals`() {
        assertEquals("S/ 80.50", Money(8_050).formatPenWithoutZeroCents())
        assertEquals("S/ 0.05", Money(5).formatPenWithoutZeroCents())
    }

    @Test
    fun parseOrNullReadsWholeSoles() {
        assertEquals(Money(12000), Money.parseOrNull("120"))
    }

    @Test
    fun parseOrNullReadsDotDecimals() {
        assertEquals(Money(12050), Money.parseOrNull("120.5"))
    }

    @Test
    fun parseOrNullReadsCommaDecimals() {
        assertEquals(Money(12050), Money.parseOrNull("120,50"))
    }

    @Test
    fun parseOrNullIgnoresSurroundingSpaces() {
        assertEquals(Money(12000), Money.parseOrNull(" 120 "))
    }

    @Test
    fun parseOrNullRejectsInvalidInput() {
        assertNull(Money.parseOrNull(""))
        assertNull(Money.parseOrNull("abc"))
        assertNull(Money.parseOrNull("-5"))
        assertNull(Money.parseOrNull("12.345"))
    }

    @Test
    fun percentOfReturnsRoundedShareOfWhole() {
        assertEquals(23, Money(4600).percentOf(Money(20000)))
    }

    @Test
    fun percentOfRoundsHalfUp() {
        assertEquals(1, Money(1).percentOf(Money(200)))
        assertEquals(0, Money(1).percentOf(Money(201)))
    }

    @Test
    fun percentOfIsNullWhenWholeIsZero() {
        assertNull(Money(4600).percentOf(Money.ZERO))
    }

    @Test
    fun percentOfCapsAtIntMaxForSixteenDigitAmountAgainstSmallWhole() {
        assertEquals(Int.MAX_VALUE, Money(999_999_999_999_999_900).percentOf(Money(40_000)))
    }

    @Test
    fun percentOfDoesNotOverflowAtLongMax() {
        assertEquals(100, Money(Long.MAX_VALUE).percentOf(Money(Long.MAX_VALUE)))
        assertEquals(50, Money(Long.MAX_VALUE / 2).percentOf(Money(Long.MAX_VALUE)))
        assertEquals(0, Money(1).percentOf(Money(Long.MAX_VALUE)))
    }

    @Test
    fun percentOfCapsExactlyAboveIntMax() {
        assertEquals(2_147_483_647, Money(2_147_483_647).percentOf(Money(100)))
        assertEquals(Int.MAX_VALUE, Money(2_147_483_648).percentOf(Money(100)))
    }

    @Test
    fun percentOfFullyFundedSixteenDigitGoalIsOneHundred() {
        assertEquals(100, Money(999_999_999_999_999_900).percentOf(Money(999_999_999_999_999_900)))
    }

    @Test
    fun averageOfReturnsMeanOfAmounts() {
        assertEquals(Money(200), averageOf(listOf(Money(100), Money(300))))
    }

    @Test
    fun averageOfRoundsHalfUpToTheCent() {
        assertEquals(Money(2), averageOf(listOf(Money(1), Money(2))))
        assertEquals(Money(33), averageOf(listOf(Money(33), Money(33), Money(34))))
    }

    @Test
    fun averageOfIsNullForEmptyList() {
        assertNull(averageOf(emptyList()))
    }

    @Test
    fun `the text of an amount in an input is one the input accepts`() {
        val amounts = listOf(Money(0), Money(5), Money(8_050), Money(123_400))

        assertEquals(listOf("0", "0.05", "80.50", "1234"), amounts.map { it.toInputText() })
        assertEquals(amounts, amounts.map { Money.parseOrNull(it.toInputText()) })
    }
}
