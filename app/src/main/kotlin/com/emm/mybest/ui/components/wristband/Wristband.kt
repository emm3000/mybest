package com.emm.mybest.ui.components.wristband

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.emm.mybest.R
import com.emm.mybest.ui.theme.WristbandColor

@Composable
fun Wristband(
    outingNumber: Long,
    returnTimeLabel: String,
    drinkLimit: Int,
    drinksLeft: Int,
    modifier: Modifier = Modifier,
) {
    val measurer = rememberTextMeasurer()
    val color = WristbandColor.ofOuting(outingNumber).fill
    val spoken = wristbandInWords(drinksLeft, returnTimeLabel)
    val labels = WristbandLabels(
        number = stringResource(R.string.wristband_number, outingNumber),
        returnTime = returnTimeLabel,
        returnCaption = stringResource(R.string.wristband_return_caption),
        drinkCaption = stringResource(R.string.wristband_drink_caption),
    )
    Spacer(
        modifier
            .fillMaxWidth()
            .height(WRISTBAND_HEIGHT)
            .semantics { contentDescription = spoken }
            .drawWithCache {
                val print = WristbandPrint(this, measurer, labels, drinkLimit, drinksLeft)
                val strip = WristbandStrip(this, color, length = print.length, lean = leanOf(outingNumber).toPx())
                onDrawBehind {
                    strip.draw(this) { print.draw(this) }
                }
            },
    )
}

@Composable
private fun wristbandInWords(drinksLeft: Int, returnTimeLabel: String): String {
    if (drinksLeft == 0) return stringResource(R.string.wristband_description_no_drinks, returnTimeLabel)
    return pluralStringResource(R.plurals.wristband_description, drinksLeft, drinksLeft, returnTimeLabel)
}

private fun leanOf(outingNumber: Long) = ((outingNumber * LEAN_STRIDE).mod(LEAN_STEPS) - LEAN_STEPS / 2).dp

internal val WRISTBAND_HEIGHT = 148.dp
private const val LEAN_STRIDE = 37
private const val LEAN_STEPS = 9

@Preview
@Composable
private fun WristbandDrinksPreview() {
    Column(
        modifier = Modifier.background(WristbandColor.ORANGE.ground).padding(vertical = 48.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Wristband(outingNumber = 1, returnTimeLabel = "2:00", drinkLimit = 5, drinksLeft = 5)
        Wristband(outingNumber = 1, returnTimeLabel = "2:00", drinkLimit = 5, drinksLeft = 3)
        Wristband(outingNumber = 1, returnTimeLabel = "2:00", drinkLimit = 5, drinksLeft = 0)
        Wristband(outingNumber = 1, returnTimeLabel = "12:30", drinkLimit = 0, drinksLeft = 0)
        Wristband(outingNumber = 1, returnTimeLabel = "12:30", drinkLimit = 10, drinksLeft = 10)
    }
}

@Preview
@Composable
private fun WristbandColorsPreview() {
    Column(Modifier.background(WristbandColor.ORANGE.ground).padding(top = 32.dp)) {
        WristbandColor.entries.forEachIndexed { index, color ->
            Box(Modifier.background(color.ground).padding(vertical = 12.dp)) {
                Wristband(outingNumber = index + 1L, returnTimeLabel = "2:00", drinkLimit = 4, drinksLeft = 3)
            }
        }
    }
}
