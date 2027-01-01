package com.emm.mybest.features.preouting.presentation.cut

import com.emm.mybest.domain.usecase.outing.CutWristbandResult
import com.emm.mybest.domain.usecase.outing.CutWristbandUseCase

class CutAndRequestResult(
    private val cutWristband: CutWristbandUseCase,
    private val resultRequest: OutingResultRequest,
) {

    suspend operator fun invoke() {
        when (val result = cutWristband()) {
            is CutWristbandResult.Cut -> resultRequest.make(result.outingId)
            CutWristbandResult.NoLiveOuting -> Unit
        }
    }
}
