package com.emm.mybest.features.home.presentation.pastoutings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.emm.mybest.R
import com.emm.mybest.ui.components.wristband.QuietButton
import com.emm.mybest.ui.components.wristband.WristbandButton
import com.emm.mybest.ui.theme.WristbandColor
import com.emm.mybest.ui.theme.WristbandInk

private val FADE_HEIGHT = 40.dp
private val GUTTER = 24.dp
private val CHECKS_BOTTOM_PADDING = 14.dp
private val DOCK_BOTTOM_PADDING = 4.dp

@Composable
internal fun Dock(
    mainAction: MainAction?,
    color: WristbandColor,
    onOpenOuting: () -> Unit,
    onOpenMore: () -> Unit,
    modifier: Modifier = Modifier,
    checks: (@Composable () -> Unit)? = null,
) {
    Box(modifier.readAfterTheList().fillMaxWidth().fadeInto(color.ground).padding(top = FADE_HEIGHT)) {
        Column(
            Modifier
                .blockTouchesBelow()
                .navigationBarsPadding()
                .padding(start = GUTTER, end = GUTTER, bottom = DOCK_BOTTOM_PADDING),
        ) {
            if (checks != null) Box(Modifier.zIndex(1f).padding(bottom = CHECKS_BOTTOM_PADDING)) { checks() }
            if (mainAction != null) {
                WristbandButton(
                    text = stringResource(mainAction.labelRes),
                    containerColor = color.fill,
                    contentColor = WristbandInk,
                    onClick = onOpenOuting,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            QuietButton(stringResource(R.string.more_title), Color.White, onOpenMore)
        }
    }
}

private fun Modifier.fadeInto(ground: Color): Modifier = drawBehind {
    drawRect(Brush.verticalGradient(listOf(ground.copy(alpha = 0f), ground), endY = FADE_HEIGHT.toPx()))
}

private fun Modifier.readAfterTheList(): Modifier = semantics {
    isTraversalGroup = true
    traversalIndex = 1f
}

private fun Modifier.blockTouchesBelow(): Modifier = pointerInput(Unit) {}

private val MainAction.labelRes: Int
    get() = when (this) {
        MainAction.GO_OUT -> R.string.home_go_out
        MainAction.LIVE_OUTING -> R.string.home_live_outing
    }
