package com.emm.mybest.domain.usecase.outing

import com.emm.mybest.testing.FixedClock
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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

    @Test
    fun `swiped while the database is closed by a restore, it does not hide the next outing of that night`() = runTest {
        fixture.outings.isReadable = false

        val swipe = runCatching { fixture.startProcess().dismiss(FRIDAY) }

        assertTrue(swipe.isFailure)
        assertFalse(fixture.dismissals.isDismissed(FRIDAY))
    }

    @Test
    fun `an old one swiped with no live outing of that day does not hide the next outing of that night`() = runTest {
        fixture.outings.replaceWith(emptyList())
        fixture.startProcess().dismiss(FRIDAY)

        fixture.outings.recordPlanned(FRIDAY, LIMITS)
        fixture.startProcess().syncIn(this)

        assertEquals(FRIDAY, notifier.shown?.appDay)
    }
}
