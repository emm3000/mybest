package com.emm.mybest.testing

import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.Operation
import androidx.work.PeriodicWorkRequest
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

fun operationWorkManagerAccepts(policy: ExistingPeriodicWorkPolicy, request: PeriodicWorkRequest): Operation {
    val hasOverride = request.workSpec.nextScheduleTimeOverride != Long.MAX_VALUE
    require(!hasOverride || policy == ExistingPeriodicWorkPolicy.UPDATE) {
        "Next Schedule Time Override must be used with UPDATE"
    }
    return succeededOperation()
}
