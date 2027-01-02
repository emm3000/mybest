package com.emm.mybest.data.reminder

import android.app.job.JobScheduler
import android.content.Context
import android.os.Build
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.emm.mybest.domain.reminder.ReminderHour
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours

private const val WORK_NAME = "recovery_test_reminder"
private const val WORK_MANAGER_NAMESPACE = "androidx.work.systemjobscheduler"
private const val WORK_ID_EXTRA = "EXTRA_WORK_SPEC_ID"

@SdkSuppress(minSdkVersion = Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
class ReminderJobRecoveryTest {

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext
    private val workManager = WorkManager.getInstance(context)
    private val jobs = context.getSystemService(JobScheduler::class.java).forNamespace(WORK_MANAGER_NAMESPACE)
    private val timeZone = TimeZone.currentSystemDefault()
    private val inThreeHours: LocalTime = (Clock.System.now() + 3.hours).toLocalDateTime(timeZone).time
        .let { time -> LocalTime(time.hour, time.minute) }
    private val scheduler = ReminderWorkScheduler(workManager, Clock.System, timeZone)
    private val work = ReminderWork(
        WORK_NAME,
        DebtReminderWorker::class.java,
        ReminderHour.everyDay(inThreeHours),
        "$inThreeHours",
    )

    @After
    fun tearDown() = runBlocking { scheduler.cancel(WORK_NAME) }

    @Test
    fun a_reminder_whose_system_job_was_lost_gets_one_back_with_the_same_date() = runBlocking {
        schedule(canJobBeLost = false)
        val dateBefore = reminder().nextScheduleTimeMillis
        jobIds().forEach(jobs::cancel)

        schedule(canJobBeLost = false)
        assertEquals("jobs after a normal sync", 0, jobIds().size)
        schedule(canJobBeLost = true)

        assertEquals("jobs after a recovery", 1, jobIds().size)
        assertEquals(dateBefore, reminder().nextScheduleTimeMillis)
    }

    @Test
    fun a_reminder_that_still_has_its_system_job_ends_a_recovery_with_one_and_the_same_date() = runBlocking {
        schedule(canJobBeLost = false)
        val dateBefore = reminder().nextScheduleTimeMillis

        schedule(canJobBeLost = true)

        assertEquals(1, jobIds().size)
        assertEquals(dateBefore, reminder().nextScheduleTimeMillis)
    }

    private suspend fun schedule(canJobBeLost: Boolean) = scheduler.keepScheduled(work, canJobBeLost)

    private suspend fun reminder(): WorkInfo =
        workManager.getWorkInfosForUniqueWorkFlow(WORK_NAME).first().single { !it.state.isFinished }

    private suspend fun jobIds(): List<Int> {
        val workId = reminder().id.toString()
        return jobs.allPendingJobs.filter { it.extras.getString(WORK_ID_EXTRA) == workId }.map { it.id }
    }
}
