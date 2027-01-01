package com.emm.mybest.ui.components.ticket

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.emm.mybest.R
import com.emm.mybest.core.money.Money
import com.emm.mybest.ui.components.wristband.perforatedStart
import com.emm.mybest.ui.components.wristband.perforatedTop
import com.emm.mybest.ui.components.wristband.wristbandMaterial
import com.emm.mybest.ui.theme.WristbandColor

@Composable
fun LimitsTicket(
    initialMoney: Money,
    drinks: Int,
    returnTimeLabel: String,
    color: WristbandColor,
    onMoneyChange: (Money) -> Unit,
    onDrinksStep: (Int) -> Unit,
    onReturnTimeStep: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth().wristbandMaterial(color.fill)) {
        MoneyCell(initialMoney, onMoneyChange)
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).perforatedTop(color.ground)) {
            LimitStepper(
                label = stringResource(R.string.ticket_drinks),
                value = "$drinks",
                stepDownDescription = stringResource(R.string.ticket_drinks_less),
                stepUpDescription = stringResource(R.string.ticket_drinks_more),
                onStep = onDrinksStep,
                modifier = Modifier.weight(1f).padding(start = 24.dp, top = 20.dp, bottom = 22.dp),
            )
            LimitStepper(
                label = stringResource(R.string.ticket_return_time),
                value = returnTimeLabel,
                stepDownDescription = stringResource(R.string.ticket_return_time_earlier),
                stepUpDescription = stringResource(R.string.ticket_return_time_later),
                onStep = onReturnTimeStep,
                modifier = Modifier
                    .weight(RETURN_TIME_WEIGHT)
                    .fillMaxHeight()
                    .perforatedStart()
                    .padding(start = 24.dp, top = 20.dp, bottom = 22.dp),
            )
        }
    }
}

private const val RETURN_TIME_WEIGHT = 1.15f

@Composable
private fun TicketOnGround(soles: Long, drinks: Int, returnTimeLabel: String, color: WristbandColor) {
    Box(Modifier.background(color.ground).padding(vertical = 64.dp)) {
        LimitsTicket(
            initialMoney = Money(soles * Money.CENTS_PER_SOL),
            drinks = drinks,
            returnTimeLabel = returnTimeLabel,
            color = color,
            onMoneyChange = {},
            onDrinksStep = {},
            onReturnTimeStep = {},
        )
    }
}

@Preview
@Composable
private fun LimitsTicketPreview() {
    TicketOnGround(soles = 120, drinks = 3, returnTimeLabel = "2:00", color = WristbandColor.ORANGE)
}

@Preview
@Composable
private fun LimitsTicketHighestPreview() {
    TicketOnGround(soles = 2_000, drinks = 10, returnTimeLabel = "12:30", color = WristbandColor.ORANGE)
}

@Preview
@Composable
private fun LimitsTicketLowestPreview() {
    TicketOnGround(soles = 10, drinks = 0, returnTimeLabel = "2:00", color = WristbandColor.ORANGE)
}

@Preview
@Composable
private fun LimitsTicketColorsPreview() {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        WristbandColor.entries.forEach { color ->
            TicketOnGround(soles = 120, drinks = 3, returnTimeLabel = "2:00", color = color)
        }
    }
}
