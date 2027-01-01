package com.emm.mybest.features.preouting.presentation.live

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.emm.mybest.R
import com.emm.mybest.features.preouting.presentation.GROUND_GUTTER
import com.emm.mybest.ui.components.wristband.WristbandButton
import com.emm.mybest.ui.theme.WristbandInk
import com.emm.mybest.ui.theme.WristbandType

private val BOTTOM_PADDING = 12.dp
private val UNDO_ROW_MIN_HEIGHT = 54.dp
private val UNDO_PADDING = 14.dp
private const val LOGGED_ALPHA = 0.8f

@Composable
internal fun DrinkControls(
    lastPriceLabel: String?,
    buttonColor: Color,
    onDrinkClick: () -> Unit,
    onUndoClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.padding(start = GROUND_GUTTER, end = GROUND_GUTTER, bottom = BOTTOM_PADDING)) {
        Box(Modifier.heightIn(min = UNDO_ROW_MIN_HEIGHT)) {
            if (lastPriceLabel != null) LastDrinkRow(lastPriceLabel, onUndoClick)
        }
        WristbandButton(
            text = drinkButtonLabel(lastPriceLabel),
            containerColor = buttonColor,
            contentColor = WristbandInk,
            onClick = onDrinkClick,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun LastDrinkRow(priceLabel: String, onUndoClick: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        BasicText(
            text = stringResource(R.string.live_outing_drink_logged, priceLabel),
            modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
            style = WristbandType.label.copy(color = Color.White.copy(alpha = LOGGED_ALPHA)),
        )
        BasicText(
            text = stringResource(R.string.live_outing_undo),
            modifier = Modifier
                .clickable(role = Role.Button, onClick = onUndoClick)
                .padding(start = UNDO_PADDING, top = UNDO_PADDING, bottom = UNDO_PADDING),
            style = WristbandType.label.copy(color = Color.White, textDecoration = TextDecoration.Underline),
        )
    }
}

@Composable
private fun drinkButtonLabel(lastPriceLabel: String?): String {
    if (lastPriceLabel == null) return stringResource(R.string.live_outing_first_drink)
    return stringResource(R.string.live_outing_next_drink, lastPriceLabel)
}
