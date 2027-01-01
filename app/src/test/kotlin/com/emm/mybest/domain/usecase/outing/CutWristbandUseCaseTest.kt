package com.emm.mybest.domain.usecase.outing

import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.models.CheckIn
import com.emm.mybest.domain.models.DailyCheck
import com.emm.mybest.domain.models.DailyCheckType
import com.emm.mybest.domain.outing.OutingExpense
import com.emm.mybest.testing.FakeDailyCheckRepository
import com.emm.mybest.testing.FakeOutingExpenseRepository
import com.emm.mybest.testing.FakeOutingRepository
import com.emm.mybest.testing.FakeOutingTransaction
import com.emm.mybest.testing.FixedClock
import com.emm.mybest.testing.MutableClock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toInstant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Clock

private val SATURDAY = LocalDate(2026, 11, 7)

class CutWristbandUseCaseTest {

    private val dailyChecks = FakeDailyCheckRepository(listOf(DailyCheck(FRIDAY, DailyCheckType.ALCOHOL, false)))
    private val outings = FakeOutingRepository(initialOutings = listOf(LIVE), dailyChecks = dailyChecks)

    private fun useCase(
        logged: List<OutingExpense> = emptyList(),
        clock: Clock = FixedClock(SATURDAY_AT_02_00),
    ) = CutWristbandUseCase(
        outings,
        FakeOutingExpenseRepository(mapOf(LIVE.id to logged)),
        FakeOutingTransaction(),
        AppDayClock(clock, LIMA),
    )

    private suspend fun savedCheckIn(): CheckIn? = outings.observeAll().first().single().checkIn

    private suspend fun fridayChecks(): List<DailyCheck> = dailyChecks.observeRange(FRIDAY, FRIDAY).first()

    private suspend fun returnTimeSavedAt(date: LocalDate, hour: Int, minute: Int): LocalTime? {
        val uncut = FakeOutingRepository(initialOutings = listOf(LIVE))
        val clock = FixedClock(LocalDateTime(date, LocalTime(hour, minute)).toInstant(LIMA))
        CutWristbandUseCase(uncut, FakeOutingExpenseRepository(), FakeOutingTransaction(), AppDayClock(clock, LIMA))()
        return checkNotNull(uncut.observeAll().first().single().checkIn).returnTime
    }

    @Test
    fun `the cut saves the sum spent, the drinks, the local time and no mood`() = runTest {
        val result = useCase(logged = listOf(DRINK, TAXI, DRINK))()

        assertEquals(CutWristbandResult.Cut(LIVE.id), result)
        assertEquals(CheckIn(Money(62_50), drinks = 2, returnTime = LocalTime(2, 0), mood = null), savedCheckIn())
    }

    @Test
    fun `a cut with a drink logged records alcohol as drank`() = runTest {
        useCase(logged = listOf(DRINK))()

        assertEquals(listOf(DailyCheck(FRIDAY, DailyCheckType.ALCOHOL, isDone = true)), fridayChecks())
    }

    @Test
    fun `with nothing logged it closes with zero soles and zero drinks`() = runTest {
        useCase()()

        assertEquals(CheckIn(Money.ZERO, drinks = 0, returnTime = LocalTime(2, 0), mood = null), savedCheckIn())
        assertEquals(listOf(DailyCheck(FRIDAY, DailyCheckType.ALCOHOL, isDone = false)), fridayChecks())
    }

    @Test
    fun `it closes once, and a second cut changes nothing`() = runTest {
        val clock = MutableClock(SATURDAY_AT_01_00)
        val cut = useCase(clock = clock)
        cut()

        clock.instant = SATURDAY_AT_02_00
        val second = cut()

        assertEquals(CutWristbandResult.NoLiveOuting, second)
        assertEquals(LocalTime(1, 0), savedCheckIn()?.returnTime)
    }

    @Test
    fun `from 05_00 on nothing is saved`() = runTest {
        val result = useCase(logged = listOf(DRINK), clock = FixedClock(SATURDAY_AT_05_00))()

        assertEquals(CutWristbandResult.NoLiveOuting, result)
        assertNull(savedCheckIn())
        assertEquals(listOf(DailyCheck(FRIDAY, DailyCheckType.ALCOHOL, isDone = false)), fridayChecks())
    }

    @Test
    fun `a cut from 05_00 to 17_59 saves no return time`() = runTest {
        assertEquals(
            listOf(null, null, LocalTime(18, 0), LocalTime(4, 59)),
            listOf(
                returnTimeSavedAt(FRIDAY, 5, 0),
                returnTimeSavedAt(FRIDAY, 17, 59),
                returnTimeSavedAt(FRIDAY, 18, 0),
                returnTimeSavedAt(SATURDAY, 4, 59),
            ),
        )
    }

    @Test
    fun `two drinks of 17 digits never make the cut save a negative total`() = runTest {
        val expenses = FakeOutingExpenseRepository()
        val clock = AppDayClock(FixedClock(SATURDAY_AT_02_00), LIMA)
        val logExpense = LogOutingExpenseUseCase(outings, expenses, FakeOutingTransaction(), clock)
        val seventeenDigits = checkNotNull(Money.parseOrNull("90000000000000000"))

        repeat(2) { logExpense(seventeenDigits, isDrink = true) }
        CutWristbandUseCase(outings, expenses, FakeOutingTransaction(), clock)()

        val spent = savedCheckIn()?.totalSpent
        assertTrue("stored total: $spent", spent == null || !spent.isNegative)
    }

    @Test
    fun `an expense logged after the cut is refused`() = runTest {
        useCase()()
        val expenses = FakeOutingExpenseRepository()
        val clock = AppDayClock(FixedClock(SATURDAY_AT_02_00), LIMA)

        val logExpense = LogOutingExpenseUseCase(outings, expenses, FakeOutingTransaction(), clock)
        val result = logExpense(Money(25_00), isDrink = true)

        assertEquals(LogOutingExpenseResult.NoLiveOuting, result)
        assertEquals(emptyMap<Long, List<OutingExpense>>(), expenses.stored)
    }
}
