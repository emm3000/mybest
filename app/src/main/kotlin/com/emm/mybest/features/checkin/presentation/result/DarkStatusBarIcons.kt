package com.emm.mybest.features.checkin.presentation.result

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.core.view.WindowCompat

@Composable
internal fun DarkStatusBarIcons() {
    val window = LocalActivity.current?.window ?: return
    DisposableEffect(window) {
        val systemBars = WindowCompat.getInsetsController(window, window.decorView)
        systemBars.isAppearanceLightStatusBars = true
        onDispose {
            systemBars.isAppearanceLightStatusBars = false
        }
    }
}
