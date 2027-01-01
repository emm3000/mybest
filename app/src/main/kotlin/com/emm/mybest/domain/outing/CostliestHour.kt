package com.emm.mybest.domain.outing

import com.emm.mybest.core.money.Money
import kotlinx.datetime.LocalTime

data class CostliestHour(val start: LocalTime, val end: LocalTime, val spent: Money)
