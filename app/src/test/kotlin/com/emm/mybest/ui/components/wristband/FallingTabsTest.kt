package com.emm.mybest.ui.components.wristband

import androidx.compose.runtime.BroadcastFrameClock
import kotlinx.coroutines.plus
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class FallingTabsTest {

    private val frames = BroadcastFrameClock()

    private fun TestScope.tabsShowing(drinksLeft: Int) = FallingTabs(backgroundScope + frames, drinksLeft)

    private fun TestScope.drawFrameAt(time: Duration) {
        runCurrent()
        frames.sendFrame(time.inWholeNanoseconds)
        runCurrent()
    }

    private val FallingTabs.indexes: List<Int> get() = falling.map { it.index }

    @Test
    fun `a wristband shown with drinks already logged drops no tab`() = runTest {
        val tabs = tabsShowing(drinksLeft = 1)

        tabs.showDrinksLeft(1)

        assertEquals(emptyList<Int>(), tabs.indexes)
    }

    @Test
    fun `a drink logged drops its own tab, once`() = runTest {
        val tabs = tabsShowing(drinksLeft = 3)

        tabs.showDrinksLeft(2)
        drawFrameAt(Duration.ZERO)
        tabs.showDrinksLeft(2)
        drawFrameAt(300.milliseconds)
        assertEquals(listOf(2), tabs.indexes)
        assertEquals(0.3f, tabs.falling.single().secondsFalling, 0.01f)

        drawFrameAt(1.seconds)

        assertEquals(emptyList<Int>(), tabs.indexes)
    }

    @Test
    fun `two quick drinks drop two tabs, each with its own fall`() = runTest {
        val tabs = tabsShowing(drinksLeft = 3)

        tabs.showDrinksLeft(2)
        drawFrameAt(Duration.ZERO)
        drawFrameAt(200.milliseconds)
        tabs.showDrinksLeft(1)
        drawFrameAt(200.milliseconds)
        assertEquals(listOf(2, 1), tabs.indexes)

        drawFrameAt(950.milliseconds)

        assertEquals(listOf(1), tabs.indexes)
    }

    @Test
    fun `two drinks that reach the screen together drop both tabs`() = runTest {
        val tabs = tabsShowing(drinksLeft = 3)

        tabs.showDrinksLeft(1)

        assertEquals(setOf(1, 2), tabs.indexes.toSet())
    }

    @Test
    fun `undo drops no tab`() = runTest {
        val tabs = tabsShowing(drinksLeft = 2)

        tabs.showDrinksLeft(3)

        assertEquals(emptyList<Int>(), tabs.indexes)
    }

    @Test
    fun `undo during the fall puts the tab back, and the next drink drops it again`() = runTest {
        val tabs = tabsShowing(drinksLeft = 3)
        tabs.showDrinksLeft(2)
        drawFrameAt(Duration.ZERO)
        drawFrameAt(300.milliseconds)

        tabs.showDrinksLeft(3)
        assertEquals(emptyList<Int>(), tabs.indexes)
        tabs.showDrinksLeft(2)
        drawFrameAt(400.milliseconds)
        drawFrameAt(1.seconds)

        assertEquals(listOf(2), tabs.indexes)
    }
}
