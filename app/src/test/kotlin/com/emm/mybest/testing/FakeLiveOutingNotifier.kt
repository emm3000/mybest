package com.emm.mybest.testing

import com.emm.mybest.domain.outing.LiveOuting
import com.emm.mybest.domain.outing.LiveOutingNotifier

class FakeLiveOutingNotifier : LiveOutingNotifier {

    val history = mutableListOf<LiveOuting?>()

    val shown: LiveOuting? get() = history.lastOrNull()

    var saysDrinkFailed = false
        private set

    override fun show(outing: LiveOuting, hasDrinkFailed: Boolean) {
        history += outing
        saysDrinkFailed = hasDrinkFailed
    }

    override fun remove() {
        history += null
    }
}
