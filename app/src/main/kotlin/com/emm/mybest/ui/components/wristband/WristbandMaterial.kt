package com.emm.mybest.ui.components.wristband

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.emm.mybest.ui.theme.WristbandColor

fun Modifier.wristbandMaterial(color: Color): Modifier = drawBehind {
    drawRect(color)
    drawRect(WristbandFibre.brush, alpha = 0.6f)
    drawRect(materialShade)
}

private val materialShade = Brush.horizontalGradient(
    0f to Color.Black.copy(alpha = 0.16f),
    0.14f to Color.Transparent,
    0.5f to Color.White.copy(alpha = 0.10f),
    0.86f to Color.Transparent,
    1f to Color.Black.copy(alpha = 0.16f),
)

@Preview
@Composable
private fun WristbandMaterialPreview() {
    Box(Modifier.background(WristbandColor.ORANGE.ground).padding(vertical = 64.dp)) {
        Spacer(Modifier.fillMaxWidth().height(360.dp).wristbandMaterial(WristbandColor.ORANGE.fill))
    }
}
