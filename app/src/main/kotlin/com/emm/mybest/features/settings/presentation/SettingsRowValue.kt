package com.emm.mybest.features.settings.presentation

import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource

sealed interface SettingsRowValue {
    data class Text(val text: String) : SettingsRowValue

    data class Resource(
        @StringRes val res: Int,
        val arg: String? = null,
    ) : SettingsRowValue

    data class Plural(
        @PluralsRes val res: Int,
        val count: Int,
    ) : SettingsRowValue
}

@Composable
internal fun SettingsRowValue.toText(): String = when (this) {
    is SettingsRowValue.Text -> text
    is SettingsRowValue.Resource -> if (arg == null) stringResource(res) else stringResource(res, arg)
    is SettingsRowValue.Plural -> pluralStringResource(res, count, count)
}
