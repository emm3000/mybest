package com.emm.mybest.ui.components.wristband.cut

import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class WristbandCutTest {

    private val frames = BroadcastFrameClock()
    private var drawnUntil = Duration.ZERO
    private var timesCut = 0
    private val felt = mutableListOf<HapticFeedbackType>()
    private val haptic = object : HapticFeedback {
        override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
            felt += hapticFeedbackType
        }
    }

    private fun TestScope.newCut() = WristbandCut(backgroundScope + frames, haptic) { timesCut++ }

    private fun TestScope.drawFor(time: Duration) {
        val end = drawnUntil + time
        while (drawnUntil < end) {
            runCurrent()
            frames.sendFrame(drawnUntil.inWholeNanoseconds)
            drawnUntil += 16.milliseconds
        }
        runCurrent()
    }

    @Test
    fun `letting go past the middle finishes the cut`() = runTest {
        val cut = newCut()

        cut.deepen(0.51f)
        cut.release()
        drawFor(3.seconds)

        assertEquals(1f to 1, cut.depth to timesCut)
    }

    @Test
    fun `letting go at the middle or before brings the wristband back`() = runTest {
        val cut = newCut()

        cut.deepen(0.5f)
        cut.release()
        drawFor(3.seconds)

        assertEquals(0f to 0, cut.depth to timesCut)
    }

    @Test
    fun `reaching the end finishes the cut without letting go, once`() = runTest {
        val cut = newCut()

        cut.deepen(0.7f)
        cut.deepen(0.7f)
        cut.release()
        cut.finish()
        drawFor(3.seconds)

        assertEquals(1f to 1, cut.depth to timesCut)
    }

    @Test
    fun `the cut is reported when the halves are apart and the color covers the screen`() = runTest {
        val cut = newCut()

        cut.finish()
        drawFor(400.milliseconds)
        assertEquals(0, timesCut)
        drawFor(3.seconds)

        assertEquals(1f to 1f, cut.apart to cut.flood)
        assertEquals(1, timesCut)
    }

    @Test
    fun `a new drag takes over while the wristband goes back`() = runTest {
        val cut = newCut()
        cut.deepen(0.4f)
        cut.release()
        drawFor(48.milliseconds)

        cut.deepen(0.2f)
        val grabbedAt = cut.depth
        drawFor(1.seconds)

        assertTrue(grabbedAt > 0.2f)
        assertEquals(grabbedAt, cut.depth)
    }

    @Test
    fun `the phone ticks along the way and confirms at the end`() = runTest {
        val cut = newCut()

        cut.deepen(0.01f)
        assertEquals(emptyList<HapticFeedbackType>(), felt)
        cut.deepen(0.1f)
        cut.finish()
        drawFor(3.seconds)

        assertEquals(listOf(HapticFeedbackType.SegmentTick, HapticFeedbackType.Confirm), felt)
    }

    @Test
    fun `a cut that could not be saved can be made again`() = runTest {
        val cut = newCut()
        cut.finish()
        drawFor(3.seconds)

        backgroundScope.plus(frames).launch { cut.reset() }
        drawFor(1.seconds)
        assertEquals(listOf(0f, 0f, 0f), listOf(cut.depth, cut.apart, cut.flood))
        cut.finish()
        drawFor(3.seconds)

        assertEquals(2, timesCut)
    }
}
