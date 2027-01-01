package com.emm.mybest.features.checkin.presentation.result

import com.emm.mybest.core.datetime.formatEsSpokenDate
import com.emm.mybest.core.datetime.formatTwelveHourClock
import com.emm.mybest.core.money.formatPenWithoutZeroCents
import com.emm.mybest.domain.models.CheckIn
import com.emm.mybest.domain.models.LimitKind
import com.emm.mybest.domain.models.Limits
import com.emm.mybest.domain.outing.CostliestHour
import com.emm.mybest.domain.outing.OutingLeftover
import com.emm.mybest.domain.outing.OutingResult
import com.emm.mybest.features.checkin.presentation.result.leftover.toStateOrNull

internal fun OutingResult.toState(leftover: OutingLeftover): OutingResultState = OutingResultState(
    outingNumber = outingId,
    dayLabel = appDay.formatEsSpokenDate(),
    headline = toHeadline(),
    leftover = leftover.toStateOrNull(),
    marks = limits?.toMarks(checkIn).orEmpty(),
    costliestHour = costliestHour?.toLabels(),
    arrivalTimeLabel = arrivalToShare?.formatTwelveHourClock(),
)

private fun OutingResult.toHeadline(): ResultHeadline {
    val spent = checkIn.totalSpent
    val limit = limits?.money ?: return ResultHeadline.Unplanned(spent.formatPenWithoutZeroCents())
    return when {
        spent < limit -> ResultHeadline.Left((limit - spent).formatPenWithoutZeroCents())
        spent == limit -> ResultHeadline.Exact(spent.formatPenWithoutZeroCents())
        else -> ResultHeadline.Over((spent - limit).formatPenWithoutZeroCents(), daysToReturn)
    }
}

private fun Limits.toMarks(checkIn: CheckIn): List<LimitMark> {
    val recordedLabels = mapOf(
        LimitKind.MONEY to checkIn.totalSpent.formatPenWithoutZeroCents(),
        LimitKind.DRINKS to checkIn.drinks?.toString(),
        LimitKind.RETURN_TIME to checkIn.returnTime?.formatTwelveHourClock(),
    )
    val brokenKinds = evaluate(checkIn).filter { it.exceededBy > 0 }.map { it.kind }
    return recordedLabels.map { (kind, label) ->
        LimitMark(kind, labelOf(kind), label?.let { RecordedValue(it, isKept = kind !in brokenKinds) })
    }
}

private fun Limits.labelOf(kind: LimitKind): String = when (kind) {
    LimitKind.MONEY -> money.formatPenWithoutZeroCents()
    LimitKind.DRINKS -> drinks.toString()
    LimitKind.RETURN_TIME -> returnTime.formatTwelveHourClock()
}

private fun CostliestHour.toLabels() = CostliestHourLabels(
    start = start.formatTwelveHourClock(),
    end = end.formatTwelveHourClock(),
    amount = spent.formatPenWithoutZeroCents(),
)
