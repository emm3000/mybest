package com.emm.mybest.data.reminder

import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.emm.mybest.testing.FakeSetupRepository
import com.emm.mybest.testing.FixedClock
import com.emm.mybest.testing.failedOperation
import com.emm.mybest.testing.operationWorkManagerAccepts
import com.emm.mybest.testing.scheduledDate
import com.emm.mybest.testing.succeededOperation
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.time.Instant

private val LIMA = TimeZone.of("America/Lima")
private val MADRID = TimeZone.of("Europe/Madrid")
private val THURSDAY_EVENING = LocalDateTime(2026, 10, 22, 20, 0).toInstant(LIMA)
private val REMINDER_TIME = LocalTime(19, 0)
private val LATER_REMINDER_TIME = LocalTime(21, 0)
private val FRIDAY_AT_SEVEN = Instant.parse("2026-10-24T00:00:00Z")
private val SATURDAY_AT_SEVEN = Instant.parse("2026-10-25T00:00:00Z")
private val FRIDAY_AT_NINE_AT_NIGHT = Instant.parse("2026-10-24T02:00:00Z")

class PreOutingReminderSchedulerImplTest {

    private val workManager = mockk<WorkManager>(relaxed = true)
    private val names = mutableListOf<String>()
    private val policies = mutableListOf<ExistingPeriodicWorkPolicy>()
    private val requests = mutableListOf<PeriodicWorkRequest>()
    private val existingWork = mutableMapOf<String, List<WorkInfo>>()
    private val clock = FixedClock(THURSDAY_EVENING)
    private val scheduler = PreOutingReminderSchedulerImpl(
        ReminderWorkScheduler(workManager, FakeSetupRepository(), clock) { LIMA },
    )

    init {
        every { workManager.cancelUniqueWork(any()) } returns succeededOperation()
        every {
            workManager.enqueueUniquePeriodicWork(capture(names), capture(policies), capture(requests))
        } answers { operationWorkManagerAccepts(secondArg(), thirdArg()) }
        every { workManager.getWorkInfosForUniqueWorkFlow(any()) } answers {
            flowOf(existingWork[firstArg()].orEmpty())
        }
    }

    private fun workAt(
        time: LocalTime,
        state: WorkInfo.State,
        zone: TimeZone = LIMA,
        date: Instant = FRIDAY_AT_SEVEN,
    ) = listOf(
        WorkInfo(
            UUID.randomUUID(),
            state,
            setOf("reminder-time:$time@${zone.id}"),
            nextScheduleTimeMillis = date.toEpochMilliseconds(),
        ),
    )

    private fun requestNamed(name: String): PeriodicWorkRequest = requests[names.lastIndexOf(name)]

    private fun dateOf(name: String): Instant = requestNamed(name).scheduledDate(clock)

    @Test
    fun `schedules one unique work for friday and one for saturday`() = runTest {
        scheduler.schedule(REMINDER_TIME, canJobBeLost = false)

        assertEquals(listOf(PRE_OUTING_FRIDAY_WORK_NAME, PRE_OUTING_SATURDAY_WORK_NAME), names)
    }

    @Test
    fun `dates each work at the next occurrence of its day`() = runTest {
        scheduler.schedule(REMINDER_TIME, canJobBeLost = false)

        assertEquals(FRIDAY_AT_SEVEN, dateOf(PRE_OUTING_FRIDAY_WORK_NAME))
        assertEquals(SATURDAY_AT_SEVEN, dateOf(PRE_OUTING_SATURDAY_WORK_NAME))
    }

    @Test
    fun `repeats every seven days with the pre-outing worker`() = runTest {
        scheduler.schedule(REMINDER_TIME, canJobBeLost = false)

        requests.forEach { request ->
            assertEquals(TimeUnit.DAYS.toMillis(7), request.workSpec.intervalDuration)
            assertEquals(PreOutingReminderWorker::class.java.name, request.workSpec.workerClassName)
        }
    }

    @Test
    fun `cancels and re-enqueues so a changed time takes effect`() = runTest {
        scheduler.schedule(REMINDER_TIME, canJobBeLost = false)
        scheduler.schedule(LATER_REMINDER_TIME, canJobBeLost = false)

        assertEquals(List(4) { ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE }, policies)
        assertEquals(FRIDAY_AT_NINE_AT_NIGHT, dateOf(PRE_OUTING_FRIDAY_WORK_NAME))
    }

    @Test
    fun `tags every work with its time`() = runTest {
        scheduler.schedule(REMINDER_TIME, canJobBeLost = false)

        requests.forEach { request -> assertTrue("reminder-time:19:00@America/Lima" in request.tags) }
    }

    @Test
    fun `does not enqueue a day that is already scheduled at the same time`() = runTest {
        existingWork[PRE_OUTING_FRIDAY_WORK_NAME] = workAt(REMINDER_TIME, WorkInfo.State.ENQUEUED)

        scheduler.schedule(REMINDER_TIME, canJobBeLost = false)

        assertEquals(listOf(PRE_OUTING_SATURDAY_WORK_NAME), names)
    }

    @Test
    fun `does not enqueue a day whose work is running at the same time`() = runTest {
        existingWork[PRE_OUTING_FRIDAY_WORK_NAME] = workAt(REMINDER_TIME, WorkInfo.State.RUNNING)

        scheduler.schedule(REMINDER_TIME, canJobBeLost = false)

        assertEquals(listOf(PRE_OUTING_SATURDAY_WORK_NAME), names)
    }

