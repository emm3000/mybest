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
    private val openPanel = MutableStateFlow<OpenPanel?>(null)
    private val changesInTapOrder = Mutex()

    fun observeOn(appDay: LocalDate): Flow<LiveOutingState> =
        observeLiveOuting().filterNotNull().flatMapLatest { outing -> observeState(appDay, outing) }

    private fun observeState(appDay: LocalDate, outing: LiveOuting): Flow<LiveOutingState> = combine(
        observeMinutesToReturn(appDay, outing.limits.returnTime),
        openPanel,
    ) { minutes, panel -> outing.toState(appDay, minutes, panel?.takeIf { it.outingId == outing.id }?.askedAmount) }

    suspend fun applyIntent(intent: PreOutingIntent.LiveOutingIntent): PreOutingEffect? = when (intent) {
        PreOutingIntent.OnDrinkClick -> changeWithPanelClosed { logDrinkAtLastPrice() }
        PreOutingIntent.OnDrinkLongClick -> changeWithPanelClosed { ask(AskedAmount.DRINK_PRICE) }
        PreOutingIntent.OnOtherExpenseClick -> changeWithPanelClosed { ask(AskedAmount.OTHER_EXPENSE) }
        PreOutingIntent.OnUndoClick -> changeWithPanelClosed {
            undoLastExpense()
            null
        }
        is PreOutingIntent.OnAmountClick -> logAskedAmount(intent.amount)
        PreOutingIntent.OnAmountDismiss -> {
            openPanel.value = null
            null
        }
    }

    private suspend fun changeWithPanelClosed(block: suspend () -> PreOutingEffect?): PreOutingEffect? =
        change { if (isPanelOpen()) null else block() }

    private suspend fun isPanelOpen(): Boolean {
        val panel = openPanel.value ?: return false
        return panel.outingId == observeLiveOuting().first()?.id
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
        openPanel.value = OpenPanel(outing.id, amount)
        return null
    }

    private suspend fun logAskedAmount(amount: Money): PreOutingEffect? {
        val askedAmount = openPanel.value?.askedAmount ?: return null
        openPanel.value = null
        return change { log(amount, isDrink = askedAmount == AskedAmount.DRINK_PRICE) }
    }

    private suspend fun log(amount: Money, isDrink: Boolean): PreOutingEffect? = when (logExpense(amount, isDrink)) {
        LogOutingExpenseResult.Logged -> null
        LogOutingExpenseResult.NonPositiveAmount,
        LogOutingExpenseResult.NoLiveOuting,
        -> PreOutingEffect.ActionFailed
    }
}

private data class OpenPanel(val outingId: Long, val askedAmount: AskedAmount)
