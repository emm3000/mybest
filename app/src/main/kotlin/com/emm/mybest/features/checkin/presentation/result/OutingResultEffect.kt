package com.emm.mybest.features.checkin.presentation.result

sealed interface OutingResultEffect {
    data object OpenPurchaseGoal : OutingResultEffect
    data object KeepFailed : OutingResultEffect
    data class OpenShareSheet(val imageUri: String, val timeLabel: String) : OutingResultEffect
    data object ShareFailed : OutingResultEffect
}
