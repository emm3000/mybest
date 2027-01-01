package com.emm.mybest.features.preouting.presentation

import app.cash.turbine.test
import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.outing.OutingExpense
import com.emm.mybest.features.preouting.presentation.live.AskedAmount
import com.emm.mybest.features.preouting.presentation.live.LastExpense
import com.emm.mybest.testing.FakeOutingExpenseRepository
import com.emm.mybest.testing.FakeOutingRepository
import com.emm.mybest.testing.FixedClock
import com.emm.mybest.testing.MainDispatcherRule
import com.emm.mybest.ui.components.wristband.WristbandEnd
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.testTimeSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private const val OUTING_ID = 1L
private val DRINK_AT_25 = Money(25_00) to true
private val DRINK_AT_40 = Money(40_00) to true
private val EXPENSE_OF_10 = Money(10_00) to false
private val TAPS_BELOW_THE_PANEL = listOf(
    PreOutingIntent.OnUndoClick,
    PreOutingIntent.OnDrinkClick,
    PreOutingIntent.OnDrinkLongClick,
    PreOutingIntent.OnOtherExpenseClick,
)

private val PANELS = listOf(
    PreOutingIntent.OnDrinkLongClick to AskedAmount.DRINK_PRICE,
    PreOutingIntent.OnOtherExpenseClick to AskedAmount.OTHER_EXPENSE,
)

class PreOutingViewModelExpensesTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val outings = FakeOutingRepository()
    private val stored = FakeOutingExpenseRepository()
    private val expenses = SlowOutingExpenseRepository(stored)

    private val logged: List<Pair<Money, Boolean>>
        get() = stored.stored[OUTING_ID].orEmpty().map { it.amount to it.isDrink }

    private suspend fun TestScope.openLiveOuting(vararg alreadyLogged: Pair<Money, Boolean>): PreOutingViewModel {
        outings.recordPlanned(FRIDAY, FIRST_TIME_LIMITS)
        alreadyLogged.forEach { (amount, isDrink) ->
            stored.add(OUTING_ID, OutingExpense(amount, isDrink, loggedAt = eveningOf(FRIDAY)))
        }
        val clock = AppDayClock(FixedClock(eveningOf(FRIDAY)), LIMA)
        return open(preOutingViewModel(outings, expenses = expenses, clock = clock, timeSource = testTimeSource))
    }

    @Test
    fun `another expense lowers the money left and neither the drinks nor their price`() = runTest {
        val viewModel = openLiveOuting(DRINK_AT_25)

        send(viewModel, PreOutingIntent.OnOtherExpenseClick)
        assertEquals(AskedAmount.OTHER_EXPENSE, liveOuting(viewModel).askedAmount)
        advanceTimeBy(1.seconds)
        send(viewModel, PreOutingIntent.OnAmountClick(Money(10_00)))

        val outing = liveOuting(viewModel)
        assertNull(outing.askedAmount)
        assertEquals(listOf(DRINK_AT_25, EXPENSE_OF_10), logged)
        assertEquals(Money(85_00), outing.moneyLeftOrOver)
        assertEquals(2, outing.drinksLeft)
        assertEquals("S/ 25", outing.drinkPriceLabel)
    }

    @Test
    fun `a long click asks the price, and the chosen one logs that drink and the next ones`() = runTest {
        val viewModel = openLiveOuting(DRINK_AT_25)

        send(viewModel, PreOutingIntent.OnDrinkLongClick)
        assertEquals(AskedAmount.DRINK_PRICE, liveOuting(viewModel).askedAmount)
        assertEquals(listOf(DRINK_AT_25), logged)
        advanceTimeBy(1.seconds)
        send(viewModel, PreOutingIntent.OnAmountClick(Money(40_00)))
        assertEquals("S/ 40", liveOuting(viewModel).drinkPriceLabel)
        advanceTimeBy(1.seconds)
        send(viewModel, PreOutingIntent.OnDrinkClick)

        assertEquals(listOf(DRINK_AT_25, DRINK_AT_40, DRINK_AT_40), logged)
    }

    @Test
    fun `undo says what it removes, a drink or another expense`() = runTest {
        val viewModel = openLiveOuting(DRINK_AT_25, EXPENSE_OF_10)

        assertEquals(LastExpense("S/ 10", isDrink = false), liveOuting(viewModel).lastExpense)
        send(viewModel, PreOutingIntent.OnUndoClick)

        assertEquals(LastExpense("S/ 25", isDrink = true), liveOuting(viewModel).lastExpense)
        assertEquals(listOf(DRINK_AT_25), logged)
    }

    @Test
    fun `with only another expense logged the first drink still asks its price`() = runTest {
        val viewModel = openLiveOuting(EXPENSE_OF_10)

        send(viewModel, PreOutingIntent.OnDrinkClick)

        assertEquals(AskedAmount.DRINK_PRICE, liveOuting(viewModel).askedAmount)
        assertEquals(listOf(EXPENSE_OF_10), logged)
    }

    @Test
    fun `a drink and then another expense tapped quickly logs the drink and asks the expense`() = runTest {
        val viewModel = openLiveOuting(DRINK_AT_25)

        viewModel.onIntent(PreOutingIntent.OnDrinkClick)
        viewModel.onIntent(PreOutingIntent.OnOtherExpenseClick)
        advanceUntilIdle()

        assertEquals(AskedAmount.OTHER_EXPENSE, liveOuting(viewModel).askedAmount)
        assertEquals(listOf(DRINK_AT_25, DRINK_AT_25), logged)
    }

    @Test
    fun `another expense and then a drink tapped quickly only asks the expense`() = runTest {
        val viewModel = openLiveOuting(DRINK_AT_25)

        viewModel.onIntent(PreOutingIntent.OnOtherExpenseClick)
        viewModel.onIntent(PreOutingIntent.OnDrinkClick)
        advanceUntilIdle()

        assertEquals(AskedAmount.OTHER_EXPENSE, liveOuting(viewModel).askedAmount)
        assertEquals(listOf(DRINK_AT_25), logged)
    }

    @Test
    fun `a slow double tap on an amount neither undoes the new drink nor opens a panel`() = runTest {
        val viewModel = openLiveOuting(DRINK_AT_25)
        send(viewModel, PreOutingIntent.OnDrinkLongClick)
        advanceTimeBy(1.seconds)
        viewModel.onIntent(PreOutingIntent.OnAmountClick(Money(40_00)))
        advanceTimeBy(500.milliseconds)

        TAPS_BELOW_THE_PANEL.forEach(viewModel::onIntent)
        advanceUntilIdle()

        assertNull(liveOuting(viewModel).askedAmount)
        assertEquals(listOf(DRINK_AT_25, DRINK_AT_40), logged)
    }

    @Test
    fun `a slow double tap on close neither logs nor undoes nor opens a panel`() = runTest {
        val viewModel = openLiveOuting(DRINK_AT_25)
        send(viewModel, PreOutingIntent.OnOtherExpenseClick)
        advanceTimeBy(1.seconds)
        viewModel.onIntent(PreOutingIntent.OnAmountCloseClick)
        advanceTimeBy(500.milliseconds)

        TAPS_BELOW_THE_PANEL.forEach(viewModel::onIntent)
        advanceUntilIdle()

        assertNull(liveOuting(viewModel).askedAmount)
        assertEquals(listOf(DRINK_AT_25), logged)
    }

    @Test
    fun `a moment after the panel closes the buttons answer again`() = runTest {
        val viewModel = openLiveOuting(DRINK_AT_25)
        send(viewModel, PreOutingIntent.OnOtherExpenseClick)
        viewModel.onIntent(PreOutingIntent.OnAmountDismiss)
        advanceTimeBy(1.seconds)

        send(viewModel, PreOutingIntent.OnUndoClick)

        assertEquals(emptyList<Pair<Money, Boolean>>(), logged)
    }

    @Test
    fun `a close tapped right after the panel opens is ignored`() = runTest {
        val viewModel = openLiveOuting(DRINK_AT_25)

        viewModel.onIntent(PreOutingIntent.OnOtherExpenseClick)
        advanceTimeBy(500.milliseconds)
        viewModel.onIntent(PreOutingIntent.OnAmountCloseClick)

        assertEquals(AskedAmount.OTHER_EXPENSE, liveOuting(viewModel).askedAmount)
    }

    @Test
    fun `a moment after the panel opens close shuts it`() = runTest {
        val viewModel = openLiveOuting(DRINK_AT_25)

        send(viewModel, PreOutingIntent.OnOtherExpenseClick)
        advanceTimeBy(1.seconds)
        send(viewModel, PreOutingIntent.OnAmountCloseClick)

        assertNull(liveOuting(viewModel).askedAmount)
        assertEquals(listOf(DRINK_AT_25), logged)
    }

    @Test
    fun `a fixed amount tapped right before a slow double tap is over logs nothing and keeps the panel`() = runTest {
        val viewModel = openLiveOuting(DRINK_AT_25)

        PANELS.forEach { (opener, asked) ->
            viewModel.onIntent(opener)
            advanceTimeBy(599.milliseconds)
            viewModel.onIntent(PreOutingIntent.OnAmountClick(Money(40_00)))

            assertEquals(asked, liveOuting(viewModel).askedAmount)
            send(viewModel, PreOutingIntent.OnAmountDismiss)
            advanceTimeBy(1.seconds)
        }
        assertEquals(listOf(DRINK_AT_25), logged)
    }

    @Test
    fun `a fixed amount tapped right after a slow double tap is over is logged at the first tap`() = runTest {
        val viewModel = openLiveOuting(DRINK_AT_25)

        PANELS.forEach { (opener, _) ->
            viewModel.onIntent(opener)
            advanceTimeBy(600.milliseconds)
            send(viewModel, PreOutingIntent.OnAmountClick(Money(10_00)))

            assertNull(liveOuting(viewModel).askedAmount)
            advanceTimeBy(1.seconds)
        }
        assertEquals(listOf(DRINK_AT_25, Money(10_00) to true, EXPENSE_OF_10), logged)
    }

    @Test
    fun `an undo that fails keeps the expense and says so`() = runTest {
        val viewModel = openLiveOuting(DRINK_AT_25)
        expenses.failure = IllegalStateException("disk full")

        viewModel.effect.test {
            viewModel.onIntent(PreOutingIntent.OnUndoClick)
            assertEquals(PreOutingEffect.ActionFailed, awaitItem())
        }

        assertEquals(listOf(DRINK_AT_25), logged)
        assertEquals(LastExpense("S/ 25", isDrink = true), liveOuting(viewModel).lastExpense)
    }

    @Test
    fun `Back right after the panel opens shuts it`() = runTest {
        val viewModel = openLiveOuting(DRINK_AT_25)

        send(viewModel, PreOutingIntent.OnOtherExpenseClick)
        send(viewModel, PreOutingIntent.OnAmountDismiss)

        assertNull(liveOuting(viewModel).askedAmount)
    }

    @Test
    fun `the wristband ends torn with a drink logged, and clean once the only drink is undone`() = runTest {
        val viewModel = openLiveOuting(EXPENSE_OF_10, DRINK_AT_25)

        assertEquals(WristbandEnd.TORN, liveOuting(viewModel).wristbandEnd)
        send(viewModel, PreOutingIntent.OnUndoClick)

        assertEquals(WristbandEnd.CLEAN, liveOuting(viewModel).wristbandEnd)
    }
}
