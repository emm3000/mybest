package com.emm.mybest.domain.usecase.dailycheck

import com.emm.mybest.domain.models.DailyCheckType
import com.emm.mybest.domain.models.Outing

internal fun DailyCheckType.canBeAnsweredAfter(outingsOfTheDay: List<Outing>): Boolean =
    this != DailyCheckType.ALCOHOL || outingsOfTheDay.none { it.checkIn?.hasDrinks == true }
