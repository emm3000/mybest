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
import kotlin.time.Instant

private val LIMA = TimeZone.of("America/Lima")
private val NINE_IN_THE_MORNING = LocalDateTime(2026, 10, 23, 9, 0).toInstant(LIMA)

class CheckInReminderSchedulerImplTest {

    private val workManager = mockk<WorkManager>(relaxed = true)
    private val names = mutableListOf<String>()
    private val policies = mutableListOf<ExistingPeriodicWorkPolicy>()
    private val requests = mutableListOf<PeriodicWorkRequest>()
    private val existingWork = mutableListOf<WorkInfo>()
    private val clock = FixedClock(NINE_IN_THE_MORNING)
    private val scheduler = CheckInReminderSchedulerImpl(
        ReminderWorkScheduler(workManager, FakeSetupRepository(), clock) { LIMA },
    )

    init {
        every { workManager.cancelUniqueWork(any()) } returns succeededOperation()
        every {
            workManager.enqueueUniquePeriodicWork(capture(names), capture(policies), capture(requests))
        } answers { operationWorkManagerAccepts(secondArg(), thirdArg()) }
        every { workManager.getWorkInfosForUniqueWorkFlow(CHECK_IN_REMINDER_WORK_NAME) } answers {
            flowOf(existingWork.toList())
        }
    }

    @Test
    fun `schedules the check-in worker daily under its own work name`() = runTest {
        scheduler.schedule(LocalTime(10, 0), canJobBeLost = false)

        assertEquals(listOf(CHECK_IN_REMINDER_WORK_NAME), names)
        assertEquals(CheckInReminderWorker::class.java.name, requests.single().workSpec.workerClassName)
        assertTrue("reminder-time:10:00@America/Lima" in requests.single().tags)
    }

    @Test
    fun `brings a drifted check-in reminder back to its hour`() = runTest {
        existingWork += WorkInfo(
            UUID.randomUUID(),
            WorkInfo.State.ENQUEUED,
            setOf("reminder-time:10:00@America/Lima"),
            nextScheduleTimeMillis = Instant.parse("2026-10-23T20:00:00Z").toEpochMilliseconds(),
        )

        scheduler.schedule(LocalTime(10, 0), canJobBeLost = false)

        assertEquals(listOf(ExistingPeriodicWorkPolicy.UPDATE), policies)
        assertEquals(Instant.parse("2026-10-23T15:00:00Z"), requests.single().scheduledDate(clock))
    }

    @Test
    fun `cancel cancels the unique work`() = runTest {
        scheduler.cancel()

        verify(exactly = 1) { workManager.cancelUniqueWork(CHECK_IN_REMINDER_WORK_NAME) }
    }

    @Test
    fun `a reminder that cannot be cancelled throws its cause`() = runTest {
        every {
            workManager.cancelUniqueWork(CHECK_IN_REMINDER_WORK_NAME)
        } returns failedOperation(IllegalStateException("disk is full"))

        val failure = runCatching { scheduler.cancel() }.exceptionOrNull()

        assertEquals("disk is full", failure?.message)
    }
}
