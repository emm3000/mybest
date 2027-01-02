package com.emm.mybest.data.reminder

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.emm.mybest.domain.reminder.ReminderHour
import com.emm.mybest.testing.FakeSetupRepository
import com.emm.mybest.testing.MutableClock
import com.emm.mybest.testing.failedOperation
import com.emm.mybest.testing.operationWorkManagerAccepts
import com.emm.mybest.testing.scheduledDate
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.time.Duration.Companion.microseconds
import kotlin.time.Instant

private const val WORK_NAME = "daily_test_reminder"
private val LIMA = TimeZone.of("America/Lima")
private val MADRID = TimeZone.of("Europe/Madrid")
private val NINE_IN_THE_MORNING = Instant.parse("2026-10-23T14:00:00Z")
private val EIGHT_IN_THE_MORNING = Instant.parse("2026-10-23T13:00:00Z")
private val NOON = Instant.parse("2026-10-23T17:00:00Z")
private val TWO_PAST_TEN = Instant.parse("2026-10-23T15:02:00Z")
private val TODAY_AT_TEN = Instant.parse("2026-10-23T15:00:00Z")
private val TODAY_AT_HALF_PAST_ELEVEN = Instant.parse("2026-10-23T16:30:00Z")
private val TOMORROW_AT_TEN = Instant.parse("2026-10-24T15:00:00Z")
private val TOMORROW_AT_TEN_IN_MADRID = Instant.parse("2026-10-24T08:00:00Z")
private val TOMORROW_AT_THREE = Instant.parse("2026-10-24T20:00:00Z")
private val REMINDER_TIME = LocalTime(10, 0)
private val LATER_REMINDER_TIME = LocalTime(11, 30)
private const val LIMA_TAG = "reminder-time:10:00@America/Lima"

private class DailyTestWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = Result.success()
}

class ReminderWorkSchedulerTest {

    private val workManager = mockk<WorkManager>(relaxed = true)
    private val names = mutableListOf<String>()
    private val policies = mutableListOf<ExistingPeriodicWorkPolicy>()
    private val requests = mutableListOf<PeriodicWorkRequest>()
    private val existingWork = mutableListOf<WorkInfo>()
    private val clock = MutableClock(NINE_IN_THE_MORNING)
    private val scheduler = ReminderWorkScheduler(workManager, FakeSetupRepository(), clock) { LIMA }

    init {
        every {
            workManager.enqueueUniquePeriodicWork(capture(names), capture(policies), capture(requests))
        } answers { operationWorkManagerAccepts(secondArg(), thirdArg()) }
        every { workManager.getWorkInfosForUniqueWorkFlow(WORK_NAME) } answers {
            flowOf(existingWork.toList())
        }
    }

    private suspend fun schedule(time: LocalTime, canJobBeLost: Boolean = false) =
        scheduler.keepScheduled(reminderAt(time), canJobBeLost)

    private fun reminderAt(time: LocalTime) =
        ReminderWork(WORK_NAME, DailyTestWorker::class.java, ReminderHour.everyDay(time), "$time")

    private fun workAt(
        time: LocalTime,
        state: WorkInfo.State = WorkInfo.State.ENQUEUED,
        zone: TimeZone = LIMA,
        date: Instant = TOMORROW_AT_TEN,
    ) = WorkInfo(
        UUID.randomUUID(),
        state,
        setOf("reminder-time:$time@${zone.id}"),
        nextScheduleTimeMillis = date.toEpochMilliseconds(),
    )

    private fun workDated(date: Instant) = workAt(REMINDER_TIME, date = date)

    private fun scheduled() = policies to requests.map { it.scheduledDate(clock) }

    private fun updatedTo(date: Instant) = listOf(ExistingPeriodicWorkPolicy.UPDATE) to listOf(date)

    private fun replacedWith(date: Instant) =
        listOf(ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE) to listOf(date)

    private fun nothing() = emptyList<ExistingPeriodicWorkPolicy>() to emptyList<Instant>()

    @Test
    fun `schedules one unique daily work with the given worker`() = runTest {
        schedule(REMINDER_TIME)

        val spec = requests.single().workSpec
        assertEquals(listOf(WORK_NAME), names)
        assertEquals(TimeUnit.DAYS.toMillis(1), spec.intervalDuration)
        assertEquals(DailyTestWorker::class.java.name, spec.workerClassName)
    }

    @Test
    fun `dates the work at the next occurrence of the time`() = runTest {
        schedule(REMINDER_TIME)

        assertEquals(TODAY_AT_TEN, requests.single().scheduledDate(clock))
    }

    @Test
    fun `cancels and re-enqueues so a changed time takes effect`() = runTest {
        schedule(REMINDER_TIME)
        schedule(LATER_REMINDER_TIME)

        assertEquals(List(2) { ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE }, policies)
        assertEquals(TODAY_AT_HALF_PAST_ELEVEN, requests.last().scheduledDate(clock))
    }

    @Test
    fun `tags the work with its time`() = runTest {
        schedule(REMINDER_TIME)

        assertTrue(LIMA_TAG in requests.single().tags)
    }

    @Test
    fun `keeps the date of a reminder that is on time`() = runTest {
        existingWork += workDated(TOMORROW_AT_TEN)

        schedule(REMINDER_TIME)

        assertEquals(nothing(), scheduled())
    }

    @Test
    fun `keeps the date of a reminder 59 seconds late`() = runTest {
        existingWork += workDated(Instant.parse("2026-10-24T15:00:59Z"))

        schedule(REMINDER_TIME)

        assertEquals(nothing(), scheduled())
    }

