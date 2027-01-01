package com.emm.mybest.domain.usecase.outing

import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.outing.OutingExpense
import com.emm.mybest.domain.outing.OutingExpenseRepository
import com.emm.mybest.domain.outing.OutingTransaction
import com.emm.mybest.domain.outing.observeLiveOutingOn
import com.emm.mybest.domain.repository.OutingRepository
import kotlinx.coroutines.flow.first

class LogOutingExpenseUseCase(
    private val outingRepository: OutingRepository,
    private val expenseRepository: OutingExpenseRepository,
    private val transaction: OutingTransaction,
    private val appDayClock: AppDayClock,
) {

    suspend operator fun invoke(amount: Money, isDrink: Boolean): LogOutingExpenseResult {
        if (amount <= Money.ZERO) return LogOutingExpenseResult.NonPositiveAmount
        if (amount > OutingExpense.MAX_AMOUNT) return LogOutingExpenseResult.AmountAboveMaximum
        return transaction.run { logInLiveOuting(amount, isDrink) }
    }

    private suspend fun logInLiveOuting(amount: Money, isDrink: Boolean): LogOutingExpenseResult {
        val now = appDayClock.now()
        val outing = outingRepository.observeLiveOutingOn(appDayClock.appDayOf(now)).first()
            ?: return LogOutingExpenseResult.NoLiveOuting
        expenseRepository.add(outing.id, OutingExpense(amount, isDrink, loggedAt = now))
        return LogOutingExpenseResult.Logged
    }
}
