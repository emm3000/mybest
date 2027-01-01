package com.emm.mybest.features.preouting.presentation.live

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.emm.mybest.core.money.Money
import com.emm.mybest.features.preouting.presentation.GROUND_GUTTER
import com.emm.mybest.features.preouting.presentation.PreOutingIntent
import com.emm.mybest.features.preouting.presentation.cut.CutSwap
import com.emm.mybest.features.preouting.presentation.cut.Flood
import com.emm.mybest.features.preouting.presentation.cut.NotYetButton
import com.emm.mybest.ui.components.wristband.WristbandEnd
import com.emm.mybest.ui.theme.WristbandColor

private const val SHARE_ABOVE_WRISTBAND = 1.12f / 2.12f
private val ROOM_FOR_ADVICE_AND_CONTROLS = 262.dp

@Composable
internal fun LiveOutingContent(
    outing: LiveOutingState,
    onIntent: (PreOutingIntent.LiveOutingIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val color = WristbandColor.ofOuting(outing.outingNumber)
    val cut = rememberWristbandCut(outing.isCutting) { onIntent(PreOutingIntent.OnWristbandCut) }
    val leaveCut = { intent: PreOutingIntent.CutIntent -> if (!cut.isFinished) onIntent(intent) }
    BackHandler(enabled = outing.isCutting) { leaveCut(PreOutingIntent.OnCutDismiss) }
    Box(modifier.fillMaxSize().background(color.ground)) {
        BoxWithConstraints(Modifier.fillMaxSize().systemBarsPadding()) {
            val heightAboveWristband = heightAboveWristbandIn(maxHeight)
            Column {
                WhatIsLeft(outing, cut, heightAboveWristband, Modifier.weight(1f))
                CutSwap(outing.isCutting, contentAlignment = Alignment.BottomCenter) { isCutting ->
                    if (isCutting) {
                        NotYetButton(
                            onClick = { leaveCut(PreOutingIntent.OnNotYetClick) },
                            modifier = Modifier.padding(
                                start = GROUND_GUTTER,
                                end = GROUND_GUTTER,
                                bottom = CONTROLS_BOTTOM_PADDING,
                            ),
                        )
                    } else {
                        ExpenseControls(outing.drinkPriceLabel, outing.lastExpense, color.fill, onIntent)
                    }
                }
            }
        }
        AmountPanel(outing.askedAmount, outing.otherAmount, color, onIntent)
        Flood(color.fill, share = { cut.flood })
    }
}

private fun heightAboveWristbandIn(screenHeight: Dp): Dp {
    val freeHeight = screenHeight - WORN_WRISTBAND_HEIGHT
    return minOf(freeHeight * SHARE_ABOVE_WRISTBAND, freeHeight - ROOM_FOR_ADVICE_AND_CONTROLS).coerceAtLeast(0.dp)
}

private val nothingLogged = LiveOutingState(
    outingNumber = 1,
    dayLabel = "Viernes 6 de noviembre",
    isOverMoney = false,
    moneyLeftOrOver = Money(cents = 120_00),
    moneyLimitLabel = "S/ 120",
    drinkLimit = 3,
    drinksLeft = 3,
    wristbandEnd = WristbandEnd.CLEAN,
    returnTimeLabel = "2:00",
    advice = ReturnAdvice.TimeLeft("4\u00A0h 17\u00A0min"),
    drinkPriceLabel = null,
    lastExpense = null,
    askedAmount = null,
    otherAmount = null,
    isCutting = false,
)

private val overTheMoney = nothingLogged.copy(
    outingNumber = 2,
    isOverMoney = true,
    moneyLeftOrOver = Money(cents = 15_00),
    drinksLeft = 0,
    wristbandEnd = WristbandEnd.TORN,
    advice = ReturnAdvice.NoDrinksLeft,
    drinkPriceLabel = "S/ 40",
    lastExpense = LastExpense("S/ 5", isDrink = false),
)

@Preview
@Composable
private fun LiveOutingNothingLoggedPreview() {
    LiveOutingContent(nothingLogged, onIntent = {})
}

@Preview
@Composable
private fun LiveOutingOverTheMoneyPreview() {
    LiveOutingContent(overTheMoney, onIntent = {})
}

@Preview
@Composable
private fun LiveOutingAskingPricePreview() {
    LiveOutingContent(nothingLogged.copy(askedAmount = AskedAmount.DRINK_PRICE), onIntent = {})
}

@Preview
@Composable
private fun LiveOutingAskingExpensePreview() {
    LiveOutingContent(overTheMoney.copy(askedAmount = AskedAmount.OTHER_EXPENSE), onIntent = {})
}

@Preview
@Composable
private fun LiveOutingOtherAmountEmptyPreview() {
    LiveOutingContent(
        outing = nothingLogged.copy(
            askedAmount = AskedAmount.DRINK_PRICE,
            otherAmount = LiveOutingPrompt.OtherAmount(AskedAmount.DRINK_PRICE, input = ""),
        ),
        onIntent = {},
    )
}

@Preview(fontScale = 2f)
@Composable
private fun LiveOutingOtherAmountFilledPreview() {
    LiveOutingContent(
        outing = overTheMoney.copy(
            askedAmount = AskedAmount.OTHER_EXPENSE,
            otherAmount = LiveOutingPrompt.OtherAmount(AskedAmount.OTHER_EXPENSE, input = "8.20"),
        ),
        onIntent = {},
    )
}

@Preview(fontScale = 2f)
@Composable
private fun LiveOutingLargeFontPreview() {
    LiveOutingContent(overTheMoney.copy(advice = ReturnAdvice.TimeToReturn), onIntent = {})
}

@Preview
@Composable
private fun LiveOutingCuttingPreview() {
    LiveOutingContent(overTheMoney.copy(isCutting = true), onIntent = {})
}
