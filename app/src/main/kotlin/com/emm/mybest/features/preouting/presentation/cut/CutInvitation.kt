package com.emm.mybest.features.preouting.presentation.cut

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.emm.mybest.R
import com.emm.mybest.ui.components.wristband.QuietButton
import com.emm.mybest.ui.theme.WristbandType

private val TOP_PADDING = 16.dp
private val BODY_TOP_PADDING = 12.dp
private const val BODY_ALPHA = 0.84f
private const val SPACE_ABOVE = 1f
private const val SPACE_BELOW = 0.5f

@Composable
internal fun CutInvitation(modifier: Modifier = Modifier) {
    Column(modifier.padding(vertical = TOP_PADDING)) {
        Spacer(Modifier.weight(SPACE_ABOVE))
        BasicText(
            text = stringResource(R.string.cut_title),
            modifier = Modifier.semantics { heading() },
            style = WristbandType.title.copy(color = Color.White),
        )
        BasicText(
            text = stringResource(R.string.cut_body),
            modifier = Modifier.padding(top = BODY_TOP_PADDING),
            style = WristbandType.body.copy(color = Color.White.copy(alpha = BODY_ALPHA)),
        )
        Spacer(Modifier.weight(SPACE_BELOW))
    }
}

@Composable
internal fun NotYetButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    QuietButton(
        text = stringResource(R.string.cut_not_yet),
        color = Color.White,
        onClick = onClick,
        modifier = modifier,
    )
}
