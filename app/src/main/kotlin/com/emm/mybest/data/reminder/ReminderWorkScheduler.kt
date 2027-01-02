package com.emm.mybest.data.reminder

import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.await
import com.emm.mybest.domain.repository.SetupRepository
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.datetime.TimeZone
import java.util.UUID
import java.util.concurrent.ExecutionException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.time.Clock
import kotlin.time.Instant

class ReminderWorkScheduler(
    private val workManager: WorkManager,
    private val setupRepository: SetupRepository,
    private val clock: Clock,
    private val currentTimeZone: () -> TimeZone,
) {

    internal suspend fun keepScheduled(reminder: ReminderWork, canJobBeLost: Boolean) {
        val timeZone = currentTimeZone()
        val scheduled = unfinishedWork(reminder.name).firstOrNull(reminder::isAtSameHour)
        if (scheduled == null) {
            replaceWork(reminder, timeZone)
        } else if (scheduled.state != WorkInfo.State.RUNNING) {
            correctDate(reminder, scheduled, canJobBeLost, timeZone)
        }
    }

    suspend fun scheduleNext(workId: UUID) {
        val works = setupRepository.observe().first().reminderWorks()
        val reminder = works.firstOrNull { work -> unfinishedWork(work.name).any { it.id == workId } } ?: return
        val timeZone = currentTimeZone()
        val date = reminder.hour.nextAfter(clock.now(), timeZone)
        val request = requestAt(date, reminder, timeZone).setId(workId)
        workManager.updateWork(request.build()).awaitResult()
    }

    suspend fun cancel(workName: String) {
        workManager.cancelUniqueWork(workName).await()
    }

    private suspend fun replaceWork(reminder: ReminderWork, timeZone: TimeZone) {
        val now = clock.now()
        val next = reminder.hour.nextAfter(now, timeZone)
        val delayMillis = next.toEpochMilliseconds() - now.toEpochMilliseconds()
        val request = requestOf(reminder, timeZone).setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
        enqueue(reminder, ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE, request)
    }

    private suspend fun correctDate(
        reminder: ReminderWork,
        scheduled: WorkInfo,
        canJobBeLost: Boolean,
        timeZone: TimeZone,
    ) {
        val stored = Instant.fromEpochMilliseconds(scheduled.nextScheduleTimeMillis)
        val right = rightDate(reminder, scheduled, stored, timeZone)
        if (right == stored && !canJobBeLost) return

        enqueue(reminder, ExistingPeriodicWorkPolicy.UPDATE, requestAt(right, reminder, timeZone))
    }

    private fun rightDate(reminder: ReminderWork, scheduled: WorkInfo, stored: Instant, timeZone: TimeZone): Instant {
        val now = clock.now()
        if (stored <= now) return stored
        if (reminder.timeTag(timeZone) !in scheduled.tags) return reminder.hour.nextAfter(now, timeZone)

        return reminder.hour.withoutDrift(stored, timeZone)
    }

    private suspend fun unfinishedWork(workName: String): List<WorkInfo> =
        workManager.getWorkInfosForUniqueWorkFlow(workName).first().filterNot { info -> info.state.isFinished }

    private fun requestAt(date: Instant, reminder: ReminderWork, timeZone: TimeZone): PeriodicWorkRequest.Builder =
        requestOf(reminder, timeZone).setNextScheduleTimeOverride(date.toEpochMilliseconds())

    private fun requestOf(reminder: ReminderWork, timeZone: TimeZone): PeriodicWorkRequest.Builder {
        val periodMillis = reminder.hour.period.inWholeMilliseconds
        return PeriodicWorkRequest.Builder(reminder.worker, periodMillis, TimeUnit.MILLISECONDS)
            .addTag(reminder.timeTag(timeZone))
    }

    private suspend fun enqueue(
        reminder: ReminderWork,
        policy: ExistingPeriodicWorkPolicy,
        request: PeriodicWorkRequest.Builder,
    ) {
        workManager.enqueueUniquePeriodicWork(reminder.name, policy, request.build()).await()
    }
}

private suspend fun <T> ListenableFuture<T>.awaitResult(): T = suspendCancellableCoroutine { continuation ->
    val deliverResult = Runnable {
        try {
            continuation.resume(get())
        } catch (failure: ExecutionException) {
            continuation.resumeWithException(failure.cause ?: failure)
        }
    }
    addListener(deliverResult) { command -> command.run() }
}
