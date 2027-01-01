package com.emm.mybest.features.checkin.presentation.result

import com.emm.mybest.features.checkin.presentation.result.leftover.LeftoverState

data class OutingResultState(
    val outingNumber: Long,
    val dayLabel: String,
    val headline: ResultHeadline,
    val leftover: LeftoverState?,
    val marks: List<LimitMark>,
    val costliestHour: CostliestHourLabels?,
    val arrivalTimeLabel: String?,
)
