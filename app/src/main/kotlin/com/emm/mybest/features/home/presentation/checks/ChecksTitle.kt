package com.emm.mybest.features.home.presentation.checks

import kotlinx.datetime.DayOfWeek

sealed interface ChecksTitle {
    data object OtherDays : ChecksTitle
    data class Today(val dayOfWeek: DayOfWeek) : ChecksTitle
    data class SinceRelapse(val days: Int) : ChecksTitle
    data class Returned(val days: Int) : ChecksTitle
}
