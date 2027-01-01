package com.emm.mybest.core.navigation.stack

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalViewConfiguration
import kotlinx.coroutines.delay

@Composable
internal fun SecondTapGuard(opened: Any?, modifier: Modifier = Modifier) {
    val doubleTapMillis = LocalViewConfiguration.current.doubleTapTimeoutMillis
    var hasJustOpened by remember(opened) { mutableStateOf(true) }
    LaunchedEffect(opened) {
        delay(doubleTapMillis)
        hasJustOpened = false
    }
    if (hasJustOpened) Box(modifier.pointerInput(Unit) {})
}
