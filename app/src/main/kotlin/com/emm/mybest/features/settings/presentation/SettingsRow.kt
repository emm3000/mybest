package com.emm.mybest.features.settings.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.emm.mybest.ui.components.atelier.AtelierCaret
import com.emm.mybest.ui.components.atelier.MicroLabel
import com.emm.mybest.ui.theme.AtelierInk
import com.emm.mybest.ui.theme.AtelierInkSecondary
import com.emm.mybest.ui.theme.AtelierMonoFamily
import com.emm.mybest.ui.theme.AtelierSerifFamily

internal val SETTINGS_GUTTER = 28.dp

private val ROW_VERTICAL_PADDING = 18.dp
private val ROW_INNER_GAP = 18.dp
private val VALUE_ROW_TOP = 8.dp
private val VALUE_SECOND_ACTION_GAP = 14.dp
private val VALUE_SIZE = 26.sp
private val SECOND_ACTION_SIZE = 10.sp
private val SECOND_ACTION_LETTER_SPACING = 0.16.em

@Composable
internal fun SettingsRow(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    secondActionLabel: String? = null,
    onSecondActionClick: () -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = SETTINGS_GUTTER, vertical = ROW_VERTICAL_PADDING),
        horizontalArrangement = Arrangement.spacedBy(ROW_INNER_GAP),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            MicroLabel(text = label)
            Row(
                modifier = Modifier.padding(top = VALUE_ROW_TOP),
                horizontalArrangement = Arrangement.spacedBy(VALUE_SECOND_ACTION_GAP),
                verticalAlignment = Alignment.Bottom,
            ) {
                ValueText(value)
                if (secondActionLabel != null) SecondActionText(text = secondActionLabel, onClick = onSecondActionClick)
            }
        }
        AtelierCaret()
    }
}

@Composable
private fun ValueText(text: String) {
    Text(
        text = text,
        style = TextStyle(
            fontFamily = AtelierSerifFamily,
            fontSize = VALUE_SIZE,
            color = AtelierInk,
        ),
    )
}

@Composable
private fun SecondActionText(
    text: String,
    onClick: () -> Unit,
) {
    Text(
        text = text,
        modifier = Modifier.clickable(onClick = onClick),
        style = TextStyle(
            fontFamily = AtelierMonoFamily,
            fontSize = SECOND_ACTION_SIZE,
            letterSpacing = SECOND_ACTION_LETTER_SPACING,
            color = AtelierInkSecondary,
        ),
    )
}
