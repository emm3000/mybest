package com.emm.mybest.testing

import androidx.work.Operation
import io.mockk.every
import io.mockk.mockk
import java.util.concurrent.ExecutionException

fun succeededOperation(): Operation = mockk {
    every { result.isDone } returns true
    every { result.get() } returns Operation.SUCCESS
}

fun failedOperation(cause: Throwable): Operation = mockk {
    every { result.isDone } returns true
    every { result.get() } throws ExecutionException(cause)
}
