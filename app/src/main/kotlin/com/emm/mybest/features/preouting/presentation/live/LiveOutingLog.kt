package com.emm.mybest.features.preouting.presentation.live

import com.emm.mybest.core.coroutines.attempt
import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.outing.LiveOuting
import com.emm.mybest.domain.usecase.outing.LogOutingExpenseResult
import com.emm.mybest.domain.usecase.outing.LogOutingExpenseUseCase
import com.emm.mybest.domain.usecase.outing.ObserveLiveOutingUseCase
import com.emm.mybest.domain.usecase.outing.ObserveMinutesToReturnUseCase
import com.emm.mybest.domain.usecase.outing.UndoLastOutingExpenseUseCase
import com.emm.mybest.features.preouting.presentation.PreOutingEffect
import com.emm.mybest.features.preouting.presentation.PreOutingIntent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.LocalDate

class LiveOutingLog(
    private val observeLiveOuting: ObserveLiveOutingUseCase,
    private val observeMinutesToReturn: ObserveMinutesToReturnUseCase,
    private val logExpense: LogOutingExpenseUseCase,
    private val undoLastExpense: UndoLastOutingExpenseUseCase,
) {
    private val outingAskedForPrice = MutableStateFlow<Long?>(null)
    private val changesInTapOrder = Mutex()

    fun observeOn(appDay: LocalDate): Flow<LiveOutingState> =
        observeLiveOuting().filterNotNull().flatMapLatest { outing -> observeState(appDay, outing) }

    private fun observeState(appDay: LocalDate, outing: LiveOuting): Flow<LiveOutingState> = combine(
        observeMinutesToReturn(appDay, outing.limits.returnTime),
        outingAskedForPrice,
    ) { minutes, askedOuting -> outing.toState(appDay, minutes, isAskingPrice = askedOuting == outing.id) }

    suspend fun applyIntent(intent: PreOutingIntent.LiveOutingIntent): PreOutingEffect? = when (intent) {
        PreOutingIntent.OnDrinkClick -> change { logDrinkAtLastPrice() }
        is PreOutingIntent.OnDrinkPriceClick -> logDrinkAtChosenPrice(intent.price)
        PreOutingIntent.OnDrinkPriceDismiss -> {
            outingAskedForPrice.value = null
            null
        }
        PreOutingIntent.OnUndoClick -> change {
            undoLastExpense()
            null
        }
    }

    private suspend fun change(block: suspend () -> PreOutingEffect?): PreOutingEffect? = changesInTapOrder.withLock {
        attempt { block() }.getOrElse { PreOutingEffect.ActionFailed }
    }

    private suspend fun logDrinkAtLastPrice(): PreOutingEffect? {
        val outing = observeLiveOuting().first() ?: return PreOutingEffect.ActionFailed
        val price = outing.drinkPrice
        if (price == null) {
            outingAskedForPrice.value = outing.id
            return null
        }
        return logDrink(price)
    }

    private suspend fun logDrinkAtChosenPrice(price: Money): PreOutingEffect? {
        if (outingAskedForPrice.value == null) return null
        outingAskedForPrice.value = null
        return change { logDrink(price) }
    }

    private suspend fun logDrink(price: Money): PreOutingEffect? = when (logExpense(price, isDrink = true)) {
        LogOutingExpenseResult.Logged -> null
        LogOutingExpenseResult.NonPositiveAmount,
        LogOutingExpenseResult.NoLiveOuting,
        -> PreOutingEffect.ActionFailed
    }
}
