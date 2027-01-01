package com.emm.mybest.features.home.presentation.pastoutings

import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.usecase.dailycheck.CheckWeek
import com.emm.mybest.domain.usecase.home.PastEvening
import com.emm.mybest.features.home.presentation.checks.ChecksTitle
import com.emm.mybest.features.home.presentation.checks.WaitingCheckIn
import kotlinx.datetime.DayOfWeek

data class PastOutingsState(
    val today: DayOfWeek,
    val outingNumber: Long,
    val mainAction: MainAction?,
    val month: MonthState,
    val goal: GoalState?,
    val evenings: List<PastEvening>,
    val highestSpent: Money,
    val waitingCheckIn: WaitingCheckIn?,
    val checksTitle: ChecksTitle,
    val checkWeeks: List<CheckWeek>,
)
