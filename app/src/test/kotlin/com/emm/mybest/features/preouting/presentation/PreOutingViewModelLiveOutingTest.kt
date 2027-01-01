package com.emm.mybest.features.preouting.presentation

import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.models.Limits
import com.emm.mybest.domain.outing.OutingExpense
import com.emm.mybest.features.preouting.presentation.live.LiveOutingState
import com.emm.mybest.features.preouting.presentation.live.ReturnAdvice
import com.emm.mybest.testing.FakeOutingExpenseRepository
import com.emm.mybest.testing.FakeOutingRepository
import com.emm.mybest.testing.FixedClock
import com.emm.mybest.testing.MainDispatcherRule
import com.emm.mybest.testing.MutableClock
import com.emm.mybest.testing.VirtualTimeClock
import com.emm.mybest.ui.components.wristband.WristbandEnd
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class PreOutingViewModelLiveOutingTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val outings = FakeOutingRepository()

    private fun drink(soles: Long) = OutingExpense(Money(soles * 100), isDrink = true, loggedAt = eveningOf(FRIDAY))

    private suspend fun TestScope.openWith(
        vararg drinks: OutingExpense,
        limits: Limits = FIRST_TIME_LIMITS,
        clock: Clock = FixedClock(eveningOf(FRIDAY)),
    ): LiveOutingState {
        val outingId = outings.recordPlanned(FRIDAY, limits)
        val expenses = FakeOutingExpenseRepository(mapOf(outingId to drinks.toList()))
        return liveOuting(open(preOutingViewModel(outings, expenses = expenses, clock = AppDayClock(clock, LIMA))))
    }

    @Test
    fun `a live outing with nothing logged shows its limits, its number and no undo`() = runTest {
        outings.recordPlanned(THURSDAY, LAST_LIMITS)

        val expected = LiveOutingState(
            outingNumber = 2,
            dayLabel = "Viernes 23 de octubre",
            isOverMoney = false,
            moneyLeftOrOver = Money(120_00),
            moneyLimitLabel = "S/ 120",
            drinkLimit = 3,
            drinksLeft = 3,
            wristbandEnd = WristbandEnd.CLEAN,
            returnTimeLabel = "2:00",
            advice = ReturnAdvice.TimeLeft("5\u00A0h"),
            drinkPriceLabel = null,
            lastExpense = null,
            askedAmount = null,
            otherAmount = null,
            isCutting = false,
        )
        assertEquals(expected, openWith())
    }

    @Test
    fun `each drink logged lowers the money and the drinks left`() = runTest {
        val outing = openWith(drink(25), drink(30))

        assertEquals(Money(65_00), outing.moneyLeftOrOver)
        assertEquals(1, outing.drinksLeft)
        assertEquals("S/ 30", outing.drinkPriceLabel)
    }

    @Test
    fun `money below zero shows the amount over`() = runTest {
        val outing = openWith(drink(100), drink(35))

        assertEquals(true to Money(15_00), outing.isOverMoney to outing.moneyLeftOrOver)
    }

    @Test
    fun `spending exactly the limit is not over`() = runTest {
        val outing = openWith(drink(120))

        assertEquals(false to Money.ZERO, outing.isOverMoney to outing.moneyLeftOrOver)
    }

    @Test
    fun `one drink more than the limit leaves no drinks, never fewer`() = runTest {
        val outing = openWith(drink(10), drink(10), drink(10), drink(10))

        assertEquals(0 to WristbandEnd.TORN, outing.drinksLeft to outing.wristbandEnd)
        assertEquals(ReturnAdvice.NoDrinksLeft, outing.advice)
    }

    @Test
    fun `the last drink of the limit has its own advice`() = runTest {
        assertEquals(ReturnAdvice.NoDrinksLeft, openWith(drink(10), drink(10), drink(10)).advice)
    }

    @Test
    fun `a limit of no drinks keeps the countdown until a drink is logged`() = runTest {
        val outing = openWith(limits = FIRST_TIME_LIMITS.copy(drinks = 0))

        assertEquals(ReturnAdvice.TimeLeft("5\u00A0h"), outing.advice)
    }

    @Test
    fun `from the return time on the advice is to return, even with no drinks left`() = runTest {
        val returnTime = FixedClock(eveningOf(FRIDAY) + 5.hours)

        assertEquals(ReturnAdvice.TimeToReturn, openWith(drink(10), drink(10), drink(10), clock = returnTime).advice)
    }

    @Test
    fun `the countdown goes down every minute`() = runTest {
        outings.recordPlanned(FRIDAY, FIRST_TIME_LIMITS)
        val clock = AppDayClock(VirtualTimeClock(eveningOf(FRIDAY) + 30.seconds, this), LIMA)
        val viewModel = preOutingViewModel(outings, clock = clock)
        backgroundScope.launch { viewModel.state.collect {} }
        runCurrent()
        val atFirst = liveOutingNow(viewModel).advice

        advanceTimeBy(1.minutes)

        assertEquals(ReturnAdvice.TimeLeft("5\u00A0h"), atFirst)
        assertEquals(ReturnAdvice.TimeLeft("4\u00A0h 59\u00A0min"), liveOutingNow(viewModel).advice)
    }

    @Test
    fun `returning to the app after the phone slept shows the time left now`() = runTest {
        outings.recordPlanned(FRIDAY, FIRST_TIME_LIMITS)
        val systemClock = MutableClock(eveningOf(FRIDAY))
        val clock = AppDayClock(systemClock, LIMA)
        val viewModel = preOutingViewModel(outings, clock = clock)
        backgroundScope.launch { viewModel.state.collect {} }
        runCurrent()

        systemClock.instant = eveningOf(FRIDAY) + 4.hours + 40.minutes
        clock.noticeReturn()
        runCurrent()

        assertEquals(ReturnAdvice.TimeLeft("20\u00A0min"), liveOutingNow(viewModel).advice)
    }

    @Test
    fun `at 05_00 the screen returns to the limits of the new day`() = runTest {
        outings.recordPlanned(FRIDAY, LAST_LIMITS.copy(returnTime = LocalTime(2, 0)))
        val clock = AppDayClock(VirtualTimeClock(eveningOf(FRIDAY), this), LIMA)
        val viewModel = preOutingViewModel(outings, clock = clock)
        backgroundScope.launch { viewModel.state.collect {} }
        runCurrent()
        advanceTimeBy(8.hours)
        val beforeFive = liveOutingNow(viewModel).advice

        advanceTimeBy(1.seconds)

        val decision = viewModel.state.value.decision as? PreOutingDecisionState.Undecided
        assertEquals(ReturnAdvice.TimeToReturn, beforeFive)
        assertEquals(SATURDAY to 2L, decision?.appDay to decision?.outingNumber)
    }
}
