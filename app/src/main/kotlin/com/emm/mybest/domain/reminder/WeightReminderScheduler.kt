package com.emm.mybest.domain.reminder

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime

/**
 * Schedules the weigh-in reminder: every week on the weigh-in day at the chosen time.
 */
interface WeightReminderScheduler {
    suspend fun schedule(day: DayOfWeek, time: LocalTime, canJobBeLost: Boolean)

    /**
     * Cancels the reminder; does nothing when none is scheduled.
     */
    suspend fun cancel()
}
