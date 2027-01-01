package com.emm.mybest.ui.components.wristband

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.emm.mybest.ui.theme.WristbandColor
import com.emm.mybest.ui.theme.WristbandInk
import com.emm.mybest.ui.theme.WristbandType

@Composable
fun WristbandButton(
    text: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
    onLongClickLabel: String? = null,
    onLongClick: (() -> Unit)? = null,
) {
    val interactions = remember { MutableInteractionSource() }
    val isPressed by interactions.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) PRESSED_SCALE else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "press",
    )
    val haptic = LocalHapticFeedback.current
    Box(
        modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (isEnabled) 1f else DISABLED_ALPHA
            }
            .heightIn(min = 64.dp)
            .background(containerColor, RoundedCornerShape(6.dp))
            .combinedClickable(
                interactionSource = interactions,
                indication = null,
                enabled = isEnabled,
                role = Role.Button,
                onLongClickLabel = onLongClickLabel,
                onLongClick = onLongClick,
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                onClick()
            }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(text, style = WristbandType.button.copy(color = contentColor, textAlign = TextAlign.Center))
    }
}

private const val PRESSED_SCALE = 0.965f
private const val DISABLED_ALPHA = 0.4f

@Preview
@Composable
private fun WristbandButtonPreview() {
    val fill = WristbandColor.ORANGE.fill
    val quiet = Color.White.copy(alpha = 0.18f)
    Column(
        modifier = Modifier.background(WristbandColor.ORANGE.ground).padding(horizontal = 24.dp, vertical = 64.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        WristbandButton("Ponerme la pulsera", fill, WristbandInk, onClick = {}, Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            WristbandButton("Trago S/ 25", fill, WristbandInk, onClick = {}, Modifier.weight(1f))
            WristbandButton("Otro gasto", quiet, Color.White, onClick = {}, Modifier.weight(1f))
        }
        WristbandButton(
            text = "Guardar S/ 95 para Viaje a Cusco con amigos",
            containerColor = fill,
            contentColor = WristbandInk,
            onClick = {},
            modifier = Modifier.fillMaxWidth(),
        )
        QuietButton("Ya llegué a casa", Color.White, onClick = {})
    }
}
