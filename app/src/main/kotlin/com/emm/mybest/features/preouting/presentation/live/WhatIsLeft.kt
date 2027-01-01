package com.emm.mybest.features.preouting.presentation.live

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.mybest.R
import com.emm.mybest.features.preouting.presentation.GROUND_GUTTER
import com.emm.mybest.features.preouting.presentation.cut.CutInvitation
import com.emm.mybest.features.preouting.presentation.cut.CutSwap
import com.emm.mybest.ui.components.wristband.cut.WristbandCut
import com.emm.mybest.ui.theme.WristbandType
import kotlinx.coroutines.flow.collectLatest

private val DAY_TOP_PADDING = 16.dp
private val ADVICE_TOP_PADDING = 6.dp
private val ADVICE_BOTTOM_PADDING = 12.dp
private const val DAY_ALPHA = 0.72f
private const val SPACE_ABOVE_MONEY = 1f
private const val SPACE_BELOW_MONEY = 0.6f

@Composable
internal fun WhatIsLeft(
    outing: LiveOutingState,
    cut: WristbandCut,
    heightAboveWristband: Dp,
    modifier: Modifier = Modifier,
) {
    val scroll = rememberScrollState()
    if (outing.isCutting) KeepEndInSight(scroll)
    Column(modifier.verticalScroll(scroll)) {
        CutSwap(outing.isCutting) { isCutting ->
            val aboveWristband = Modifier.fillMaxWidth().heightIn(min = heightAboveWristband)
                .padding(horizontal = GROUND_GUTTER)
            if (isCutting) CutInvitation(aboveWristband) else DayAndMoney(outing, aboveWristband)
        }
        WornWristband(
            outingNumber = outing.outingNumber,
            returnTimeLabel = outing.returnTimeLabel,
            drinkLimit = outing.drinkLimit,
            drinksLeft = outing.drinksLeft,
            end = outing.wristbandEnd,
            cut = cut,
            isCutting = outing.isCutting,
        )
        if (!outing.isCutting) Advice(outing.advice)
    }
}

@Composable
private fun KeepEndInSight(scroll: ScrollState) {
    LaunchedEffect(scroll) { snapshotFlow { scroll.maxValue }.collectLatest { scroll.animateScrollTo(it) } }
}

@Composable
private fun DayAndMoney(outing: LiveOutingState, modifier: Modifier = Modifier) {
    Column(modifier) {
        BasicText(
            text = outing.dayLabel,
            modifier = Modifier.padding(top = DAY_TOP_PADDING),
            style = WristbandType.label.copy(color = Color.White.copy(alpha = DAY_ALPHA)),
        )
        Spacer(Modifier.weight(SPACE_ABOVE_MONEY))
        MoneyLeft(money = outing.moneyLeftOrOver, isOver = outing.isOverMoney, limitLabel = outing.moneyLimitLabel)
        Spacer(Modifier.weight(SPACE_BELOW_MONEY))
    }
}

@Composable
private fun Advice(advice: ReturnAdvice, modifier: Modifier = Modifier) {
    BasicText(
        text = advice.inWords(),
        modifier = modifier
            .padding(horizontal = GROUND_GUTTER)
            .padding(top = ADVICE_TOP_PADDING, bottom = ADVICE_BOTTOM_PADDING),
        style = WristbandType.lead.copy(color = Color.White),
    )
}

@Composable
private fun ReturnAdvice.inWords(): String = when (this) {
    is ReturnAdvice.TimeLeft -> stringResource(R.string.live_outing_time_left, label)
    ReturnAdvice.NoDrinksLeft -> stringResource(R.string.live_outing_no_drinks_left)
    ReturnAdvice.TimeToReturn -> stringResource(R.string.live_outing_time_to_return)
}
