package com.emm.mybest.data.reminder

import com.emm.mybest.domain.reminder.WeightReminderScheduler
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime

internal const val WEIGHT_REMINDER_WORK_NAME = "weight_reminder"

class WeightReminderSchedulerImpl(
    private val scheduler: ReminderWorkScheduler,
) : WeightReminderScheduler {

    override suspend fun schedule(day: DayOfWeek, time: LocalTime, canJobBeLost: Boolean) {
        scheduler.keepScheduled(weighInReminderWork(day, time), canJobBeLost)
    }

    override suspend fun cancel() {
        scheduler.cancel(WEIGHT_REMINDER_WORK_NAME)
    }
}
