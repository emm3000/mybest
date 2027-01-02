package com.emm.mybest.data.reminder

import androidx.work.PeriodicWorkRequest
import androidx.work.WorkManager
import com.emm.mybest.testing.FixedClock
import com.emm.mybest.testing.failedOperation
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

private val LIMA = TimeZone.of("America/Lima")
private val NINE_IN_THE_MORNING = LocalDateTime(2026, 10, 23, 9, 0).toInstant(LIMA)

class CheckInReminderSchedulerImplTest {

    private val workManager = mockk<WorkManager>(relaxed = true)
    private val names = mutableListOf<String>()
    private val requests = mutableListOf<PeriodicWorkRequest>()
    private val scheduler = CheckInReminderSchedulerImpl(
        ReminderWorkScheduler(workManager, FixedClock(NINE_IN_THE_MORNING), LIMA),
    )

    init {
        every { workManager.cancelUniqueWork(any()) } returns succeededOperation()
        every { workManager.enqueueUniquePeriodicWork(capture(names), any(), capture(requests)) } returns succeededOperation()
        every { workManager.getWorkInfosForUniqueWorkFlow(CHECK_IN_REMINDER_WORK_NAME) } returns flowOf(emptyList())
    }

    @Test
    fun `schedules the check-in worker daily under its own work name`() = runTest {
        scheduler.schedule(LocalTime(10, 0), canJobBeLost = false)

        assertEquals(listOf(CHECK_IN_REMINDER_WORK_NAME), names)
        assertEquals(CheckInReminderWorker::class.java.name, requests.single().workSpec.workerClassName)
        assertTrue("reminder-time:10:00@America/Lima" in requests.single().tags)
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
