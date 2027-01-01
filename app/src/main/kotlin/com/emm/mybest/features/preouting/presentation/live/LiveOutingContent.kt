package com.emm.mybest.features.preouting.presentation.live

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.emm.mybest.R
import com.emm.mybest.core.money.Money
import com.emm.mybest.features.preouting.presentation.GROUND_GUTTER
import com.emm.mybest.features.preouting.presentation.PreOutingIntent
import com.emm.mybest.ui.components.wristband.WristbandEnd
import com.emm.mybest.ui.theme.WristbandColor
import com.emm.mybest.ui.theme.WristbandType

private val DAY_TOP_PADDING = 16.dp
private val ADVICE_TOP_PADDING = 6.dp
private val ADVICE_BOTTOM_PADDING = 12.dp
private const val DAY_ALPHA = 0.72f
private const val SPACE_ABOVE_MONEY = 1f
private const val SPACE_BELOW_MONEY = 0.6f
private const val SHARE_ABOVE_WRISTBAND = 1.12f / 2.12f
private val ROOM_FOR_ADVICE_AND_CONTROLS = 262.dp

@Composable
internal fun LiveOutingContent(
    outing: LiveOutingState,
    onIntent: (PreOutingIntent.LiveOutingIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val color = WristbandColor.ofOuting(outing.outingNumber)
    Box(modifier.fillMaxSize().background(color.ground)) {
        BoxWithConstraints(Modifier.fillMaxSize().systemBarsPadding()) {
            val heightAboveWristband = heightAboveWristbandIn(maxHeight)
            Column {
                WhatIsLeft(outing, heightAboveWristband, Modifier.weight(1f).verticalScroll(rememberScrollState()))
                ExpenseControls(
                    drinkPriceLabel = outing.drinkPriceLabel,
                    lastExpense = outing.lastExpense,
                    drinkColor = color.fill,
                    onIntent = onIntent,
                )
            }
        }
        AmountPanel(
            askedAmount = outing.askedAmount,
            color = color,
            onAmountClick = { onIntent(PreOutingIntent.OnAmountClick(it)) },
            onDismiss = { onIntent(PreOutingIntent.OnAmountDismiss) },
        )
    }
}

private fun heightAboveWristbandIn(screenHeight: Dp): Dp {
    val freeHeight = screenHeight - WORN_WRISTBAND_HEIGHT
    return minOf(freeHeight * SHARE_ABOVE_WRISTBAND, freeHeight - ROOM_FOR_ADVICE_AND_CONTROLS).coerceAtLeast(0.dp)
}

@Composable
private fun WhatIsLeft(outing: LiveOutingState, heightAboveWristband: Dp, modifier: Modifier = Modifier) {
    Column(modifier) {
        Column(Modifier.heightIn(min = heightAboveWristband).padding(horizontal = GROUND_GUTTER)) {
            BasicText(
                text = outing.dayLabel,
                modifier = Modifier.padding(top = DAY_TOP_PADDING),
                style = WristbandType.label.copy(color = Color.White.copy(alpha = DAY_ALPHA)),
            )
            Spacer(Modifier.weight(SPACE_ABOVE_MONEY))
            MoneyLeft(money = outing.moneyLeftOrOver, isOver = outing.isOverMoney, limitLabel = outing.moneyLimitLabel)
            Spacer(Modifier.weight(SPACE_BELOW_MONEY))
        }
        WornWristband(
            outingNumber = outing.outingNumber,
            returnTimeLabel = outing.returnTimeLabel,
            drinkLimit = outing.drinkLimit,
            drinksLeft = outing.drinksLeft,
            end = outing.wristbandEnd,
        )
        BasicText(
            text = outing.advice.inWords(),
            modifier = Modifier
                .padding(horizontal = GROUND_GUTTER)
                .padding(top = ADVICE_TOP_PADDING, bottom = ADVICE_BOTTOM_PADDING),
            style = WristbandType.lead.copy(color = Color.White),
        )
    }
}

@Composable
private fun ReturnAdvice.inWords(): String = when (this) {
    is ReturnAdvice.TimeLeft -> stringResource(R.string.live_outing_time_left, label)
    ReturnAdvice.NoDrinksLeft -> stringResource(R.string.live_outing_no_drinks_left)
    ReturnAdvice.TimeToReturn -> stringResource(R.string.live_outing_time_to_return)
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

@Preview(fontScale = 2f)
@Composable
private fun LiveOutingLargeFontPreview() {
    LiveOutingContent(overTheMoney.copy(advice = ReturnAdvice.TimeToReturn), onIntent = {})
}
