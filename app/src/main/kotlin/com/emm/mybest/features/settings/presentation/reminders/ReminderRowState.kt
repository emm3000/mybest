package com.emm.mybest.features.settings.presentation.reminders

import androidx.annotation.StringRes
import com.emm.mybest.features.settings.presentation.SettingsRowValue

data class ReminderRowState(
    val field: ReminderField,
    @StringRes val labelRes: Int,
    val value: SettingsRowValue,
    val isSet: Boolean,
)
