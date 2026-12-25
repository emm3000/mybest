package com.emm.mybest.features.settings.presentation.reminders

import com.emm.mybest.R
import com.emm.mybest.core.datetime.formatHhMm
import com.emm.mybest.domain.models.Setup
import com.emm.mybest.features.settings.presentation.SettingsRowValue

data class RemindersState(
    val rows: List<ReminderRowState>,
    val debtRow: ReminderRowState,
    val isPhotoReminderEnabled: Boolean,
)

private val LISTED_REMINDERS = listOf(
    ReminderField.PRE_OUTING_TIME,
    ReminderField.CHECK_IN_TIME,
    ReminderField.WEIGH_IN_DAY,
    ReminderField.WEIGH_IN_TIME,
)

internal fun Setup.toRemindersState(): RemindersState = RemindersState(
    rows = LISTED_REMINDERS.map { it.rowIn(this) },
    debtRow = ReminderField.DEBT_TIME.rowIn(this),
    isPhotoReminderEnabled = isPhotoReminderEnabled,
)

private fun ReminderField.rowIn(setup: Setup): ReminderRowState =
    ReminderRowState(field = this, labelRes = labelRes, value = valueIn(setup), isSet = isSetIn(setup))

private fun ReminderField.valueIn(setup: Setup): SettingsRowValue {
    val day = setup.weighInDay.takeIf { this == ReminderField.WEIGH_IN_DAY }
    val time = timeIn(setup)
    return when {
        day != null -> SettingsRowValue.Resource(day.weekdayRes)
        time != null -> SettingsRowValue.Text(time.formatHhMm())
        else -> SettingsRowValue.Resource(R.string.settings_goal_unset)
    }
}
