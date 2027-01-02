package com.emm.mybest.domain.outing

import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.models.Outing

internal fun Outing.leftoverOrNull(): Money? {
    val limit = limits?.money ?: return null
    val spent = checkIn?.totalSpent ?: return null
    return (limit - spent).takeIf { it > Money.ZERO }
}
