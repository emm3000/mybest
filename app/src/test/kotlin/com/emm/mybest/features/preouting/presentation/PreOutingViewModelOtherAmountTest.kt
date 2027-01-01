package com.emm.mybest.features.preouting.presentation

import app.cash.turbine.test
import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.outing.OutingExpense
import com.emm.mybest.features.preouting.presentation.live.AskedAmount
import com.emm.mybest.features.preouting.presentation.live.LiveOutingPrompt
import com.emm.mybest.testing.FakeOutingExpenseRepository
import com.emm.mybest.testing.FakeOutingRepository
import com.emm.mybest.testing.FixedClock
import com.emm.mybest.testing.MainDispatcherRule
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.testTimeSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private const val OUTING_ID = 1L
private val DRINK_AT_25 = Money(25_00) to true
private val PANELS = listOf(
    PreOutingIntent.OnDrinkLongClick to AskedAmount.DRINK_PRICE,
    PreOutingIntent.OnOtherExpenseClick to AskedAmount.OTHER_EXPENSE,
)
private val ACCEPTED_INPUTS = mapOf(
    "12" to Money(12_00),
    "12.5" to Money(12_50),
    "12.50" to Money(12_50),
    "12,50" to Money(12_50),
    "99999.99" to Money(99_999_99),
    "99999,99" to Money(99_999_99),
)
private val REFUSED_INPUTS = listOf("", "0", "0.00", "12.345", "99,999.99", "99999.999")
private val INPUTS_ABOVE_THE_MAXIMUM = listOf("100000", "100000.00", "90000000000000000")

class PreOutingViewModelOtherAmountTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val outings = FakeOutingRepository()
    private val stored = FakeOutingExpenseRepository()
    private val expenses = SlowOutingExpenseRepository(stored)

    private val logged: List<Pair<Money, Boolean>>
        get() = stored.stored[OUTING_ID].orEmpty().map { it.amount to it.isDrink }

    private suspend fun TestScope.openLiveOuting(): PreOutingViewModel {
        outings.recordPlanned(FRIDAY, FIRST_TIME_LIMITS)
        stored.add(OUTING_ID, OutingExpense(Money(25_00), isDrink = true, loggedAt = eveningOf(FRIDAY)))
        val clock = AppDayClock(FixedClock(eveningOf(FRIDAY)), LIMA)
        return open(preOutingViewModel(outings, expenses = expenses, clock = clock, timeSource = testTimeSource))
    }

    private fun TestScope.openField(viewModel: PreOutingViewModel, opener: PreOutingIntent) {
        send(viewModel, opener)
        advanceTimeBy(1.seconds)
        send(viewModel, PreOutingIntent.OnOtherAmountClick)
    }

    private fun TestScope.type(viewModel: PreOutingViewModel, input: String): Money? {
        send(viewModel, PreOutingIntent.OnOtherAmountChange(input))
        return liveOuting(viewModel).otherAmount?.amount
    }

    private fun logButtonClick(viewModel: PreOutingViewModel): PreOutingIntent.OnAmountClick {
        val amount = liveOutingNow(viewModel).otherAmount?.amount
        assertNotNull("the button to log is off", amount)
        return PreOutingIntent.OnAmountClick(requireNotNull(amount))
    }

    private fun TestScope.closeAndWait(viewModel: PreOutingViewModel, close: PreOutingIntent) {
        advanceTimeBy(1.seconds)
        send(viewModel, close)
        advanceTimeBy(1.seconds)
    }

    @Test
    fun `both panels offer another amount, which opens an empty field in the same panel`() = runTest {
        val viewModel = openLiveOuting()

        PANELS.forEach { (opener, asked) ->
            send(viewModel, opener)
            assertNull(liveOuting(viewModel).otherAmount)
            advanceTimeBy(1.seconds)
            send(viewModel, PreOutingIntent.OnOtherAmountClick)

            assertEquals(LiveOutingPrompt.OtherAmount(asked, input = ""), liveOuting(viewModel).otherAmount)
            assertEquals(asked, liveOuting(viewModel).askedAmount)
            closeAndWait(viewModel, PreOutingIntent.OnAmountDismiss)
        }
    }

    @Test
    fun `another amount tapped right after the panel opens is ignored`() = runTest {
        val viewModel = openLiveOuting()

        viewModel.onIntent(PreOutingIntent.OnOtherExpenseClick)
        advanceTimeBy(500.milliseconds)
        viewModel.onIntent(PreOutingIntent.OnOtherAmountClick)

        assertEquals(AskedAmount.OTHER_EXPENSE to null, liveOuting(viewModel).run { askedAmount to otherAmount })
    }

    @Test
    fun `soles with up to two decimals, with a dot or a comma, can be logged`() = runTest {
        val viewModel = openLiveOuting()

        PANELS.forEach { (opener, _) ->
            openField(viewModel, opener)

            ACCEPTED_INPUTS.forEach { (input, amount) -> assertEquals(input, amount, type(viewModel, input)) }
            closeAndWait(viewModel, PreOutingIntent.OnAmountDismiss)
        }
    }

    @Test
    fun `empty, zero and what money refuses cannot be logged`() = runTest {
        val viewModel = openLiveOuting()

        PANELS.forEach { (opener, _) ->
            openField(viewModel, opener)

            REFUSED_INPUTS.forEach { input -> assertNull(input, type(viewModel, input)) }
            closeAndWait(viewModel, PreOutingIntent.OnAmountDismiss)
        }
    }

    @Test
    fun `an amount above the maximum cannot be logged`() = runTest {
        val viewModel = openLiveOuting()

        PANELS.forEach { (opener, _) ->
            openField(viewModel, opener)

            INPUTS_ABOVE_THE_MAXIMUM.forEach { input -> assertNull(input, type(viewModel, input)) }
            closeAndWait(viewModel, PreOutingIntent.OnAmountDismiss)
        }
    }

    @Test
    fun `an amount typed for a drink logs that drink and prices the next one`() = runTest {
        val viewModel = openLiveOuting()
        openField(viewModel, PreOutingIntent.OnDrinkLongClick)
        type(viewModel, "17.50")

        send(viewModel, logButtonClick(viewModel))

        assertNull(liveOuting(viewModel).askedAmount)
        assertEquals("S/ 17.50", liveOuting(viewModel).drinkPriceLabel)
        advanceTimeBy(1.seconds)
        send(viewModel, PreOutingIntent.OnDrinkClick)
        assertEquals(listOf(DRINK_AT_25, Money(17_50) to true, Money(17_50) to true), logged)
    }

    @Test
    fun `an amount typed for an expense never changes the price of the drink`() = runTest {
        val viewModel = openLiveOuting()
        openField(viewModel, PreOutingIntent.OnOtherExpenseClick)
        type(viewModel, "8,20")

        send(viewModel, logButtonClick(viewModel))

        assertNull(liveOuting(viewModel).askedAmount)
        assertEquals("S/ 25", liveOuting(viewModel).drinkPriceLabel)
        assertEquals(listOf(DRINK_AT_25, Money(8_20) to false), logged)
    }

    @Test
    fun `a close tapped right after the keyboard's Done is ignored and keeps what was typed`() = runTest {
        val viewModel = openLiveOuting()
        openField(viewModel, PreOutingIntent.OnOtherExpenseClick)
        type(viewModel, "8.20")
        advanceTimeBy(1.seconds)

        viewModel.onIntent(PreOutingIntent.OnOtherAmountKeyboardDone)
        advanceTimeBy(599.milliseconds)
        viewModel.onIntent(PreOutingIntent.OnAmountCloseClick)

        assertEquals("8.20", liveOuting(viewModel).otherAmount?.input)
        advanceTimeBy(1.milliseconds)
        send(viewModel, PreOutingIntent.OnAmountCloseClick)
        assertNull(liveOuting(viewModel).askedAmount)
        assertEquals(listOf(DRINK_AT_25), logged)
    }

    @Test
    fun `an amount tapped right after the keyboard's Done logs nothing and keeps what was typed`() = runTest {
        val viewModel = openLiveOuting()
        openField(viewModel, PreOutingIntent.OnOtherExpenseClick)
        type(viewModel, "8.20")
        val typed = logButtonClick(viewModel)
        advanceTimeBy(1.seconds)

        viewModel.onIntent(PreOutingIntent.OnOtherAmountKeyboardDone)
        advanceTimeBy(599.milliseconds)
        viewModel.onIntent(typed)
        viewModel.onIntent(PreOutingIntent.OnAmountClick(Money(10_00)))

        assertEquals("8.20", liveOuting(viewModel).otherAmount?.input)
        assertEquals(listOf(DRINK_AT_25), logged)
    }

    @Test
    fun `an amount tapped once a slow double tap after Done is over is logged at the first tap`() = runTest {
        val viewModel = openLiveOuting()
        openField(viewModel, PreOutingIntent.OnOtherExpenseClick)
        type(viewModel, "8.20")
        advanceTimeBy(1.seconds)

        viewModel.onIntent(PreOutingIntent.OnOtherAmountKeyboardDone)
        advanceTimeBy(600.milliseconds)
        send(viewModel, logButtonClick(viewModel))

        assertNull(liveOuting(viewModel).askedAmount)
        assertEquals(listOf(DRINK_AT_25, Money(8_20) to false), logged)
    }

    @Test
    fun `closing the panel or pressing Back logs nothing, and it opens again on its presets`() = runTest {
        val viewModel = openLiveOuting()
        val closers = listOf(PreOutingIntent.OnAmountCloseClick, PreOutingIntent.OnAmountDismiss)

        PANELS.forEach { (opener, asked) ->
            closers.forEach { close ->
                openField(viewModel, opener)
                type(viewModel, "17.50")
                closeAndWait(viewModel, close)
                type(viewModel, "17.5")
                assertNull(liveOuting(viewModel).askedAmount)

                send(viewModel, opener)

                assertEquals(asked to null, liveOuting(viewModel).run { askedAmount to otherAmount })
                advanceTimeBy(1.seconds)
                send(viewModel, PreOutingIntent.OnOtherAmountClick)
                assertEquals("", liveOuting(viewModel).otherAmount?.input)
                closeAndWait(viewModel, close)
            }
        }
        assertEquals(listOf(DRINK_AT_25), logged)
    }

    @Test
    fun `two quick taps on the button log one amount`() = runTest {
        val viewModel = openLiveOuting()

        PANELS.forEach { (opener, _) ->
            openField(viewModel, opener)
            type(viewModel, "17.50")
            val click = logButtonClick(viewModel)

            viewModel.onIntent(click)
            viewModel.onIntent(click)
            advanceUntilIdle()
            advanceTimeBy(1.seconds)
        }

        assertEquals(listOf(DRINK_AT_25, Money(17_50) to true, Money(17_50) to false), logged)
    }

    @Test
    fun `a typed amount that cannot be saved is reported and stays in the field`() = runTest {
        val viewModel = openLiveOuting()
        openField(viewModel, PreOutingIntent.OnOtherExpenseClick)
        type(viewModel, "8.20")
        expenses.failure = IllegalStateException("disk full")

        viewModel.effect.test {
            viewModel.onIntent(logButtonClick(viewModel))
            assertEquals(PreOutingEffect.ActionFailed, awaitItem())
        }

        assertEquals(
            LiveOutingPrompt.OtherAmount(AskedAmount.OTHER_EXPENSE, input = "8.20"),
            liveOuting(viewModel).otherAmount,
        )
        expenses.failure = null
        advanceTimeBy(1.seconds)
        send(viewModel, logButtonClick(viewModel))
        assertNull(liveOuting(viewModel).askedAmount)
        assertEquals(listOf(DRINK_AT_25, Money(8_20) to false), logged)
    }
}
