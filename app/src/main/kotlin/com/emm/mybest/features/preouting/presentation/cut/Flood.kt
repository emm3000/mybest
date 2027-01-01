package com.emm.mybest.features.preouting.presentation.cut

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import kotlin.math.hypot

private const val FLOOD_CENTER_HEIGHT_SHARE = 0.52f
private const val FLOOD_RADIUS_SHARE = 0.62f

@Composable
internal fun Flood(color: Color, share: () -> Float, modifier: Modifier = Modifier) {
    Spacer(
        modifier.fillMaxSize().drawBehind {
            drawCircle(
                color = color,
                radius = hypot(size.width, size.height) * FLOOD_RADIUS_SHARE * share(),
                center = Offset(size.width / 2, size.height * FLOOD_CENTER_HEIGHT_SHARE),
            )
        },
    )
}
