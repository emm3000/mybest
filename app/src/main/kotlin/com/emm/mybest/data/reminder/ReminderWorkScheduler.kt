package com.emm.mybest.data.reminder

import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.await
import kotlinx.coroutines.flow.first
import kotlinx.datetime.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.time.Clock

class ReminderWorkScheduler(
    private val workManager: WorkManager,
    private val clock: Clock,
    private val timeZone: TimeZone,
) {

    internal suspend fun keepScheduled(reminder: ReminderWork, canJobBeLost: Boolean) {
        val tag = reminder.timeTag(timeZone)
        val scheduled = unfinishedWork(reminder.name).firstOrNull { info -> tag in info.tags }
        if (scheduled != null && !canJobBeLost) return

        if (scheduled == null) {
            enqueue(reminder, ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE, untilNextMillis(reminder))
        } else {
            enqueue(reminder, ExistingPeriodicWorkPolicy.UPDATE, scheduled.initialDelayMillis)
        }
    }

    suspend fun cancel(workName: String) {
        workManager.cancelUniqueWork(workName).await()
    }

    private suspend fun unfinishedWork(workName: String): List<WorkInfo> =
        workManager.getWorkInfosForUniqueWorkFlow(workName).first().filterNot { info -> info.state.isFinished }

    private fun untilNextMillis(reminder: ReminderWork): Long {
        val now = clock.now()
        return (reminder.hour.nextAfter(now, timeZone) - now).inWholeMilliseconds
    }

    private suspend fun enqueue(reminder: ReminderWork, policy: ExistingPeriodicWorkPolicy, delayMillis: Long) {
        val periodMillis = reminder.hour.period.inWholeMilliseconds
        val request = PeriodicWorkRequest.Builder(reminder.worker, periodMillis, TimeUnit.MILLISECONDS)
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .addTag(reminder.timeTag(timeZone))
        workManager.enqueueUniquePeriodicWork(reminder.name, policy, request.build()).await()
    }
}
