package com.emm.mybest.data.reminder

import com.emm.mybest.domain.reminder.DebtReminderScheduler
import kotlinx.datetime.LocalTime

internal const val DEBT_REMINDER_WORK_NAME = "debt_reminder"

class DebtReminderSchedulerImpl(
    private val scheduler: ReminderWorkScheduler,
) : DebtReminderScheduler {

    override suspend fun schedule(time: LocalTime, canJobBeLost: Boolean) {
        scheduler.keepScheduled(debtReminderWork(time), canJobBeLost)
    }

    override suspend fun cancel() {
        scheduler.cancel(DEBT_REMINDER_WORK_NAME)
    }
}
