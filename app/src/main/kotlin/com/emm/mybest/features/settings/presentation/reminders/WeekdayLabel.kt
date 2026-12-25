package com.emm.mybest.features.settings.presentation.reminders

import androidx.annotation.StringRes
import com.emm.mybest.R
import kotlinx.datetime.DayOfWeek

@get:StringRes
internal val DayOfWeek.weekdayRes: Int
    get() = when (this) {
        DayOfWeek.MONDAY -> R.string.settings_weekday_monday
        DayOfWeek.TUESDAY -> R.string.settings_weekday_tuesday
        DayOfWeek.WEDNESDAY -> R.string.settings_weekday_wednesday
        DayOfWeek.THURSDAY -> R.string.settings_weekday_thursday
        DayOfWeek.FRIDAY -> R.string.settings_weekday_friday
        DayOfWeek.SATURDAY -> R.string.settings_weekday_saturday
        DayOfWeek.SUNDAY -> R.string.settings_weekday_sunday
    }
