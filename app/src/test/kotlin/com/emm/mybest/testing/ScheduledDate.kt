package com.emm.mybest.testing

import androidx.work.PeriodicWorkRequest
import kotlin.time.Clock
import kotlin.time.Instant

fun PeriodicWorkRequest.scheduledDate(clock: Clock): Instant {
    val override = workSpec.nextScheduleTimeOverride
    if (override == Long.MAX_VALUE) {
        return Instant.fromEpochMilliseconds(clock.now().toEpochMilliseconds() + workSpec.initialDelay)
    }

    return Instant.fromEpochMilliseconds(override)
}
