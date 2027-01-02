package com.emm.mybest.domain.usecase.reminder

import com.emm.mybest.core.coroutines.attempt
import com.emm.mybest.domain.models.Setup
import com.emm.mybest.domain.reminder.ReminderRecovery
import com.emm.mybest.domain.reminder.ReminderScheduler
import com.emm.mybest.domain.reminder.ReminderSchedulers
import com.emm.mybest.domain.repository.SetupRepository
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone

/**
 * Keeps the weekend, weigh-in and debt reminders in line with the setup.
 */
class SyncRemindersUseCase(
    private val setupRepository: SetupRepository,
    private val schedulers: ReminderSchedulers,
    private val recovery: ReminderRecovery,
    private val currentTimeZone: () -> TimeZone,
    private val logFailure: (Throwable) -> Unit,
) {

    /**
     * Never returns: schedules or cancels each reminder whenever its time changes, including the first emission at
     * app start, and starts over when a return to the app starts a recovery or finds another time zone.
     */
    suspend operator fun invoke() {
        recovery.isRecoveringOnResume
            .onStart { emit(false) }
            .map { canJobsBeLost -> canJobsBeLost to currentTimeZone() }
            .distinctUntilChanged { (_, syncedZone), (canJobsBeLost, zone) -> !canJobsBeLost && zone == syncedZone }
            .collectLatest { (canJobsBeLost, _) -> syncAll(canJobsBeLost) }
    }

    private suspend fun syncAll(canJobsBeLost: Boolean) = coroutineScope {
        launch { sync(Setup::preOutingReminderTime, schedulers.weekend.preOuting, canJobsBeLost) }
        launch { sync(Setup::checkInReminderTime, schedulers.weekend.checkIn, canJobsBeLost) }
        launch { syncWeighIn(canJobsBeLost) }
        launch { sync(Setup::debtReminderTime, schedulers.debt, canJobsBeLost) }
    }

    private suspend fun sync(field: (Setup) -> LocalTime?, scheduler: ReminderScheduler, canJobBeLost: Boolean) =
        applyEachChange(field) { time ->
            if (time == null) scheduler.cancel() else scheduler.schedule(time, canJobBeLost)
        }

    private suspend fun syncWeighIn(canJobBeLost: Boolean) =
        applyEachChange({ it.weighInDay to it.weighInReminderTime }) { (day, time) ->
            if (day == null || time == null) {
                schedulers.weighIn.cancel()
            } else {
                schedulers.weighIn.schedule(day, time, canJobBeLost)
            }
        }

    private suspend fun <T> applyEachChange(field: (Setup) -> T, apply: suspend (T) -> Unit) {
        attempt {
            setupRepository.observe().map(field).distinctUntilChanged().collect { value ->
                attempt { apply(value) }.onFailure(::recoverLater)
            }
        }.onFailure(::recoverLater)
    }

    private fun recoverLater(failure: Throwable) {
        logFailure(failure)
        recovery.request()
    }
}
