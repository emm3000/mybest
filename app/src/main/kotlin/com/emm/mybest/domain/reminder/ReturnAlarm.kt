package com.emm.mybest.domain.reminder

import kotlin.time.Instant

interface ReturnAlarm {
    fun set(at: Instant)

    fun cancel()
}
