package com.emm.mybest.domain.outing

import com.emm.mybest.domain.models.CheckIn
import com.emm.mybest.domain.models.Limits
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

data class OutingResult(
    val outingId: Long,
    val appDay: LocalDate,
    val limits: Limits?,
    val checkIn: CheckIn,
    val costliestHour: CostliestHour?,
    val daysToReturn: Int?,
    val arrivalToShare: LocalTime?,
)
