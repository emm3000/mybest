package com.emm.mybest.core.flow

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull

open class PendingRequest<T : Any> {

    private val pending = MutableStateFlow<T?>(null)

    fun make(request: T) {
        pending.value = request
    }

    fun drop() {
        pending.value = null
    }

    suspend fun serveEach(serve: (T) -> Unit) {
        pending.filterNotNull().collect { request ->
            serve(request)
            pending.compareAndSet(request, null)
        }
    }
}
