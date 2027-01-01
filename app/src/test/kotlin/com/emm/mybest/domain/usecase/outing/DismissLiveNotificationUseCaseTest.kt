package com.emm.mybest.domain.usecase.outing

import com.emm.mybest.testing.FixedClock
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.time.Duration.Companion.hours

private val SATURDAY = LocalDate(2026, 11, 7)
private val NEXT_OUTING = LIVE.copy(id = 8, appDay = SATURDAY)
private val SATURDAY_AT_21_00 = FixedClock(SATURDAY_AT_02_00 + 19.hours)

class DismissLiveNotificationUseCaseTest {

    private val fixture = LiveNotificationFixture(listOf(LIVE, NEXT_OUTING), logged = listOf(DRINK))
    private val notifier = fixture.notifier

    @Test
    fun `once dismissed, a new drink does not bring it back`() = runTest {
        val process = fixture.startProcess()
        process.syncIn(this)
        process.dismiss(FRIDAY)

        fixture.expenses.add(LIVE.id, DRINK)
        runCurrent()

        assertNull(notifier.shown)
    }

    @Test
    fun `once dismissed, a new process does not bring it back`() = runTest {
        fixture.startProcess().dismiss(FRIDAY)

        fixture.startProcess().syncIn(this)

        assertEquals(listOf(null, null), notifier.history)
    }

    @Test
    fun `a drink and the dismissal arriving in any order leave it dismissed`() = runTest {
        val process = fixture.startProcess()

        process.logDrink()
        process.dismiss(FRIDAY)
        assertNull(notifier.shown)

        process.logDrink()
        assertNull(notifier.shown)
    }

    @Test
    fun `the next outing gets its own, also when the one of the night before is dismissed late`() = runTest {
        fixture.startProcess().dismiss(FRIDAY)
        val nextNight = fixture.startProcess(SATURDAY_AT_21_00)

        nextNight.syncIn(this)
        assertEquals(NEXT_OUTING.id, notifier.shown?.id)

        nextNight.dismiss(FRIDAY)
        assertEquals(NEXT_OUTING.id, notifier.shown?.id)
    }
}
