package com.emm.mybest.features.preouting.presentation

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity

@Composable
internal fun Modifier.liftedAboveKeyboard(): Modifier {
    var heightBelow by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val overlap = (WindowInsets.ime.getBottom(density) - heightBelow).coerceAtLeast(0)
    val lift = PaddingValues(bottom = with(density) { overlap.toDp() })
    return onGloballyPositioned { heightBelow = it.findRootCoordinates().size.height - it.boundsInRoot().bottom.toInt() }
        .padding(lift)
        .consumeWindowInsets(lift)
}
