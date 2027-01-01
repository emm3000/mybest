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
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import com.emm.mybest.R
import com.emm.mybest.ui.components.wristband.cut.CuttableWristband
import com.emm.mybest.ui.components.wristband.cut.WristbandCut
import com.emm.mybest.ui.theme.WristbandColor

@Composable
fun Wristband(
    outingNumber: Long,
    returnTimeLabel: String,
    drinkLimit: Int,
    drinksLeft: Int,
    end: WristbandEnd,
    modifier: Modifier = Modifier,
    cut: WristbandCut? = null,
) {
    val measurer = rememberTextMeasurer()
    val color = WristbandColor.ofOuting(outingNumber).fill
    val fallingTabs = rememberFallingTabs(drinksLeft)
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
                val tabsTorn = drinkLimit - drinksLeft
                val print = WristbandPrint(this, measurer, labels, color, drinkLimit, drinksLeft)
                val strip = WristbandStrip(this, color, print.length, end, seed = outingNumber + tabsTorn)
                val cuttable = CuttableWristband(this, print, strip)
                onDrawBehind {
                    val centering = cut?.centering ?: 0f
                    translate(left = cuttable.shiftAt(centering)) {
                        cuttable.draw(this, centering, depth = cut?.depth ?: 0f, apart = cut?.apart ?: 0f)
                        fallingTabs.falling.fastForEach { tab -> print.drawFallingTab(this, tab) }
                    }
                }
            },
    )
}

@Composable
private fun wristbandInWords(drinksLeft: Int, returnTimeLabel: String): String {
    if (drinksLeft == 0) return stringResource(R.string.wristband_description_no_drinks, returnTimeLabel)
    return pluralStringResource(R.plurals.wristband_description, drinksLeft, drinksLeft, returnTimeLabel)
}

internal val WRISTBAND_HEIGHT = 148.dp

@Preview
@Composable
private fun WristbandDrinksPreview() {
    Column(
        modifier = Modifier.background(WristbandColor.ORANGE.ground).padding(vertical = 48.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        WristbandSample(drinkLimit = 5, drinksLeft = 5, WristbandEnd.CLEAN)
        WristbandSample(drinkLimit = 5, drinksLeft = 3, WristbandEnd.TORN)
        WristbandSample(drinkLimit = 5, drinksLeft = 0, WristbandEnd.TORN)
        WristbandSample(drinkLimit = 0, drinksLeft = 0, WristbandEnd.CLEAN)
        WristbandSample(drinkLimit = 0, drinksLeft = 0, WristbandEnd.TORN)
        WristbandSample(drinkLimit = 10, drinksLeft = 10, WristbandEnd.CLEAN)
    }
}

@Preview
@Composable
private fun WristbandColorsPreview() {
    Column(Modifier.background(WristbandColor.ORANGE.ground).padding(top = 32.dp)) {
        WristbandColor.entries.forEachIndexed { index, color ->
            Box(Modifier.background(color.ground).padding(vertical = 12.dp)) {
                WristbandSample(drinkLimit = 4, drinksLeft = 3, WristbandEnd.TORN, outingNumber = index + 1L)
            }
        }
    }
}

@Composable
private fun WristbandSample(
    drinkLimit: Int,
    drinksLeft: Int,
    end: WristbandEnd,
    modifier: Modifier = Modifier,
    outingNumber: Long = 1,
) {
    Wristband(
        outingNumber = outingNumber,
        returnTimeLabel = "12:30",
        drinkLimit = drinkLimit,
        drinksLeft = drinksLeft,
        end = end,
        modifier = modifier,
    )
}