    @Test
    fun `moves a day scheduled at the same time in another zone without cancelling it`() = runTest {
        existingWork[PRE_OUTING_FRIDAY_WORK_NAME] =
            workAt(REMINDER_TIME, WorkInfo.State.ENQUEUED, MADRID, Instant.parse("2026-10-23T17:00:00Z"))

        scheduler.schedule(REMINDER_TIME, canJobBeLost = false)

        val policyByName = names.zip(policies).toMap()
        assertEquals(ExistingPeriodicWorkPolicy.UPDATE, policyByName[PRE_OUTING_FRIDAY_WORK_NAME])
        assertEquals(ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE, policyByName[PRE_OUTING_SATURDAY_WORK_NAME])
    }

    @Test
    fun `re-enqueues work scheduled at a different time`() = runTest {
        existingWork[PRE_OUTING_FRIDAY_WORK_NAME] = workAt(REMINDER_TIME, WorkInfo.State.ENQUEUED)

        scheduler.schedule(LATER_REMINDER_TIME, canJobBeLost = false)

        assertEquals(listOf(PRE_OUTING_FRIDAY_WORK_NAME, PRE_OUTING_SATURDAY_WORK_NAME), names)
        assertEquals(List(2) { ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE }, policies)
    }

    @Test
    fun `enqueues again when the work with the same time is finished`() = runTest {
        existingWork[PRE_OUTING_FRIDAY_WORK_NAME] = workAt(REMINDER_TIME, WorkInfo.State.CANCELLED)

        scheduler.schedule(REMINDER_TIME, canJobBeLost = false)

        assertEquals(listOf(PRE_OUTING_FRIDAY_WORK_NAME, PRE_OUTING_SATURDAY_WORK_NAME), names)
    }

    @Test
    fun `a day that lost its job gets it back and keeps its date`() = runTest {
        existingWork[PRE_OUTING_FRIDAY_WORK_NAME] = workAt(REMINDER_TIME, WorkInfo.State.ENQUEUED)

        scheduler.schedule(REMINDER_TIME, canJobBeLost = true)

        val policyByName = names.zip(policies).toMap()
        assertEquals(ExistingPeriodicWorkPolicy.UPDATE, policyByName[PRE_OUTING_FRIDAY_WORK_NAME])
        assertEquals(ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE, policyByName[PRE_OUTING_SATURDAY_WORK_NAME])
        assertEquals(FRIDAY_AT_SEVEN, dateOf(PRE_OUTING_FRIDAY_WORK_NAME))
    }

    @Test
    fun `brings a drifted friday reminder back to its hour`() = runTest {
        existingWork[PRE_OUTING_FRIDAY_WORK_NAME] =
            workAt(REMINDER_TIME, WorkInfo.State.ENQUEUED, date = Instant.parse("2026-10-24T04:00:00Z"))

        scheduler.schedule(REMINDER_TIME, canJobBeLost = false)

        assertEquals(ExistingPeriodicWorkPolicy.UPDATE, names.zip(policies).toMap()[PRE_OUTING_FRIDAY_WORK_NAME])
        assertEquals(FRIDAY_AT_SEVEN, dateOf(PRE_OUTING_FRIDAY_WORK_NAME))
    }

    @Test
    fun `brings a drifted saturday reminder back to its hour`() = runTest {
        existingWork[PRE_OUTING_SATURDAY_WORK_NAME] =
            workAt(REMINDER_TIME, WorkInfo.State.ENQUEUED, date = Instant.parse("2026-10-25T03:00:00Z"))

        scheduler.schedule(REMINDER_TIME, canJobBeLost = false)

        assertEquals(ExistingPeriodicWorkPolicy.UPDATE, names.zip(policies).toMap()[PRE_OUTING_SATURDAY_WORK_NAME])
        assertEquals(SATURDAY_AT_SEVEN, dateOf(PRE_OUTING_SATURDAY_WORK_NAME))
    }

    @Test
    fun `a friday that cannot be enqueued does not take saturday with it`() = runTest {
        every {
            workManager.enqueueUniquePeriodicWork(PRE_OUTING_FRIDAY_WORK_NAME, any(), any())
        } returns failedOperation(IllegalStateException("disk is full"))

        val failure = runCatching { scheduler.schedule(REMINDER_TIME, canJobBeLost = false) }.exceptionOrNull()

        assertEquals("disk is full", failure?.message)
        assertEquals(listOf(PRE_OUTING_SATURDAY_WORK_NAME), names)
    }

    @Test
    fun `cancel cancels both unique works`() = runTest {
        scheduler.cancel()

        verify(exactly = 1) { workManager.cancelUniqueWork(PRE_OUTING_FRIDAY_WORK_NAME) }
        verify(exactly = 1) { workManager.cancelUniqueWork(PRE_OUTING_SATURDAY_WORK_NAME) }
    }

    @Test
    fun `a friday that cannot be cancelled does not keep saturday on`() = runTest {
        every {
            workManager.cancelUniqueWork(PRE_OUTING_FRIDAY_WORK_NAME)
        } returns failedOperation(IllegalStateException("disk is full"))

        val failure = runCatching { scheduler.cancel() }.exceptionOrNull()

        assertEquals("disk is full", failure?.message)
        verify(exactly = 1) { workManager.cancelUniqueWork(PRE_OUTING_SATURDAY_WORK_NAME) }
    }
}
