package com.emm.mybest.features.home.presentation

import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.core.navigation.HomeVisibleDestination
import com.emm.mybest.domain.usecase.home.HomeDestination
import com.emm.mybest.testing.FixedClock
import com.emm.mybest.testing.MainDispatcherRule
import com.emm.mybest.testing.MutableClock
import com.emm.mybest.testing.VirtualTimeClock
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import kotlin.time.Clock
import kotlin.time.Instant

private val FRIDAY_EVENING = Instant.parse("2026-10-23T20:00:00Z")
private val SUNDAY_BEFORE_EVENING = Instant.parse("2026-10-25T17:59:00Z")
private val SUNDAY_EVENING_BEGAN = Instant.parse("2026-10-25T18:00:30Z")
private val SUNDAY_EVENING = Instant.parse("2026-10-25T20:00:00Z")

class HomeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun buildViewModel(clock: Clock): HomeViewModel {
        val appDayClock = AppDayClock(clock, TimeZone.UTC)
        return HomeViewModel(HomeUseCasesFixture().build(appDayClock), appDayClock, HomeVisibleDestination())
    }

    @Test
    fun `a friday evening shows the past outings`() = runTest {
        val viewModel = buildViewModel(FixedClock(FRIDAY_EVENING))
        advanceUntilIdle()

        assertEquals(HomeDestination.PAST_OUTINGS, viewModel.state.value.destination)
    }

    @Test
    fun `the destination follows the window change when the evening begins`() = runTest {
        val clock = VirtualTimeClock(SUNDAY_BEFORE_EVENING, this, SUNDAY_EVENING_BEGAN)
        val viewModel = buildViewModel(clock)
        runCurrent()
        assertEquals(HomeDestination.PAST_OUTINGS, viewModel.state.value.destination)

        advanceUntilIdle()

        assertEquals(HomeDestination.WEEKLY_SUMMARY, viewModel.state.value.destination)
    }

    @Test
    fun `resuming re-evaluates the destination`() = runTest {
        val clock = MutableClock(SUNDAY_BEFORE_EVENING)
        val viewModel = buildViewModel(clock)
        advanceUntilIdle()

        clock.instant = SUNDAY_EVENING
        viewModel.onIntent(HomeIntent.Resume)
        advanceUntilIdle()

        assertEquals(HomeDestination.WEEKLY_SUMMARY, viewModel.state.value.destination)
    }

    @Test
    fun `Ir al inicio hides the routed screen until the route changes`() = runTest {
        val viewModel = buildViewModel(FixedClock(SUNDAY_EVENING))
        advanceUntilIdle()
        assertEquals(HomeDestination.WEEKLY_SUMMARY, viewModel.state.value.destination)

        viewModel.onIntent(HomeIntent.ShowHome)
        viewModel.onIntent(HomeIntent.Resume)
        advanceUntilIdle()

        assertEquals(HomeDestination.PAST_OUTINGS, viewModel.state.value.destination)
    }
}
