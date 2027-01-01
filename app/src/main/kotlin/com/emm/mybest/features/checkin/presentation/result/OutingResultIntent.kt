package com.emm.mybest.features.checkin.presentation.result

import com.emm.mybest.domain.media.PngImage

sealed interface OutingResultIntent {
    data object OnKeepLeftoverClick : OutingResultIntent
    data object OnChooseGoalClick : OutingResultIntent
    class OnShareArrivalClick(val drawImage: suspend () -> PngImage) : OutingResultIntent
}
