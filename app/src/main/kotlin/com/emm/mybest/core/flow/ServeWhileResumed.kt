package com.emm.mybest.core.flow

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle

@Composable
fun <T : Any> ServeWhileResumed(pendingRequest: PendingRequest<T>, serve: (T) -> Unit) {
    val currentServe by rememberUpdatedState(serve)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(pendingRequest, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            pendingRequest.serveEach { currentServe(it) }
        }
    }
}
