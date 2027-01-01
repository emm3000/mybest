package com.emm.mybest.features.preouting.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.emm.mybest.ui.theme.WristbandType

internal val GROUND_GUTTER = 24.dp
private val TITLE_BOTTOM_PADDING = 22.dp
private val SHORTEST_GROUND_WITH_PINNED_ACTIONS = 500.dp

@Composable
internal fun TitledGround(
    title: String,
    ground: Color,
    modifier: Modifier = Modifier,
    actions: @Composable ColumnScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(modifier.fillMaxSize().background(ground)) {
        val areActionsPinned = maxHeight / fontScale >= SHORTEST_GROUND_WITH_PINNED_ACTIONS
        Column(Modifier.systemBarsPadding()) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                BasicText(
                    text = title,
                    modifier = Modifier
                        .padding(start = GROUND_GUTTER, top = GROUND_GUTTER, end = GROUND_GUTTER)
                        .padding(bottom = TITLE_BOTTOM_PADDING)
                        .semantics { heading() },
                    style = WristbandType.title.copy(color = Color.White),
                )
                content()
                if (!areActionsPinned) {
                    Spacer(Modifier.weight(1f))
                    actions()
                }
            }
            if (areActionsPinned) actions()
        }
    }
}
