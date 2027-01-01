package com.emm.mybest.features.preouting.presentation

import app.cash.turbine.test
import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.outing.OutingExpense
import com.emm.mybest.features.preouting.presentation.live.AskedAmount
import com.emm.mybest.features.preouting.presentation.live.ReturnAdvice
import com.emm.mybest.testing.FakeOutingExpenseRepository
import com.emm.mybest.testing.FakeOutingRepository
import com.emm.mybest.testing.MainDispatcherRule
import com.emm.mybest.testing.MutableClock
import com.emm.mybest.ui.components.wristband.WristbandEnd
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.testTimeSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds

private const val OUTING_ID = 1L

class PreOutingViewModelDrinksTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val outings = FakeOutingRepository()
    private val stored = FakeOutingExpenseRepository()
    private val expenses = SlowOutingExpenseRepository(stored)
    private val systemClock = MutableClock(eveningOf(FRIDAY))
    private val clock = AppDayClock(systemClock, LIMA)

    private val loggedPrices: List<Money> get() = stored.stored[OUTING_ID].orEmpty().map { it.amount }

    private suspend fun TestScope.openLiveOuting(vararg soles: Long): PreOutingViewModel {
        outings.recordPlanned(FRIDAY, FIRST_TIME_LIMITS)
        soles.forEach { stored.add(OUTING_ID, OutingExpense(Money(it * 100), isDrink = true, systemClock.now())) }
        return open(preOutingViewModel(outings, expenses = expenses, clock = clock, timeSource = testTimeSource))
    }

    private fun PreOutingViewModel.tap(vararg intents: PreOutingIntent) = intents.forEach(::onIntent)

    @Test
    fun `the first drink asks its price and logs nothing yet`() = runTest {
        val viewModel = openLiveOuting()

        viewModel.tap(PreOutingIntent.OnDrinkClick)

        assertEquals(AskedAmount.DRINK_PRICE, liveOuting(viewModel).askedAmount)
        assertEquals(emptyList<Money>(), loggedPrices)
    }

    @Test
    fun `choosing a price logs the drink and closes the panel`() = runTest {
        val viewModel = openLiveOuting()
        send(viewModel, PreOutingIntent.OnDrinkClick)
        advanceTimeBy(1.seconds)

        viewModel.tap(PreOutingIntent.OnAmountClick(Money(25_00)))

        assertNull(liveOuting(viewModel).askedAmount)
        assertEquals("S/ 25", liveOuting(viewModel).drinkPriceLabel)
        assertTrue(stored.stored.getValue(OUTING_ID).single().isDrink)
        assertEquals(listOf(Money(25_00)), loggedPrices)
    }

    @Test
    fun `the next drink logs at the price of the last one with one tap`() = runTest {
        val viewModel = openLiveOuting(25, 30)

        viewModel.tap(PreOutingIntent.OnDrinkClick)

        assertNull(liveOuting(viewModel).askedAmount)
        assertEquals(listOf(Money(25_00), Money(30_00), Money(30_00)), loggedPrices)
    }

    @Test
    fun `a last drink above the maximum asks the price again and leaves the wristband torn`() = runTest {
        val viewModel = openLiveOuting(100_000)

        viewModel.tap(PreOutingIntent.OnDrinkClick)

        val outing = liveOuting(viewModel)
        assertEquals(AskedAmount.DRINK_PRICE, outing.askedAmount)
        assertEquals(null to WristbandEnd.TORN, outing.drinkPriceLabel to outing.wristbandEnd)
        assertEquals(listOf(Money(100_000_00)), loggedPrices)
    }

    @Test
    fun `with the drinks used up and the last one above the maximum it still says none are left`() = runTest {
        val viewModel = openLiveOuting(25, 25, 100_000)

        assertEquals(0 to ReturnAdvice.NoDrinksLeft, liveOuting(viewModel).run { drinksLeft to advice })
    }

    @Test
    fun `two quick taps log two drinks`() = runTest {
        val viewModel = openLiveOuting(25)

        viewModel.tap(PreOutingIntent.OnDrinkClick, PreOutingIntent.OnDrinkClick)
        advanceUntilIdle()

        assertEquals(List(3) { Money(25_00) }, loggedPrices)
    }

    @Test
    fun `a second tap on a price before the panel closes logs one drink`() = runTest {
        val viewModel = openLiveOuting()
        send(viewModel, PreOutingIntent.OnDrinkClick)
        advanceTimeBy(1.seconds)

        viewModel.tap(
            PreOutingIntent.OnAmountClick(Money(25_00)),
            PreOutingIntent.OnAmountClick(Money(40_00)),
        )
        advanceUntilIdle()

        assertEquals(listOf(Money(25_00)), loggedPrices)
    }

    @Test
    fun `a drink tapped while the first price is being saved logs at that price`() = runTest {
        val viewModel = openLiveOuting()
        send(viewModel, PreOutingIntent.OnDrinkClick)
        advanceTimeBy(1.seconds)

        expenses.writeTime = 2.seconds
        viewModel.tap(PreOutingIntent.OnAmountClick(Money(25_00)))
        advanceTimeBy(1.seconds)
        viewModel.tap(PreOutingIntent.OnDrinkClick)

        assertNull(liveOuting(viewModel).askedAmount)
        assertEquals(listOf(Money(25_00), Money(25_00)), loggedPrices)
    }

    @Test
    fun `closing the panel logs nothing`() = runTest {
        val viewModel = openLiveOuting()
        send(viewModel, PreOutingIntent.OnDrinkClick)
        advanceTimeBy(1.seconds)

        viewModel.tap(PreOutingIntent.OnAmountDismiss, PreOutingIntent.OnAmountClick(Money(25_00)))

        assertNull(liveOuting(viewModel).askedAmount)
        assertEquals(emptyList<Money>(), loggedPrices)
    }

    @Test
    fun `undo removes the last drink logged`() = runTest {
        val viewModel = openLiveOuting(25, 30)

        viewModel.tap(PreOutingIntent.OnUndoClick)

        assertEquals("S/ 25", liveOuting(viewModel).drinkPriceLabel)
        assertEquals(listOf(Money(25_00)), loggedPrices)
    }

    @Test
    fun `undoing the only drink hides undo and asks the price again`() = runTest {
        val viewModel = openLiveOuting(25)

        viewModel.tap(PreOutingIntent.OnUndoClick, PreOutingIntent.OnDrinkClick)

        assertNull(liveOuting(viewModel).lastExpense)
        assertEquals(AskedAmount.DRINK_PRICE, liveOuting(viewModel).askedAmount)
    }

    @Test
    fun `undo tapped right after a drink removes that drink`() = runTest {
        val viewModel = openLiveOuting(25)

        viewModel.tap(PreOutingIntent.OnDrinkClick, PreOutingIntent.OnUndoClick)
        advanceUntilIdle()

        assertEquals(listOf(Money(25_00)), loggedPrices)
    }

    @Test
    fun `a drink that could not be saved is reported and can be logged again`() = runTest {
        val viewModel = openLiveOuting(25)
        expenses.failure = IllegalStateException("disk full")

        viewModel.effect.test {
            viewModel.tap(PreOutingIntent.OnDrinkClick)
            assertEquals(PreOutingEffect.ActionFailed, awaitItem())
        }
        expenses.failure = null
        send(viewModel, PreOutingIntent.OnDrinkClick)

        assertEquals(List(2) { Money(25_00) }, loggedPrices)
    }

    @Test
    fun `a drink tapped once the app day is over is reported and not logged`() = runTest {
        val viewModel = openLiveOuting(25)
        systemClock.instant = eveningOf(FRIDAY) + 8.hours

        viewModel.effect.test {
            viewModel.tap(PreOutingIntent.OnDrinkClick)
            assertEquals(PreOutingEffect.ActionFailed, awaitItem())
        }

        assertEquals(listOf(Money(25_00)), loggedPrices)
    }

    @Test
    fun `the panel left open neither reaches the next outing nor blocks its buttons`() = runTest {
        outings.recordPlanned(FRIDAY, FIRST_TIME_LIMITS)
        val viewModel = preOutingViewModel(outings, expenses = expenses, clock = clock)
        backgroundScope.launch { viewModel.state.collect {} }
        runCurrent()
        viewModel.tap(PreOutingIntent.OnDrinkClick)
        runCurrent()
        assertEquals(AskedAmount.DRINK_PRICE, liveOutingNow(viewModel).askedAmount)

        outings.recordPlanned(SATURDAY, FIRST_TIME_LIMITS)
        systemClock.instant = eveningOf(SATURDAY)
        clock.noticeReturn()
        runCurrent()

        assertEquals(2L to null, liveOutingNow(viewModel).run { outingNumber to askedAmount })
        viewModel.tap(PreOutingIntent.OnDrinkClick)
        runCurrent()
        assertEquals(AskedAmount.DRINK_PRICE, liveOutingNow(viewModel).askedAmount)
    }
}
