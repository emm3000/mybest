package com.emm.mybest.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.emm.mybest.R

internal object WristbandType {

    val title = TextStyle(
        fontFamily = anybody(width = 105),
        fontSize = 40.sp,
        lineHeight = 40.sp,
        letterSpacing = TIGHT_SPACING,
    )
    val lead = TextStyle(
        fontFamily = AtelierSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
    )
    val body = TextStyle(
        fontFamily = AtelierSansFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 17.sp,
        lineHeight = 24.sp,
    )
    val label = TextStyle(
        fontFamily = AtelierSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 20.sp,
    )
    val button = TextStyle(
        fontFamily = anybody(width = 112, weight = 800),
        fontSize = 18.sp,
        lineHeight = 22.sp,
    )
    val value = TextStyle(
        fontFamily = anybody(width = 105),
        fontSize = 50.sp,
        lineHeight = 50.sp,
        letterSpacing = TIGHT_SPACING,
    )
    val print = TextStyle(fontFamily = anybody(width = 72, weight = 700), letterSpacing = 0.05.em)

    fun number(length: Int): TextStyle =
        TextStyle(fontFamily = anybody(width = numberWidth(length)), letterSpacing = TIGHT_SPACING)

    fun numberWidth(length: Int): Int = widthByLongestNumber.firstOrNull { (longest) -> length <= longest }?.second
        ?: NARROWEST_WIDTH
}

private val TIGHT_SPACING = (-0.02).em
private const val BLACK_WEIGHT = 900
private const val NARROWEST_WIDTH = 65
private val widthByLongestNumber = listOf(4 to 150, 5 to 130, 6 to 115, 8 to 85)

@OptIn(ExperimentalTextApi::class)
private fun anybody(width: Int, weight: Int = BLACK_WEIGHT): FontFamily {
    val settings = FontVariation.Settings(FontVariation.width(width.toFloat()), FontVariation.weight(weight))
    return FontFamily(Font(R.font.anybody, FontWeight.Normal, variationSettings = settings))
}

@Preview
@Composable
private fun WristbandTypePreview() {
    val styles = listOf(
        "title" to WristbandType.title,
        "lead" to WristbandType.lead,
        "body" to WristbandType.body,
        "label" to WristbandType.label,
        "button" to WristbandType.button,
        "value" to WristbandType.value,
        "print" to WristbandType.print.copy(fontSize = 13.sp),
        "number(4)" to WristbandType.number(length = 4).copy(fontSize = 40.sp),
        "number(8)" to WristbandType.number(length = 8).copy(fontSize = 40.sp),
        "number(11)" to WristbandType.number(length = 11).copy(fontSize = 40.sp),
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(WristbandColor.ORANGE.ground)
            .padding(horizontal = 24.dp, vertical = 64.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        styles.forEach { (name, style) -> BasicText(name, style = style.copy(color = Color.White)) }
    }
}
