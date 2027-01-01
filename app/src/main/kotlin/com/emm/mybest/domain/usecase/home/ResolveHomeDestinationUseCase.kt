package com.emm.mybest.domain.usecase.home

import com.emm.mybest.core.datetime.APP_DAY_START
import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.core.datetime.EVENING_START
import com.emm.mybest.core.datetime.MORNING_AFTER_CUTOFF
import com.emm.mybest.domain.models.NightDecision
import com.emm.mybest.domain.models.Tonight
import com.emm.mybest.domain.usecase.checkin.CheckInTask
import com.emm.mybest.domain.usecase.checkin.ObserveCheckInTaskUseCase
import com.emm.mybest.domain.usecase.preouting.ObserveTonightUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime

private val WINDOW_STARTS = listOf(APP_DAY_START, MORNING_AFTER_CUTOFF, EVENING_START)

class ResolveHomeDestinationUseCase(
    private val observeCheckInTask: ObserveCheckInTaskUseCase,
    private val observeTonight: ObserveTonightUseCase,
    private val appDayClock: AppDayClock,
) {

    operator fun invoke(): Flow<HomeDestination> = combine(
        appDayClock.observeLocalDateTime(WINDOW_STARTS),
        observeCheckInTask(),
        observeTonight(),
    ) { now, task, tonight -> destinationOf(now.time, task, tonight) }.distinctUntilChanged()

    private fun destinationOf(time: LocalTime, task: CheckInTask, tonight: Tonight): HomeDestination = when {
        tonight.decision == NightDecision.WentOut -> HomeDestination.LIVE_OUTING
        isMorning(time) && task != CheckInTask.NoTask -> HomeDestination.CHECK_IN
        isEvening(time) -> eveningDestinationOf(tonight)
        else -> HomeDestination.DAILY_CHECKS
    }

    private fun eveningDestinationOf(tonight: Tonight): HomeDestination = when {
        tonight.canStayIn && tonight.decision == NightDecision.Undecided -> HomeDestination.PRE_OUTING
        tonight.appDay.dayOfWeek == DayOfWeek.SUNDAY -> HomeDestination.WEEKLY_SUMMARY
        else -> HomeDestination.DAILY_CHECKS
    }

    private fun isMorning(time: LocalTime): Boolean = time >= APP_DAY_START && time < MORNING_AFTER_CUTOFF

    private fun isEvening(time: LocalTime): Boolean = time >= EVENING_START || time < APP_DAY_START
}
