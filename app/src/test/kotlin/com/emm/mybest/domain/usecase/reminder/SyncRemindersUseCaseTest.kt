package com.emm.mybest.domain.usecase.reminder

import com.emm.mybest.domain.models.Setup
import com.emm.mybest.domain.reminder.CheckInReminderScheduler
import com.emm.mybest.domain.reminder.DebtReminderScheduler
import com.emm.mybest.domain.reminder.PreOutingReminderScheduler
import com.emm.mybest.domain.reminder.ReminderRecovery
import com.emm.mybest.domain.reminder.ReminderScheduler
import com.emm.mybest.domain.reminder.ReminderSchedulers
import com.emm.mybest.domain.reminder.WeekendReminderSchedulers
import com.emm.mybest.domain.reminder.WeightReminderScheduler
import com.emm.mybest.domain.repository.SetupRepository
import com.emm.mybest.testing.FakeSetupRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test

private val EVENING = LocalTime(19, 0)
private val LATE_EVENING = LocalTime(21, 0)
private val MORNING = LocalTime(10, 0)

private abstract class RecordingScheduler : ReminderScheduler {
    val calls = mutableListOf<LocalTime?>()
    val recovered = mutableListOf<LocalTime>()
    var failure: Exception? = null

    override suspend fun schedule(time: LocalTime, canJobBeLost: Boolean) {
        failure?.let { throw it }
        calls += time
        if (canJobBeLost) recovered += time
    }

    override suspend fun cancel() {
        calls += null
    }
}

private class RecordingPreOutingScheduler : RecordingScheduler(), PreOutingReminderScheduler

private class RecordingCheckInScheduler : RecordingScheduler(), CheckInReminderScheduler

private class RecordingDebtScheduler : RecordingScheduler(), DebtReminderScheduler

private class RecordingWeightScheduler : WeightReminderScheduler {
    val calls = mutableListOf<Pair<DayOfWeek, LocalTime>?>()
    val recovered = mutableListOf<Pair<DayOfWeek, LocalTime>>()

    override suspend fun schedule(day: DayOfWeek, time: LocalTime, canJobBeLost: Boolean) {
        calls += day to time
        if (canJobBeLost) recovered += day to time
    }

    override suspend fun cancel() {
        calls += null
    }
}

private val LIMA = TimeZone.of("America/Lima")
private val MADRID = TimeZone.of("Europe/Madrid")

private val WEIGH_IN = Setup(weighInDay = DayOfWeek.FRIDAY, weighInReminderTime = MORNING)

private val EVERY_REMINDER = WEIGH_IN.copy(
    preOutingReminderTime = EVENING,
    checkInReminderTime = MORNING,
    debtReminderTime = LATE_EVENING,
)

private class SetupUnreadableOnce(private val repository: FakeSetupRepository) : SetupRepository by repository {
    private var reads = 0
    private val remindersOfOneSync = 4

    override fun observe(): Flow<Setup> = flow {
        if (reads++ < remindersOfOneSync) error("the setup cannot be read")
        repository.observe().collect(::emit)
    }
}

class SyncRemindersUseCaseTest {

    private val repository = FakeSetupRepository()
    private val preOuting = RecordingPreOutingScheduler()
    private val checkIn = RecordingCheckInScheduler()
    private val weighIn = RecordingWeightScheduler()
    private val debt = RecordingDebtScheduler()

    private val recovery = ReminderRecovery { true }
    private val logged = mutableListOf<Throwable>()
    private var timeZone = LIMA

    private fun TestScope.startSync(setups: SetupRepository = repository) {
        backgroundScope.launch {
            SyncRemindersUseCase(
                setups,
                ReminderSchedulers(WeekendReminderSchedulers(preOuting, checkIn), weighIn, debt),
                recovery,
                { timeZone },
                logged::add,
            )()
        }
        runCurrent()
    }

    private fun TestScope.returnToTheApp() {
        recovery.noticeResume()
        runCurrent()
    }

    private suspend fun TestScope.save(setup: Setup) {
        repository.save(setup)
        runCurrent()
    }

    @Test
    fun `schedules the pre-outing reminder when its time is set`() = runTest {
        startSync()

        save(Setup(preOutingReminderTime = EVENING))

        assertEquals(listOf<LocalTime?>(null, EVENING), preOuting.calls)
    }

