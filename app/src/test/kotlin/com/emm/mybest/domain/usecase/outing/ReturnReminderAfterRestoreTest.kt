package com.emm.mybest.domain.usecase.outing

import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

private val AT_20_00 = LocalTime(20, 0)
private val AT_02_00 = LocalTime(2, 0)
private val FRIDAY_AT_19_00 = FRIDAY_AT_21_00 - 2.hours
private val FRIDAY_AT_19_25 = FRIDAY_AT_19_00 + 25.minutes
private val FRIDAY_AT_19_30 = FRIDAY_AT_19_00 + 30.minutes
private val SATURDAY_AT_01_25 = SATURDAY_AT_02_00 - 35.minutes
private val SATURDAY_AT_01_30 = SATURDAY_AT_02_00 - 30.minutes

class ReturnReminderAfterRestoreTest {

    private val early = ReturnReminderFixture(AT_20_00, plannedAt = FRIDAY_AT_19_00)

    @Test
    fun `an outing planned after a restore has its own reminder, also when the lost one had been reminded`() = runTest {
        early.update()
        early.passTimeUntil(FRIDAY_AT_19_30)

        early.restoreBackupWith()
        early.plan(AT_02_00)
        early.passTimeUntil(SATURDAY_AT_05_00)

        assertEquals(listOf(FRIDAY_AT_19_25, SATURDAY_AT_01_25), early.notifier.shownAt)
    }

    @Test
    fun `an outing planned too late after a restore has none, also when the lost one was waiting for its own`() = runTest {
        val late = ReturnReminderFixture(AT_02_00)
        late.update()

        late.restoreBackupWith()
        late.clock.instant = SATURDAY_AT_01_30
        late.plan(AT_02_00)
        late.passTimeUntil(SATURDAY_AT_05_00)

        assertEquals(emptyList<Any>(), late.notifier.shownAt)
    }

    @Test
    fun `a live outing that comes with the backup is reminded at its own time, and the old one leaves the screen`() = runTest {
        early.update()
        early.passTimeUntil(FRIDAY_AT_19_30)

        early.restoreBackupWith(LIVE)
        assertNull(early.notifier.onScreen)
        early.passTimeUntil(SATURDAY_AT_05_00)

        assertEquals(listOf(FRIDAY_AT_19_25, SATURDAY_AT_01_25), early.notifier.shownAt)
    }

    @Test
    fun `a live outing that comes with the backup in its last 35 minutes is not reminded again`() = runTest {
        early.update()
        early.passTimeUntil(FRIDAY_AT_19_30)

        early.restoreBackupWith(LIVE.copy(limits = LIMITS.copy(returnTime = AT_20_00)))
        early.passTimeUntil(SATURDAY_AT_05_00)

        assertEquals(listOf(FRIDAY_AT_19_25), early.notifier.shownAt)
    }
}
