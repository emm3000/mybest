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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.emm.mybest.R
import com.emm.mybest.core.money.Money
import com.emm.mybest.core.money.formatPenWithoutZeroCents
import com.emm.mybest.features.preouting.presentation.GROUND_GUTTER
import com.emm.mybest.features.preouting.presentation.PreOutingIntent
import com.emm.mybest.features.preouting.presentation.liftedAboveKeyboard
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
private val FIELD_CORNER = 6.dp
private val FIELD_HORIZONTAL_PADDING = 14.dp
private val FIELD_VERTICAL_PADDING = 8.dp
private const val QUIET_FILL_ALPHA = 0.12f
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
    otherAmount: LiveOutingPrompt.OtherAmount?,
    color: WristbandColor,
    onIntent: (PreOutingIntent.AmountIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val asked = updateTransition(askedAmount?.let { it to otherAmount }, label = "asked amount")
    BackHandler(enabled = askedAmount != null) { onIntent(PreOutingIntent.OnAmountDismiss) }
    Box(modifier.fillMaxSize().liftedAboveKeyboard()) {
        asked.AnimatedVisibility(
            visible = { it != null },
            enter = fadeIn(tween(SCRIM_FADE_MS)),
            exit = fadeOut(tween(SCRIM_FADE_MS)),
        ) {
            Scrim({ onIntent(PreOutingIntent.OnAmountCloseClick) })
        }
        asked.AnimatedVisibility(
            visible = { it != null },
            modifier = Modifier.align(Alignment.BottomCenter).statusBarsPadding(),
            enter = slideInVertically(spring(OPEN_DAMPING, OPEN_STIFFNESS)) { height -> height },
            exit = slideOutVertically(tween(CLOSE_MS)) { height -> height },
        ) {
            val shown = asked.targetState ?: asked.currentState
            if (shown != null) {
                val (shownAmount, shownOtherAmount) = shown
                AmountChoices(shownAmount, shownOtherAmount, color, onIntent)
            }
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
    otherAmount: LiveOutingPrompt.OtherAmount?,
    color: WristbandColor,
    onIntent: (PreOutingIntent.AmountIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isAnchoredToTheBottom = otherAmount != null
    val scroll = key(isAnchoredToTheBottom) { rememberScrollState() }
    Column(
        modifier
            .fillMaxWidth()
            .wristbandMaterial(color.fill)
            .clickable(interactionSource = null, indication = null) {}
            .navigationBarsPadding()
            .verticalScroll(scroll, reverseScrolling = isAnchoredToTheBottom)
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
                        onClick = { onIntent(PreOutingIntent.OnAmountClick(amount)) },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
            }
        }
        if (otherAmount == null) {
            WristbandButton(
                text = stringResource(R.string.live_outing_other_amount),
                containerColor = WristbandInk.copy(alpha = QUIET_FILL_ALPHA),
                contentColor = WristbandInk,
                onClick = { onIntent(PreOutingIntent.OnOtherAmountClick) },
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            OtherAmountEntry(otherAmount, color, onIntent)
        }
        QuietButton(
            text = stringResource(R.string.live_outing_amount_close),
            color = WristbandInk,
            onClick = { onIntent(PreOutingIntent.OnAmountCloseClick) },
        )
    }
}

@Composable
private fun OtherAmountEntry(
    otherAmount: LiveOutingPrompt.OtherAmount,
    color: WristbandColor,
    onIntent: (PreOutingIntent.AmountIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val amount = otherAmount.amount
    Row(modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(AMOUNT_GAP)) {
        OtherAmountField(
            initialInput = otherAmount.input,
            onInputChange = { onIntent(PreOutingIntent.OnOtherAmountChange(it)) },
            onKeyboardDone = { onIntent(PreOutingIntent.OnOtherAmountKeyboardDone) },
            modifier = Modifier.weight(1f).fillMaxHeight(),
        )
        WristbandButton(
            text = stringResource(R.string.live_outing_other_amount_log),
            containerColor = color.ground,
            contentColor = Color.White,
            onClick = { amount?.let { onIntent(PreOutingIntent.OnAmountClick(it)) } },
            modifier = Modifier.fillMaxHeight(),
            isEnabled = amount != null,
        )
    }
}

@Composable
private fun OtherAmountField(
    initialInput: String,
    onInputChange: (String) -> Unit,
    onKeyboardDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val field = remember { TextFieldState(initialInput) }
    val focusRequester = remember { FocusRequester() }
    val currentOnInputChange by rememberUpdatedState(onInputChange)
    LaunchedEffect(field) {
        focusRequester.requestFocus()
        snapshotFlow { field.text.toString() }.collect { currentOnInputChange(it) }
    }
    BasicTextField(
        state = field,
        modifier = modifier.focusRequester(focusRequester).withLabelReadByTalkBack(),
        textStyle = WristbandType.button.copy(color = WristbandInk),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
        onKeyboardAction = { performDefaultAction ->
            onKeyboardDone()
            performDefaultAction()
        },
        lineLimits = TextFieldLineLimits.SingleLine,
        cursorBrush = SolidColor(WristbandInk),
        decorator = { innerField ->
            Column(
                modifier = Modifier
                    .background(WristbandInk.copy(alpha = QUIET_FILL_ALPHA), RoundedCornerShape(FIELD_CORNER))
                    .padding(horizontal = FIELD_HORIZONTAL_PADDING, vertical = FIELD_VERTICAL_PADDING),
                verticalArrangement = Arrangement.Center,
            ) {
                BasicText(
                    text = stringResource(R.string.live_outing_other_amount_label),
                    style = WristbandType.label.copy(color = WristbandInk),
                )
                innerField()
            }
        },
    )
}

private fun Modifier.withLabelReadByTalkBack(): Modifier = semantics(mergeDescendants = true) {}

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
