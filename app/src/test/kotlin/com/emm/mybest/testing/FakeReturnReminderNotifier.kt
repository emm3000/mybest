package com.emm.mybest.testing

import com.emm.mybest.domain.outing.LiveOuting
import com.emm.mybest.domain.reminder.ReturnReminderNotifier
import kotlin.time.Clock
import kotlin.time.Instant

class FakeReturnReminderNotifier(private val clock: Clock) : ReturnReminderNotifier {

    val shownAt = mutableListOf<Instant>()

    var onScreen: LiveOuting? = null
        private set

    override fun show(outing: LiveOuting) {
        shownAt += clock.now()
        onScreen = outing
    }

    override fun remove() {
        onScreen = null
    }
}
