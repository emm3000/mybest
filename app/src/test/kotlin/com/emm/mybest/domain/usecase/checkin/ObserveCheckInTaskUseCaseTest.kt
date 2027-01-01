package com.emm.mybest.domain.usecase.checkin

import app.cash.turbine.test
import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.models.CheckIn
import com.emm.mybest.domain.models.Limits
import com.emm.mybest.domain.models.Outing
import com.emm.mybest.domain.models.OutingKind
import com.emm.mybest.domain.models.WonNight
import com.emm.mybest.domain.outing.ExpenseTotals
import com.emm.mybest.domain.outing.OutingExpense
import com.emm.mybest.testing.FakeOutingExpenseRepository
import com.emm.mybest.testing.FakeOutingRepository
import com.emm.mybest.testing.FixedClock
import com.emm.mybest.testing.MutableClock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Instant

private val LIMA = TimeZone.of("America/Lima")
private val FRIDAY = LocalDate(2026, 10, 23)
private val SATURDAY = LocalDate(2026, 10, 24)
private val SUNDAY = LocalDate(2026, 10, 25)
private val WEDNESDAY = LocalDate(2026, 10, 28)
private val EARLIER_FRIDAY = LocalDate(2026, 10, 16)
private val LIMITS = Limits(Money(150_00), drinks = 4, returnTime = LocalTime(1, 30))
private val MORNING = LocalTime(9, 0)

class ObserveCheckInTaskUseCaseTest {

    private fun useCase(
        repository: FakeOutingRepository,
        today: LocalDate,
        expenses: FakeOutingExpenseRepository = FakeOutingExpenseRepository(),
    ) = ObserveCheckInTaskUseCase(repository, expenses, AppDayClock(FixedClock(morningOf(today)), LIMA))

    private fun morningOf(day: LocalDate): Instant = LocalDateTime(day, MORNING).toInstant(LIMA)

    private fun plannedOn(appDay: LocalDate, id: Long = 1) =
        Outing(id, appDay, OutingKind.PLANNED, LIMITS, checkIn = null)

    @Test
    fun `asks for the check-in of a pending outing from the evening before`() = runTest {
        val outing = plannedOn(FRIDAY)

        val task = useCase(FakeOutingRepository(initialOutings = listOf(outing)), SATURDAY).invoke().first()

        assertEquals(CheckInTask.PendingOuting(outing, logged = null, isFromEveningBefore = true), task)
    }

    @Test
    fun `asks if the user went out on a weekend morning with no outing the evening before`() = runTest {
        val task = useCase(FakeOutingRepository(), SATURDAY).invoke().first()

        assertEquals(CheckInTask.AskUnplanned(FRIDAY), task)
    }

    @Test
    fun `still asks when the evening has only a won night`() = runTest {
        val repository = FakeOutingRepository(initialWonNights = listOf(WonNight(FRIDAY, Money(380_00))))

        val task = useCase(repository, SATURDAY).invoke().first()

        assertEquals(CheckInTask.AskUnplanned(FRIDAY), task)
    }

    @Test
    fun `does not ask again once the user answered no for the evening`() = runTest {
        val repository = FakeOutingRepository(initialNoOutingAnswers = setOf(FRIDAY))

        val task = useCase(repository, SATURDAY).invoke().first()

        assertEquals(CheckInTask.NoTask, task)
    }

    @Test
    fun `has no task on a weekday with no outings`() = runTest {
        val task = useCase(FakeOutingRepository(), WEDNESDAY).invoke().first()

        assertEquals(CheckInTask.NoTask, task)
    }

    @Test
    fun `puts a pending outing from an earlier week before the question`() = runTest {
        val outing = plannedOn(EARLIER_FRIDAY)

        val task = useCase(FakeOutingRepository(initialOutings = listOf(outing)), SATURDAY).invoke().first()

        assertEquals(CheckInTask.PendingOuting(outing, logged = null, isFromEveningBefore = false), task)
    }

    @Test
    fun `does not ask when the evening already has a completed outing`() = runTest {
        val done = plannedOn(FRIDAY).copy(checkIn = CheckIn(Money(90_00), 2, LocalTime(1, 0), mood = 4))

        val task = useCase(FakeOutingRepository(initialOutings = listOf(done)), SATURDAY).invoke().first()

        assertEquals(CheckInTask.NoTask, task)
    }

    @Test
    fun `does not offer the outing of the app day still in progress`() = runTest {
        val tonight = plannedOn(WEDNESDAY)

        val task = useCase(FakeOutingRepository(initialOutings = listOf(tonight)), WEDNESDAY).invoke().first()

        assertEquals(CheckInTask.NoTask, task)
    }

    @Test
    fun `a pending outing carries the sum of its expenses and the count of its drinks`() = runTest {
        val outing = plannedOn(FRIDAY)
        val expenses = FakeOutingExpenseRepository(
            mapOf(outing.id to listOf(expense(25_00, isDrink = true), expense(12_50), expense(25_00, isDrink = true))),
        )

        val task = useCase(FakeOutingRepository(listOf(outing)), SATURDAY, expenses).invoke().first()

        assertEquals(ExpenseTotals(Money(62_50), drinks = 2), (task as CheckInTask.PendingOuting).logged)
    }

    @Test
    fun `a pending outing stops being from the evening before when the next app day starts`() = runTest {
        val clock = MutableClock(morningOf(SATURDAY))
        val appDayClock = AppDayClock(clock, LIMA)
        val repository = FakeOutingRepository(listOf(plannedOn(FRIDAY)))

        ObserveCheckInTaskUseCase(repository, FakeOutingExpenseRepository(), appDayClock).invoke().test {
            assertEquals(true, (awaitItem() as CheckInTask.PendingOuting).isFromEveningBefore)
            clock.instant = morningOf(SUNDAY)
            appDayClock.noticeReturn()
            assertEquals(false, (awaitItem() as CheckInTask.PendingOuting).isFromEveningBefore)
            cancelAndIgnoreRemainingEvents()
        }
    }

    private fun expense(cents: Long, isDrink: Boolean = false) =
        OutingExpense(Money(cents), isDrink, loggedAt = morningOf(FRIDAY))
}
