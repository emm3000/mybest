package com.emm.mybest.domain.usecase.dailycheck

import com.emm.mybest.domain.models.DailyCheckType
import kotlinx.datetime.DayOfWeek

data class CheckWeek(
    val type: DailyCheckType,
    val keptDays: Set<DayOfWeek>,
    val canBeAnswered: Boolean,
)
