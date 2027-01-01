package com.emm.mybest.features.checkin.presentation.result

data class OutingResultState(
    val outingNumber: Long,
    val dayLabel: String,
    val headline: ResultHeadline,
    val marks: List<LimitMark>,
    val costliestHour: CostliestHourLabels?,
)
