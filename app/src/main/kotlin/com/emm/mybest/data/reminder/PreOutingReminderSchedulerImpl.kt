package com.emm.mybest.data.reminder

import com.emm.mybest.core.coroutines.attempt
import com.emm.mybest.domain.reminder.PreOutingReminderScheduler
import kotlinx.datetime.LocalTime

internal const val PRE_OUTING_FRIDAY_WORK_NAME = "pre_outing_reminder_friday"
internal const val PRE_OUTING_SATURDAY_WORK_NAME = "pre_outing_reminder_saturday"

class PreOutingReminderSchedulerImpl(
    private val scheduler: ReminderWorkScheduler,
) : PreOutingReminderScheduler {

    override suspend fun schedule(time: LocalTime, canJobBeLost: Boolean) {
        listOf(fridayReminderWork(time), saturdayReminderWork(time))
            .map { reminder -> attempt { scheduler.keepScheduled(reminder, canJobBeLost) } }
            .forEach { it.getOrThrow() }
    }

    override suspend fun cancel() {
        listOf(PRE_OUTING_FRIDAY_WORK_NAME, PRE_OUTING_SATURDAY_WORK_NAME)
            .map { workName -> attempt { scheduler.cancel(workName) } }
            .forEach { it.getOrThrow() }
    }
}
