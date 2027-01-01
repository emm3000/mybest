package com.emm.mybest.features.checkin.presentation.result

sealed interface ResultHeadline {
    data class Left(val amountLabel: String) : ResultHeadline
    data class Exact(val amountLabel: String) : ResultHeadline
    data class Over(val amountLabel: String, val daysToReturn: Int?) : ResultHeadline
    data class Unplanned(val amountLabel: String) : ResultHeadline
}
