package com.emm.mybest.testing

import com.emm.mybest.domain.reminder.ReturnAlarm
import kotlin.time.Instant

class FakeReturnAlarm : ReturnAlarm {

    var at: Instant? = null
        private set

    override fun set(at: Instant) {
        this.at = at
    }

    override fun cancel() {
        at = null
    }
}
