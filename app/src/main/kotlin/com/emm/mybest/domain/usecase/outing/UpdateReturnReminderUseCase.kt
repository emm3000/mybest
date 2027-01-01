package com.emm.mybest.domain.usecase.outing

import com.emm.mybest.core.coroutines.attempt
import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.domain.outing.LiveOuting
import com.emm.mybest.domain.reminder.ReturnAlarm
import com.emm.mybest.domain.reminder.ReturnReminderNotifier
import com.emm.mybest.domain.reminder.ReturnReminderStatus
import com.emm.mybest.domain.reminder.ReturnReminderStatuses
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

private val NOTICE = 35.minutes
private val LAST_WAIT = 12.minutes
private val RETRY_WAIT = 5.minutes

class UpdateReturnReminderUseCase(
    private val observeLiveOuting: ObserveLiveOutingUseCase,
    private val statuses: ReturnReminderStatuses,
    private val alarm: ReturnAlarm,
    private val notifier: ReturnReminderNotifier,
    private val appDayClock: AppDayClock,
) {
    private val oneAtATime = Mutex()

    suspend operator fun invoke() = oneAtATime.withLock {
        val outing = attempt { observeLiveOuting().first() }.onFailure { waitToReadAgain() }.getOrThrow()
        if (outing == null) withdraw() else update(outing)
    }

    private suspend fun waitToReadAgain() {
        if (statuses.of(appDayClock.today()) != ReturnReminderStatus.PENDING) return
        alarm.set(appDayClock.now() + RETRY_WAIT)
    }

    private fun withdraw() {
        alarm.cancel()
        notifier.remove()
    }

    private suspend fun update(outing: LiveOuting) {
        val status = statuses.of(outing.appDay)
        if (status == ReturnReminderStatus.SHOWN) return
        notifier.remove()
        val now = appDayClock.now()
        val returnAt = appDayClock.instantOf(outing.appDay, outing.limits.returnTime)
        val remindAt = returnAt - NOTICE
        if (status == ReturnReminderStatus.PENDING && now in remindAt..<returnAt) return remind(outing)
        if (now <= remindAt) waitUntil(remindAt, outing)
    }

    private suspend fun waitUntil(remindAt: Instant, outing: LiveOuting) {
        alarm.set(nextWakeUp(appDayClock.now(), remindAt))
        statuses.save(outing.appDay, ReturnReminderStatus.PENDING)
    }

    // Android may deliver an inexact alarm late by three quarters of its wait, so the waits get shorter
    private fun nextWakeUp(now: Instant, remindAt: Instant): Instant {
        val wait = remindAt - now
        return if (wait <= LAST_WAIT) remindAt else now + wait / 2
    }

    private suspend fun remind(outing: LiveOuting) {
        notifier.show(outing)
        statuses.save(outing.appDay, ReturnReminderStatus.SHOWN)
    }
}
