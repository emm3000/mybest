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
    fun `putting on the wristband keeps the limits screen to show the decision`() = runTest {
        val viewModel = buildViewModel()
        advanceUntilIdle()

        outings.recordPlanned(FRIDAY, LIMITS)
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
        outings.recordPlanned(FRIDAY, LIMITS)
        advanceUntilIdle()

        clock.instant = SATURDAY_AFTERNOON
        viewModel.onIntent(HomeIntent.Resume)
        advanceUntilIdle()

        assertEquals(HomeDestination.DAILY_CHECKS, viewModel.state.value.destination)
    }
}
