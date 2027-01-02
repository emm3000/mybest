package com.emm.mybest.data.reminder

import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.emm.mybest.core.coroutines.attempt
import com.emm.mybest.domain.reminder.PreOutingReminderScheduler
import com.emm.mybest.domain.reminder.ReminderDelays
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import java.util.concurrent.TimeUnit

internal const val PRE_OUTING_FRIDAY_WORK_NAME = "pre_outing_reminder_friday"
internal const val PRE_OUTING_SATURDAY_WORK_NAME = "pre_outing_reminder_saturday"
private const val PERIOD_DAYS = 7L

private val WORK_NAME_BY_DAY = mapOf(
    DayOfWeek.FRIDAY to PRE_OUTING_FRIDAY_WORK_NAME,
    DayOfWeek.SATURDAY to PRE_OUTING_SATURDAY_WORK_NAME,
)

class PreOutingReminderSchedulerImpl(
    private val workManager: WorkManager,
    private val reminderDelays: ReminderDelays,
) : PreOutingReminderScheduler {

    override suspend fun schedule(time: LocalTime, canJobBeLost: Boolean) {
        WORK_NAME_BY_DAY
            .map { (day, workName) -> attempt { scheduleOn(day, workName, time, canJobBeLost) } }
            .forEach { it.getOrThrow() }
    }

    override suspend fun cancel() {
        WORK_NAME_BY_DAY.values
            .map { workName -> attempt { workManager.cancelReminder(workName) } }
            .forEach { it.getOrThrow() }
    }

    private suspend fun scheduleOn(day: DayOfWeek, workName: String, time: LocalTime, canJobBeLost: Boolean) {
        val timeTag = reminderTimeTag(time, reminderDelays.timeZone)
        val untilNext = reminderDelays.untilNext(setOf(day), time)
        val request = PeriodicWorkRequestBuilder<PreOutingReminderWorker>(PERIOD_DAYS, TimeUnit.DAYS)
            .setInitialDelay(untilNext.inWholeMilliseconds, TimeUnit.MILLISECONDS)
        workManager.keepReminderScheduled(workName, timeTag, request, canJobBeLost)
    }
}
