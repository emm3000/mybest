package com.emm.mybest.testing

import com.google.common.util.concurrent.ListenableFuture
import io.mockk.every
import io.mockk.mockk
import java.util.concurrent.ExecutionException

fun <T> finishedFuture(value: T): ListenableFuture<T> = mockk {
    every { get() } returns value
    every { addListener(any(), any()) } answers { firstArg<Runnable>().run() }
}

fun <T> failedFuture(cause: Throwable): ListenableFuture<T> = mockk {
    every { get() } throws ExecutionException(cause)
    every { addListener(any(), any()) } answers { firstArg<Runnable>().run() }
}
