package com.emm.mybest.features.history.presentation

import com.emm.mybest.core.datetime.MONTH_ABBR_ES
import com.emm.mybest.core.datetime.YearMonthValue
import com.emm.mybest.domain.models.WeightEntry
import java.util.Locale

internal fun YearMonthValue.toNavigationLabel(): String {
    val previous = MONTH_ABBR_ES.getValue(minusMonths(1).month)
    val next = MONTH_ABBR_ES.getValue(plusMonths(1).month)
    return "← $previous · $next →"
}

internal fun WeightEntry.toLabel(): String {
    val base = String.format(Locale.ROOT, "%.1f kg", weight)
    return if (note.isNullOrBlank()) base else "$base · $note"
}
