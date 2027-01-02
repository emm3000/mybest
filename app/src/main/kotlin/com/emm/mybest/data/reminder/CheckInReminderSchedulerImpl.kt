package com.emm.mybest.data.reminder

import com.emm.mybest.domain.reminder.CheckInReminderScheduler
import kotlinx.datetime.LocalTime

internal const val CHECK_IN_REMINDER_WORK_NAME = "check_in_reminder"

class CheckInReminderSchedulerImpl(
    private val scheduler: ReminderWorkScheduler,
) : CheckInReminderScheduler {

    override suspend fun schedule(time: LocalTime, canJobBeLost: Boolean) {
        scheduler.keepScheduled(checkInReminderWork(time), canJobBeLost)
    }

    override suspend fun cancel() {
        scheduler.cancel(CHECK_IN_REMINDER_WORK_NAME)
    }
}
