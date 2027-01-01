package com.emm.mybest.features.home.presentation

import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.core.navigation.HomeVisibleDestination
import com.emm.mybest.domain.models.DailyCheck
import com.emm.mybest.domain.models.DailyCheckType
import com.emm.mybest.testing.FakeDailyCheckRepository
import com.emm.mybest.testing.MainDispatcherRule
import com.emm.mybest.testing.MutableClock
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import kotlin.time.Instant

private val THURSDAY = LocalDate(2026, 10, 22)
private val FRIDAY = LocalDate(2026, 10, 23)
private val THURSDAY_AT_TEN = Instant.parse("2026-10-22T10:00:00Z")
private val FRIDAY_AT_NINE = Instant.parse("2026-10-23T09:00:00Z")

class HomeViewModelChecksTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `taps on return, before the data of Friday arrives, are saved on Friday`() = runTest {
        val dailyChecks = FakeDailyCheckRepository()
        val clock = MutableClock(THURSDAY_AT_TEN)
        val appDayClock = AppDayClock(clock, TimeZone.UTC)
        val useCases = HomeUseCasesFixture(dailyChecks = dailyChecks).build(appDayClock)
        val viewModel = HomeViewModel(useCases, appDayClock, HomeVisibleDestination())
        runCurrent()

        clock.instant = FRIDAY_AT_NINE
        viewModel.onIntent(HomeIntent.Resume)
        assertEquals(THURSDAY, viewModel.state.value.today)
        viewModel.onIntent(HomeIntent.ToggleDailyCheck(DailyCheckType.GYM))
        viewModel.onIntent(HomeIntent.AnswerAlcohol(hasDrunk = false))
        runCurrent()

        val gym = DailyCheck(FRIDAY, DailyCheckType.GYM, isDone = true)
        assertEquals(listOf(gym, DailyCheck(FRIDAY, DailyCheckType.ALCOHOL, isDone = false)), dailyChecks.writes)
    }
}