    @Test
    fun `cancels the pre-outing reminder when its time is cleared`() = runTest {
        startSync()
        save(Setup(preOutingReminderTime = EVENING))

        save(Setup(preOutingReminderTime = null))

        assertEquals(listOf<LocalTime?>(null, EVENING, null), preOuting.calls)
    }

    @Test
    fun `schedules again with the new time when the time changes`() = runTest {
        startSync()
        save(Setup(preOutingReminderTime = EVENING))

        save(Setup(preOutingReminderTime = LATE_EVENING))

        assertEquals(listOf<LocalTime?>(null, EVENING, LATE_EVENING), preOuting.calls)
    }

    @Test
    fun `schedules the check-in reminder when its time is set`() = runTest {
        startSync()

        save(Setup(checkInReminderTime = MORNING))

        assertEquals(listOf<LocalTime?>(null, MORNING), checkIn.calls)
    }

    @Test
    fun `does not reschedule on an unrelated setup change`() = runTest {
        startSync()
        save(Setup(preOutingReminderTime = EVENING, checkInReminderTime = MORNING))

        save(Setup(preOutingReminderTime = EVENING, checkInReminderTime = MORNING, monthlyOutingLimit = 4))

        assertEquals(listOf<LocalTime?>(null, EVENING), preOuting.calls)
        assertEquals(listOf<LocalTime?>(null, MORNING), checkIn.calls)
    }

    @Test
    fun `changing the pre-outing time leaves the check-in reminder alone`() = runTest {
        startSync()
        save(Setup(preOutingReminderTime = EVENING, checkInReminderTime = MORNING))

        save(Setup(preOutingReminderTime = LATE_EVENING, checkInReminderTime = MORNING))

        assertEquals(listOf<LocalTime?>(null, MORNING), checkIn.calls)
    }

    @Test
    fun `schedules the weigh-in reminder on its day and time`() = runTest {
        startSync()

        save(WEIGH_IN)

        assertEquals(listOf(null, DayOfWeek.FRIDAY to MORNING), weighIn.calls)
    }

    @Test
    fun `cancels the weigh-in reminder when its day is cleared`() = runTest {
        startSync()
        save(WEIGH_IN)

        save(WEIGH_IN.copy(weighInDay = null))

        assertEquals(listOf(null, DayOfWeek.FRIDAY to MORNING, null), weighIn.calls)
    }

    @Test
    fun `cancels the weigh-in reminder when its time is cleared`() = runTest {
        startSync()
        save(WEIGH_IN)

        save(WEIGH_IN.copy(weighInReminderTime = null))

        assertEquals(listOf(null, DayOfWeek.FRIDAY to MORNING, null), weighIn.calls)
    }

    @Test
    fun `schedules the weigh-in reminder again when its day changes`() = runTest {
        startSync()
        save(WEIGH_IN)

        save(WEIGH_IN.copy(weighInDay = DayOfWeek.SUNDAY))

        assertEquals(listOf(null, DayOfWeek.FRIDAY to MORNING, DayOfWeek.SUNDAY to MORNING), weighIn.calls)
    }

    @Test
    fun `turning the photo reminder on leaves the weigh-in schedule alone`() = runTest {
        startSync()
        save(WEIGH_IN)

        save(WEIGH_IN.copy(isPhotoReminderEnabled = true))

        assertEquals(listOf(null, DayOfWeek.FRIDAY to MORNING), weighIn.calls)
    }

    @Test
    fun `schedules the debt reminder when its time is set`() = runTest {
        startSync()

        save(Setup(debtReminderTime = MORNING))

        assertEquals(listOf<LocalTime?>(null, MORNING), debt.calls)
    }

    @Test
    fun `cancels the debt reminder when its time is cleared`() = runTest {
        startSync()
        save(Setup(debtReminderTime = MORNING))

        save(Setup(debtReminderTime = null))

        assertEquals(listOf<LocalTime?>(null, MORNING, null), debt.calls)
    }

    @Test
    fun `a recovery brings back the job of every reminder that is on`() = runTest {
        startSync()
        save(EVERY_REMINDER)
        recovery.request()

        returnToTheApp()

        assertEquals(listOf(EVENING), preOuting.recovered)
        assertEquals(listOf(MORNING), checkIn.recovered)
        assertEquals(listOf(DayOfWeek.FRIDAY to MORNING), weighIn.recovered)
        assertEquals(listOf(LATE_EVENING), debt.recovered)
    }

