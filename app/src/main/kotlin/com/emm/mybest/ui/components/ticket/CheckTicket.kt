package com.emm.mybest.ui.components.ticket

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.emm.mybest.R
import com.emm.mybest.ui.components.wristband.wristbandMaterial
import com.emm.mybest.ui.theme.WristbandColor
import com.emm.mybest.ui.theme.WristbandInk
import com.emm.mybest.ui.theme.WristbandType
import com.emm.mybest.ui.theme.WristbandWhite
import kotlinx.coroutines.launch
import kotlinx.datetime.DayOfWeek

@Composable
fun CheckTicket(
    name: String,
    doneDays: Set<DayOfWeek>,
    today: DayOfWeek,
    ground: Color,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    nameSize: TextUnit = WristbandType.label.fontSize,
    offReason: String? = null,
) {
    val isDone = today in doneDays
    val paper by animateFloatAsState(
        targetValue = if (isDone) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "paper",
    )
    val chadFall = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val daysDone = pluralStringResource(R.plurals.check_ticket_days_done, doneDays.size, doneDays.size)
    val spoken = listOfNotNull(name, offReason, daysDone).joinToString()
    val print = lerp(Color.White, WristbandInk, paper)
    Box(
        modifier
            .alpha(if (offReason == null) 1f else OFF_ALPHA)
            .toggleable(
                value = isDone,
                interactionSource = null,
                indication = null,
                enabled = offReason == null,
                role = Role.Checkbox,
            ) { willBeDone ->
                haptic.performHapticFeedback(
                    if (willBeDone) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff,
                )
                if (willBeDone) scope.launch { chadFall.fall() }
                onToggle()
            }
            .semantics { contentDescription = spoken },
    ) {
        Box(Modifier.matchParentSize().background(Color.White.copy(alpha = 0.12f), TicketShape))
        Box(Modifier.matchParentSize().alpha(paper).clip(TicketShape).wristbandMaterial(WristbandWhite))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 74.dp)
                .padding(horizontal = CheckTicketPadding, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            BasicText(
                text = name,
                modifier = Modifier.padding(bottom = 12.dp),
                style = WristbandType.label.copy(color = print, fontSize = nameSize),
                softWrap = false,
                maxLines = 1,
            )
            WeekPunches(
                doneDays = doneDays,
                today = today,
                print = print,
                hole = lerp(Color.White, ground, paper),
                chadFall = { chadFall.value },
            )
        }
    }
}

private suspend fun Animatable<Float, AnimationVector1D>.fall() {
    snapTo(0f)
    animateTo(1f, tween(durationMillis = 680, easing = LinearEasing))
}

internal val CheckTicketPadding = 12.dp
private val TicketShape = RoundedCornerShape(6.dp)
private const val OFF_ALPHA = 0.45f

@Preview
@Composable
private fun CheckTicketPreview() {
    val ground = WristbandColor.ORANGE.ground
    Row(
        modifier = Modifier.background(ground).padding(horizontal = 24.dp, vertical = 64.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val doneDays = setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY)
        CheckTicket("Gym", doneDays, DayOfWeek.THURSDAY, ground, onToggle = {}, Modifier.weight(1f))
        CheckTicket("Dieta", setOf(DayOfWeek.MONDAY), DayOfWeek.THURSDAY, ground, onToggle = {}, Modifier.weight(1f))
        CheckTicket(
            name = "No tomo",
            doneDays = setOf(DayOfWeek.TUESDAY),
            today = DayOfWeek.THURSDAY,
            ground = ground,
            onToggle = {},
            modifier = Modifier.weight(1f),
            offReason = "hoy ya anotaste un trago",
        )
    }
}
