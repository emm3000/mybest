package com.emm.mybest.features.preouting.presentation.live

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

private val SLOW_DOUBLE_TAP = 600.milliseconds

class CurrentPrompt(private val timeSource: TimeSource = TimeSource.Monotonic) {

    private val prompted = MutableStateFlow<Prompted?>(null)
    private var openedAt: TimeMark? = null
    private var closedAt: TimeMark? = null
    private var keyboardDoneAt: TimeMark? = null
    private var lastClosed: Prompted? = null

    val askedAmount: AskedAmount? get() = prompted.value?.prompt?.askedAmount

    val hasTypedAmount: Boolean get() = prompted.value?.prompt is LiveOutingPrompt.OtherAmount

    val isIgnoringTaps: Boolean get() = openedAt.isWithinADoubleTap() || keyboardDoneAt.isWithinADoubleTap()

    val hasJustClosed: Boolean get() = closedAt.isWithinADoubleTap()

    fun observeFor(outingId: Long): Flow<LiveOutingPrompt?> =
        prompted.map { it?.takeIf { prompted -> prompted.outingId == outingId }?.prompt }

    fun open(outingId: Long, prompt: LiveOutingPrompt) {
        prompted.value = Prompted(outingId, prompt)
        openedAt = timeSource.markNow()
    }

    fun openOtherAmount() {
        if (isIgnoringTaps) return
        val shown = prompted.value ?: return
        val askedAmount = shown.prompt.askedAmount ?: return
        prompted.value = shown.copy(prompt = LiveOutingPrompt.OtherAmount(askedAmount, input = ""))
    }

    fun typeOtherAmount(input: String) {
        val shown = prompted.value ?: return
        val otherAmount = shown.prompt as? LiveOutingPrompt.OtherAmount ?: return
        prompted.value = shown.copy(prompt = otherAmount.copy(input = input))
    }

    fun markKeyboardDone() {
        keyboardDoneAt = timeSource.markNow()
    }

    fun close() {
        val shown = prompted.value ?: return
        lastClosed = shown
        prompted.value = null
        closedAt = timeSource.markNow()
    }

    fun reopenLastClosed() {
        val shown = lastClosed ?: return
        open(shown.outingId, shown.prompt)
    }

    fun closeUnlessSecondTap() {
        if (isIgnoringTaps) return
        close()
    }

    fun isOpenFor(outingId: Long): Boolean = prompted.value?.outingId == outingId
}

private data class Prompted(val outingId: Long, val prompt: LiveOutingPrompt)

private fun TimeMark?.isWithinADoubleTap(): Boolean = this != null && elapsedNow() < SLOW_DOUBLE_TAP