    @Test
    fun `a recovery gives no job to a reminder that is off`() = runTest {
        startSync()
        save(EVERY_REMINDER.copy(debtReminderTime = null, weighInReminderTime = null))
        recovery.request()

        returnToTheApp()

        assertEquals(listOf(EVENING), preOuting.recovered)
        assertEquals(emptyList<LocalTime>(), debt.recovered)
        assertEquals(emptyList<Pair<DayOfWeek, LocalTime>>(), weighIn.recovered)
    }

    @Test
    fun `coming back again after a recovery schedules nothing`() = runTest {
        startSync()
        save(EVERY_REMINDER)
        recovery.request()
        returnToTheApp()
        val callsAfterRecovery = preOuting.calls.toList()

        returnToTheApp()

        assertEquals(listOf(EVENING), preOuting.recovered)
        assertEquals(callsAfterRecovery, preOuting.calls)
    }

    @Test
    fun `coming back in another zone syncs every reminder once`() = runTest {
        startSync()
        save(EVERY_REMINDER)
        timeZone = MADRID

        returnToTheApp()
        returnToTheApp()

        assertEquals(listOf(null, EVENING, EVENING), preOuting.calls)
        assertEquals(listOf(null, MORNING, MORNING), checkIn.calls)
        assertEquals(listOf(null, DayOfWeek.FRIDAY to MORNING, DayOfWeek.FRIDAY to MORNING), weighIn.calls)
        assertEquals(listOf(null, LATE_EVENING, LATE_EVENING), debt.calls)
        assertEquals(emptyList<LocalTime>(), preOuting.recovered)
    }

    @Test
    fun `coming back in the same zone schedules nothing`() = runTest {
        startSync()
        save(EVERY_REMINDER)

        returnToTheApp()

        assertEquals(listOf(null, EVENING), preOuting.calls)
    }

    @Test
    fun `a zone change and a recovery in the same resume sync once and recover`() = runTest {
        startSync()
        save(EVERY_REMINDER)
        timeZone = MADRID
        recovery.request()

        returnToTheApp()

        assertEquals(listOf(null, EVENING, EVENING), preOuting.calls)
        assertEquals(listOf(EVENING), preOuting.recovered)
        assertEquals(listOf(LATE_EVENING), debt.recovered)
    }

    @Test
    fun `a reminder that cannot be scheduled is logged and the others still get theirs`() = runTest {
        val diskFull = IllegalStateException("disk is full")
        preOuting.failure = diskFull
        startSync()

        save(EVERY_REMINDER)

        assertEquals(listOf<Throwable>(diskFull), logged)
        assertEquals(MORNING, checkIn.calls.last())
        assertEquals(DayOfWeek.FRIDAY to MORNING, weighIn.calls.last())
        assertEquals(LATE_EVENING, debt.calls.last())
    }

    @Test
    fun `a reminder that could not be scheduled follows its next change of time`() = runTest {
        preOuting.failure = IllegalStateException("disk is full")
        startSync()
        save(Setup(preOutingReminderTime = EVENING))
        preOuting.failure = null

        save(Setup(preOutingReminderTime = LATE_EVENING))

        assertEquals(listOf<LocalTime?>(null, LATE_EVENING), preOuting.calls)
    }

    @Test
    fun `a reminder that could not be scheduled is tried again when the app comes back`() = runTest {
        preOuting.failure = IllegalStateException("disk is full")
        startSync()
        save(Setup(preOutingReminderTime = EVENING))
        preOuting.failure = null

        returnToTheApp()

        assertEquals(listOf(EVENING), preOuting.recovered)
    }

    @Test
    fun `a setup that cannot be read is logged and read again when the app comes back`() = runTest {
        repository.save(EVERY_REMINDER)
        startSync(SetupUnreadableOnce(repository))
        assertEquals(List(4) { "the setup cannot be read" }, logged.map { it.message })

        returnToTheApp()

        assertEquals(listOf<LocalTime?>(EVENING), preOuting.calls)
        assertEquals(listOf<LocalTime?>(LATE_EVENING), debt.calls)
    }
}
