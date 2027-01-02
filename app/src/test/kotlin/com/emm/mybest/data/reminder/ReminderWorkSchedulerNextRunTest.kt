package com.emm.mybest.data.reminder

import androidx.work.PeriodicWorkRequest
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.emm.mybest.domain.models.Setup
import com.emm.mybest.testing.FakeSetupRepository
import com.emm.mybest.testing.MutableClock
import com.emm.mybest.testing.failedFuture
import com.emm.mybest.testing.finishedFuture
import com.emm.mybest.testing.scheduledDate
import com.emm.mybest.testing.succeededOperation
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.UUID
import kotlin.time.Instant

private val LIMA = TimeZone.of("America/Lima")
private val TEN = LocalTime(10, 0)
private val SEVEN_AT_NIGHT = LocalTime(19, 0)
private val FRIDAY_AT_THREE = Instant.parse("2026-10-23T20:00:00Z")
private val FRIDAY_AT_TEN_TO_TEN = Instant.parse("2026-10-23T14:50:00Z")
private val SUNDAY_AT_NOON = Instant.parse("2026-10-25T17:00:00Z")
private val EVERY_REMINDER = Setup(
    preOutingReminderTime = SEVEN_AT_NIGHT,
    checkInReminderTime = TEN,
    weighInDay = DayOfWeek.FRIDAY,
    weighInReminderTime = TEN,
    debtReminderTime = TEN,
)

class ReminderWorkSchedulerNextRunTest {

    private val workManager = mockk<WorkManager>(relaxed = true)
    private val requests = mutableListOf<PeriodicWorkRequest>()
    private val works = mutableMapOf<String, List<WorkInfo>>()
    private val repository = FakeSetupRepository()
    private val clock = MutableClock(FRIDAY_AT_THREE)
    private val scheduler = ReminderWorkScheduler(workManager, repository, clock) { LIMA }

    init {
        every { workManager.enqueueUniquePeriodicWork(any(), any(), any()) } returns succeededOperation()
        every {
            workManager.updateWork(capture(requests))
        } returns finishedFuture(WorkManager.UpdateResult.APPLIED_FOR_NEXT_RUN)
        every { workManager.getWorkInfosForUniqueWorkFlow(any()) } answers { flowOf(works[firstArg()].orEmpty()) }
    }

    private fun running(workName: String): UUID {
        val id = UUID.randomUUID()
        works[workName] = listOf(WorkInfo(id, WorkInfo.State.RUNNING, emptySet()))
        return id
    }

    private suspend fun run(workName: String, setup: Setup = EVERY_REMINDER) {
        repository.save(setup)
        scheduler.scheduleNext(running(workName))
    }

    private fun updatedNames() = requests.map { request ->
        works.filterValues {
            it.single().id == request.id
        }.keys.single()
    }

    private fun scheduled() = updatedNames() to requests.map { it.scheduledDate(clock) }

    private fun dated(workName: String, date: String) = listOf(workName) to listOf(Instant.parse(date))

    @Test
    fun `a late check-in run dates the next one at the hour`() = runTest {
        run(CHECK_IN_REMINDER_WORK_NAME)

        assertEquals(dated(CHECK_IN_REMINDER_WORK_NAME, "2026-10-24T15:00:00Z"), scheduled())
        verify(exactly = 0) { workManager.enqueueUniquePeriodicWork(any(), any(), any()) }
    }

    @Test
    fun `a late debt run dates the next one at the hour`() = runTest {
        run(DEBT_REMINDER_WORK_NAME)

        assertEquals(dated(DEBT_REMINDER_WORK_NAME, "2026-10-24T15:00:00Z"), scheduled())
    }

    @Test
    fun `a late weigh-in run dates the next one at the day and hour`() = runTest {
        run(WEIGHT_REMINDER_WORK_NAME)

        assertEquals(dated(WEIGHT_REMINDER_WORK_NAME, "2026-10-30T15:00:00Z"), scheduled())
    }

    @Test
    fun `a weigh-in run two days late dates the next one at the day and hour`() = runTest {
        clock.instant = SUNDAY_AT_NOON

        run(WEIGHT_REMINDER_WORK_NAME)

        assertEquals(dated(WEIGHT_REMINDER_WORK_NAME, "2026-10-30T15:00:00Z"), scheduled())
    }

    @Test
    fun `a late friday run dates the next one on friday at the hour`() = runTest {
        clock.instant = Instant.parse("2026-10-24T03:00:00Z")

        run(PRE_OUTING_FRIDAY_WORK_NAME)

        assertEquals(dated(PRE_OUTING_FRIDAY_WORK_NAME, "2026-10-31T00:00:00Z"), scheduled())
    }

    @Test
    fun `a late saturday run dates the next one on saturday at the hour`() = runTest {
        clock.instant = SUNDAY_AT_NOON

        run(PRE_OUTING_SATURDAY_WORK_NAME)

        assertEquals(dated(PRE_OUTING_SATURDAY_WORK_NAME, "2026-11-01T00:00:00Z"), scheduled())
    }

    @Test
    fun `a run before the hour asks for the hour of that day`() = runTest {
        clock.instant = FRIDAY_AT_TEN_TO_TEN

        run(CHECK_IN_REMINDER_WORK_NAME)

        assertEquals(dated(CHECK_IN_REMINDER_WORK_NAME, "2026-10-23T15:00:00Z"), scheduled())
    }

    @Test
    fun `a reminder turned off while it was running is not enqueued`() = runTest {
        run(CHECK_IN_REMINDER_WORK_NAME, EVERY_REMINDER.copy(checkInReminderTime = null))

        assertEquals(emptyList<PeriodicWorkRequest>(), requests)
    }

    @Test
    fun `a next run that cannot be dated throws its cause`() = runTest {
        every { workManager.updateWork(any()) } returns failedFuture(IllegalStateException("disk is full"))

        val failure = runCatching { run(DEBT_REMINDER_WORK_NAME) }.exceptionOrNull()

        assertEquals("disk is full", failure?.message)
    }
}
