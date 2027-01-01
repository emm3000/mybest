package com.emm.mybest.testing

import com.emm.mybest.domain.outing.OutingTransaction
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class FakeOutingTransaction : OutingTransaction {

    private val oneAtATime = Mutex()

    override suspend fun <T> run(block: suspend () -> T): T = oneAtATime.withLock { block() }
}
