package com.emm.mybest.domain.usecase.outing

import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.models.Outing
import com.emm.mybest.domain.models.ReturnTime
import com.emm.mybest.domain.outing.CostliestHour
import com.emm.mybest.domain.outing.OutingExpense
import com.emm.mybest.domain.outing.OutingExpenseRepository
import com.emm.mybest.domain.outing.OutingResult
import com.emm.mybest.domain.repository.OutingRepository
import com.emm.mybest.domain.usecase.relapse.ObserveReturnTimesUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

private const val HOURS_PER_DAY = 24

class ObserveOutingResultUseCase(
    private val outingRepository: OutingRepository,
    private val expenseRepository: OutingExpenseRepository,
    private val observeReturnTimes: ObserveReturnTimesUseCase,
    private val appDayClock: AppDayClock,
) {

    operator fun invoke(outingId: Long): Flow<OutingResult> = combine(
        outingRepository.observeAll(),
        expenseRepository.observeInLoggedOrder(outingId),
        observeReturnTimes(),
        appDayClock.observeToday(),
    ) { outings, expenses, returnTimes, today ->
        outings.find { it.id == outingId }?.toResult(expenses, returnTimes, today)
    }.filterNotNull()

    private fun Outing.toResult(
        expenses: List<OutingExpense>,
        returnTimes: List<ReturnTime>,
        today: LocalDate,
    ): OutingResult? {
        val checkIn = checkIn ?: return null
        return OutingResult(
            outingId = id,
            appDay = appDay,
            limits = limits,
            checkIn = checkIn,
            costliestHour = costliestHourOf(expenses),
            daysToReturn = returnTimes.find { it.relapseAppDay == appDay }?.days,
            arrivalToShare = checkIn.returnTime.takeIf { appDay == today },
        )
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
