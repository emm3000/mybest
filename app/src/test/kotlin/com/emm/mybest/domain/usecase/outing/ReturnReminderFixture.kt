package com.emm.mybest.domain.usecase.outing

import com.emm.mybest.core.coroutines.attempt
import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.domain.models.Outing
import com.emm.mybest.domain.repository.BackupRepository
import com.emm.mybest.domain.repository.RestoreResult
import com.emm.mybest.domain.usecase.RestoreDatabaseBackupUseCase
import com.emm.mybest.testing.FakeNotificationDismissals
import com.emm.mybest.testing.FakeOutingExpenseRepository
import com.emm.mybest.testing.FakeOutingRepository
import com.emm.mybest.testing.FakeReturnAlarm
import com.emm.mybest.testing.FakeReturnReminderNotifier
import com.emm.mybest.testing.FakeReturnReminderStatuses
import com.emm.mybest.testing.MutableClock
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.datetime.LocalTime
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

internal val FRIDAY_AT_21_00: Instant = SATURDAY_AT_02_00 - 5.hours

private const val MAX_ALARMS = 20

internal class ReturnReminderFixture(returnTime: LocalTime = LIMITS.returnTime, plannedAt: Instant = FRIDAY_AT_21_00) {
    private val outing = LIVE.copy(limits = LIMITS.copy(returnTime = returnTime))

    var timeZone = LIMA
    val clock = MutableClock(plannedAt)
    val outings = FakeOutingRepository(listOf(outing))
    val expenses = FakeOutingExpenseRepository(mapOf(LIVE.id to emptyList()))
    val alarm = FakeReturnAlarm()
    val notifier = FakeReturnReminderNotifier(clock)
    private val statuses = FakeReturnReminderStatuses()
    private val appDayClock = AppDayClock(clock) { timeZone }
    private val observeLiveOuting = ObserveLiveOutingUseCase(outings, expenses, appDayClock)

    val update = UpdateReturnReminderUseCase(observeLiveOuting, statuses, alarm, notifier, appDayClock)
    val sync = SyncReturnReminderUseCase(observeLiveOuting, update)

    suspend fun reboot(offFor: Duration) {
        alarm.cancel()
        clock.instant += offFor
        update()
    }

    suspend fun plan(returnTime: LocalTime) {
        outings.recordPlanned(FRIDAY, LIMITS.copy(returnTime = returnTime))
        update()
    }

    suspend fun restoreBackupWith(vararg restored: Outing) {
        val backups = mockk<BackupRepository>()
        coEvery { backups.restoreDatabase(any()) } returns Result.success(RestoreResult.RequiresRestart)
        RestoreDatabaseBackupUseCase(backups, statuses, FakeNotificationDismissals(), logFailure = {
            throw it
        })("content://backup")
        outings.replaceWith(restored.toList())
        update()
    }

    suspend fun passTimeUntil(end: Instant, latenessOf: (wait: Duration) -> Duration = { Duration.ZERO }) {
        var alarmsLeft = MAX_ALARMS
        var delivery = nextDelivery(latenessOf)
        while (delivery != null && delivery <= end) {
            check(alarmsLeft-- > 0) { "More than $MAX_ALARMS alarms before $end" }
            alarm.cancel()
            clock.instant = delivery
            attempt { update() }
            delivery = nextDelivery(latenessOf)
        }
        clock.instant = end
    }

    private fun nextDelivery(latenessOf: (wait: Duration) -> Duration): Instant? {
        val at = alarm.at ?: return null
        return maxOf(at, clock.instant) + latenessOf(at - clock.instant)
    }
}

internal fun longestDelayAndroidAllows(wait: Duration): Duration = minOf(wait * 0.75, 1.hours)
