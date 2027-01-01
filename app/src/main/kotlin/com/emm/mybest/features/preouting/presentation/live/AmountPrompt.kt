package com.emm.mybest.features.preouting.presentation.live

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

private val SLOW_DOUBLE_TAP = 600.milliseconds

class AmountPrompt(private val timeSource: TimeSource = TimeSource.Monotonic) {

    private val prompted = MutableStateFlow<Prompted?>(null)
    private var closedAt: TimeMark? = null

    fun observeFor(outingId: Long): Flow<AskedAmount?> =
        prompted.map { it?.takeIf { prompt -> prompt.outingId == outingId }?.askedAmount }

    fun open(outingId: Long, askedAmount: AskedAmount) {
        prompted.value = Prompted(outingId, askedAmount)
    }

    fun close(): AskedAmount? {
        val closed = prompted.value ?: return null
        prompted.value = null
        closedAt = timeSource.markNow()
        return closed.askedAmount
    }

    fun isOpenFor(outingId: Long): Boolean = prompted.value?.outingId == outingId

    fun hasJustClosed(): Boolean {
        val elapsed = closedAt?.elapsedNow() ?: return false
        return elapsed < SLOW_DOUBLE_TAP
    }
}

private data class Prompted(val outingId: Long, val askedAmount: AskedAmount)
