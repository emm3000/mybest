package com.emm.mybest.features.home.presentation.pastoutings

import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.core.money.Money
import com.emm.mybest.core.navigation.HomeVisibleDestination
import com.emm.mybest.domain.models.CheckIn
import com.emm.mybest.domain.models.DailyCheck
import com.emm.mybest.domain.models.DailyCheckType
import com.emm.mybest.domain.models.GoalContribution
import com.emm.mybest.domain.models.Limits
import com.emm.mybest.domain.models.Outing
import com.emm.mybest.domain.models.OutingKind
import com.emm.mybest.domain.models.PurchaseGoal
import com.emm.mybest.domain.models.WonNight
import com.emm.mybest.domain.usecase.home.PastEvening
import com.emm.mybest.features.home.presentation.HomeUseCasesFixture
import com.emm.mybest.features.home.presentation.HomeViewModel
import com.emm.mybest.features.home.presentation.checks.ChecksTitle
import com.emm.mybest.features.home.presentation.checks.WaitingCheckIn
import com.emm.mybest.testing.FakeDailyCheckRepository
import com.emm.mybest.testing.FakeOutingRepository
import com.emm.mybest.testing.FakePurchaseGoalRepository
import com.emm.mybest.testing.FixedClock
import com.emm.mybest.testing.MainDispatcherRule
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

private val LAST_OF_SEPTEMBER = LocalDate(2026, 9, 30)
private val FRIDAY = LocalDate(2026, 10, 23)
private val SATURDAY = LocalDate(2026, 10, 24)
private val MONDAY = LocalDate(2026, 10, 26)
private val WEDNESDAY = LocalDate(2026, 10, 28)
private val LIMITS = Limits(Money(100_00), drinks = 3, returnTime = LocalTime(2, 0))
private val KEPT = CheckIn(Money(80_00), drinks = 2, returnTime = LocalTime(1, 30), mood = null)
private val OVERSPENT = KEPT.copy(totalSpent = Money(210_50))

class PastOutingsStateTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun outing(id: Long, appDay: LocalDate, checkIn: CheckIn?) =
        Outing(id, appDay, OutingKind.PLANNED, LIMITS, checkIn)

    private fun TestScope.homeOn(
        appDay: LocalDate,
        outings: FakeOutingRepository = FakeOutingRepository(),
        dailyChecks: FakeDailyCheckRepository = FakeDailyCheckRepository(),
        goals: FakePurchaseGoalRepository = FakePurchaseGoalRepository(),
    ): PastOutingsState {
        val appDayClock = AppDayClock(FixedClock(appDay.atTime(15, 0).toInstant(TimeZone.UTC)), TimeZone.UTC)
        val useCases = HomeUseCasesFixture(outings = outings, dailyChecks = dailyChecks, goals = goals)
        val viewModel = HomeViewModel(useCases.build(appDayClock), appDayClock, HomeVisibleDestination())
        advanceUntilIdle()
        return checkNotNull(viewModel.state.value.pastOutings)
    }

    private fun TestScope.homeOn(appDay: LocalDate, vararg outings: Outing) =
        homeOn(appDay, FakeOutingRepository(outings.toList()))

    @Test
    fun `nothing is shown until the stored data arrives`() = runTest {
        val appDayClock = AppDayClock(FixedClock(FRIDAY.atTime(15, 0).toInstant(TimeZone.UTC)), TimeZone.UTC)

        val viewModel = HomeViewModel(HomeUseCasesFixture().build(appDayClock), appDayClock, HomeVisibleDestination())

        assertNull(viewModel.state.value.pastOutings)
    }

    @Test
    fun `the past evenings are listed newest first with the highest spend shown`() = runTest {
        val home = homeOn(MONDAY, outing(1, FRIDAY, KEPT), outing(2, SATURDAY, OVERSPENT))

        assertEquals(
            listOf(
                PastEvening.ClosedOuting(SATURDAY, outingId = 2, spent = Money(210_50), isRelapse = true),
                PastEvening.ClosedOuting(FRIDAY, outingId = 1, spent = Money(80_00), isRelapse = false),
            ),
            home.evenings,
        )
        assertEquals(Money(210_50), home.highestSpent)
    }

    @Test
    fun `the header counts the spend, the outings and the clean ends of the current month only`() = runTest {
        val outings = FakeOutingRepository(
            initialOutings = listOf(
                outing(1, LAST_OF_SEPTEMBER, OVERSPENT),
                outing(2, FRIDAY, KEPT),
                outing(3, SATURDAY, OVERSPENT),
            ),
            initialWonNights = listOf(WonNight(LocalDate(2026, 10, 17), estimatedCost = Money(90_00))),
        )

        assertEquals(
            MonthState(monthLabel = "Octubre", spentLabel = "S/ 290.50", outingCount = 2, cleanCount = 1),
            homeOn(MONDAY, outings).month,
        )
    }

    @Test
    fun `a new month starts at zero over the bands of the last one`() = runTest {
        val home = homeOn(LocalDate(2026, 11, 2), outing(1, FRIDAY, KEPT))

        assertEquals(MonthState("Noviembre", "S/ 0", outingCount = 0, cleanCount = 0), home.month)
        assertEquals(1, home.evenings.size)
    }

    @Test
    fun `the header shows the purchase goal when there is one`() = runTest {
        val goals = FakePurchaseGoalRepository(
            initialGoal = PurchaseGoal("Viaje a Cusco", Money(900_00)),
            initialContributions = listOf(GoalContribution(1, FRIDAY, Money(225_00))),
        )

        assertEquals(
            GoalState("Viaje a Cusco", contributedLabel = "S/ 225", priceLabel = "S/ 900", share = 0.25f),
            homeOn(MONDAY, goals = goals).goal,
        )
        assertNull(homeOn(MONDAY).goal)
    }

    @Test
    fun `Salgo hoy hides once the app day has a closed outing or a won night`() = runTest {
        val wonNight = FakeOutingRepository(initialWonNights = listOf(WonNight(FRIDAY, estimatedCost = null)))

        assertEquals(
            listOf(MainAction.GO_OUT, null, null),
            listOf(homeOn(FRIDAY), homeOn(FRIDAY, outing(1, FRIDAY, KEPT)), homeOn(FRIDAY, wonNight))
                .map { it.mainAction },
        )
    }

    @Test
    fun `during a live outing the main button is Tu noche`() = runTest {
        assertEquals(MainAction.LIVE_OUTING, homeOn(FRIDAY, outing(1, FRIDAY, checkIn = null)).mainAction)
    }

    @Test
    fun `the home wears the color of the live outing, and otherwise of the next one`() = runTest {
        val next = homeOn(SATURDAY, outing(4, FRIDAY, KEPT))
        val live = homeOn(SATURDAY, outing(4, FRIDAY, KEPT), outing(5, SATURDAY, checkIn = null))

        assertEquals(5L to 5L, next.outingNumber to live.outingNumber)
    }

    @Test
    fun `an outing of an earlier day without its check-in waits as an open wristband`() = runTest {
        val home = homeOn(WEDNESDAY, outing(1, FRIDAY, checkIn = null))

        assertEquals(WaitingCheckIn.OPEN_WRISTBAND, home.waitingCheckIn)
    }

    @Test
    fun `a weekend evening with nothing recorded asks about it the next day until it is answered`() = runTest {
        val answered = FakeOutingRepository(initialNoOutingAnswers = setOf(FRIDAY))

        assertEquals(
            WaitingCheckIn.UNANSWERED_EVENING to null,
            homeOn(SATURDAY).waitingCheckIn to homeOn(SATURDAY, answered).waitingCheckIn,
        )
    }

    @Test
    fun `after a relapse the checks count the days since then`() = runTest {
        val titles = listOf(SATURDAY, MONDAY).map { homeOn(it, outing(1, FRIDAY, OVERSPENT)).checksTitle }

        assertEquals(listOf(ChecksTitle.SinceRelapse(days = 1), ChecksTitle.SinceRelapse(days = 3)), titles)
    }

    @Test
    fun `the checks tell the return only on its day`() = runTest {
        val diet = FakeDailyCheckRepository(listOf(DailyCheck(MONDAY, DailyCheckType.DIET, isDone = true)))
        val outings = FakeOutingRepository(listOf(outing(1, FRIDAY, OVERSPENT)))

        assertEquals(
            listOf(ChecksTitle.Returned(days = 3), ChecksTitle.Today(DayOfWeek.TUESDAY)),
            listOf(MONDAY, MONDAY.plus(1, DateTimeUnit.DAY)).map { homeOn(it, outings, diet).checksTitle },
        )
    }

    @Test
    fun `on the day of the relapse, or without one, the checks are of today`() = runTest {
        val titles = listOf(OVERSPENT, KEPT).map { homeOn(FRIDAY, outing(1, FRIDAY, it)).checksTitle }

        assertEquals(List(2) { ChecksTitle.Today(DayOfWeek.FRIDAY) }, titles)
    }

    @Test
    fun `with no past evening the checks are of the other days`() = runTest {
        assertEquals(ChecksTitle.OtherDays, homeOn(MONDAY).checksTitle)
    }
}
