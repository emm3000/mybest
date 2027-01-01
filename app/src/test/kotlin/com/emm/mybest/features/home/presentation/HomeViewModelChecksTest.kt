package com.emm.mybest.features.home.presentation

import app.cash.turbine.test
import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.core.navigation.HomeVisibleDestination
import com.emm.mybest.domain.models.DailyCheck
import com.emm.mybest.domain.models.DailyCheckType
import com.emm.mybest.domain.repository.DailyCheckRepository
import com.emm.mybest.testing.FakeDailyCheckRepository
import com.emm.mybest.testing.MainDispatcherRule
import com.emm.mybest.testing.MutableClock
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import kotlin.time.Instant

private val THURSDAY = LocalDate(2026, 10, 22)
private val FRIDAY = LocalDate(2026, 10, 23)
private val THURSDAY_AT_TEN = Instant.parse("2026-10-22T10:00:00Z")
private val FRIDAY_AT_TWO = Instant.parse("2026-10-23T02:00:00Z")
private val FRIDAY_AT_NINE = Instant.parse("2026-10-23T09:00:00Z")
private val GYM = DailyCheck(THURSDAY, DailyCheckType.GYM, isDone = true)
private val DIET = DailyCheck(THURSDAY, DailyCheckType.DIET, isDone = true)

class HomeViewModelChecksTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val stored = FakeDailyCheckRepository()
    private val clock = MutableClock(THURSDAY_AT_TEN)

    private fun buildViewModel(dailyChecks: DailyCheckRepository = stored): HomeViewModel {
        val appDayClock = AppDayClock(clock, TimeZone.UTC)
        val useCases = HomeUseCasesFixture(dailyChecks = dailyChecks).build(appDayClock)
        return HomeViewModel(useCases, appDayClock, HomeVisibleDestination())
    }

    private fun HomeViewModel.tap(vararg types: DailyCheckType) =
        types.forEach { onIntent(HomeIntent.ToggleDailyCheck(it)) }

    private fun HomeViewModel.doneDays(type: DailyCheckType): Set<DayOfWeek> =
        checkNotNull(state.value.pastOutings).checkWeeks.first { it.type == type }.keptDays

    @Test
    fun `one tap on No tomo punches today and a second one leaves it unanswered`() = runTest {
        val viewModel = buildViewModel()
        runCurrent()

        viewModel.tap(DailyCheckType.ALCOHOL)
        runCurrent()
        assertEquals(setOf(DayOfWeek.THURSDAY), viewModel.doneDays(DailyCheckType.ALCOHOL))

        viewModel.tap(DailyCheckType.ALCOHOL)
        runCurrent()
        assertEquals(emptySet<DayOfWeek>(), viewModel.doneDays(DailyCheckType.ALCOHOL))
    }

    @Test
    fun `a tap at 02 00 is saved on the day before`() = runTest {
        clock.instant = FRIDAY_AT_TWO
        val viewModel = buildViewModel()
        runCurrent()

        viewModel.tap(DailyCheckType.DIET)
        runCurrent()

        assertEquals(listOf(DIET), stored.stored)
    }

    @Test
    fun `a tap after returning on Friday to a home loaded on Thursday is saved on Friday`() = runTest {
        val viewModel = buildViewModel()
        runCurrent()

        clock.instant = FRIDAY_AT_NINE
        viewModel.onIntent(HomeIntent.Resume)
        runCurrent()
        viewModel.tap(DailyCheckType.GYM)
        runCurrent()

        assertEquals(listOf(GYM.copy(appDay = FRIDAY)), stored.stored)
    }

    @Test
    fun `a tap on return, before the data of Friday arrives, is saved on Friday`() = runTest {
        val viewModel = buildViewModel()
        runCurrent()

        clock.instant = FRIDAY_AT_NINE
        viewModel.onIntent(HomeIntent.Resume)
        assertEquals(DayOfWeek.THURSDAY, viewModel.state.value.pastOutings?.today)
        viewModel.tap(DailyCheckType.GYM)
        runCurrent()

        assertEquals(listOf(GYM.copy(appDay = FRIDAY)), stored.stored)
    }

    @Test
    fun `two quick taps on two tickets save both, in either order`() = runTest {
        listOf(listOf(GYM, DIET), listOf(DIET, GYM)).forEach { marks ->
            val dailyChecks = FakeDailyCheckRepository()
            val viewModel = buildViewModel(SlowDailyChecks(dailyChecks))
            advanceUntilIdle()

            viewModel.tap(marks.first().type, marks.last().type)
            advanceUntilIdle()

            assertEquals(marks, dailyChecks.stored)
        }
    }

    @Test
    fun `two quick taps on one ticket leave it as it was`() = runTest {
        val viewModel = buildViewModel(SlowDailyChecks(stored))
        advanceUntilIdle()

        viewModel.tap(DailyCheckType.ALCOHOL, DailyCheckType.ALCOHOL)
        advanceUntilIdle()

        assertEquals(emptyList<DailyCheck>(), stored.stored)
    }

    @Test
    fun `a failed write says so, leaves the ticket as it was and the next tap works`() = runTest {
        val viewModel = buildViewModel(DailyChecksFailingOnce(stored))
        runCurrent()

        viewModel.effect.test {
            viewModel.tap(DailyCheckType.GYM)
            assertEquals(HomeEffect.CheckNotSaved, awaitItem())
        }
        assertEquals(emptySet<DayOfWeek>(), viewModel.doneDays(DailyCheckType.GYM))

        viewModel.tap(DailyCheckType.GYM)
        runCurrent()
        assertEquals(listOf(GYM), stored.stored)
    }
}

private class SlowDailyChecks(private val stored: DailyCheckRepository) : DailyCheckRepository by stored {
    override suspend fun toggle(mark: DailyCheck) {
        delay(100)
        stored.toggle(mark)
    }
}

private class DailyChecksFailingOnce(private val stored: DailyCheckRepository) : DailyCheckRepository by stored {
    private var hasFailed = false

    override suspend fun toggle(mark: DailyCheck) {
        if (hasFailed) return stored.toggle(mark)
        hasFailed = true
        throw IOException("disk full")
    }
}
