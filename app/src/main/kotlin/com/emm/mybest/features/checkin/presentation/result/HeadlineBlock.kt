package com.emm.mybest.features.checkin.presentation.result

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.emm.mybest.R
import com.emm.mybest.ui.components.wristband.FittedNumber
import com.emm.mybest.ui.theme.WristbandInk
import com.emm.mybest.ui.theme.WristbandType

private val RETURN_TOP_PADDING = 10.dp

@Composable
internal fun HeadlineBlock(headline: ResultHeadline, modifier: Modifier = Modifier) {
    Column(modifier) {
        when (headline) {
            is ResultHeadline.Left -> LeadAndAmount(R.string.outing_result_left, headline.amountLabel)
            is ResultHeadline.Exact -> LeadAndAmount(R.string.outing_result_exact, headline.amountLabel)
            is ResultHeadline.Over -> {
                LeadAndAmount(R.string.outing_result_over, headline.amountLabel)
                ReturnLine(headline.daysToReturn)
            }
            is ResultHeadline.Unplanned -> LeadAndAmount(R.string.outing_result_unplanned, headline.amountLabel)
        }
    }
}

@Composable
private fun LeadAndAmount(@StringRes leadRes: Int, amountLabel: String) {
    Column(Modifier.semantics(mergeDescendants = true) { heading() }) {
        Rise(order = 0) {
            BasicText(stringResource(leadRes), style = WristbandType.lead.copy(color = WristbandInk))
        }
        Rise(order = 1) { FittedNumber(amountLabel, WristbandInk) }
    }
}

@Composable
private fun ReturnLine(daysToReturn: Int?) {
    val text = if (daysToReturn == null) {
        stringResource(R.string.outing_result_return_invitation)
    } else {
        pluralStringResource(R.plurals.outing_result_returned, daysToReturn, daysToReturn)
    }
    Rise(order = 2, modifier = Modifier.padding(top = RETURN_TOP_PADDING)) {
        BasicText(text, style = WristbandType.body.copy(color = WristbandInk))
    }
}
