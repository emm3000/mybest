package com.emm.mybest.features.home.presentation

import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.core.money.Money
import com.emm.mybest.core.navigation.HomeVisibleDestination
import com.emm.mybest.domain.models.Debt
import com.emm.mybest.domain.models.Limits
import com.emm.mybest.domain.models.Outing
import com.emm.mybest.domain.models.OutingKind
import com.emm.mybest.domain.models.WeightEntry
import com.emm.mybest.domain.usecase.home.HomeDestination
import com.emm.mybest.testing.FakeDebtRepository
import com.emm.mybest.testing.FakeOutingRepository
import com.emm.mybest.testing.FixedClock
import com.emm.mybest.testing.MainDispatcherRule
import com.emm.mybest.testing.MutableClock
import com.emm.mybest.testing.VirtualTimeClock
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import kotlin.time.Clock
import kotlin.time.Instant

private val FIXED_DATE = LocalDate(2026, 5, 17)
private val FIXED_CLOCK = object : Clock {
    override fun now(): Instant = Instant.fromEpochSeconds(1_779_019_200L)
}
private val FRIDAY = LocalDate(2026, 10, 23)
private val FRIDAY_BEFORE_EVENING = Instant.parse("2026-10-23T17:59:00Z")
private val FRIDAY_EVENING_ENDS = Instant.parse("2026-10-23T18:00:30Z")
private val FRIDAY_EVENING = Instant.parse("2026-10-23T20:00:00Z")
private val SATURDAY_MORNING = Instant.parse("2026-10-24T09:00:00Z")

class HomeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun buildViewModel(
        fixture: HomeUseCasesFixture = HomeUseCasesFixture(),
        clock: Clock = FIXED_CLOCK,
    ): HomeViewModel {
        val appDayClock = AppDayClock(clock, TimeZone.UTC)
        return HomeViewModel(fixture.build(appDayClock), appDayClock, HomeVisibleDestination())
    }

    @Test
    fun `loaded state carries today`() = runTest {
        val viewModel = buildViewModel()
        advanceUntilIdle()

        val state = viewModel.state.value
        assertFalse(state.isLoading)
        assertEquals(FIXED_DATE, state.today)
    }

    @Test
    fun `empty weights produces null lastWeightKg and null previousWeightKg`() = runTest {
        val viewModel = buildViewModel(HomeUseCasesFixture(weights = emptyList()))
        advanceUntilIdle()

        val state = viewModel.state.value
        assertNull(state.lastWeightKg)
        assertNull(state.previousWeightKg)
    }

    @Test
    fun `two weights produces both lastWeightKg and previousWeightKg`() = runTest {
        val weights = listOf(
            WeightEntry(id = "1", date = FIXED_DATE.minus(DatePeriod(days = 1)), weight = 80.0f),
            WeightEntry(id = "2", date = FIXED_DATE, weight = 79.5f),
        )
        val viewModel = buildViewModel(HomeUseCasesFixture(weights = weights))
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(79.5f, state.lastWeightKg)
        assertEquals(80.0f, state.previousWeightKg)
    }

    @Test
    fun `a friday evening routes home to the pre-outing`() = runTest {
        val viewModel = buildViewModel(clock = FixedClock(FRIDAY_EVENING))
        advanceUntilIdle()

        assertEquals(HomeDestination.PRE_OUTING, viewModel.state.value.destination)
    }

    @Test
    fun `the destination follows the window change when the evening begins`() = runTest {
        val clock = VirtualTimeClock(FRIDAY_BEFORE_EVENING, this, FRIDAY_EVENING_ENDS)
        val viewModel = buildViewModel(clock = clock)
        runCurrent()
        assertEquals(HomeDestination.DAILY_CHECKS, viewModel.state.value.destination)

        advanceUntilIdle()

        assertEquals(HomeDestination.PRE_OUTING, viewModel.state.value.destination)
    }

    @Test
    fun `resuming re-evaluates the destination`() = runTest {
        val clock = MutableClock(FRIDAY_BEFORE_EVENING)
        val viewModel = buildViewModel(clock = clock)
        advanceUntilIdle()

        clock.instant = FRIDAY_EVENING
        viewModel.onIntent(HomeIntent.Resume)
        advanceUntilIdle()

        assertEquals(HomeDestination.PRE_OUTING, viewModel.state.value.destination)
    }

    @Test
    fun `showing the daily checks hides the routed screen until the route changes`() = runTest {
        val viewModel = buildViewModel(clock = FixedClock(FRIDAY_EVENING))
        advanceUntilIdle()

        viewModel.onIntent(HomeIntent.ShowDailyChecks)
        viewModel.onIntent(HomeIntent.Resume)
        advanceUntilIdle()

        assertEquals(HomeDestination.DAILY_CHECKS, viewModel.state.value.destination)
    }

    @Test
    fun `a pending outing adds the check-in shortcut`() = runTest {
        val outing = Outing(1, FRIDAY, OutingKind.PLANNED, Limits(Money(150_00), 4, LocalTime(1, 30)), checkIn = null)
        val fixture = HomeUseCasesFixture(outings = FakeOutingRepository(initialOutings = listOf(outing)))
        val viewModel = buildViewModel(fixture, FixedClock(SATURDAY_MORNING))
        advanceUntilIdle()

        assertEquals(HomeShortcut.entries, viewModel.state.value.shortcuts)
    }

    @Test
    fun `without a pending outing the shortcuts skip the check-in`() = runTest {
        val viewModel = buildViewModel()
        advanceUntilIdle()

        assertEquals(
            listOf(HomeShortcut.PRE_OUTING, HomeShortcut.WEEKLY_SUMMARY),
            viewModel.state.value.shortcuts,
        )
    }

    @Test
    fun `the next installment is formatted for the board row`() = runTest {
        val card =
            Debt(
                id = 1,
                name = "Tarjeta de crédito",
                balance = Money(5_000_00),
                installment = Money(420_00),
                paymentDay = 15,
            )
        val viewModel = buildViewModel(HomeUseCasesFixture(debts = FakeDebtRepository(initialDebts = listOf(card))))
        advanceUntilIdle()

        assertEquals(
            HomeInstallment("15 JUN", "Tarjeta de crédito", "S/ 420.00"),
            viewModel.state.value.nextInstallment,
        )
    }

    @Test
    fun `without debts there is no next installment`() = runTest {
        val viewModel = buildViewModel()
        advanceUntilIdle()

        assertNull(viewModel.state.value.nextInstallment)
    }
}
