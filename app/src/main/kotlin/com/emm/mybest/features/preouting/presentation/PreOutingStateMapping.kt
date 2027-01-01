package com.emm.mybest.features.preouting.presentation

import com.emm.mybest.core.datetime.formatTwelveHourClock
import com.emm.mybest.core.money.formatPenWithoutZeroCents
import com.emm.mybest.domain.models.ContextInputs
import com.emm.mybest.domain.models.Limits
import com.emm.mybest.domain.models.NightDecision
import com.emm.mybest.domain.models.Tonight

internal fun Tonight.toDecisionState(limits: Limits, contextInputs: ContextInputs): PreOutingDecisionState =
    when (val decision = decision) {
        NightDecision.Undecided -> PreOutingDecisionState.Undecided(
            appDay = appDay,
            outingNumber = nextOutingNumber,
            limits = limits,
            moneyLabel = limits.money.formatPenWithoutZeroCents(),
            returnTimeLabel = limits.returnTime.formatTwelveHourClock(),
            contextLine = contextInputs.lineFor(limits.money),
            canStayIn = canStayIn,
        )
        is NightDecision.WentOut -> PreOutingDecisionState.WentOut(
            outingNumber = decision.outing.id,
            limits = decision.outing.limits?.toPlannedLimits(),
        )
        is NightDecision.StayedIn -> PreOutingDecisionState.StayedIn(
            nextOutingNumber = nextOutingNumber,
            estimateLabel = decision.wonNight.estimatedCost?.formatPenWithoutZeroCents(),
        )
    }

private fun Limits.toPlannedLimits() = PreOutingDecisionState.PlannedLimits(
    moneyLabel = money.formatPenWithoutZeroCents(),
    drinks = drinks,
    returnTimeLabel = returnTime.formatTwelveHourClock(),
)
