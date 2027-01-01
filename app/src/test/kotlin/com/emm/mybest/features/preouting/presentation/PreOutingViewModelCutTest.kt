package com.emm.mybest.features.preouting.presentation

import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.models.CheckIn
import com.emm.mybest.domain.outing.OutingExpense
import com.emm.mybest.features.preouting.presentation.cut.OutingResultRequest
import com.emm.mybest.features.preouting.presentation.live.AskedAmount
import com.emm.mybest.testing.FakeOutingExpenseRepository
import com.emm.mybest.testing.FakeOutingRepository
import com.emm.mybest.testing.MainDispatcherRule
import com.emm.mybest.testing.VirtualTimeClock
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.testTimeSource
import kotlinx.datetime.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private const val OUTING_ID = 1L
private val DRINK = OutingExpense(Money(25_00), isDrink = true, loggedAt = eveningOf(FRIDAY))

class PreOutingViewModelCutTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val outings = GatedOutingRepository(FakeOutingRepository())
    private val stored = FakeOutingExpenseRepository()
    private val effects = mutableListOf<PreOutingEffect>()
    private val resultRequest = OutingResultRequest()
    private val openedResults = mutableListOf<Long>()

    private fun TestScope.effectsSoFar(): List<PreOutingEffect> {
        runCurrent()
        return effects
    }

    private fun TestScope.openedResultsSoFar(): List<Long> {
        runCurrent()
        return openedResults
    }

    private suspend fun savedCheckIn(): CheckIn? = outings.observeAll().first().first().checkIn

    private suspend fun TestScope.openLiveOuting(vararg logged: OutingExpense): PreOutingViewModel {
        outings.recordPlanned(FRIDAY, FIRST_TIME_LIMITS)
        logged.forEach { stored.add(OUTING_ID, it) }
        val expenses = SlowOutingExpenseRepository(stored)
        val viewModel = preOutingViewModel(
            outings,
            expenses = expenses,
            timeSource = testTimeSource,
            resultRequest = resultRequest,
        )
        backgroundScope.launch { viewModel.effect.collect(effects::add) }
        return open(viewModel)
    }

    private fun TestScope.openRequestedResults() {
        backgroundScope.launch { resultRequest.serveEach(openedResults::add) }
    }

    private suspend fun TestScope.openInvitation(vararg logged: OutingExpense): PreOutingViewModel {
        val viewModel = openLiveOuting(*logged)
        openRequestedResults()
        send(viewModel, PreOutingIntent.OnArrivedClick)
        advanceTimeBy(1.seconds)
        return viewModel
    }

    @Test
    fun `cutting saves the check-in and opens the result of the outing`() = runTest {
        val viewModel = openInvitation(DRINK)
        assertTrue(liveOuting(viewModel).isCutting)

        send(viewModel, PreOutingIntent.OnWristbandCut)

        assertEquals(CheckIn(Money(25_00), drinks = 1, LocalTime(21, 0), mood = null), savedCheckIn())
        assertEquals(listOf(OUTING_ID), openedResultsSoFar())
    }

    @Test
    fun `the result of a cut waits until someone can open it, and opens once`() = runTest {
        val viewModel = openLiveOuting(DRINK)

        send(viewModel, PreOutingIntent.OnWristbandCut)
        openRequestedResults()

        assertEquals(listOf(OUTING_ID), openedResultsSoFar())
    }

    @Test
    fun `a cut outing shows that it is closed, and its button opens the result`() = runTest {
        val viewModel = openInvitation()
        send(viewModel, PreOutingIntent.OnWristbandCut)
        assertEquals(PreOutingDecisionState.OutingClosed(OUTING_ID), decisionOf(viewModel))

        send(viewModel, PreOutingIntent.OnSeeResultClick)

        assertEquals(listOf(OUTING_ID, OUTING_ID), openedResultsSoFar())
    }

    @Test
    fun `leaving the invitation keeps the outing live and saves nothing`() = runTest {
        val viewModel = openInvitation(DRINK)

        send(viewModel, PreOutingIntent.OnCutDismiss)

        assertEquals(false to 2, liveOuting(viewModel).run { isCutting to drinksLeft })
        assertNull(savedCheckIn())
    }

    @Test
    fun `a slow double tap on the arrival button leaves the invitation open`() = runTest {
        val viewModel = openLiveOuting()

        viewModel.onIntent(PreOutingIntent.OnArrivedClick)
        advanceTimeBy(500.milliseconds)
        viewModel.onIntent(PreOutingIntent.OnNotYetClick)

        assertTrue(liveOuting(viewModel).isCutting)
    }

    @Test
    fun `Back right after the invitation opens leaves it`() = runTest {
        val viewModel = openLiveOuting()

        viewModel.onIntent(PreOutingIntent.OnArrivedClick)
        advanceTimeBy(100.milliseconds)
        viewModel.onIntent(PreOutingIntent.OnCutDismiss)

        assertEquals(false, liveOuting(viewModel).isCutting)
    }

    @Test
    fun `a slow double tap on leaving does not open the invitation again`() = runTest {
        val viewModel = openInvitation()

        viewModel.onIntent(PreOutingIntent.OnNotYetClick)
        advanceTimeBy(500.milliseconds)
        viewModel.onIntent(PreOutingIntent.OnArrivedClick)

        assertEquals(false, liveOuting(viewModel).isCutting)
    }

    @Test
    fun `a drink and then the arrival tapped quickly logs the drink and opens the invitation`() = runTest {
        val viewModel = openLiveOuting(DRINK)

        viewModel.onIntent(PreOutingIntent.OnDrinkClick)
        viewModel.onIntent(PreOutingIntent.OnArrivedClick)

        assertEquals(true to 1, liveOuting(viewModel).run { isCutting to drinksLeft })
    }

    @Test
    fun `the arrival and then a drink or an expense tapped quickly only opens the invitation`() = runTest {
        val viewModel = openLiveOuting(DRINK)

        viewModel.onIntent(PreOutingIntent.OnArrivedClick)
        viewModel.onIntent(PreOutingIntent.OnDrinkClick)
        viewModel.onIntent(PreOutingIntent.OnOtherExpenseClick)
        viewModel.onIntent(PreOutingIntent.OnUndoClick)

        assertEquals(true to 2, liveOuting(viewModel).run { isCutting to drinksLeft })
        assertNull(liveOuting(viewModel).askedAmount)
    }

    @Test
    fun `the arrival is ignored while an amount is asked`() = runTest {
        val viewModel = openLiveOuting()

        viewModel.onIntent(PreOutingIntent.OnOtherExpenseClick)
        viewModel.onIntent(PreOutingIntent.OnArrivedClick)

        assertEquals(
            false to AskedAmount.OTHER_EXPENSE,
            liveOuting(viewModel).run { isCutting to askedAmount },
        )
    }

    @Test
    fun `a drink tapped while the cut is being saved is refused`() = runTest {
        val viewModel = openInvitation(DRINK)
        outings.checkInGate = CompletableDeferred()
        send(viewModel, PreOutingIntent.OnWristbandCut)

        send(viewModel, PreOutingIntent.OnDrinkClick)
        outings.checkInGate?.complete(Unit)
        advanceUntilIdle()

        assertEquals(1, savedCheckIn()?.drinks)
        assertEquals(listOf(DRINK), stored.stored[OUTING_ID])
    }

    @Test
    fun `two cuts open the result once`() = runTest {
        val viewModel = openInvitation()

        viewModel.onIntent(PreOutingIntent.OnWristbandCut)
        viewModel.onIntent(PreOutingIntent.OnWristbandCut)
        advanceUntilIdle()

        assertEquals(listOf(OUTING_ID), openedResultsSoFar())
    }

    @Test
    fun `a cut that cannot be saved says so and gives the wristband back`() = runTest {
        val viewModel = openInvitation(DRINK)
        outings.checkInFailure = IllegalStateException("disk full")

        send(viewModel, PreOutingIntent.OnWristbandCut)

        assertEquals(listOf<PreOutingEffect>(PreOutingEffect.ActionFailed), effectsSoFar())
        assertEquals(false to 2, liveOuting(viewModel).run { isCutting to drinksLeft })
    }

    @Test
    fun `a cut after 05_00 saves nothing and the screen shows the limits of the new day`() = runTest {
        val viewModel = openInvitationWithRunningClock()
        advanceTimeBy(8.hours)

        viewModel.onIntent(PreOutingIntent.OnWristbandCut)
        runCurrent()

        assertEquals(SATURDAY, (viewModel.state.value.decision as? PreOutingDecisionState.Undecided)?.appDay)
        assertNull(savedCheckIn())
        assertEquals(emptyList<PreOutingEffect>(), effectsSoFar())
        assertEquals(emptyList<Long>(), openedResultsSoFar())
    }

    @Test
    fun `an invitation left open does not reach the wristband of the next day`() = runTest {
        val viewModel = openInvitationWithRunningClock()
        advanceTimeBy(24.hours)

        viewModel.onIntent(PreOutingIntent.OnPutOnWristbandClick)
        runCurrent()

        assertEquals(2L to false, liveOutingNow(viewModel).run { outingNumber to isCutting })
    }

    private suspend fun TestScope.openInvitationWithRunningClock(): PreOutingViewModel {
        outings.recordPlanned(FRIDAY, FIRST_TIME_LIMITS)
        val runningClock = AppDayClock(VirtualTimeClock(eveningOf(FRIDAY), this), LIMA)
        val viewModel = preOutingViewModel(
            outings,
            clock = runningClock,
            timeSource = testTimeSource,
            resultRequest = resultRequest,
        )
        openRequestedResults()
        backgroundScope.launch { viewModel.state.collect {} }
        backgroundScope.launch { viewModel.effect.collect(effects::add) }
        runCurrent()
        viewModel.onIntent(PreOutingIntent.OnArrivedClick)
        runCurrent()
        assertTrue(liveOutingNow(viewModel).isCutting)
        return viewModel
    }
}
