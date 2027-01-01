package com.emm.mybest.features.preouting.presentation.cut

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

private const val SWAP_OUT_MS = 120
private const val SWAP_IN_MS = 260
private const val SWAP_IN_DELAY_MS = 90

@Composable
internal fun CutSwap(
    isCutting: Boolean,
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable (Boolean) -> Unit,
) {
    AnimatedContent(
        targetState = isCutting,
        modifier = modifier,
        transitionSpec = {
            fadeIn(tween(SWAP_IN_MS, SWAP_IN_DELAY_MS)) togetherWith fadeOut(tween(SWAP_OUT_MS))
        },
        contentAlignment = contentAlignment,
        label = "cutting",
    ) {
        content(it)
    }
}
