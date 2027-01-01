package com.emm.mybest.features.preouting.presentation

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.emm.mybest.R
import com.emm.mybest.ui.components.wristband.WristbandButton
import com.emm.mybest.ui.theme.WristbandColor
import com.emm.mybest.ui.theme.WristbandInk
import com.emm.mybest.ui.theme.WristbandType

private val BUTTON_BOTTOM_PADDING = 12.dp

@Composable
internal fun ClosedOutingContent(outingNumber: Long, onSeeResultClick: () -> Unit, modifier: Modifier = Modifier) {
    val color = WristbandColor.ofOuting(outingNumber)
    TitledGround(
        title = stringResource(R.string.pre_outing_closed),
        ground = color.ground,
        modifier = modifier,
        actions = {
            WristbandButton(
                text = stringResource(R.string.pre_outing_closed_see_result),
                containerColor = color.fill,
                contentColor = WristbandInk,
                onClick = onSeeResultClick,
                modifier = Modifier
                    .padding(start = GROUND_GUTTER, end = GROUND_GUTTER, bottom = BUTTON_BOTTOM_PADDING)
                    .fillMaxWidth(),
            )
        },
    ) {
        BasicText(
            text = stringResource(R.string.pre_outing_closed_note),
            modifier = Modifier.padding(horizontal = GROUND_GUTTER).padding(bottom = GROUND_GUTTER),
            style = WristbandType.body.copy(color = Color.White),
        )
    }
}

@Preview
@Composable
private fun ClosedOutingContentPreview() {
    ClosedOutingContent(outingNumber = 1, onSeeResultClick = {})
}
