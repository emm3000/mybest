package com.emm.mybest.domain.outing

interface OutingTransaction {
    suspend fun <T> run(block: suspend () -> T): T
}
