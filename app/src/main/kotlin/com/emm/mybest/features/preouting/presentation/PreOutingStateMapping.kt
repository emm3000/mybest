package com.emm.mybest.features.preouting.presentation

import com.emm.mybest.core.datetime.formatTwelveHourClock
import com.emm.mybest.core.money.formatPenWithoutZeroCents
import com.emm.mybest.domain.models.ContextInputs
import com.emm.mybest.domain.models.Limits
import com.emm.mybest.domain.models.Tonight
import com.emm.mybest.domain.models.WonNight

internal fun Tonight.toUndecidedState(limits: Limits, contextInputs: ContextInputs) = PreOutingDecisionState.Undecided(
    appDay = appDay,
    outingNumber = nextOutingNumber,
    limits = limits,
    moneyLabel = limits.money.formatPenWithoutZeroCents(),
    returnTimeLabel = limits.returnTime.formatTwelveHourClock(),
    contextLine = contextInputs.lineFor(limits.money),
    canStayIn = canStayIn,
)

internal fun Tonight.toStayedInState(wonNight: WonNight) = PreOutingDecisionState.StayedIn(
    nextOutingNumber = nextOutingNumber,
    estimateLabel = wonNight.estimatedCost?.formatPenWithoutZeroCents(),
)
