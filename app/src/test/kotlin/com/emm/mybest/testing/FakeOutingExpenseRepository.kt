package com.emm.mybest.testing

import com.emm.mybest.domain.outing.OutingExpense
import com.emm.mybest.domain.outing.OutingExpenseRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeOutingExpenseRepository(
    initialExpenses: Map<Long, List<OutingExpense>> = emptyMap(),
) : OutingExpenseRepository {

    private val expenses = MutableStateFlow(initialExpenses)

    val stored: Map<Long, List<OutingExpense>> get() = expenses.value

    override fun observeInLoggedOrder(outingId: Long): Flow<List<OutingExpense>> =
        expenses.map { it[outingId].orEmpty() }

    override suspend fun add(outingId: Long, expense: OutingExpense) {
        expenses.value = expenses.value + (outingId to expenses.value[outingId].orEmpty() + expense)
    }

    override suspend fun deleteLastAdded(outingId: Long) {
        expenses.value = expenses.value.mapValues { (id, logged) -> if (id == outingId) logged.dropLast(1) else logged }
    }
}
