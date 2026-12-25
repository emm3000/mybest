package com.emm.mybest.features.settings.presentation.reminders

import androidx.annotation.StringRes
import com.emm.mybest.R
import com.emm.mybest.domain.models.Setup
import kotlinx.datetime.LocalTime

enum class ReminderField {
    PRE_OUTING_TIME,
    CHECK_IN_TIME,
    WEIGH_IN_DAY,
    WEIGH_IN_TIME,
    DEBT_TIME,
}

@get:StringRes
internal val ReminderField.labelRes: Int
    get() = when (this) {
        ReminderField.PRE_OUTING_TIME -> R.string.settings_reminder_pre_outing_label
        ReminderField.CHECK_IN_TIME -> R.string.settings_reminder_check_in_label
        ReminderField.WEIGH_IN_DAY -> R.string.settings_reminder_weigh_in_day_label
        ReminderField.WEIGH_IN_TIME -> R.string.settings_reminder_weigh_in_time_label
        ReminderField.DEBT_TIME -> R.string.settings_reminder_debt_label
    }

internal fun ReminderField.isSetIn(setup: Setup): Boolean =
    if (this == ReminderField.WEIGH_IN_DAY) setup.weighInDay != null else timeIn(setup) != null

internal fun ReminderField.timeIn(setup: Setup): LocalTime? = when (this) {
    ReminderField.PRE_OUTING_TIME -> setup.preOutingReminderTime
    ReminderField.CHECK_IN_TIME -> setup.checkInReminderTime
    ReminderField.WEIGH_IN_TIME -> setup.weighInReminderTime
    ReminderField.DEBT_TIME -> setup.debtReminderTime
    ReminderField.WEIGH_IN_DAY -> null
}

internal fun ReminderField.withTime(setup: Setup, time: LocalTime?): Setup = when (this) {
    ReminderField.PRE_OUTING_TIME -> setup.copy(preOutingReminderTime = time)
    ReminderField.CHECK_IN_TIME -> setup.copy(checkInReminderTime = time)
    ReminderField.WEIGH_IN_TIME -> setup.copy(weighInReminderTime = time)
    ReminderField.DEBT_TIME -> setup.copy(debtReminderTime = time)
    ReminderField.WEIGH_IN_DAY -> setup
}
