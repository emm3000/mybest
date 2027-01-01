package com.emm.mybest.features.preouting.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.emm.mybest.R
import com.emm.mybest.domain.models.ContextLine
import com.emm.mybest.domain.usecase.preouting.OfferedLimits
import com.emm.mybest.ui.components.ticket.LimitsTicket
import com.emm.mybest.ui.components.wristband.QuietButton
import com.emm.mybest.ui.components.wristband.WristbandButton
import com.emm.mybest.ui.theme.WristbandColor
import com.emm.mybest.ui.theme.WristbandInk
import com.emm.mybest.ui.theme.WristbandType
import kotlinx.datetime.LocalDate

private val ACTIONS_BOTTOM_PADDING = 12.dp
private val CONTEXT_LINE_VERTICAL_PADDING = 18.dp
private val CONTEXT_LINE_MIN_HEIGHT = 52.dp

@Composable
internal fun LimitsContent(
    decision: PreOutingDecisionState.Undecided,
    onIntent: (PreOutingIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val color = WristbandColor.ofOuting(decision.outingNumber)
    TitledGround(
        title = stringResource(R.string.pre_outing_title),
        ground = color.ground,
        modifier = modifier,
        actions = {
            DecisionButtons(
                color = color,
                canStayIn = decision.canStayIn,
                onPutOnWristband = { onIntent(PreOutingIntent.OnPutOnWristbandClick) },
                onStayIn = { onIntent(PreOutingIntent.OnStayInClick) },
            )
        },
    ) {
        key(decision.appDay) {
            LimitsTicket(
                initialMoney = decision.limits.money,
                drinks = decision.limits.drinks,
                returnTimeLabel = decision.returnTimeLabel,
                color = color,
                onMoneyChange = { onIntent(PreOutingIntent.OnMoneyChange(it)) },
                onDrinksStep = { onIntent(PreOutingIntent.OnDrinksStep(it)) },
                onReturnTimeStep = { onIntent(PreOutingIntent.OnReturnTimeStep(it)) },
            )
        }
        ContextLineRow(
            line = decision.contextLine,
            moneyLabel = decision.moneyLabel,
            onGoalPromptClick = { onIntent(PreOutingIntent.OnGoalPromptClick) },
        )
    }
}

@Composable
private fun ContextLineRow(line: ContextLine, moneyLabel: String, onGoalPromptClick: () -> Unit) {
    val isPrompt = line == ContextLine.GoalPrompt
    BasicText(
        text = line.inWords(moneyLabel),
        modifier = Modifier
            .fillMaxWidth()
            .then(if (isPrompt) Modifier.clickable(role = Role.Button, onClick = onGoalPromptClick) else Modifier)
            .heightIn(min = CONTEXT_LINE_MIN_HEIGHT)
            .padding(horizontal = GROUND_GUTTER, vertical = CONTEXT_LINE_VERTICAL_PADDING),
        style = WristbandType.body.copy(
            color = Color.White,
            textDecoration = if (isPrompt) TextDecoration.Underline else null,
        ),
    )
}

@Composable
private fun ContextLine.inWords(moneyLabel: String): String = when (this) {
    ContextLine.OverMonthlyLimit -> stringResource(R.string.pre_outing_context_over_monthly_limit)
    is ContextLine.GoalPaid -> stringResource(R.string.pre_outing_context_goal_paid, moneyLabel, goalName)
    is ContextLine.GoalShare -> stringResource(R.string.pre_outing_context_goal_share, moneyLabel, percent, goalName)
    is ContextLine.InstallmentPart -> stringResource(
        R.string.pre_outing_context_installment,
        moneyLabel,
        percent,
        debtName,
        paymentDay,
    )
    ContextLine.GoalPrompt -> stringResource(R.string.pre_outing_context_goal_prompt)
}

@Composable
private fun DecisionButtons(
    color: WristbandColor,
    canStayIn: Boolean,
    onPutOnWristband: () -> Unit,
    onStayIn: () -> Unit,
) {
    Column(Modifier.padding(start = GROUND_GUTTER, end = GROUND_GUTTER, bottom = ACTIONS_BOTTOM_PADDING)) {
        WristbandButton(
            text = stringResource(R.string.pre_outing_put_on_wristband),
            containerColor = color.fill,
            contentColor = WristbandInk,
            onClick = onPutOnWristband,
            modifier = Modifier.fillMaxWidth(),
        )
        if (canStayIn) QuietButton(stringResource(R.string.pre_outing_stay_in), Color.White, onStayIn)
    }
}

@Composable
private fun LimitsOnFriday(contextLine: ContextLine, outingNumber: Long = 1, canStayIn: Boolean = true) {
    LimitsContent(
        decision = PreOutingDecisionState.Undecided(
            appDay = LocalDate(year = 2026, month = 10, day = 23),
            outingNumber = outingNumber,
            limits = OfferedLimits.firstTime,
            moneyLabel = "S/ 120",
            returnTimeLabel = "2:00",
            contextLine = contextLine,
            canStayIn = canStayIn,
        ),
        onIntent = {},
    )
}

@Preview
@Composable
private fun LimitsContentGoalPromptPreview() {
    LimitsOnFriday(ContextLine.GoalPrompt)
}

@Preview
@Composable
private fun LimitsContentWeekdayPreview() {
    LimitsOnFriday(ContextLine.GoalShare("Zapatillas", percent = 25), outingNumber = 2, canStayIn = false)
}

@Preview(widthDp = 914, heightDp = 411)
@Composable
private fun LimitsContentLandscapePreview() {
    LimitsOnFriday(ContextLine.GoalPrompt)
}

@Preview(fontScale = 2f)
@Composable
private fun LimitsContentLargeFontPreview() {
    LimitsOnFriday(ContextLine.InstallmentPart("Banco", paymentDay = 15, percent = 30))
}
