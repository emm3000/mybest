package com.emm.mybest.features.preouting.presentation.live

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.emm.mybest.R
import com.emm.mybest.core.money.Money
import com.emm.mybest.core.money.formatPenWithoutZeroCents
import com.emm.mybest.features.preouting.presentation.GROUND_GUTTER
import com.emm.mybest.ui.components.wristband.QuietButton
import com.emm.mybest.ui.components.wristband.WristbandButton
import com.emm.mybest.ui.components.wristband.wristbandMaterial
import com.emm.mybest.ui.theme.WristbandColor
import com.emm.mybest.ui.theme.WristbandInk
import com.emm.mybest.ui.theme.WristbandType

private val DRINK_PRICES = offeredSoles(10, 15, 20, 25, 30, 40)
private val OTHER_EXPENSES = offeredSoles(5, 10, 20, 30, 50, 100)
private const val AMOUNTS_PER_ROW = 3
private val AMOUNT_GAP = 12.dp
private val PANEL_TOP_PADDING = 28.dp
private val PANEL_BOTTOM_PADDING = 8.dp
private val TITLE_BOTTOM_PADDING = 20.dp
private const val SCRIM_ALPHA = 0.5f
private const val SCRIM_FADE_MS = 180
private const val CLOSE_MS = 200
private const val OPEN_DAMPING = 0.86f
private const val OPEN_STIFFNESS = 420f

@Composable
internal fun AmountPanel(
    askedAmount: AskedAmount?,
    color: WristbandColor,
    onAmountClick: (Money) -> Unit,
    onCloseClick: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val asked = updateTransition(askedAmount, label = "asked amount")
    BackHandler(enabled = askedAmount != null, onBack = onBack)
    Box(modifier.fillMaxSize()) {
        asked.AnimatedVisibility(
            visible = { it != null },
            enter = fadeIn(tween(SCRIM_FADE_MS)),
            exit = fadeOut(tween(SCRIM_FADE_MS)),
        ) {
            Scrim(onCloseClick)
        }
        asked.AnimatedVisibility(
            visible = { it != null },
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(spring(OPEN_DAMPING, OPEN_STIFFNESS)) { height -> height },
            exit = slideOutVertically(tween(CLOSE_MS)) { height -> height },
        ) {
            val shownAmount = asked.targetState ?: asked.currentState
            if (shownAmount != null) AmountChoices(shownAmount, color, onAmountClick, onCloseClick)
        }
    }
}

@Composable
private fun Scrim(onCloseClick: () -> Unit, modifier: Modifier = Modifier) {
    Spacer(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = SCRIM_ALPHA))
            .clickable(
                interactionSource = null,
                indication = null,
                onClickLabel = stringResource(R.string.live_outing_amount_close),
                onClick = onCloseClick,
            ),
    )
}

@Composable
private fun AmountChoices(
    askedAmount: AskedAmount,
    color: WristbandColor,
    onAmountClick: (Money) -> Unit,
    onCloseClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxWidth()
            .wristbandMaterial(color.fill)
            .clickable(interactionSource = null, indication = null) {}
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(
                start = GROUND_GUTTER,
                top = PANEL_TOP_PADDING,
                end = GROUND_GUTTER,
                bottom = PANEL_BOTTOM_PADDING,
            ),
    ) {
        BasicText(
            text = askedAmount.title(),
            modifier = Modifier.padding(bottom = TITLE_BOTTOM_PADDING).semantics { heading() },
            style = WristbandType.lead.copy(color = WristbandInk),
        )
        askedAmount.offered().chunked(AMOUNTS_PER_ROW).forEach { amounts ->
            Row(
                modifier = Modifier.padding(bottom = AMOUNT_GAP).height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(AMOUNT_GAP),
            ) {
                amounts.forEach { amount ->
                    WristbandButton(
                        text = amount.formatPenWithoutZeroCents(),
                        containerColor = color.ground,
                        contentColor = Color.White,
                        onClick = { onAmountClick(amount) },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
            }
        }
        QuietButton(stringResource(R.string.live_outing_amount_close), WristbandInk, onCloseClick)
    }
}

@Composable
private fun AskedAmount.title(): String = when (this) {
    AskedAmount.DRINK_PRICE -> stringResource(R.string.live_outing_price_title)
    AskedAmount.OTHER_EXPENSE -> stringResource(R.string.live_outing_other_expense_title)
}

private fun AskedAmount.offered(): List<Money> = when (this) {
    AskedAmount.DRINK_PRICE -> DRINK_PRICES
    AskedAmount.OTHER_EXPENSE -> OTHER_EXPENSES
}

private fun offeredSoles(vararg soles: Int): List<Money> = soles.map { Money(it * Money.CENTS_PER_SOL) }
