package com.emm.mybest.features.home.presentation

import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.core.money.Money
import com.emm.mybest.core.navigation.HomeVisibleDestination
import com.emm.mybest.domain.models.CheckIn
import com.emm.mybest.domain.models.Outing
import com.emm.mybest.domain.models.OutingKind
import com.emm.mybest.domain.usecase.home.HomeDestination
import com.emm.mybest.testing.FakeOutingRepository
import com.emm.mybest.testing.FixedClock
import com.emm.mybest.testing.MainDispatcherRule
import com.emm.mybest.testing.MutableClock
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import kotlin.time.Clock
import kotlin.time.Instant

private val SATURDAY_MORNING = Instant.parse("2026-10-24T09:00:00Z")
private val SUNDAY_MORNING = Instant.parse("2026-10-25T09:00:00Z")
private val PENDING_FRIDAY = Outing(1, LocalDate(2026, 10, 23), OutingKind.UNPLANNED, limits = null, checkIn = null)
private val FRIDAY_CHECK_IN = CheckIn(Money(200_00), drinks = null, returnTime = null, mood = 2)

class HomeCheckInRoutingTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val visibleDestination = HomeVisibleDestination()

    private fun buildViewModel(outings: FakeOutingRepository, clock: Clock): HomeViewModel {
        val appDayClock = AppDayClock(clock, TimeZone.UTC)
        return HomeViewModel(
            HomeUseCasesFixture(outings = outings).build(appDayClock),
            appDayClock,
            visibleDestination,
        )
    }

    @Test
    fun `a check-in saved from another screen leaves the form`() = runTest {
        val outings = FakeOutingRepository(initialOutings = listOf(PENDING_FRIDAY))
        val viewModel = buildViewModel(outings, FixedClock(SATURDAY_MORNING))
        advanceUntilIdle()
        assertEquals(HomeDestination.CHECK_IN, viewModel.state.value.destination)

        outings.saveCheckIn(PENDING_FRIDAY.id, FRIDAY_CHECK_IN)
        advanceUntilIdle()

        assertEquals(HomeDestination.PAST_OUTINGS, viewModel.state.value.destination)
    }

    @Test
    fun `home publishes the check-in it shows`() = runTest {
        buildViewModel(FakeOutingRepository(initialOutings = listOf(PENDING_FRIDAY)), FixedClock(SATURDAY_MORNING))
        advanceUntilIdle()

        assertEquals(HomeDestination.CHECK_IN, visibleDestination.destination.value)
    }

    @Test
    fun `a new Home resets what an older Home published while it loads`() = runTest {
        val olderHome = Any()
        visibleDestination.claim(olderHome)
        visibleDestination.publish(olderHome, HomeDestination.PAST_OUTINGS)

        buildViewModel(FakeOutingRepository(initialOutings = listOf(PENDING_FRIDAY)), FixedClock(SATURDAY_MORNING))

        assertNull(visibleDestination.destination.value)
    }

    @Test
    fun `an older Home going away keeps what a new Home published`() = runTest {
        val olderHome = Any()
        visibleDestination.claim(olderHome)
        visibleDestination.publish(olderHome, HomeDestination.PAST_OUTINGS)
        buildViewModel(FakeOutingRepository(initialOutings = listOf(PENDING_FRIDAY)), FixedClock(SATURDAY_MORNING))
        visibleDestination.clear(olderHome)
        advanceUntilIdle()

        assertEquals(HomeDestination.CHECK_IN, visibleDestination.destination.value)
    }

    @Test
    fun `a check-in left on Saturday does not hide the one of Sunday`() = runTest {
        val clock = MutableClock(SATURDAY_MORNING)
        val viewModel = buildViewModel(FakeOutingRepository(initialOutings = listOf(PENDING_FRIDAY)), clock)
        runCurrent()
        viewModel.onIntent(HomeIntent.ShowHome)
        viewModel.onIntent(HomeIntent.Resume)
        runCurrent()
        assertEquals(HomeDestination.PAST_OUTINGS, viewModel.state.value.destination)

        clock.instant = SUNDAY_MORNING
        viewModel.onIntent(HomeIntent.Resume)
        runCurrent()

        assertEquals(HomeDestination.CHECK_IN, viewModel.state.value.destination)
    }

    @Test
    fun `home publishes the past outings after the check-in is dismissed`() = runTest {
        val outings = FakeOutingRepository(initialOutings = listOf(PENDING_FRIDAY))
        val viewModel = buildViewModel(outings, FixedClock(SATURDAY_MORNING))
        advanceUntilIdle()

        viewModel.onIntent(HomeIntent.ShowHome)
        advanceUntilIdle()

        assertEquals(HomeDestination.PAST_OUTINGS, visibleDestination.destination.value)
    }
}
