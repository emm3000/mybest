package com.emm.mybest.domain.reminder

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicBoolean

class ReminderRecovery(private val hasSpaceToWrite: () -> Boolean) {

    private val isRequested = AtomicBoolean(false)
    private val resumes = MutableStateFlow(0)

    val isRecoveringOnResume: Flow<Boolean> = resumes.drop(1).map { takeRequest() }

    fun request() = isRequested.set(true)

    fun noticeResume() = resumes.update { it + 1 }

    private fun takeRequest(): Boolean =
        isRequested.get() && hasSpaceToWrite() && isRequested.compareAndSet(true, false)
}
