package com.emm.mybest.features.preouting.presentation

import app.cash.turbine.test
import com.emm.mybest.domain.models.Setup
import com.emm.mybest.testing.FakeOutingRepository
import com.emm.mybest.testing.MainDispatcherRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class PreOutingViewModelDecisionTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val outings = FakeOutingRepository()
    private val gatedOutings = GatedOutingRepository(outings)

    @Test
    fun `putting on the wristband plans the outing with the limits on the ticket`() = runTest {
        val viewModel = open(preOutingViewModel(gatedOutings))
        chooseLimits(viewModel)

        send(viewModel, PreOutingIntent.OnPutOnWristbandClick)

        val planned = PreOutingDecisionState.PlannedLimits("S/ 150", drinks = 4, returnTimeLabel = "1:30")
        assertEquals(PreOutingDecisionState.WentOut(outingNumber = 1, limits = planned), decisionOf(viewModel))
        assertEquals(CHOSEN_LIMITS, outings.observeAll().first().single().limits)
    }

    @Test
    fun `the starting limits can be put on without touching them`() = runTest {
        val viewModel = open(preOutingViewModel(gatedOutings))

        send(viewModel, PreOutingIntent.OnPutOnWristbandClick)

        assertEquals(FIRST_TIME_LIMITS, outings.observeAll().first().single().limits)
    }

    @Test
    fun `staying home is offered on Friday and not on Thursday`() = runTest {
        val friday = open(preOutingViewModel(gatedOutings))
        val thursday = open(preOutingViewModel(gatedOutings, Scenario(today = THURSDAY)))

        assertEquals(true, undecided(friday)?.canStayIn)
        assertEquals(false, undecided(thursday)?.canStayIn)
    }

    @Test
    fun `staying home outside Friday and Saturday warns and records nothing`() = runTest {
        val viewModel = open(preOutingViewModel(gatedOutings, Scenario(today = THURSDAY)))

        viewModel.effect.test {
            viewModel.onIntent(PreOutingIntent.OnStayInClick)
            assertEquals(PreOutingEffect.NotWonNightDay, awaitItem())
        }
        advanceUntilIdle()
        assertEquals(0, gatedOutings.recordWonNightCalls)
    }

    @Test
    fun `staying home stores the estimated outing cost and not the money on the dial`() = runTest {
        val viewModel = open(preOutingViewModel(gatedOutings))
        chooseLimits(viewModel)

        send(viewModel, PreOutingIntent.OnStayInClick)

        assertEquals(PreOutingDecisionState.StayedIn(1, estimateLabel = "S/ 380"), decisionOf(viewModel))
    }

    @Test
    fun `staying home without an estimate shows no amount`() = runTest {
        val viewModel = open(preOutingViewModel(gatedOutings, Scenario(setup = Setup())))

        send(viewModel, PreOutingIntent.OnStayInClick)

        assertEquals(PreOutingDecisionState.StayedIn(1, estimateLabel = null), decisionOf(viewModel))
    }

    @Test
    fun `putting on the wristband on a decided day warns and records nothing`() = runTest {
        val viewModel = open(preOutingViewModel(gatedOutings))
        outings.recordPlanned(FRIDAY, LAST_LIMITS)

        viewModel.effect.test {
            viewModel.onIntent(PreOutingIntent.OnPutOnWristbandClick)
            assertEquals(PreOutingEffect.DayAlreadyDecided, awaitItem())
        }
        advanceUntilIdle()
        assertEquals(0, gatedOutings.recordPlannedCalls)
    }

    @Test
    fun `staying home on a decided day warns and records nothing`() = runTest {
        val viewModel = open(preOutingViewModel(gatedOutings))
        outings.recordPlanned(FRIDAY, LAST_LIMITS)

        viewModel.effect.test {
            viewModel.onIntent(PreOutingIntent.OnStayInClick)
            assertEquals(PreOutingEffect.DayAlreadyDecided, awaitItem())
        }
        advanceUntilIdle()
        assertEquals(0, gatedOutings.recordWonNightCalls)
    }
}
