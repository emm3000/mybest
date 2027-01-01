package com.emm.mybest.domain.usecase.checkin

import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.models.CheckIn
import com.emm.mybest.domain.models.Limits
import com.emm.mybest.domain.models.Outing
import com.emm.mybest.domain.models.OutingKind
import com.emm.mybest.testing.FakeOutingRepository
import com.emm.mybest.testing.FixedClock
import com.emm.mybest.testing.VirtualTimeClock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Clock
import kotlin.time.Instant

private val FRIDAY = LocalDate(2026, 10, 23)
private val FRIDAY_NIGHT = Instant.parse("2026-10-23T23:00:00Z")
private val SATURDAY_MORNING = Instant.parse("2026-10-24T09:00:00Z")
private val LIMITS = Limits(Money(150_00), drinks = 4, returnTime = LocalTime(1, 30))
private val CHECK_IN = CheckIn(Money(90_00), drinks = 3, returnTime = LocalTime(1, 0), mood = 4)

class ObserveHasPendingCheckInUseCaseTest {

    private fun observeHasPending(vararg outings: Outing, clock: Clock = FixedClock(SATURDAY_MORNING)) =
        ObserveHasPendingCheckInUseCase(
            FakeOutingRepository(initialOutings = outings.toList()),
            AppDayClock(clock, TimeZone.UTC),
        )()

    private fun plannedOuting(checkIn: CheckIn?) = Outing(1, FRIDAY, OutingKind.PLANNED, LIMITS, checkIn)

    @Test
    fun `no outings leave nothing pending`() = runTest {
        assertFalse(observeHasPending().first())
    }

    @Test
    fun `an outing of an earlier app day without a check-in is pending`() = runTest {
        assertTrue(observeHasPending(plannedOuting(checkIn = null)).first())
    }

    @Test
    fun `an outing with a check-in is not pending`() = runTest {
        assertFalse(observeHasPending(plannedOuting(CHECK_IN)).first())
    }

    @Test
    fun `the outing of today is not pending`() = runTest {
        assertFalse(observeHasPending(plannedOuting(checkIn = null), clock = FixedClock(FRIDAY_NIGHT)).first())
    }

    @Test
    fun `the outing of today becomes pending when its app day ends`() = runTest {
        val clock = VirtualTimeClock(FRIDAY_NIGHT, this)

        val emitted = observeHasPending(plannedOuting(checkIn = null), clock = clock).take(2).toList()

        assertEquals(listOf(false, true), emitted)
    }
}
