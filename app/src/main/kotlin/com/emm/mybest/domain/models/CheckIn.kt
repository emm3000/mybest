package com.emm.mybest.domain.models

import com.emm.mybest.core.money.Money
import kotlinx.datetime.LocalTime

data class CheckIn(
    val totalSpent: Money,
    val drinks: Int?,
    val returnTime: LocalTime?,
    val mood: Int?,
) {
    val hasDrinks: Boolean get() = drinks != null && drinks > 0
}
