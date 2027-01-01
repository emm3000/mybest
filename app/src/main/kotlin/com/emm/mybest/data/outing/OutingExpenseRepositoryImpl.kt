package com.emm.mybest.data.outing

import com.emm.mybest.data.mappers.toDomain
import com.emm.mybest.data.mappers.toEntity
import com.emm.mybest.domain.outing.OutingExpense
import com.emm.mybest.domain.outing.OutingExpenseRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class OutingExpenseRepositoryImpl(
    private val outingExpenseDao: OutingExpenseDao,
) : OutingExpenseRepository {

    override fun observeInLoggedOrder(outingId: Long): Flow<List<OutingExpense>> =
        outingExpenseDao.observeInInsertionOrder(outingId).map { expenses -> expenses.map { it.toDomain() } }

    override suspend fun add(outingId: Long, expense: OutingExpense) {
        outingExpenseDao.insert(expense.toEntity(outingId))
    }

    override suspend fun deleteLastAdded(outingId: Long) {
        outingExpenseDao.deleteLastInserted(outingId)
    }
}
