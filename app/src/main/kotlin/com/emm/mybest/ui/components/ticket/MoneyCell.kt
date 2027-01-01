package com.emm.mybest.ui.components.ticket

import androidx.compose.animation.core.animate
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.emm.mybest.R
import com.emm.mybest.core.money.Money
import com.emm.mybest.core.money.MoneyLimitScale
import com.emm.mybest.core.money.formatPenWithoutZeroCents
import com.emm.mybest.ui.components.wristband.FittedNumber
import com.emm.mybest.ui.theme.WristbandInk
import com.emm.mybest.ui.theme.WristbandType
import kotlinx.coroutines.flow.drop
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@Composable
internal fun MoneyCell(initialMoney: Money, onMoneyChange: (Money) -> Unit, modifier: Modifier = Modifier) {
    val dial = remember { MoneyDial(initialMoney) }
    val notchWidth = with(LocalDensity.current) { NOTCH_WIDTH.toPx() }
    val scrollState = rememberScrollableState { delta -> -dial.turnBy(-delta / notchWidth) * notchWidth }
    val label = stringResource(R.string.ticket_money)
    ReportMoney(dial, onMoneyChange)
    SettleOnNotch(dial, scrollState)
    Column(
        modifier
            .fillMaxWidth()
            .scrollable(scrollState, Orientation.Horizontal)
            .moneySemantics(label, dial)
            .padding(top = 22.dp, bottom = 24.dp),
    ) {
        BasicText(
            text = label,
            modifier = Modifier.padding(horizontal = 24.dp),
            style = WristbandType.label.copy(color = WristbandInk),
        )
        FittedNumber(
            text = dial.money.formatPenWithoutZeroCents(),
            color = WristbandInk,
            modifier = Modifier.padding(start = 24.dp, top = 4.dp, end = 24.dp),
            maxSize = 118.dp,
        )
        MoneyRuler(dial, Modifier.padding(top = 10.dp))
    }
}

@Composable
private fun ReportMoney(dial: MoneyDial, onMoneyChange: (Money) -> Unit) {
    val haptic = LocalHapticFeedback.current
    val currentOnMoneyChange by rememberUpdatedState(onMoneyChange)
    LaunchedEffect(dial) {
        snapshotFlow { dial.money }.drop(1).collect { money ->
            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
            currentOnMoneyChange(money)
        }
    }
}

@Composable
private fun SettleOnNotch(dial: MoneyDial, scrollState: ScrollableState) {
    LaunchedEffect(dial, scrollState.isScrollInProgress) {
        if (scrollState.isScrollInProgress) return@LaunchedEffect
        var settledPosition = dial.position
        animate(dial.position, dial.position.roundToInt().toFloat()) { position, _ ->
            if (dial.position != settledPosition) return@animate
            dial.turnBy(position - dial.position)
            settledPosition = dial.position
        }
    }
}

private fun Modifier.moneySemantics(label: String, dial: MoneyDial): Modifier = semantics(mergeDescendants = true) {
    contentDescription = label
    stateDescription = dial.money.formatPenWithoutZeroCents()
    progressBarRangeInfo = ProgressBarRangeInfo(
        current = dial.money.inSoles(),
        range = MoneyLimitScale.LOWEST.inSoles()..MoneyLimitScale.HIGHEST.inSoles(),
        steps = (MoneyDial.LAST_NOTCH - MoneyDial.FIRST_NOTCH).toInt() - 1,
    )
    setProgress { soles ->
        dial.turnTo(Money((soles * Money.CENTS_PER_SOL).roundToLong()))
        true
    }
}

private fun Money.inSoles(): Float = cents.toFloat() / Money.CENTS_PER_SOL
