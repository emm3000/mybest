package com.emm.mybest.domain.outing

interface LiveOutingNotifier {
    fun show(outing: LiveOuting, hasDrinkFailed: Boolean)

    fun remove()
}
