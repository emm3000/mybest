package com.emm.mybest.features.home.presentation

import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.core.money.Money
import com.emm.mybest.core.navigation.HomeVisibleDestination
import com.emm.mybest.domain.models.Limits
import com.emm.mybest.domain.models.WonNight
import com.emm.mybest.domain.usecase.home.HomeDestination
import com.emm.mybest.testing.FakeOutingRepository
import com.emm.mybest.testing.FixedClock
import com.emm.mybest.testing.MainDispatcherRule
import com.emm.mybest.testing.MutableClock
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import kotlin.time.Clock
import kotlin.time.Instant

private val FRIDAY = LocalDate(2026, 10, 23)
private val FRIDAY_EVENING = Instant.parse("2026-10-23T20:00:00Z")
private val SATURDAY_MORNING = Instant.parse("2026-10-24T09:00:00Z")
private val SATURDAY_AFTERNOON = Instant.parse("2026-10-24T13:00:00Z")
private val LIMITS = Limits(Money(120_00), drinks = 3, returnTime = LocalTime(2, 0))

class HomePreOutingRoutingTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val outings = FakeOutingRepository()

    private fun buildViewModel(clock: Clock = FixedClock(FRIDAY_EVENING)): HomeViewModel {
        val appDayClock = AppDayClock(clock, TimeZone.UTC)
        return HomeViewModel(
            HomeUseCasesFixture(outings = outings).build(appDayClock),
            appDayClock,
            HomeVisibleDestination(),
        )
    }

    @Test
    fun `putting on the wristband opens the live outing`() = runTest {
        val viewModel = buildViewModel()
        advanceUntilIdle()

        outings.recordPlanned(FRIDAY, LIMITS)
        advanceUntilIdle()

        assertEquals(HomeDestination.LIVE_OUTING, viewModel.state.value.destination)
    }

    @Test
    fun `putting on the wristband after leaving the limits screen opens the live outing`() = runTest {
        val viewModel = buildViewModel()
        advanceUntilIdle()
        viewModel.onIntent(HomeIntent.ShowDailyChecks)

        outings.recordPlanned(FRIDAY, LIMITS)
        advanceUntilIdle()

        assertEquals(HomeDestination.LIVE_OUTING, viewModel.state.value.destination)
    }

    @Test
    fun `showing the daily checks leaves the live outing`() = runTest {
        outings.recordPlanned(FRIDAY, LIMITS)
        val viewModel = buildViewModel()
        advanceUntilIdle()

        viewModel.onIntent(HomeIntent.ShowDailyChecks)
        viewModel.onIntent(HomeIntent.Resume)
        advanceUntilIdle()

        assertEquals(HomeDestination.DAILY_CHECKS, viewModel.state.value.destination)
    }

    @Test
    fun `returning the next morning leaves the live outing for the check-in`() = runTest {
        assertEquals(HomeDestination.CHECK_IN, destinationAfterSleepingUntil(SATURDAY_MORNING))
    }

    @Test
    fun `returning the next afternoon leaves the live outing for the daily checks`() = runTest {
        assertEquals(HomeDestination.DAILY_CHECKS, destinationAfterSleepingUntil(SATURDAY_AFTERNOON))
    }

    private suspend fun TestScope.destinationAfterSleepingUntil(instant: Instant): HomeDestination {
        outings.recordPlanned(FRIDAY, LIMITS)
        val clock = MutableClock(FRIDAY_EVENING)
        val viewModel = buildViewModel(clock)
        advanceUntilIdle()
        assertEquals(HomeDestination.LIVE_OUTING, viewModel.state.value.destination)

        clock.instant = instant
        viewModel.onIntent(HomeIntent.Resume)
        advanceUntilIdle()
        return viewModel.state.value.destination
    }

    @Test
    fun `the won night stays on the limits screen after the decision`() = runTest {
        val viewModel = buildViewModel()
        advanceUntilIdle()

        outings.recordWonNight(WonNight(FRIDAY, estimatedCost = null))
        advanceUntilIdle()

        assertEquals(HomeDestination.PRE_OUTING, viewModel.state.value.destination)
    }

    @Test
    fun `showing the daily checks after the decision leaves the limits screen`() = runTest {
        val viewModel = buildViewModel()
        advanceUntilIdle()
        outings.recordWonNight(WonNight(FRIDAY, estimatedCost = null))
        advanceUntilIdle()

        viewModel.onIntent(HomeIntent.ShowDailyChecks)
        viewModel.onIntent(HomeIntent.Resume)
        advanceUntilIdle()

        assertEquals(HomeDestination.DAILY_CHECKS, viewModel.state.value.destination)
    }

    @Test
    fun `reopening on the next app day releases the limits screen`() = runTest {
        val clock = MutableClock(FRIDAY_EVENING)
        val viewModel = buildViewModel(clock)
        advanceUntilIdle()
        outings.recordWonNight(WonNight(FRIDAY, estimatedCost = null))
        advanceUntilIdle()

        clock.instant = SATURDAY_AFTERNOON
        viewModel.onIntent(HomeIntent.Resume)
        advanceUntilIdle()

        assertEquals(HomeDestination.DAILY_CHECKS, viewModel.state.value.destination)
    }
}
