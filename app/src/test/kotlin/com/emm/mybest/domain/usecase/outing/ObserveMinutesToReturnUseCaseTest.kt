package com.emm.mybest.domain.usecase.outing

import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.testing.FixedClock
import com.emm.mybest.testing.VirtualTimeClock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

private val RETURN_TIME = LocalTime(2, 0)

class ObserveMinutesToReturnUseCaseTest {

    private suspend fun minutesAt(now: Instant): Int =
        ObserveMinutesToReturnUseCase(AppDayClock(FixedClock(now), LIMA))(FRIDAY, RETURN_TIME).first()

    @Test
    fun `counts down the minutes left every minute`() = runTest {
        val clock = AppDayClock(VirtualTimeClock(SATURDAY_AT_01_00, this), LIMA)

        val minutes = ObserveMinutesToReturnUseCase(clock)(FRIDAY, RETURN_TIME).take(3).toList()

        assertEquals(listOf(60, 59, 58), minutes)
    }

    @Test
    fun `a started minute still counts as left`() = runTest {
        assertEquals(1, minutesAt(SATURDAY_AT_02_00 - 30.seconds))
    }

    @Test
    fun `no minute is left from the return time on, even past 05_00`() = runTest {
        assertEquals(0, minutesAt(SATURDAY_AT_02_00))
        assertEquals(-10, minutesAt(SATURDAY_AT_02_00 + 10.minutes))
        assertEquals(-180, minutesAt(SATURDAY_AT_05_00))
    }
}
