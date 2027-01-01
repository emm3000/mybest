package com.emm.mybest.data.outing.notification

import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.models.Limits
import com.emm.mybest.domain.outing.LiveOuting
import com.emm.mybest.domain.outing.OutingExpense
import com.emm.mybest.testing.FixedClock
import com.emm.mybest.testing.MutableClock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

private val FRIDAY_AT_21_00 = Instant.parse("2026-11-07T02:00:00Z")
private val SATURDAY_AT_02_00 = Instant.parse("2026-11-07T07:00:00Z")
private val SATURDAY_AT_05_00 = Instant.parse("2026-11-07T10:00:00Z")
private val LIMITS = Limits(Money(100_00), drinks = 3, returnTime = LocalTime(2, 0))
private val LIVE_OUTING = LiveOuting(id = 7, LocalDate(2026, 11, 6), LIMITS, expenses = emptyList())
private val DRINK = OutingExpense(Money(25_00), isDrink = true, loggedAt = FRIDAY_AT_21_00)
private val TAXI = OutingExpense(Money(12_50), isDrink = false, loggedAt = FRIDAY_AT_21_00)

class LiveNotificationContentTest {

    private fun contentOf(vararg logged: OutingExpense, now: Instant = FRIDAY_AT_21_00) =
        LIVE_OUTING.copy(expenses = logged.toList())
            .toNotificationContent(AppDayClock(FixedClock(now), TimeZone.of("America/Lima")))

    @Test
    fun `within the limit it shows the money left and how much of the limit is spent`() {
        val content = contentOf(DRINK, TAXI)

        assertEquals(false to "S/ 62.50", content.run { isOverMoney to moneyLeftOrOverLabel })
        assertEquals("S/ 62.50", content.moneyLeftLabel)
        assertEquals(37_50 to 100_00, content.run { spentCents to limitCents })
    }

    @Test
    fun `exactly at the limit nothing is left, and it is not over`() {
        val content = contentOf(DRINK, DRINK, DRINK, DRINK)

        assertEquals(false to "S/ 0", content.run { isOverMoney to moneyLeftOrOverLabel })
    }

    @Test
    fun `past the limit it shows the amount over, and the spend stops at the limit`() {
        val content = contentOf(TAXI.copy(amount = Money(115_00)))

        assertEquals(true to "S/ 15", content.run { isOverMoney to moneyLeftOrOverLabel })
        assertEquals("-S/ 15", content.moneyLeftLabel)
        assertEquals(100_00 to 100_00, content.run { spentCents to limitCents })
    }

    @Test
    fun `it counts the drinks left and never goes below none`() {
        assertEquals(3, contentOf(TAXI).drinksLeft)
        assertEquals(2, contentOf(DRINK, TAXI).drinksLeft)
        assertEquals(0, contentOf(DRINK, DRINK, DRINK, DRINK).drinksLeft)
    }

    @Test
    fun `it has no drink price before the first drink, and then the price of the last one`() {
        assertNull(contentOf(TAXI).drinkPriceLabel)
        assertEquals("S/ 30", contentOf(DRINK, DRINK.copy(amount = Money(30_00)), TAXI).drinkPriceLabel)
    }

    @Test
    fun `it counts down to the return time of its own night`() {
        val content = contentOf()

        assertEquals("2:00" to SATURDAY_AT_02_00, content.run { returnTimeLabel to returnAt })
    }

    @Test
    fun `it stays until 05_00, and one posted at the last instant still goes away`() {
        assertEquals(8.hours, contentOf().timeUntilRemoval)
        assertEquals(1.milliseconds, contentOf(now = SATURDAY_AT_05_00).timeUntilRemoval)
    }

    @Test
    fun `when the clock or the time zone moves back it stays until the new 05_00`() {
        val clock = MutableClock(FRIDAY_AT_21_00)
        var timeZone = TimeZone.of("America/Lima")
        val appDayClock = AppDayClock(clock) { timeZone }
        val timeUntilRemoval = { LIVE_OUTING.toNotificationContent(appDayClock).timeUntilRemoval }
        assertEquals(8.hours, timeUntilRemoval())

        clock.instant -= 1.hours
        assertEquals(9.hours, timeUntilRemoval())

        timeZone = TimeZone.of("America/Denver")
        assertEquals(11.hours, timeUntilRemoval())
    }
}
