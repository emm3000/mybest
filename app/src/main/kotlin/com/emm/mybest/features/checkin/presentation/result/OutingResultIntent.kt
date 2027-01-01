package com.emm.mybest.features.checkin.presentation.result

sealed interface OutingResultIntent {
    data object OnKeepLeftoverClick : OutingResultIntent
    data object OnChooseGoalClick : OutingResultIntent
}
