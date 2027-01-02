package com.emm.mybest.data.reminder

import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.await
import kotlinx.coroutines.flow.first
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import java.util.concurrent.TimeUnit

internal suspend fun WorkManager.keepReminderScheduled(
    workName: String,
    timeTag: String,
    request: PeriodicWorkRequest.Builder,
    canJobBeLost: Boolean,
) {
    val scheduled = unfinishedWorkTagged(workName, timeTag)
    if (scheduled != null && !canJobBeLost) return

    request.addTag(timeTag)
    if (scheduled == null) {
        enqueueReminder(workName, ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE, request)
    } else {
        request.setInitialDelay(scheduled.initialDelayMillis, TimeUnit.MILLISECONDS)
        enqueueReminder(workName, ExistingPeriodicWorkPolicy.UPDATE, request)
    }
}

internal suspend fun WorkManager.cancelReminder(workName: String) {
    cancelUniqueWork(workName).await()
}

internal fun reminderTimeTag(time: LocalTime, timeZone: TimeZone): String = "reminder-time:$time@${timeZone.id}"

internal fun reminderDayTimeTag(day: DayOfWeek, time: LocalTime, timeZone: TimeZone): String =
    "reminder-time:$day $time@${timeZone.id}"

private suspend fun WorkManager.unfinishedWorkTagged(workName: String, tag: String): WorkInfo? =
    getWorkInfosForUniqueWorkFlow(workName).first().firstOrNull { info -> !info.state.isFinished && tag in info.tags }

private suspend fun WorkManager.enqueueReminder(
    workName: String,
    policy: ExistingPeriodicWorkPolicy,
    request: PeriodicWorkRequest.Builder,
) {
    enqueueUniquePeriodicWork(workName, policy, request.build()).await()
}
