package com.emm.mybest.features.checkin.presentation.result

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.emm.mybest.R
import com.emm.mybest.domain.models.LimitKind
import com.emm.mybest.ui.components.wristband.perforatedTop
import com.emm.mybest.ui.theme.WristbandInk
import com.emm.mybest.ui.theme.WristbandType

private val ROW_VERTICAL_PADDING = 15.dp
private val MARK_GAP = 12.dp
private val MARK_SIZE = 18.dp
private val MARK_STROKE = 3.2.dp

@Composable
internal fun LimitMarkRow(mark: LimitMark, modifier: Modifier = Modifier) {
    FlowRow(
        modifier = modifier
            .fillMaxWidth()
            .perforatedTop()
            .padding(vertical = ROW_VERTICAL_PADDING)
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(Modifier.padding(end = MARK_GAP), verticalAlignment = Alignment.CenterVertically) {
            MarkSign(mark.recorded?.isKept, Modifier.padding(end = MARK_GAP))
            BasicText(mark.kind.inWords(), style = WristbandType.body.copy(color = WristbandInk))
        }
        BasicText(
            text = mark.valueInWords(),
            style = WristbandType.body.copy(color = WristbandInk, fontWeight = FontWeight.Bold),
        )
    }
}

@Composable
private fun LimitKind.inWords(): String = when (this) {
    LimitKind.MONEY -> stringResource(R.string.outing_result_money)
    LimitKind.DRINKS -> stringResource(R.string.outing_result_drinks)
    LimitKind.RETURN_TIME -> stringResource(R.string.outing_result_time)
}

@Composable
private fun LimitMark.valueInWords(): String {
    if (recorded == null) return stringResource(R.string.outing_result_not_recorded)
    return when (kind) {
        LimitKind.MONEY,
        LimitKind.DRINKS,
        -> stringResource(R.string.outing_result_of_limit, recorded.label, limitLabel)
        LimitKind.RETURN_TIME -> stringResource(R.string.outing_result_time_of_limit, recorded.label, limitLabel)
    }
}

@Composable
private fun MarkSign(isKept: Boolean?, modifier: Modifier = Modifier) {
    val spoken = when (isKept) {
        true -> stringResource(R.string.outing_result_mark_kept)
        false -> stringResource(R.string.outing_result_mark_broken)
        null -> stringResource(R.string.outing_result_mark_no_data)
    }
    Canvas(modifier.size(MARK_SIZE).semantics { contentDescription = spoken }) {
        when (isKept) {
            true -> drawCheck()
            false -> drawCross()
            null -> drawStroke(fromX = 0.12f, fromY = 0.5f, toX = 0.88f, toY = 0.5f)
        }
    }
}

private fun DrawScope.drawCheck() {
    val check = Path().apply {
        moveTo(size.width * 0.06f, size.height * 0.54f)
        lineTo(size.width * 0.38f, size.height * 0.84f)
        lineTo(size.width * 0.96f, size.height * 0.18f)
    }
    drawPath(check, WristbandInk, style = Stroke(MARK_STROKE.toPx(), join = StrokeJoin.Miter))
}

private fun DrawScope.drawCross() {
    drawStroke(fromX = 0.14f, fromY = 0.14f, toX = 0.86f, toY = 0.86f)
    drawStroke(fromX = 0.86f, fromY = 0.14f, toX = 0.14f, toY = 0.86f)
}

private fun DrawScope.drawStroke(fromX: Float, fromY: Float, toX: Float, toY: Float) = drawLine(
    color = WristbandInk,
    start = Offset(size.width * fromX, size.height * fromY),
    end = Offset(size.width * toX, size.height * toY),
    strokeWidth = MARK_STROKE.toPx(),
)
