package com.emm.mybest.features.history.presentation.calendar

import kotlinx.datetime.LocalDate

internal data class DayCellState(
    val day: Int,
    val date: LocalDate,
    val marks: DayMarksState,
    val isToday: Boolean,
    val isFuture: Boolean,
)