    @Test
    fun `brings a reminder 60 seconds late back to its hour`() = runTest {
        existingWork += workDated(Instant.parse("2026-10-23T15:01:00Z"))

        schedule(REMINDER_TIME)

        assertEquals(updatedTo(TODAY_AT_TEN), scheduled())
    }

    @Test
    fun `brings a drifted reminder back to its hour without cancelling it`() = runTest {
        existingWork += workDated(TOMORROW_AT_THREE)

        schedule(REMINDER_TIME)

        assertEquals(updatedTo(TOMORROW_AT_TEN), scheduled())
        assertTrue(LIMA_TAG in requests.single().tags)
    }

    @Test
    fun `a drifted reminder whose hour passed today without a run is dated at that hour`() = runTest {
        clock.instant = NOON
        existingWork += workDated(Instant.parse("2026-10-23T20:00:00Z"))

        schedule(REMINDER_TIME)

        assertEquals(updatedTo(TODAY_AT_TEN), scheduled())
    }

    @Test
    fun `a sync after an early run does not skip the hour of today`() = runTest {
        clock.instant = TWO_PAST_TEN
        existingWork += workDated(Instant.parse("2026-10-23T15:05:00Z"))

        schedule(REMINDER_TIME)

        assertEquals(updatedTo(TODAY_AT_TEN), scheduled())
    }

    @Test
    fun `does not enqueue when the work is running at the same time`() = runTest {
        existingWork += workAt(REMINDER_TIME, WorkInfo.State.RUNNING)

        schedule(REMINDER_TIME)

        assertEquals(nothing(), scheduled())
    }

    @Test
    fun `moves a work of the same time in another zone to the hour of the current one`() = runTest {
        existingWork += workAt(REMINDER_TIME, zone = MADRID, date = TOMORROW_AT_TEN_IN_MADRID)

        schedule(REMINDER_TIME)

        assertEquals(updatedTo(TODAY_AT_TEN), scheduled())
        assertTrue(LIMA_TAG in requests.single().tags)
    }

    @Test
    fun `re-enqueues work scheduled at a different time`() = runTest {
        existingWork += workAt(REMINDER_TIME)

        schedule(LATER_REMINDER_TIME)

        assertEquals(replacedWith(TODAY_AT_HALF_PAST_ELEVEN), scheduled())
    }

    @Test
    fun `enqueues again when the work with the same time is finished`() = runTest {
        existingWork += workAt(REMINDER_TIME, WorkInfo.State.SUCCEEDED)

        schedule(REMINDER_TIME)

        assertEquals(replacedWith(TODAY_AT_TEN), scheduled())
    }

    @Test
    fun `a reminder that lost its job gets it back and keeps its date`() = runTest {
        existingWork += workDated(TOMORROW_AT_TEN)

        schedule(REMINDER_TIME, canJobBeLost = true)

        assertEquals(updatedTo(TOMORROW_AT_TEN), scheduled())
        assertTrue(LIMA_TAG in requests.single().tags)
    }

    @Test
    fun `a due reminder that lost its job gets it back and keeps its past date`() = runTest {
        existingWork += workDated(EIGHT_IN_THE_MORNING)

        schedule(REMINDER_TIME, canJobBeLost = true)

        assertEquals(updatedTo(EIGHT_IN_THE_MORNING), scheduled())
    }

    @Test
    fun `a reminder that lost its job and its record is scheduled from now`() = runTest {
        schedule(REMINDER_TIME, canJobBeLost = true)

        assertEquals(replacedWith(TODAY_AT_TEN), scheduled())
    }

    @Test
    fun `an enqueue that fails throws its cause`() = runTest {
        val diskFull = IllegalStateException("disk is full")
        every { workManager.enqueueUniquePeriodicWork(any(), any(), any()) } returns failedOperation(diskFull)

        val failure = runCatching { schedule(REMINDER_TIME) }.exceptionOrNull()

        assertEquals("disk is full", failure?.message)
    }

    @Test
    fun `a sync does not touch a due reminder`() = runTest {
        existingWork += workDated(EIGHT_IN_THE_MORNING)

        schedule(REMINDER_TIME)

        assertEquals(nothing(), scheduled())
    }

    @Test
    fun `a sync does not touch a due reminder after the zone changed`() = runTest {
        existingWork += workAt(REMINDER_TIME, zone = MADRID, date = EIGHT_IN_THE_MORNING)

        schedule(REMINDER_TIME)

        assertEquals(nothing(), scheduled())
    }

    @Test
    fun `a sync does not touch a running reminder after the zone changed`() = runTest {
        existingWork += workAt(REMINDER_TIME, WorkInfo.State.RUNNING, MADRID)

        schedule(REMINDER_TIME)

        assertEquals(nothing(), scheduled())
    }

    @Test
    fun `a zone change moves a work whose last run died after dating the next one`() = runTest {
        existingWork += WorkInfo(
            UUID.randomUUID(),
            WorkInfo.State.ENQUEUED,
            setOf("reminder-time:10:00@Europe/Madrid"),
            runAttemptCount = 1,
            nextScheduleTimeMillis = TOMORROW_AT_TEN_IN_MADRID.toEpochMilliseconds(),
        )

        schedule(REMINDER_TIME)

        assertEquals(updatedTo(TODAY_AT_TEN), scheduled())
    }

    @Test
    fun `a clock finer than a millisecond does not date the work before its hour`() = runTest {
        clock.instant = NINE_IN_THE_MORNING + 500.microseconds

        schedule(REMINDER_TIME)

        assertEquals(replacedWith(TODAY_AT_TEN), scheduled())
    }
}
