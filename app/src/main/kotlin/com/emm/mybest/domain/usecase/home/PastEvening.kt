package com.emm.mybest.domain.usecase.home

import com.emm.mybest.core.money.Money
import kotlinx.datetime.LocalDate

sealed interface PastEvening {
    val appDay: LocalDate

    data class ClosedOuting(
        override val appDay: LocalDate,
        val outingId: Long,
        val spent: Money,
        val isRelapse: Boolean,
    ) : PastEvening

    data class StayedIn(override val appDay: LocalDate) : PastEvening
}
