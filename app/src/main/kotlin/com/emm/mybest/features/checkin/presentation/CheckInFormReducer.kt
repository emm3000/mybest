package com.emm.mybest.features.checkin.presentation

import com.emm.mybest.domain.usecase.checkin.CheckInTask
import kotlinx.datetime.LocalTime

internal fun Map<Long, CheckInForm>.afterEdit(task: CheckInTask?, intent: CheckInIntent): Map<Long, CheckInForm> {
    val pending = task as? CheckInTask.PendingOuting ?: return this
    return this + (pending.outing.id to pending.shownForm(editedForms = this).reduce(intent))
}

private fun CheckInForm.reduce(intent: CheckInIntent): CheckInForm = when (intent) {
    is CheckInIntent.OnSpentChange -> copy(spentInput = intent.value)
    is CheckInIntent.OnDrinksChange -> copy(drinksInput = intent.value.filter(Char::isDigit))
    CheckInIntent.OnReturnTimeClick -> copy(isTimePickerOpen = true)
    CheckInIntent.OnReturnTimeDismiss -> copy(isTimePickerOpen = false)
    is CheckInIntent.OnReturnTimeSelected -> copy(
        returnTime = LocalTime(intent.hour, intent.minute),
        isTimePickerOpen = false,
    )
    is CheckInIntent.OnMoodSelect -> copy(mood = intent.mood)
    else -> this
}
