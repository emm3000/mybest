package com.emm.mybest.data.reminder

import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.emm.mybest.domain.reminder.ReminderDelays
import com.emm.mybest.domain.reminder.WeightReminderScheduler
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import java.util.concurrent.TimeUnit

internal const val WEIGHT_REMINDER_WORK_NAME = "weight_reminder"
private const val PERIOD_DAYS = 7L

class WeightReminderSchedulerImpl(
    private val workManager: WorkManager,
    private val reminderDelays: ReminderDelays,
) : WeightReminderScheduler {

    override suspend fun schedule(day: DayOfWeek, time: LocalTime, canJobBeLost: Boolean) {
        val timeTag = reminderDayTimeTag(day, time, reminderDelays.timeZone)
        val untilNext = reminderDelays.untilNext(setOf(day), time)
        val request = PeriodicWorkRequestBuilder<WeightReminderWorker>(PERIOD_DAYS, TimeUnit.DAYS)
            .setInitialDelay(untilNext.inWholeMilliseconds, TimeUnit.MILLISECONDS)
        workManager.keepReminderScheduled(WEIGHT_REMINDER_WORK_NAME, timeTag, request, canJobBeLost)
    }

    override suspend fun cancel() {
        workManager.cancelReminder(WEIGHT_REMINDER_WORK_NAME)
    }
}
