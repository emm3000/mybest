package com.emm.mybest.domain.usecase.outing

import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.models.CheckIn
import com.emm.mybest.domain.models.Limits
import com.emm.mybest.domain.models.Outing
import com.emm.mybest.domain.models.OutingKind
import com.emm.mybest.domain.outing.OutingExpense
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.time.Instant

internal val LIMA = TimeZone.of("America/Lima")
internal val FRIDAY = LocalDate(2026, 11, 6)
internal val SATURDAY_AT_01_00 = saturdayAt(1)
internal val SATURDAY_AT_02_00 = saturdayAt(2)
internal val SATURDAY_AT_05_00 = saturdayAt(5)

internal val LIMITS = Limits(money = Money(100_00), drinks = 3, returnTime = LocalTime(2, 0))
internal val LIVE = Outing(id = 7, appDay = FRIDAY, kind = OutingKind.PLANNED, limits = LIMITS, checkIn = null)
internal val UNPLANNED = LIVE.copy(kind = OutingKind.UNPLANNED, limits = null)
internal val CHECKED_IN = LIVE.copy(checkIn = CheckIn(Money(90_00), drinks = 2, LocalTime(1, 30), mood = 4))

internal val DRINK = OutingExpense(Money(25_00), isDrink = true, loggedAt = SATURDAY_AT_01_00)
internal val TAXI = OutingExpense(Money(12_50), isDrink = false, loggedAt = SATURDAY_AT_02_00)

private fun saturdayAt(hour: Int): Instant =
    LocalDateTime(LocalDate(2026, 11, 7), LocalTime(hour, 0)).toInstant(LIMA)
