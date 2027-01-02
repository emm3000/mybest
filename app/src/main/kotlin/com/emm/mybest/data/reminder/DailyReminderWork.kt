package com.emm.mybest.data.reminder

import androidx.work.ListenableWorker
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.emm.mybest.domain.reminder.ReminderDelays
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import java.util.concurrent.TimeUnit

internal const val DAILY_REMINDER_PERIOD_DAYS = 1L

internal suspend inline fun <reified W : ListenableWorker> WorkManager.scheduleDailyReminder(
    workName: String,
    time: LocalTime,
    reminderDelays: ReminderDelays,
    canJobBeLost: Boolean,
) {
    val untilNext = reminderDelays.untilNext(DayOfWeek.entries.toSet(), time)
    val request = PeriodicWorkRequestBuilder<W>(DAILY_REMINDER_PERIOD_DAYS, TimeUnit.DAYS)
        .setInitialDelay(untilNext.inWholeMilliseconds, TimeUnit.MILLISECONDS)
    keepReminderScheduled(workName, reminderTimeTag(time, reminderDelays.timeZone), request, canJobBeLost)
}
