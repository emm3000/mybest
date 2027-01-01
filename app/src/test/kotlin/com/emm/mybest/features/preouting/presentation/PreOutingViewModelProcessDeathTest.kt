package com.emm.mybest.features.preouting.presentation

import androidx.lifecycle.SavedStateHandle
import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.testing.FakeOutingRepository
import com.emm.mybest.testing.FixedClock
import com.emm.mybest.testing.MainDispatcherRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toInstant
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class PreOutingViewModelProcessDeathTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val outings = FakeOutingRepository()
    private val savedState = SavedStateHandle()

    @Test
    fun `the three limits come back after a process death`() = runTest {
        chooseLimits(open(preOutingViewModel(outings, savedState = savedState)))

        val reopened = open(preOutingViewModel(outings, savedState = savedState.afterProcessDeath()))

        assertEquals(CHOSEN_LIMITS, undecided(reopened)?.limits)
    }

    @Test
    fun `a wristband put on after a process death has the limits the user chose`() = runTest {
        chooseLimits(open(preOutingViewModel(outings, savedState = savedState)))
        val reopened = open(preOutingViewModel(outings, savedState = savedState.afterProcessDeath()))

        send(reopened, PreOutingIntent.OnPutOnWristbandClick)

        assertEquals(CHOSEN_LIMITS, outings.observeAll().first().single().limits)
    }

    @Test
    fun `the limits of Friday still come back at 04_59`() = runTest {
        chooseLimits(open(preOutingViewModel(outings, savedState = savedState)))

        assertEquals(FRIDAY to CHOSEN_LIMITS, reopenOnSaturdayAt(LocalTime(4, 59)))
    }

    @Test
    fun `the limits of Friday do not come back at 05_00`() = runTest {
        chooseLimits(open(preOutingViewModel(outings, savedState = savedState)))

        assertEquals(SATURDAY to FIRST_TIME_LIMITS, reopenOnSaturdayAt(LocalTime(5, 0)))
    }

    private fun TestScope.reopenOnSaturdayAt(time: LocalTime) = undecided(
        open(
            preOutingViewModel(
                outings,
                clock = AppDayClock(FixedClock(LocalDateTime(SATURDAY, time).toInstant(LIMA)), LIMA),
                savedState = savedState.afterProcessDeath(),
            ),
        ),
    )?.let { it.appDay to it.limits }
}
