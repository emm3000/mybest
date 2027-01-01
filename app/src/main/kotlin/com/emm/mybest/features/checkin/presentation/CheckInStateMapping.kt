package com.emm.mybest.features.checkin.presentation

import com.emm.mybest.core.datetime.MONTH_ABBR_ES
import com.emm.mybest.core.datetime.formatHhMm
import com.emm.mybest.core.datetime.shortEs
import com.emm.mybest.core.money.formatPen
import com.emm.mybest.domain.models.Limits
import com.emm.mybest.domain.models.OutingKind
import com.emm.mybest.domain.outing.OutingResult
import com.emm.mybest.domain.usecase.checkin.CheckInTask
import com.emm.mybest.features.checkin.presentation.result.toState
import kotlinx.datetime.LocalDate

internal fun toCheckInState(task: CheckInTask?, editedForms: Map<Long, CheckInForm>): CheckInState =
    task?.toState(editedForms) ?: CheckInState()

internal fun OutingResult.toCheckInState(): CheckInState = CheckInState(isLoaded = true, result = toState())

private fun CheckInTask.toState(editedForms: Map<Long, CheckInForm>): CheckInState = when (this) {
    is CheckInTask.PendingOuting -> toFormState(shownForm(editedForms))
    is CheckInTask.AskUnplanned -> CheckInState(
        isLoaded = true,
        step = CheckInStep.QUESTION,
        dayLabel = eveningAppDay.toDayLabel(),
    )
    CheckInTask.NoTask -> CheckInState(isLoaded = true)
}

private fun CheckInTask.PendingOuting.toFormState(form: CheckInForm): CheckInState = CheckInState(
    isLoaded = true,
    step = CheckInStep.FORM,
    dayLabel = outing.appDay.toDayLabel(),
    isWristbandOnSinceLastNight = isFromEveningBefore && outing.kind == OutingKind.PLANNED,
    limits = outing.limits?.toState(),
    form = form,
    returnTimeLabel = form.returnTime?.formatHhMm(),
    canSave = form.isCompleteFor(outing.kind),
)

private fun Limits.toState(): CheckInLimitsState = CheckInLimitsState(
    moneyLabel = money.formatPen(),
    drinksLabel = drinks.toString(),
    returnTimeLabel = returnTime.formatHhMm(),
)

private fun LocalDate.toDayLabel(): String =
    "${dayOfWeek.shortEs()} · $day ${MONTH_ABBR_ES.getValue(month.ordinal + 1)}"
