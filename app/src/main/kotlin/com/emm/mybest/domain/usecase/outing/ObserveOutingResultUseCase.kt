package com.emm.mybest.domain.usecase.outing

import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.models.Outing
import com.emm.mybest.domain.outing.CostliestHour
import com.emm.mybest.domain.outing.OutingExpense
import com.emm.mybest.domain.outing.OutingExpenseRepository
import com.emm.mybest.domain.outing.OutingResult
import com.emm.mybest.domain.usecase.relapse.ObserveReturnTimesUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.LocalTime

private const val HOURS_PER_DAY = 24

class ObserveOutingResultUseCase(
    private val expenseRepository: OutingExpenseRepository,
    private val observeReturnTimes: ObserveReturnTimesUseCase,
    private val appDayClock: AppDayClock,
) {

    operator fun invoke(outing: Outing): Flow<OutingResult> {
        val checkIn = requireNotNull(outing.checkIn) { "Outing ${outing.id} has no check-in, so it has no result" }
        return combine(
            expenseRepository.observeInLoggedOrder(outing.id),
            observeReturnTimes(),
        ) { expenses, returnTimes ->
            OutingResult(
                outingId = outing.id,
                appDay = outing.appDay,
                limits = outing.limits,
                checkIn = checkIn,
                costliestHour = costliestHourOf(expenses),
                daysToReturn = returnTimes.find { it.relapseAppDay == outing.appDay }?.days,
            )
        }
    }

    private fun costliestHourOf(expenses: List<OutingExpense>): CostliestHour? {
        val hours = expenses
            .groupBy { appDayClock.localDateTimeOf(it.loggedAt).hour }
            .map { (hour, spentInIt) -> hourWithSpend(hour, spentInIt) }
            .sortedByDescending { it.spent }
        if (hours.size < 2 || hours[0].spent == hours[1].spent) return null
        return hours.first()
    }

    private fun hourWithSpend(hour: Int, expenses: List<OutingExpense>) = CostliestHour(
        start = LocalTime(hour, 0),
        end = LocalTime((hour + 1) % HOURS_PER_DAY, 0),
        spent = expenses.fold(Money.ZERO) { sum, expense -> sum + expense.amount },
    )
}
