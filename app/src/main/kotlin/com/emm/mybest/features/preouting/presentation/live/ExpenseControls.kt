package com.emm.mybest.features.preouting.presentation.live

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import com.emm.mybest.features.preouting.presentation.PreOutingIntent
import com.emm.mybest.ui.components.wristband.QuietButton
import com.emm.mybest.ui.components.wristband.WristbandButton
import com.emm.mybest.ui.theme.WristbandInk
import com.emm.mybest.ui.theme.WristbandType

internal val CONTROLS_BOTTOM_PADDING = 12.dp
private val UNDO_ROW_MIN_HEIGHT = 54.dp
private val UNDO_PADDING = 14.dp
private val BUTTON_GAP = 12.dp
private val ARRIVED_TOP_PADDING = 6.dp
private const val OTHER_EXPENSE_ALPHA = 0.16f
private const val LOGGED_ALPHA = 0.8f

@Composable
internal fun ExpenseControls(
    drinkPriceLabel: String?,
    lastExpense: LastExpense?,
    drinkColor: Color,
    onIntent: (PreOutingIntent.LiveOutingIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.padding(start = GROUND_GUTTER, end = GROUND_GUTTER, bottom = CONTROLS_BOTTOM_PADDING)) {
        Box(Modifier.heightIn(min = UNDO_ROW_MIN_HEIGHT)) {
            if (lastExpense != null) LastExpenseRow(lastExpense, { onIntent(PreOutingIntent.OnUndoClick) })
        }
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(BUTTON_GAP)) {
            WristbandButton(
                text = drinkButtonLabel(drinkPriceLabel),
                containerColor = drinkColor,
                contentColor = WristbandInk,
                onClick = { onIntent(PreOutingIntent.OnDrinkClick) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
                onLongClickLabel = stringResource(R.string.live_outing_change_drink_price),
                onLongClick = { onIntent(PreOutingIntent.OnDrinkLongClick) },
            )
            WristbandButton(
                text = stringResource(R.string.live_outing_other_expense),
                containerColor = Color.White.copy(alpha = OTHER_EXPENSE_ALPHA),
                contentColor = Color.White,
                onClick = { onIntent(PreOutingIntent.OnOtherExpenseClick) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
        QuietButton(
            text = stringResource(R.string.live_outing_arrived),
            color = Color.White,
            onClick = { onIntent(PreOutingIntent.OnArrivedClick) },
            modifier = Modifier.padding(top = ARRIVED_TOP_PADDING),
        )
    }
}

@Composable
private fun LastExpenseRow(lastExpense: LastExpense, onUndoClick: () -> Unit, modifier: Modifier = Modifier) {
    val loggedRes = if (lastExpense.isDrink) {
        R.string.live_outing_drink_logged
    } else {
        R.string.live_outing_other_expense_logged
    }
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        BasicText(
            text = stringResource(loggedRes, lastExpense.amountLabel),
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
private fun drinkButtonLabel(priceLabel: String?): String {
    if (priceLabel == null) return stringResource(R.string.live_outing_first_drink)
    return stringResource(R.string.live_outing_next_drink, priceLabel)
}
