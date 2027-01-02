package com.emm.mybest.domain.reminder

import kotlinx.datetime.LocalTime

/**
 * Schedules and cancels one recurring reminder.
 */
interface ReminderScheduler {
    suspend fun schedule(time: LocalTime, canJobBeLost: Boolean)

    /**
     * Cancels the reminder; does nothing when none is scheduled.
     */
    suspend fun cancel()
}
