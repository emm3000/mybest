package com.emm.mybest.domain.usecase.outing

import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.domain.models.Outing
import com.emm.mybest.domain.outing.OutingExpense
import com.emm.mybest.testing.FakeOutingExpenseRepository
import com.emm.mybest.testing.FakeOutingRepository
import com.emm.mybest.testing.FixedClock
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.minus
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Instant

private val THURSDAY_OUTING = LIVE.copy(id = 6, appDay = FRIDAY.minus(1, DateTimeUnit.DAY))

class UndoLastOutingExpenseUseCaseTest {

    private suspend fun expensesAfterUndo(
        outings: List<Outing>,
        logged: Map<Long, List<OutingExpense>>,
        now: Instant = SATURDAY_AT_02_00,
    ): Map<Long, List<OutingExpense>> {
        val expenses = FakeOutingExpenseRepository(logged)
        val undoLast = UndoLastOutingExpenseUseCase(
            FakeOutingRepository(initialOutings = outings),
            expenses,
            AppDayClock(FixedClock(now), LIMA),
        )
        undoLast()
        return expenses.stored
    }

    @Test
    fun `removes only the last expense of the live outing, even if the clock moved back before it`() = runTest {
        val logged = mapOf(6L to listOf(DRINK), 7L to listOf(TAXI, DRINK))

        val left = expensesAfterUndo(listOf(THURSDAY_OUTING, LIVE), logged)

        assertEquals(mapOf(6L to listOf(DRINK), 7L to listOf(TAXI)), left)
    }

    @Test
    fun `changes nothing when the live outing has no expense`() = runTest {
        val logged = mapOf(6L to listOf(DRINK))

        assertEquals(logged, expensesAfterUndo(listOf(THURSDAY_OUTING, LIVE), logged))
    }

    @Test
    fun `changes nothing once the outing is checked in or its app day is over`() = runTest {
        val logged = mapOf(7L to listOf(TAXI, DRINK))

        assertEquals(logged, expensesAfterUndo(listOf(CHECKED_IN), logged))
        assertEquals(logged, expensesAfterUndo(listOf(LIVE), logged, now = SATURDAY_AT_05_00))
    }
}
