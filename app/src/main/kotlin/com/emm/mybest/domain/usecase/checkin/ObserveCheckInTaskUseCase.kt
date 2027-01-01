package com.emm.mybest.domain.usecase.checkin

import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.domain.models.Outing
import com.emm.mybest.domain.models.isWonNightDay
import com.emm.mybest.domain.outing.OutingExpenseRepository
import com.emm.mybest.domain.outing.totalsOrNull
import com.emm.mybest.domain.repository.OutingRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

class ObserveCheckInTaskUseCase(
    private val outingRepository: OutingRepository,
    private val expenseRepository: OutingExpenseRepository,
    private val appDayClock: AppDayClock,
) {

    operator fun invoke(): Flow<CheckInTask> = appDayClock.observeToday().flatMapLatest { today ->
        val evening = today.minus(1, DateTimeUnit.DAY)
        observeOldestPendingBefore(today).flatMapLatest { outing ->
            if (outing == null) observeQuestionAbout(evening) else observePending(outing, evening)
        }
    }

    private fun observeOldestPendingBefore(today: LocalDate): Flow<Outing?> = outingRepository.observePending()
        .map { pending -> pending.firstOrNull { it.appDay < today } }
        .distinctUntilChanged()

    private fun observePending(outing: Outing, evening: LocalDate): Flow<CheckInTask> =
        expenseRepository.observeInLoggedOrder(outing.id).map { expenses ->
            CheckInTask.PendingOuting(
                outing = outing,
                logged = expenses.totalsOrNull(),
                isFromEveningBefore = outing.appDay == evening,
            )
        }

    private fun observeQuestionAbout(evening: LocalDate): Flow<CheckInTask> = combine(
        outingRepository.observeRange(evening, evening),
        outingRepository.observeNoOutingAnswers(evening, evening),
    ) { eveningOutings, noOutingAnswers ->
        val isUnrecorded = eveningOutings.isEmpty() && evening !in noOutingAnswers
        if (isUnrecorded && evening.isWonNightDay()) CheckInTask.AskUnplanned(evening) else CheckInTask.NoTask
    }
}
