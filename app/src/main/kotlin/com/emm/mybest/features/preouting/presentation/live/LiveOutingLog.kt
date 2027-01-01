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
    private val prompt: AmountPrompt,
) {
    private val changesInTapOrder = Mutex()

    fun observeOn(appDay: LocalDate): Flow<LiveOutingState> =
        observeLiveOuting().filterNotNull().flatMapLatest { outing -> observeState(appDay, outing) }

    private fun observeState(appDay: LocalDate, outing: LiveOuting): Flow<LiveOutingState> = combine(
        observeMinutesToReturn(appDay, outing.limits.returnTime),
        prompt.observeFor(outing.id),
    ) { minutes, askedAmount -> outing.toState(appDay, minutes, askedAmount) }

    suspend fun applyIntent(intent: PreOutingIntent.LiveOutingIntent): PreOutingEffect? = when (intent) {
        PreOutingIntent.OnDrinkClick -> changeWithPromptClosed { logDrinkAtLastPrice() }
        PreOutingIntent.OnDrinkLongClick -> changeWithPromptClosed { ask(AskedAmount.DRINK_PRICE) }
        PreOutingIntent.OnOtherExpenseClick -> changeWithPromptClosed { ask(AskedAmount.OTHER_EXPENSE) }
        PreOutingIntent.OnUndoClick -> changeWithPromptClosed {
            undoLastExpense()
            null
        }
        is PreOutingIntent.OnAmountClick -> logAskedAmount(intent.amount)
        PreOutingIntent.OnAmountDismiss -> {
            prompt.close()
            null
        }
    }

    private suspend fun changeWithPromptClosed(block: suspend () -> PreOutingEffect?): PreOutingEffect? {
        if (prompt.hasJustClosed()) return null
        return change { if (isPromptOpen()) null else block() }
    }

    private suspend fun isPromptOpen(): Boolean {
        val outing = observeLiveOuting().first() ?: return false
        return prompt.isOpenFor(outing.id)
    }

    private suspend fun change(block: suspend () -> PreOutingEffect?): PreOutingEffect? = changesInTapOrder.withLock {
        attempt { block() }.getOrElse { PreOutingEffect.ActionFailed }
    }

    private suspend fun logDrinkAtLastPrice(): PreOutingEffect? {
        val price = observeLiveOuting().first()?.drinkPrice ?: return ask(AskedAmount.DRINK_PRICE)
        return log(price, isDrink = true)
    }

    private suspend fun ask(amount: AskedAmount): PreOutingEffect? {
        val outing = observeLiveOuting().first() ?: return PreOutingEffect.ActionFailed
        prompt.open(outing.id, amount)
        return null
    }

    private suspend fun logAskedAmount(amount: Money): PreOutingEffect? {
        val askedAmount = prompt.close() ?: return null
        return change { log(amount, isDrink = askedAmount == AskedAmount.DRINK_PRICE) }
    }

    private suspend fun log(amount: Money, isDrink: Boolean): PreOutingEffect? = when (logExpense(amount, isDrink)) {
        LogOutingExpenseResult.Logged -> null
        LogOutingExpenseResult.NonPositiveAmount,
        LogOutingExpenseResult.NoLiveOuting,
        -> PreOutingEffect.ActionFailed
    }
}
