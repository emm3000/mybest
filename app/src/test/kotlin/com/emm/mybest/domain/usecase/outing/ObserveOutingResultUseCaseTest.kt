package com.emm.mybest.domain.usecase.outing

import app.cash.turbine.test
import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.models.CheckIn
import com.emm.mybest.domain.models.DailyCheck
import com.emm.mybest.domain.models.DailyCheckType
import com.emm.mybest.domain.outing.CostliestHour
import com.emm.mybest.domain.outing.OutingExpense
import com.emm.mybest.domain.outing.OutingResult
import com.emm.mybest.domain.usecase.relapse.ObserveRelapsesUseCase
import com.emm.mybest.domain.usecase.relapse.ObserveReturnTimesUseCase
import com.emm.mybest.testing.FakeDailyCheckRepository
import com.emm.mybest.testing.FakeOutingExpenseRepository
import com.emm.mybest.testing.FakeOutingRepository
import com.emm.mybest.testing.FakeSetupRepository
import com.emm.mybest.testing.FixedClock
import com.emm.mybest.testing.VirtualTimeClock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toInstant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.time.Clock

private val SATURDAY = LocalDate(2026, 11, 7)
private val SUNDAY = LocalDate(2026, 11, 8)
private val SUNDAY_NIGHT = LocalDateTime(SUNDAY, LocalTime(21, 0)).toInstant(LIMA)
private val OVER_THE_MONEY = LIVE.copy(checkIn = CheckIn(Money(150_00), drinks = 2, LocalTime(1, 30), mood = null))

class ObserveOutingResultUseCaseTest {

    private suspend fun resultWith(
        logged: List<OutingExpense> = emptyList(),
        checks: List<DailyCheck> = emptyList(),
    ): OutingResult {
        val clock = AppDayClock(FixedClock(SUNDAY_NIGHT), LIMA)
        val outings = FakeOutingRepository(initialOutings = listOf(OVER_THE_MONEY))
        val observeResult = ObserveOutingResultUseCase(
            outings,
            FakeOutingExpenseRepository(mapOf(OVER_THE_MONEY.id to logged)),
            ObserveReturnTimesUseCase(
                ObserveRelapsesUseCase(outings, FakeSetupRepository()),
                FakeDailyCheckRepository(checks),
                clock,
            ),
            clock,
        )
        return observeResult(OVER_THE_MONEY.id).first()
    }

    private fun spentAt(date: LocalDate, hour: Int, minute: Int, soles: Long) = OutingExpense(
        amount = Money(soles * Money.CENTS_PER_SOL),
        isDrink = false,
        loggedAt = LocalDateTime(date, LocalTime(hour, minute)).toInstant(LIMA),
    )

    private fun observeCut(clock: Clock, returnTime: LocalTime?): Flow<OutingResult> {
        val appDayClock = AppDayClock(clock, LIMA)
        val cut = LIVE.copy(checkIn = CheckIn(Money(60_00), drinks = 2, returnTime, mood = null))
        val outings = FakeOutingRepository(initialOutings = listOf(cut))
        val relapses = ObserveRelapsesUseCase(outings, FakeSetupRepository())
        val returnTimes = ObserveReturnTimesUseCase(relapses, FakeDailyCheckRepository(), appDayClock)
        return ObserveOutingResultUseCase(outings, FakeOutingExpenseRepository(), returnTimes, appDayClock)(cut.id)
    }

    @Test
    fun `the arrival can be shared during the app day of the outing`() = runTest {
        val result = observeCut(FixedClock(SATURDAY_AT_02_00), LocalTime(0, 30)).first()

        assertEquals(LocalTime(0, 30), result.arrivalToShare)
    }

    @Test
    fun `the arrival cannot be shared once the next app day starts`() = runTest {
        val result = observeCut(FixedClock(SATURDAY_AT_05_00), LocalTime(0, 30)).first()

        assertNull(result.arrivalToShare)
    }

    @Test
    fun `a cut that saved no return time leaves no arrival to share`() = runTest {
        val result = observeCut(FixedClock(SATURDAY_AT_02_00), returnTime = null).first()

        assertNull(result.arrivalToShare)
    }

    @Test
    fun `the arrival stops being offered when the app day ends with the result open`() = runTest {
        val clock = VirtualTimeClock(SATURDAY_AT_02_00, this)

        observeCut(clock, LocalTime(0, 30)).map { it.arrivalToShare }.distinctUntilChanged().test {
            assertEquals(LocalTime(0, 30), awaitItem())
            assertNull(awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `the most expensive hour is the one with the highest sum`() = runTest {
        val logged = listOf(
            spentAt(FRIDAY, hour = 22, minute = 15, soles = 40),
            spentAt(FRIDAY, hour = 23, minute = 5, soles = 25),
            spentAt(FRIDAY, hour = 23, minute = 50, soles = 30),
        )

        assertEquals(
            CostliestHour(start = LocalTime(23, 0), end = LocalTime(0, 0), spent = Money(55_00)),
            resultWith(logged).costliestHour,
        )
    }

    @Test
    fun `there is no most expensive hour when every expense falls in one hour`() = runTest {
        val logged = listOf(
            spentAt(FRIDAY, hour = 23, minute = 5, soles = 25),
            spentAt(FRIDAY, hour = 23, minute = 50, soles = 30),
        )

        assertNull(resultWith(logged).costliestHour)
    }

    @Test
    fun `there is no most expensive hour when two hours tie for the highest`() = runTest {
        val logged = listOf(
            spentAt(FRIDAY, hour = 22, minute = 15, soles = 30),
            spentAt(FRIDAY, hour = 23, minute = 5, soles = 30),
            spentAt(SATURDAY, hour = 1, minute = 0, soles = 10),
        )

        assertNull(resultWith(logged).costliestHour)
    }

    @Test
    fun `the days to return count up to the first day with diet done and no alcohol recorded`() = runTest {
        val checks = listOf(
            DailyCheck(SATURDAY, DailyCheckType.ALCOHOL, isDone = true),
            DailyCheck(SATURDAY, DailyCheckType.DIET, isDone = true),
            DailyCheck(SUNDAY, DailyCheckType.DIET, isDone = true),
        )

        assertEquals(2, resultWith(checks = checks).daysToReturn)
    }

    @Test
    fun `there are no days to return while no day counts as the return`() = runTest {
        assertNull(resultWith(checks = emptyList()).daysToReturn)
    }
}
