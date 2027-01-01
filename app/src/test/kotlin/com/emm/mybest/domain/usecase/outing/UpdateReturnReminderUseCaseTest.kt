package com.emm.mybest.domain.usecase.outing

import com.emm.mybest.core.coroutines.attempt
import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.models.CheckIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

private val FRIDAY_AT_22_25 = SATURDAY_AT_02_00 - 3.hours - 35.minutes
private val SATURDAY_AT_01_25 = SATURDAY_AT_02_00 - 35.minutes
private val ARRIVAL = CheckIn(Money.ZERO, drinks = 0, returnTime = null, mood = null)

class UpdateReturnReminderUseCaseTest {

    private val fixture = ReturnReminderFixture()
    private val shownAt get() = fixture.notifier.shownAt

    @Test
    fun `it arrives 35 minutes before the return time`() = runTest {
        val evening = ReturnReminderFixture(LocalTime(23, 0))

        evening.update()
        evening.passTimeUntil(SATURDAY_AT_05_00)

        assertEquals(listOf(FRIDAY_AT_22_25), evening.notifier.shownAt)
    }

    @Test
    fun `a return time after midnight belongs to the day after the app day`() = runTest {
        fixture.update()
        fixture.passTimeUntil(SATURDAY_AT_05_00)

        assertEquals(listOf(SATURDAY_AT_01_25), shownAt)
    }

    @Test
    fun `with every alarm as late as Android allows it is at most 10 minutes late`() = runTest {
        (1..8).forEach { hoursBefore ->
            val outing = ReturnReminderFixture(plannedAt = SATURDAY_AT_01_25 - hoursBefore.hours)
            outing.update()
            outing.passTimeUntil(SATURDAY_AT_05_00, ::longestDelayAndroidAllows)

            val late = outing.notifier.shownAt.single() - SATURDAY_AT_01_25
            assertTrue("$late late", late in 0.minutes..10.minutes)
        }
    }

    @Test
    fun `planned with less than 35 minutes left there is none, and with 35 there is one`() = runTest {
        val late = ReturnReminderFixture(plannedAt = SATURDAY_AT_01_25 + 1.minutes)
        late.update()
        late.passTimeUntil(SATURDAY_AT_05_00)
        assertEquals(emptyList<Any>(), late.notifier.shownAt)

        val justInTime = ReturnReminderFixture(plannedAt = SATURDAY_AT_01_25)
        justInTime.update()
        justInTime.passTimeUntil(SATURDAY_AT_05_00, latenessOf = { 1.minutes })
        assertEquals(listOf(SATURDAY_AT_01_25 + 1.minutes), justInTime.notifier.shownAt)
    }

    @Test
    fun `there is one per outing, also when the clock moves back after it`() = runTest {
        fixture.update()
        fixture.passTimeUntil(SATURDAY_AT_01_25)
        fixture.update()

        fixture.clock.instant -= 1.hours
        fixture.update()
        fixture.passTimeUntil(SATURDAY_AT_05_00)

        assertEquals(listOf(SATURDAY_AT_01_25), shownAt)
    }

    @Test
    fun `it says the money left when it fires`() = runTest {
        fixture.update()
        fixture.expenses.add(LIVE.id, DRINK)

        fixture.passTimeUntil(SATURDAY_AT_01_25)

        assertEquals(Money(75_00), fixture.notifier.onScreen?.moneyLeft)
    }

    @Test
    fun `after the cut it does not fire, not even with its alarm already on the way`() = runTest {
        fixture.update()
        fixture.outings.saveCheckIn(LIVE.id, ARRIVAL)

        fixture.passTimeUntil(SATURDAY_AT_05_00)

        assertEquals(emptyList<Any>(), shownAt)
    }

    @Test
    fun `the cut cancels its alarm and removes the one on screen`() = runTest {
        backgroundScope.launch { fixture.sync() }
        runCurrent()
        assertNotNull(fixture.alarm.at)
        fixture.passTimeUntil(SATURDAY_AT_01_25)
        assertNotNull(fixture.notifier.onScreen)

        fixture.outings.saveCheckIn(LIVE.id, ARRIVAL)
        runCurrent()

        assertNull(fixture.alarm.at)
        assertNull(fixture.notifier.onScreen)
    }

    @Test
    fun `after 05_00 the outing is no longer live, so nothing more fires and the one on screen goes away`() = runTest {
        fixture.update()
        fixture.passTimeUntil(SATURDAY_AT_05_00)
        assertNotNull(fixture.notifier.onScreen)

        fixture.update()

        assertNull(fixture.notifier.onScreen)
        assertEquals(listOf(SATURDAY_AT_01_25), shownAt)
    }

    @Test
    fun `after a reboot it is scheduled again`() = runTest {
        fixture.update()

        fixture.reboot(offFor = 2.minutes)
        fixture.passTimeUntil(SATURDAY_AT_05_00)

        assertEquals(listOf(SATURDAY_AT_01_25), shownAt)
    }

    @Test
    fun `with the phone off at its time it arrives on the next start, unless the return time passed`() = runTest {
        fixture.update()
        fixture.reboot(offFor = 4.hours + 40.minutes)
        assertEquals(listOf(SATURDAY_AT_01_25 + 15.minutes), shownAt)

        val offTooLong = ReturnReminderFixture()
        offTooLong.update()
        offTooLong.reboot(offFor = 5.hours)
        assertEquals(emptyList<Any>(), offTooLong.notifier.shownAt)
    }

    @Test
    fun `when the outing cannot be read as its alarm fires it tries again in time`() = runTest {
        fixture.update()
        fixture.passTimeUntil(SATURDAY_AT_01_25 - 1.minutes)
        fixture.outings.isReadable = false
        fixture.passTimeUntil(SATURDAY_AT_01_25 + 1.minutes, ::longestDelayAndroidAllows)
        fixture.outings.isReadable = true

        fixture.passTimeUntil(SATURDAY_AT_05_00, ::longestDelayAndroidAllows)

        val late = shownAt.single() - SATURDAY_AT_01_25
        assertTrue("$late late", late in 0.minutes..10.minutes)
    }

    @Test
    fun `without a reminder to wait for, an outing that cannot be read sets no alarm`() = runTest {
        fixture.outings.isReadable = false

        attempt { fixture.update() }

        assertNull(fixture.alarm.at)
    }

    @Test
    fun `a change of clock or time zone moves it to the new return time`() = runTest {
        fixture.update()
        fixture.clock.instant += 1.hours
        fixture.update()
        fixture.timeZone = TimeZone.of("America/Denver")
        fixture.update()

        fixture.passTimeUntil(SATURDAY_AT_05_00)

        assertEquals(listOf(SATURDAY_AT_01_25 + 2.hours), shownAt)
    }
}
