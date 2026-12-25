package com.emm.mybest.features.settings.presentation.goals

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.emm.mybest.R
import com.emm.mybest.features.settings.presentation.SETTINGS_GUTTER
import com.emm.mybest.features.settings.presentation.SettingsIntent
import com.emm.mybest.features.settings.presentation.SettingsRow
import com.emm.mybest.features.settings.presentation.toText
import com.emm.mybest.ui.components.atelier.Hairline
import com.emm.mybest.ui.components.atelier.MicroLabel
import com.emm.mybest.ui.components.atelier.MicroLabelStyle
import com.emm.mybest.ui.components.atelier.MicroLabelTone

private val SECTION_TOP = 24.dp

@Composable
internal fun GoalsSection(
    rows: List<GoalRowState>,
    onIntent: (SettingsIntent.GoalIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        MicroLabel(
            text = stringResource(R.string.settings_goals_section),
            style = MicroLabelStyle(tone = MicroLabelTone.Dim),
            modifier = Modifier.padding(start = SETTINGS_GUTTER, top = SECTION_TOP),
        )
        rows.forEach { row ->
            SettingsRow(
                label = stringResource(row.labelRes),
                value = row.value.toText(),
                onClick = { onIntent(SettingsIntent.OnGoalOpen(row.field)) },
            )
            Hairline(inset = SETTINGS_GUTTER)
        }
    }
}
