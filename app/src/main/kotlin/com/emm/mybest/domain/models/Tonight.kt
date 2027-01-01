package com.emm.mybest.domain.models

import kotlinx.datetime.LocalDate

data class Tonight(
    val appDay: LocalDate,
    val decision: NightDecision,
    val canStayIn: Boolean,
    val nextOutingNumber: Long,
    val startingLimits: Limits,
)
