package com.emm.mybest.data.outing

import androidx.room.withTransaction
import com.emm.mybest.data.AppDatabase
import com.emm.mybest.domain.outing.OutingTransaction

class OutingTransactionImpl(private val database: AppDatabase) : OutingTransaction {

    override suspend fun <T> run(block: suspend () -> T): T = database.withTransaction(block)
}
