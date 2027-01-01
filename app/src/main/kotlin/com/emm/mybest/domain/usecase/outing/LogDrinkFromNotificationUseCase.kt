package com.emm.mybest.domain.usecase.outing

import com.emm.mybest.core.coroutines.attempt
import kotlinx.coroutines.flow.first

class LogDrinkFromNotificationUseCase(
    private val observeLiveOuting: ObserveLiveOutingUseCase,
    private val logExpense: LogOutingExpenseUseCase,
    private val updateNotification: UpdateLiveNotificationUseCase,
) {

    suspend operator fun invoke() {
        attempt { logAtLastPrice() }
            .onSuccess { updateNotification() }
            .onFailure { cause ->
                attempt { updateNotification.afterFailedDrink() }.onFailure(cause::addSuppressed)
                throw cause
            }
    }

    private suspend fun logAtLastPrice() {
        val price = observeLiveOuting().first()?.drinkPrice ?: return
        logExpense(price, isDrink = true)
    }
}
