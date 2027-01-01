package com.emm.mybest.domain.usecase.outing

sealed interface CutWristbandResult {
    data class Cut(val outingId: Long) : CutWristbandResult
    data object NoLiveOuting : CutWristbandResult
}
