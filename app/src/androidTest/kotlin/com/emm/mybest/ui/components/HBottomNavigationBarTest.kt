package com.emm.mybest.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.emm.mybest.core.navigation.Screen
import com.emm.mybest.ui.theme.AtelierTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

class HBottomNavigationBarTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun hBottomNavigationBar_atDoubleFontScale_showsEachLabelWholeOnOneLine() {
        setBar(fontScale = 2f)

        LABELS.map(::layoutOf).forEach { layout ->
            assertFalse(layout.hasVisualOverflow)
            assertEquals(1, layout.lineCount)
        }
    }

    private fun setBar(fontScale: Float) {
        composeTestRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = density.density, fontScale = fontScale),
            ) {
                AtelierTheme {
                    Box(modifier = Modifier.width(BAR_WIDTH)) {
                        HBottomNavigationBar(currentRoute = Screen.Home, onNavItemClick = {})
                    }
                }
            }
        }
    }

    private fun layoutOf(label: String): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        composeTestRule.onNodeWithText(label).performSemanticsAction(SemanticsActions.GetTextLayoutResult) {
            it(results)
        }
        return results.single()
    }

    private companion object {
        val BAR_WIDTH = 411.dp
        val LABELS = listOf("DIARIO", "MÁS")
    }
}
