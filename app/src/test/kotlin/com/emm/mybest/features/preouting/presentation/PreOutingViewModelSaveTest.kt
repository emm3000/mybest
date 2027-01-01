package com.emm.mybest.features.preouting.presentation

import app.cash.turbine.test
import com.emm.mybest.testing.FakeOutingRepository
import com.emm.mybest.testing.MainDispatcherRule
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PreOutingViewModelSaveTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val outings = FakeOutingRepository()
    private val gatedOutings = GatedOutingRepository(outings)

    @Test
    fun `three taps while the outing is being saved record one outing`() = runTest {
        val viewModel = open(preOutingViewModel(gatedOutings))
        val gate = CompletableDeferred<Unit>()
        gatedOutings.gate = gate

        viewModel.effect.test {
            repeat(3) { viewModel.onIntent(PreOutingIntent.OnPutOnWristbandClick) }
            runCurrent()
            gate.complete(Unit)
            advanceUntilIdle()
            expectNoEvents()
        }

        assertEquals(1, gatedOutings.recordPlannedCalls)
        assertEquals(1, outings.observeAll().first().size)
    }

    @Test
    fun `a failed save reports the failure and keeps the limits on the ticket`() = runTest {
        val viewModel = open(preOutingViewModel(gatedOutings))
        chooseLimits(viewModel)
        gatedOutings.failure = IllegalStateException("disk full")

        viewModel.effect.test {
            viewModel.onIntent(PreOutingIntent.OnPutOnWristbandClick)
            assertEquals(PreOutingEffect.ActionFailed, awaitItem())
            expectNoEvents()
        }

        assertEquals(CHOSEN_LIMITS, undecided(viewModel)?.limits)
    }

    @Test
    fun `trying again after a failed save records the outing`() = runTest {
        val viewModel = open(preOutingViewModel(gatedOutings))
        gatedOutings.failure = IllegalStateException("disk full")
        send(viewModel, PreOutingIntent.OnPutOnWristbandClick)
        gatedOutings.failure = null

        viewModel.effect.test {
            send(viewModel, PreOutingIntent.OnPutOnWristbandClick)
            expectNoEvents()
        }

        assertEquals(2, gatedOutings.recordPlannedCalls)
        assertEquals(1, outings.observeAll().first().size)
    }

    @Test
    fun `an interrupted save does not report a failure and can be repeated`() = runTest {
        val viewModel = open(preOutingViewModel(gatedOutings))
        gatedOutings.failure = CancellationException("save interrupted")

        viewModel.effect.test {
            send(viewModel, PreOutingIntent.OnPutOnWristbandClick)
            expectNoEvents()
        }
        gatedOutings.failure = null
        send(viewModel, PreOutingIntent.OnPutOnWristbandClick)

        assertEquals(2, gatedOutings.recordPlannedCalls)
        assertEquals(1, outings.observeAll().first().size)
    }

    @Test
    fun `a failed stay home reports the failure and records no won night`() = runTest {
        val viewModel = open(preOutingViewModel(gatedOutings))
        gatedOutings.wonNightFailure = IllegalStateException("disk full")

        viewModel.effect.test {
            viewModel.onIntent(PreOutingIntent.OnStayInClick)
            assertEquals(PreOutingEffect.ActionFailed, awaitItem())
            expectNoEvents()
        }

        assertEquals(FIRST_TIME_LIMITS, undecided(viewModel)?.limits)
        assertTrue(outings.observeWonNights(FRIDAY, FRIDAY).first().isEmpty())
    }

    @Test
    fun `staying home again after a failed one records the won night`() = runTest {
        val viewModel = open(preOutingViewModel(gatedOutings))
        gatedOutings.wonNightFailure = IllegalStateException("disk full")
        send(viewModel, PreOutingIntent.OnStayInClick)
        gatedOutings.wonNightFailure = null

        viewModel.effect.test {
            send(viewModel, PreOutingIntent.OnStayInClick)
            expectNoEvents()
        }

        assertEquals(2, gatedOutings.recordWonNightCalls)
        assertEquals(1, outings.observeWonNights(FRIDAY, FRIDAY).first().size)
    }

    @Test
    fun `an interrupted stay home does not report a failure and can be repeated`() = runTest {
        val viewModel = open(preOutingViewModel(gatedOutings))
        gatedOutings.wonNightFailure = CancellationException("save interrupted")

        viewModel.effect.test {
            send(viewModel, PreOutingIntent.OnStayInClick)
            expectNoEvents()
        }
        gatedOutings.wonNightFailure = null
        send(viewModel, PreOutingIntent.OnStayInClick)

        assertEquals(2, gatedOutings.recordWonNightCalls)
    }

    @Test
    fun `three taps while the won night is being saved record it once`() = runTest {
        val viewModel = open(preOutingViewModel(gatedOutings))
        val gate = CompletableDeferred<Unit>()
        gatedOutings.wonNightGate = gate

        viewModel.effect.test {
            repeat(3) { viewModel.onIntent(PreOutingIntent.OnStayInClick) }
            runCurrent()
            gate.complete(Unit)
            advanceUntilIdle()
            expectNoEvents()
        }

        assertEquals(1, gatedOutings.recordWonNightCalls)
        assertEquals(1, outings.observeWonNights(FRIDAY, FRIDAY).first().size)
    }

    @Test
    fun `staying home while the outing is being saved records only the outing`() = runTest {
        val viewModel = open(preOutingViewModel(gatedOutings))
        val gate = CompletableDeferred<Unit>()
        gatedOutings.gate = gate

        send(viewModel, PreOutingIntent.OnPutOnWristbandClick)
        send(viewModel, PreOutingIntent.OnStayInClick)
        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(1, outings.observeAll().first().size)
        assertEquals(0, gatedOutings.recordWonNightCalls)
    }

    @Test
    fun `putting on the wristband while the won night is being saved records only the won night`() = runTest {
        val viewModel = open(preOutingViewModel(gatedOutings))
        val gate = CompletableDeferred<Unit>()
        gatedOutings.wonNightGate = gate

        send(viewModel, PreOutingIntent.OnStayInClick)
        send(viewModel, PreOutingIntent.OnPutOnWristbandClick)
        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(1, outings.observeWonNights(FRIDAY, FRIDAY).first().size)
        assertEquals(0, gatedOutings.recordPlannedCalls)
    }
}
