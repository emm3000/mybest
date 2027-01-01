package com.emm.mybest.domain.usecase.outing

import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.models.Outing
import com.emm.mybest.domain.outing.OutingExpense
import com.emm.mybest.testing.FakeOutingExpenseRepository
import com.emm.mybest.testing.FakeOutingRepository
import com.emm.mybest.testing.FakeOutingTransaction
import com.emm.mybest.testing.FixedClock
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Instant

class LogOutingExpenseUseCaseTest {

    private val expenses = FakeOutingExpenseRepository()

    private fun useCase(outing: Outing?, now: Instant = SATURDAY_AT_02_00) = LogOutingExpenseUseCase(
        FakeOutingRepository(initialOutings = listOfNotNull(outing)),
        expenses,
        FakeOutingTransaction(),
        AppDayClock(FixedClock(now), LIMA),
    )

    @Test
    fun `stores the amount, the drink mark and the instant of the clock in the live outing`() = runTest {
        val logExpense = useCase(LIVE)

        val results = listOf(logExpense(Money(25_00), isDrink = true), logExpense(Money(12_50), isDrink = false))

        assertEquals(List(2) { LogOutingExpenseResult.Logged }, results)
        assertEquals(
            mapOf(
                7L to listOf(
                    OutingExpense(Money(25_00), isDrink = true, loggedAt = SATURDAY_AT_02_00),
                    OutingExpense(Money(12_50), isDrink = false, loggedAt = SATURDAY_AT_02_00),
                ),
            ),
            expenses.stored,
        )
    }

    @Test
    fun `refuses a zero or negative amount and stores nothing`() = runTest {
        val logExpense = useCase(LIVE)

        val results = listOf(Money.ZERO, Money(-1)).map { logExpense(it, isDrink = true) }

        assertEquals(List(2) { LogOutingExpenseResult.NonPositiveAmount }, results)
        assertEquals(emptyMap<Long, List<OutingExpense>>(), expenses.stored)
    }

    @Test
    fun `logs up to 99999 soles and 99 cents, and refuses more for a drink and for an expense`() = runTest {
        val logExpense = useCase(LIVE)

        val largest = logExpense(Money(99_999_99), isDrink = true)
        val refused = listOf(true, false).map { logExpense(Money(100_000_00), isDrink = it) }

        assertEquals(LogOutingExpenseResult.Logged, largest)
        assertEquals(List(2) { LogOutingExpenseResult.AmountAboveMaximum }, refused)
        assertEquals(listOf(Money(99_999_99)), expenses.stored.getValue(LIVE.id).map { it.amount })
    }

    @Test
    fun `refuses an expense when there is no outing today`() = runTest {
        assertRefused(useCase(outing = null))
    }

    @Test
    fun `refuses an expense in an unplanned outing`() = runTest {
        assertRefused(useCase(UNPLANNED))
    }

    @Test
    fun `refuses an expense in an outing already checked in`() = runTest {
        assertRefused(useCase(CHECKED_IN))
    }

    @Test
    fun `refuses an expense in yesterday's outing from 05_00 on`() = runTest {
        assertRefused(useCase(LIVE, now = SATURDAY_AT_05_00))
    }

    private suspend fun assertRefused(logExpense: LogOutingExpenseUseCase) {
        val result = logExpense(Money(25_00), isDrink = true)

        assertEquals(LogOutingExpenseResult.NoLiveOuting, result)
        assertEquals(emptyMap<Long, List<OutingExpense>>(), expenses.stored)
    }
}
