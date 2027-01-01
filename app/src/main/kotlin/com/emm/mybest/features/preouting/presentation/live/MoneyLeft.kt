package com.emm.mybest.features.preouting.presentation.live

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.emm.mybest.R
import com.emm.mybest.core.money.Money
import com.emm.mybest.core.money.formatPenWithoutZeroCents
import com.emm.mybest.ui.components.wristband.FittedNumber
import com.emm.mybest.ui.theme.WristbandType

private val LINE_SPACING = 2.dp
private const val LIMIT_ALPHA = 0.8f
private const val ROLL_MS = 520

@Composable
internal fun MoneyLeft(money: Money, isOver: Boolean, limitLabel: String, modifier: Modifier = Modifier) {
    val leadRes = if (isOver) R.string.live_outing_over else R.string.live_outing_left
    val limitRes = if (isOver) R.string.live_outing_over_of else R.string.live_outing_left_of
    Column(modifier.semantics(mergeDescendants = true) { heading() }) {
        BasicText(stringResource(leadRes), style = WristbandType.lead.copy(color = Color.White))
        RollingMoney(money, Modifier.padding(vertical = LINE_SPACING))
        BasicText(
            text = stringResource(limitRes, limitLabel),
            style = WristbandType.body.copy(color = Color.White.copy(alpha = LIMIT_ALPHA)),
        )
    }
}

@Composable
private fun RollingMoney(money: Money, modifier: Modifier = Modifier) {
    val soles = (money.cents / Money.CENTS_PER_SOL).toInt()
    val rollingSoles by animateIntAsState(soles, tween(ROLL_MS), label = "money")
    val label = money.formatPenWithoutZeroCents()
    val rollingLabel = Money(rollingSoles * Money.CENTS_PER_SOL).formatPenWithoutZeroCents()
    FittedNumber(
        text = if (rollingSoles == soles) label else rollingLabel,
        color = Color.White,
        modifier = modifier.clearAndSetSemantics { contentDescription = label },
        sizedFor = maxOf(label, rollingLabel, compareBy { it.length }),
    )
}
