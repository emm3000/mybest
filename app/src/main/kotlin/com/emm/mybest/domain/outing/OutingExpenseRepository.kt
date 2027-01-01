package com.emm.mybest.domain.outing

import kotlinx.coroutines.flow.Flow

interface OutingExpenseRepository {
    fun observeInLoggedOrder(outingId: Long): Flow<List<OutingExpense>>

    suspend fun add(outingId: Long, expense: OutingExpense)

    suspend fun deleteLastAdded(outingId: Long)
}
