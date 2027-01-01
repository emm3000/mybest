package com.emm.mybest.features.preouting.presentation

import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.testing.FakeOutingRepository
import com.emm.mybest.testing.MainDispatcherRule
import com.emm.mybest.testing.VirtualTimeClock
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import kotlin.time.Duration.Companion.hours

class PreOutingViewModelLimitsTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val outings = FakeOutingRepository()

    @Test
    fun `the dial and the steps change each limit`() = runTest {
        val viewModel = open(preOutingViewModel(outings))

        chooseLimits(viewModel)

        assertEquals(CHOSEN_LIMITS, undecided(viewModel)?.limits)
        assertEquals("1:30", undecided(viewModel)?.returnTimeLabel)
    }

    @Test
    fun `steps tapped before the screen redraws all count`() = runTest {
        val viewModel = open(preOutingViewModel(outings))

        repeat(3) { viewModel.onIntent(PreOutingIntent.OnDrinksStep(1)) }

        assertEquals(6, undecided(viewModel)?.limits?.drinks)
    }

    @Test
    fun `drinks stop at 0 and return times at 04_30`() = runTest {
        val viewModel = open(preOutingViewModel(outings))

        repeat(5) { viewModel.onIntent(PreOutingIntent.OnDrinksStep(-1)) }
        repeat(9) { viewModel.onIntent(PreOutingIntent.OnReturnTimeStep(1)) }

        assertEquals(0, undecided(viewModel)?.limits?.drinks)
        assertEquals(LocalTime(4, 30), undecided(viewModel)?.limits?.returnTime)
    }

    @Test
    fun `the starting amount the dial reports is not a change by the user`() = runTest {
        val viewModel = open(preOutingViewModel(outings))

        send(viewModel, PreOutingIntent.OnMoneyChange(FIRST_TIME_LIMITS.money))

        assertEquals(FIRST_TIME_LIMITS, undecided(viewModel)?.limits)
    }

    @Test
    fun `limits left on the ticket do not reach the next app day`() = runTest {
        val viewModel = preOutingViewModel(
            outings,
            clock = AppDayClock(VirtualTimeClock(eveningOf(THURSDAY), this), LIMA),
        )
        backgroundScope.launch { viewModel.state.collect {} }
        runCurrent()
        viewModel.onIntent(PreOutingIntent.OnDrinksStep(1))

        advanceTimeBy(12.hours)

        val decision = viewModel.state.value.decision as? PreOutingDecisionState.Undecided
        assertEquals(FRIDAY to FIRST_TIME_LIMITS, decision?.appDay to decision?.limits)
    }
}
