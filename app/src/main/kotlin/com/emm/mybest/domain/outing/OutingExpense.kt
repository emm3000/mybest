package com.emm.mybest.domain.outing

import com.emm.mybest.core.money.Money
import kotlin.time.Instant

data class OutingExpense(
    val amount: Money,
    val isDrink: Boolean,
    val loggedAt: Instant,
)
