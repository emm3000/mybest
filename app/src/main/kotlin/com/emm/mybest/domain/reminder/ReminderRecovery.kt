package com.emm.mybest.domain.reminder

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicBoolean

class ReminderRecovery(private val hasSpaceToWrite: () -> Boolean) {

    private val isRequested = AtomicBoolean(false)
    private val returns = MutableStateFlow(0)

    val starts: Flow<Unit> = returns.drop(1).filter { takeRequest() }.map { }

    fun request() = isRequested.set(true)

    fun noticeReturn() = returns.update { it + 1 }

    private fun takeRequest(): Boolean =
        isRequested.get() && hasSpaceToWrite() && isRequested.compareAndSet(true, false)
}
