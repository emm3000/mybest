package com.emm.mybest.ui.theme

import androidx.compose.ui.graphics.Color

enum class WristbandColor(val fill: Color, val ground: Color) {
    ORANGE(fill = Color(0xFFFF6B1A), ground = Color(0xFF111A45)),
    PINK(fill = Color(0xFFFF6AA2), ground = Color(0xFF0B2F2A)),
    SKY(fill = Color(0xFF45C8F5), ground = Color(0xFF2C1111)),
    YELLOW(fill = Color(0xFFFFD60A), ground = Color(0xFF3A0A1F)),
    GREEN(fill = Color(0xFF35E08E), ground = Color(0xFF1E1040)),
    ;

    companion object {
        fun ofOuting(number: Long): WristbandColor = entries[(number - 1).mod(entries.size)]
    }
}

val WristbandInk = Color(0xFF14100C)
val WristbandWhite = Color(0xFFF2F4F7)
