package com.emm.mybest.features.home.presentation.pastoutings

import com.emm.mybest.core.datetime.YearMonthValue
import com.emm.mybest.core.datetime.formatEsMonth
import com.emm.mybest.core.money.Money
import com.emm.mybest.core.money.formatPenWithoutZeroCents
import com.emm.mybest.domain.models.GoalProgress
import com.emm.mybest.domain.models.NightDecision
import com.emm.mybest.domain.models.ReturnTime
import com.emm.mybest.domain.models.Tonight
import com.emm.mybest.domain.usecase.checkin.CheckInTask
import com.emm.mybest.domain.usecase.dailycheck.CheckWeek
import com.emm.mybest.domain.usecase.home.PastEvening
import com.emm.mybest.features.home.presentation.checks.ChecksTitle
import com.emm.mybest.features.home.presentation.checks.WaitingCheckIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil

private const val FULL_PERCENT = 100f

internal fun PastOutingsUseCases.observeWith(checkWeeks: Flow<List<CheckWeek>>): Flow<PastOutingsState> = combine(
    observePastEvenings(),
    observeGoalProgress(),
    observeTonight(),
    observeCheckInTask(),
    observeReturnTimes().combine(checkWeeks, ::Pair),
) { evenings, goalProgress, tonight, task, (returnTimes, weeks) ->
    PastOutingsState(
        today = tonight.appDay.dayOfWeek,
        outingNumber = tonight.shownOutingNumber(),
        mainAction = tonight.decision.toMainAction(),
        month = evenings.closedOutings().toMonthState(YearMonthValue.from(tonight.appDay)),
        goal = goalProgress?.toGoalState(),
        evenings = evenings,
        highestSpent = evenings.closedOutings().maxOfOrNull { it.spent } ?: Money.ZERO,
        waitingCheckIn = task.toWaitingCheckIn(),
        checksTitle = returnTitleOn(tonight.appDay, returnTimes) ?: plainTitleOn(tonight.appDay, evenings),
        checkWeeks = weeks,
    )
}

private fun Tonight.shownOutingNumber(): Long = when (val decision = decision) {
    is NightDecision.WentOut -> decision.outingId
    NightDecision.Undecided, is NightDecision.OutingClosed, is NightDecision.StayedIn -> nextOutingNumber
}

private fun NightDecision.toMainAction(): MainAction? = when (this) {
    NightDecision.Undecided -> MainAction.GO_OUT
    is NightDecision.WentOut -> MainAction.LIVE_OUTING
    is NightDecision.OutingClosed, is NightDecision.StayedIn -> null
}

private fun List<PastEvening>.closedOutings(): List<PastEvening.ClosedOuting> = filterIsInstance<PastEvening.ClosedOuting>()

private fun List<PastEvening.ClosedOuting>.toMonthState(month: YearMonthValue): MonthState {
    val outings = filter { it.appDay in month.days() }
    val spent = outings.fold(Money.ZERO) { sum, outing -> sum + outing.spent }
    return MonthState(
        monthLabel = month.formatEsMonth(),
        spentLabel = spent.formatPenWithoutZeroCents(),
        outingCount = outings.size,
        cleanCount = outings.count { !it.isRelapse },
    )
}

private fun GoalProgress.toGoalState() = GoalState(
    name = goal.name,
    contributedLabel = contributed.formatPenWithoutZeroCents(),
    priceLabel = goal.price.formatPenWithoutZeroCents(),
    share = percent / FULL_PERCENT,
)

private fun CheckInTask.toWaitingCheckIn(): WaitingCheckIn? = when (this) {
    is CheckInTask.PendingOuting -> WaitingCheckIn.OPEN_WRISTBAND
    is CheckInTask.AskUnplanned -> WaitingCheckIn.UNANSWERED_EVENING
    CheckInTask.NoTask -> null
}

private fun returnTitleOn(today: LocalDate, returnTimes: List<ReturnTime>): ChecksTitle? {
    val latest = returnTimes.firstOrNull() ?: return null
    val daysSinceRelapse = latest.relapseAppDay.daysUntil(today)
    return when {
        daysSinceRelapse == 0 -> null
        latest.returnAppDay == null -> ChecksTitle.SinceRelapse(daysSinceRelapse)
        latest.returnAppDay == today -> ChecksTitle.Returned(daysSinceRelapse)
        else -> null
    }
}

private fun plainTitleOn(today: LocalDate, evenings: List<PastEvening>): ChecksTitle =
    if (evenings.isEmpty()) ChecksTitle.OtherDays else ChecksTitle.Today(today.dayOfWeek)
