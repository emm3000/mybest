package com.emm.mybest.features.history.presentation.logbook

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.datetime.LocalDate

@Immutable
data class LogbookDayState(
    val appDay: LocalDate,
    val dateLabel: String,
    val isToday: Boolean,
    val rows: ImmutableList<LogbookRowState>,
)
