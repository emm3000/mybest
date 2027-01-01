package com.emm.mybest.domain.usecase.outing

import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.outing.OutingExpense
import com.emm.mybest.domain.outing.OutingExpenseRepository
import com.emm.mybest.testing.FixedClock
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private val PRICIER_DRINK = DRINK.copy(amount = Money(30_00))

class LogDrinkFromNotificationUseCaseTest {

    private val fixture = LiveNotificationFixture(logged = listOf(DRINK, PRICIER_DRINK, TAXI))
    private val notifier = fixture.notifier
    private val disk = FillableDisk(fixture.expenses)

    private fun storedDrinks(): List<Money> =
        fixture.expenses.stored.getValue(LIVE.id).filter { it.isDrink }.map { it.amount }

    @Test
    fun `it stores a drink at the last price and shows it before it returns`() = runTest {
        fixture.startProcess().logDrink()

        assertEquals(listOf(Money(25_00), Money(30_00), Money(30_00)), storedDrinks())
        assertEquals(Money(2_50), notifier.shown?.moneyLeft)
    }

    @Test
    fun `two quick taps log two drinks, and it ends showing both`() = runTest {
        val process = fixture.startProcess()

        listOf(async { process.logDrink() }, async { process.logDrink() }).awaitAll()

        assertEquals(4, storedDrinks().size)
        assertEquals(Money(-27_50), notifier.shown?.moneyLeft)
    }

    @Test
    fun `an update that takes long never covers the drink logged after it`() = runTest {
        val process = fixture.startProcess()
        val hold = CompletableDeferred<Unit>()
        fixture.dismissals.hold = hold

        val slowTap = async { process.logDrink() }
        runCurrent()
        val nextTap = async { process.logDrink() }
        runCurrent()
        hold.complete(Unit)
        awaitAll(slowTap, nextTap)

        assertEquals(Money(-27_50), notifier.shown?.moneyLeft)
    }

    @Test
    fun `a tap after 05_00 stores nothing and removes it`() = runTest {
        fixture.startProcess(FixedClock(SATURDAY_AT_05_00)).logDrink()

        assertEquals(2, storedDrinks().size)
        assertEquals(listOf(null), notifier.history)
    }

    @Test
    fun `a tap after the only drink was undone stores nothing and shows that there is no price`() = runTest {
        val undone = LiveNotificationFixture(logged = listOf(TAXI))

        undone.startProcess().logDrink()

        assertEquals(listOf(TAXI), undone.expenses.stored.getValue(LIVE.id))
        assertEquals(listOf(null), undone.notifier.history.map { it?.drinkPrice })
    }

    @Test
    fun `a last drink above the maximum gives no price, so a tap stores nothing and the price is asked`() = runTest {
        val overMaximum = DRINK.copy(amount = Money(100_000_00))
        val stored = LiveNotificationFixture(logged = listOf(overMaximum))

        stored.startProcess().logDrink()

        assertEquals(listOf(overMaximum), stored.expenses.stored.getValue(LIVE.id))
        assertEquals(listOf(null), stored.notifier.history.map { it?.drinkPrice })
    }

    @Test
    fun `a drink that cannot be written is not counted, and the notification says it failed`() = runTest {
        runCatching { fixture.startProcess(writes = disk).logDrink() }

        assertEquals(2, storedDrinks().size)
        assertEquals(Money(32_50) to true, notifier.run { shown?.moneyLeft to saysDrinkFailed })
    }

    @Test
    fun `a drink that cannot be written keeps the cause of the failure`() = runTest {
        val attempt = runCatching { fixture.startProcess(writes = disk).logDrink() }

        assertEquals("disk full", attempt.exceptionOrNull()?.message)
    }

    @Test
    fun `when the failure cannot be shown either, the first cause is kept with the second`() = runTest {
        val unreadable = IllegalStateException("dismissals unreadable")
        fixture.dismissals.hold = CompletableDeferred<Unit>().apply { completeExceptionally(unreadable) }

        val failure = runCatching { fixture.startProcess(writes = disk).logDrink() }.exceptionOrNull()

        assertEquals("disk full", failure?.message)
        assertEquals(listOf("dismissals unreadable"), failure?.suppressed?.map { it.message })
    }

    @Test
    fun `the failure stays when the process started by the tap updates the same outing`() = runTest {
        val process = fixture.startProcess(writes = disk)
        runCatching { process.logDrink() }

        process.syncIn(this)

        assertTrue(notifier.saysDrinkFailed)
    }

    @Test
    fun `the next drink that is written takes the failure away, also for good`() = runTest {
        val process = fixture.startProcess(writes = disk)
        runCatching { process.logDrink() }
        assertTrue(notifier.saysDrinkFailed)

        disk.isFull = false
        process.logDrink()
        assertFalse(notifier.saysDrinkFailed)

        fixture.expenses.deleteLastAdded(LIVE.id)
        process.syncIn(this)
        assertFalse(notifier.saysDrinkFailed)
    }

    @Test
    fun `a drink that fails does not bring back a dismissed notification`() = runTest {
        val process = fixture.startProcess(writes = disk)
        process.dismiss(FRIDAY)

        runCatching { process.logDrink() }

        assertEquals(listOf(null, null), notifier.history)
    }
}

private class FillableDisk(private val stored: OutingExpenseRepository) : OutingExpenseRepository by stored {

    var isFull = true

    override suspend fun add(outingId: Long, expense: OutingExpense) {
        check(!isFull) { "disk full" }
        stored.add(outingId, expense)
    }
}
