package com.emm.mybest.features.history.presentation

import androidx.annotation.StringRes
import com.emm.mybest.R
import com.emm.mybest.domain.models.OutingKind
import com.emm.mybest.domain.models.RelapseReason

@StringRes
internal fun OutingKind.labelRes(): Int = when (this) {
    OutingKind.PLANNED -> R.string.history_detail_outing_planned
    OutingKind.UNPLANNED -> R.string.history_detail_outing_unplanned
}

@StringRes
internal fun RelapseReason.labelRes(): Int = when (this) {
    RelapseReason.BROKE_LIMIT -> R.string.history_detail_reason_broke_limit
    RelapseReason.OVER_MONTHLY_LIMIT -> R.string.history_detail_reason_over_monthly_limit
    RelapseReason.UNPLANNED -> R.string.history_detail_reason_unplanned
}
