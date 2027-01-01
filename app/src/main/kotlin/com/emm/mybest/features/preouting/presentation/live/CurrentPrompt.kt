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

    val askedAmount: AskedAmount? get() = prompted.value?.prompt as? AskedAmount

    fun observeFor(outingId: Long): Flow<LiveOutingPrompt?> =
        prompted.map { it?.takeIf { prompted -> prompted.outingId == outingId }?.prompt }

    fun open(outingId: Long, prompt: LiveOutingPrompt) {
        prompted.value = Prompted(outingId, prompt)
        openedAt = timeSource.markNow()
    }

    fun close() {
        if (prompted.value == null) return
        prompted.value = null
        closedAt = timeSource.markNow()
    }

    fun closeUnlessJustOpened() {
        if (openedAt.isWithinADoubleTap()) return
        close()
    }

    fun isOpenFor(outingId: Long): Boolean = prompted.value?.outingId == outingId

    fun hasJustClosed(): Boolean = closedAt.isWithinADoubleTap()

    private fun TimeMark?.isWithinADoubleTap(): Boolean = this != null && elapsedNow() < SLOW_DOUBLE_TAP
}

private data class Prompted(val outingId: Long, val prompt: LiveOutingPrompt)
