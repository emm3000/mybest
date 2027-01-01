package com.emm.mybest.data.outing.reminder

import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.models.Limits
import com.emm.mybest.domain.outing.LiveOuting
import com.emm.mybest.domain.outing.OutingExpense
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.time.Instant

private val LIMITS = Limits(Money(100_00), drinks = 3, returnTime = LocalTime(2, 0))
private val FRIDAY_AT_21_00 = Instant.parse("2026-11-07T02:00:00Z")

class ReturnReminderContentTest {

    private fun contentAfterSpending(cents: Long, returnTime: LocalTime = LIMITS.returnTime) = LiveOuting(
        id = 7,
        appDay = LocalDate(2026, 11, 6),
        limits = LIMITS.copy(returnTime = returnTime),
        expenses = listOf(OutingExpense(Money(cents), isDrink = false, loggedAt = FRIDAY_AT_21_00)),
    ).toReturnReminderContent()

    @Test
    fun `it says the return time and the money left`() {
        val content = contentAfterSpending(37_50)

        assertEquals("2:00" to "S/ 62.50", content.run { returnTimeLabel to moneyLeftLabel })
    }

    @Test
    fun `only a return in the hour of one takes the singular article`() {
        val returnTimes = listOf(LocalTime(1, 0), LocalTime(1, 30), LocalTime(0, 30), LocalTime(2, 0), LocalTime(23, 0))

        val singular = returnTimes.filter { contentAfterSpending(0, it).isReturnInTheHourOfOne }

        assertEquals(listOf(LocalTime(1, 0), LocalTime(1, 30)), singular)
    }

    @Test
    fun `with nothing left or over the limit it does not speak of money`() {
        assertNull(contentAfterSpending(100_00).moneyLeftLabel)
        assertNull(contentAfterSpending(115_00).moneyLeftLabel)
    }
}
