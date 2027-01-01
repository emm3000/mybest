package com.emm.mybest.ui.components.wristband

import com.emm.mybest.ui.theme.WristbandType
import org.junit.Assert.assertEquals
import org.junit.Test

class WristbandPrintTest {

    @Test
    fun `on a drink tab two digits get the narrowest font and one digit keeps a wide one`() {
        val widths = listOf("1", "9", "10").map { WristbandType.numberWidth(fontLengthFor(it)) }

        assertEquals(listOf(115, 115, 65), widths)
    }
}
