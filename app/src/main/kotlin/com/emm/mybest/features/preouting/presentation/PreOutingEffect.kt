package com.emm.mybest.features.preouting.presentation

sealed interface PreOutingEffect {
    data object OpenPurchaseGoal : PreOutingEffect
    data class OpenOutingResult(val outingId: Long) : PreOutingEffect
    data object DayAlreadyDecided : PreOutingEffect
    data object NotWonNightDay : PreOutingEffect
    data object ActionFailed : PreOutingEffect
}
