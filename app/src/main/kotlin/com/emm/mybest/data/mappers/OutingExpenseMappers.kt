package com.emm.mybest.data.mappers

import com.emm.mybest.core.money.Money
import com.emm.mybest.data.outing.OutingExpenseEntity
import com.emm.mybest.domain.outing.OutingExpense
import kotlin.time.Instant

fun OutingExpense.toEntity(outingId: Long): OutingExpenseEntity = OutingExpenseEntity(
    outingId = outingId,
    loggedAtEpochMs = loggedAt.toEpochMilliseconds(),
    amountCents = amount.cents,
    isDrink = isDrink,
)

fun OutingExpenseEntity.toDomain(): OutingExpense = OutingExpense(
    amount = Money(amountCents),
    isDrink = isDrink,
    loggedAt = Instant.fromEpochMilliseconds(loggedAtEpochMs),
)
