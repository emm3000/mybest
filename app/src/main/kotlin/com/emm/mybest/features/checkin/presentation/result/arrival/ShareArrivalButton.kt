package com.emm.mybest.features.checkin.presentation.result.arrival

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.emm.mybest.R
import com.emm.mybest.domain.media.PngImage
import com.emm.mybest.features.checkin.presentation.result.OutingResultIntent
import com.emm.mybest.ui.components.wristband.WristbandButton
import com.emm.mybest.ui.theme.WristbandColor

private const val LOSSLESS_QUALITY = 100

@Composable
internal fun ShareArrivalButton(
    outingNumber: Long,
    dayLabel: String,
    timeLabel: String,
    onIntent: (OutingResultIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val layer = rememberGraphicsLayer()
    Box(modifier) {
        ArrivalCardDensity {
            ArrivalCard(
                outingNumber = outingNumber,
                dayLabel = dayLabel,
                timeLabel = timeLabel,
                modifier = Modifier
                    .matchParentSize()
                    .clearAndSetSemantics {}
                    .requiredSize(ARRIVAL_CARD_WIDTH, ARRIVAL_CARD_HEIGHT)
                    .drawWithContent { layer.record { this@drawWithContent.drawContent() } },
            )
        }
        WristbandButton(
            text = stringResource(R.string.outing_result_share_arrival),
            containerColor = WristbandColor.ofOuting(outingNumber).ground,
            contentColor = Color.White,
            onClick = { onIntent(OutingResultIntent.OnShareArrivalClick { layer.toPngImage() }) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private suspend fun GraphicsLayer.toPngImage(): PngImage {
    val bitmap = toImageBitmap().asAndroidBitmap()
    return PngImage { output -> check(bitmap.compress(Bitmap.CompressFormat.PNG, LOSSLESS_QUALITY, output)) }
}
