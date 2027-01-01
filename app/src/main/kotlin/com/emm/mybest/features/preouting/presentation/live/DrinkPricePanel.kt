package com.emm.mybest.features.preouting.presentation.live

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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

private val OFFERED_PRICES = listOf(10, 15, 20, 25, 30, 40).map { soles -> Money(soles * Money.CENTS_PER_SOL) }
private const val PRICES_PER_ROW = 3
private val PRICE_GAP = 12.dp
private val PANEL_TOP_PADDING = 28.dp
private val PANEL_BOTTOM_PADDING = 8.dp
private val TITLE_BOTTOM_PADDING = 20.dp
private const val SCRIM_ALPHA = 0.5f
private const val SCRIM_FADE_MS = 180
private const val CLOSE_MS = 200
private const val OPEN_DAMPING = 0.86f
private const val OPEN_STIFFNESS = 420f

@Composable
internal fun BoxScope.DrinkPricePanel(
    isOpen: Boolean,
    color: WristbandColor,
    onPriceClick: (Money) -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler(enabled = isOpen, onBack = onDismiss)
    AnimatedVisibility(isOpen, enter = fadeIn(tween(SCRIM_FADE_MS)), exit = fadeOut(tween(SCRIM_FADE_MS))) {
        Scrim(onDismiss)
    }
    AnimatedVisibility(
        visible = isOpen,
        modifier = Modifier.align(Alignment.BottomCenter),
        enter = slideInVertically(spring(OPEN_DAMPING, OPEN_STIFFNESS)) { height -> height },
        exit = slideOutVertically(tween(CLOSE_MS)) { height -> height },
    ) {
        PriceChoices(color, onPriceClick, onDismiss)
    }
}

@Composable
private fun Scrim(onDismiss: () -> Unit) {
    Spacer(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = SCRIM_ALPHA))
            .clickable(
                interactionSource = null,
                indication = null,
                onClickLabel = stringResource(R.string.live_outing_price_close),
                onClick = onDismiss,
            ),
    )
}

@Composable
private fun PriceChoices(color: WristbandColor, onPriceClick: (Money) -> Unit, onDismiss: () -> Unit) {
    Column(
        Modifier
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
            text = stringResource(R.string.live_outing_price_title),
            modifier = Modifier.padding(bottom = TITLE_BOTTOM_PADDING).semantics { heading() },
            style = WristbandType.lead.copy(color = WristbandInk),
        )
        OFFERED_PRICES.chunked(PRICES_PER_ROW).forEach { prices ->
            Row(Modifier.padding(bottom = PRICE_GAP), horizontalArrangement = Arrangement.spacedBy(PRICE_GAP)) {
                prices.forEach { price ->
                    WristbandButton(
                        text = price.formatPenWithoutZeroCents(),
                        containerColor = color.ground,
                        contentColor = Color.White,
                        onClick = { onPriceClick(price) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        QuietButton(stringResource(R.string.live_outing_price_close), WristbandInk, onDismiss)
    }
}
