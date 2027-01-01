package com.emm.mybest.domain.usecase.outing

import com.emm.mybest.domain.models.CheckIn
import com.emm.mybest.testing.VirtualTimeClock
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

class SyncLiveNotificationUseCaseTest {

    private val fixture = LiveNotificationFixture()
    private val notifier = fixture.notifier

    @Test
    fun `it is posted during a live outing and follows what is logged`() = runTest {
        fixture.startProcess().syncIn(this)
        assertEquals(LIMITS.money, notifier.shown?.moneyLeft)

        fixture.expenses.add(LIVE.id, DRINK)
        runCurrent()

        assertEquals(listOf(DRINK), notifier.shown?.expenses)
    }

    @Test
    fun `it is removed at the cut`() = runTest {
        fixture.startProcess().syncIn(this)
        assertNotNull(notifier.shown)

        fixture.outings.saveCheckIn(LIVE.id, CheckIn(DRINK.amount, drinks = 1, returnTime = null, mood = null))
        runCurrent()

        assertNull(notifier.shown)
    }

    @Test
    fun `it is removed at 05_00 and not a minute before`() = runTest {
        fixture.startProcess(VirtualTimeClock(SATURDAY_AT_02_00, this)).syncIn(this)

        advanceTimeBy(3.hours - 1.minutes)
        runCurrent()
        assertNotNull(notifier.shown)

        advanceTimeBy(1.minutes)
        runCurrent()
        assertNull(notifier.shown)
    }
}
