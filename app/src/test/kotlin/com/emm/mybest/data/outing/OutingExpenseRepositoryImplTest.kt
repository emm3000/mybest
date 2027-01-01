package com.emm.mybest.data.outing

import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.outing.OutingExpense
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Instant

private val DRINK = OutingExpense(
    amount = Money(25_00),
    isDrink = true,
    loggedAt = Instant.fromEpochMilliseconds(1_794_022_200_000),
)
private val DRINK_ROW = OutingExpenseEntity(
    outingId = 7,
    loggedAtEpochMs = 1_794_022_200_000,
    amountCents = 2_500,
    isDrink = true,
)

class OutingExpenseRepositoryImplTest {

    private val dao = mockk<OutingExpenseDao>(relaxUnitFun = true)
    private val repository = OutingExpenseRepositoryImpl(dao)

    @Test
    fun `add stores the amount in cents and the instant in epoch milliseconds under the outing`() = runTest {
        repository.add(outingId = 7, DRINK)

        coVerify { dao.insert(DRINK_ROW) }
    }

    @Test
    fun `observeInLoggedOrder maps the rows in the order the dao returns them`() = runTest {
        val taxiRow = DRINK_ROW.copy(id = 1, amountCents = 1_250, isDrink = false)
        every { dao.observeInInsertionOrder(7) } returns flowOf(listOf(taxiRow, DRINK_ROW.copy(id = 2)))

        val expenses = repository.observeInLoggedOrder(7).first()

        assertEquals(listOf(DRINK.copy(amount = Money(12_50), isDrink = false), DRINK), expenses)
    }
}
