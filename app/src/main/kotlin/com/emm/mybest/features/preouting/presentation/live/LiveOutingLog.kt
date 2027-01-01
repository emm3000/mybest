package com.emm.mybest.features.preouting.presentation.live

import com.emm.mybest.core.coroutines.attempt
import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.usecase.outing.LogOutingExpenseResult
import com.emm.mybest.domain.usecase.outing.LogOutingExpenseUseCase
import com.emm.mybest.domain.usecase.outing.ObserveLiveOutingUseCase
import com.emm.mybest.domain.usecase.outing.ObserveMinutesToReturnUseCase
import com.emm.mybest.domain.usecase.outing.UndoLastOutingExpenseUseCase
import com.emm.mybest.features.preouting.presentation.PreOutingEffect
import com.emm.mybest.features.preouting.presentation.PreOutingIntent
import com.emm.mybest.features.preouting.presentation.cut.CutAndRequestResult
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
    private val cutAndRequestResult: CutAndRequestResult,
    private val prompt: CurrentPrompt,
) {
    private val changesInTapOrder = Mutex()

    fun observeOn(appDay: LocalDate): Flow<LiveOutingState> =
        observeLiveOuting().filterNotNull().flatMapLatest { outing ->
            combine(
                observeMinutesToReturn(appDay, outing.limits.returnTime),
                prompt.observeFor(outing.id),
            ) { minutes, prompt -> outing.toState(appDay, minutes, prompt) }
        }

    suspend fun applyIntent(intent: PreOutingIntent.LiveOutingIntent): PreOutingEffect? = when (intent) {
        PreOutingIntent.OnDrinkClick -> changeWithPromptClosed { logDrinkAtLastPrice() }
        PreOutingIntent.OnDrinkLongClick -> changeWithPromptClosed { open(AskedAmount.DRINK_PRICE) }
        PreOutingIntent.OnOtherExpenseClick -> changeWithPromptClosed { open(AskedAmount.OTHER_EXPENSE) }
        PreOutingIntent.OnUndoClick -> changeWithPromptClosed {
            undoLastExpense()
            null
        }
        is PreOutingIntent.AmountIntent -> applyAmountIntent(intent)
        is PreOutingIntent.CutIntent -> applyCutIntent(intent)
    }

    suspend fun openRequested(requested: LiveOutingPrompt): PreOutingEffect? = change {
        open(requested)
        null
    }

    private suspend fun applyAmountIntent(intent: PreOutingIntent.AmountIntent): PreOutingEffect? = when (intent) {
        is PreOutingIntent.OnAmountClick -> logAskedAmount(intent.amount)
        PreOutingIntent.OnAmountDismiss -> {
            prompt.close()
            null
        }
        PreOutingIntent.OnAmountCloseClick -> {
            prompt.closeUnlessSecondTap()
            null
        }
        PreOutingIntent.OnOtherAmountClick -> {
            prompt.openOtherAmount()
            null
        }
        PreOutingIntent.OnOtherAmountKeyboardDone -> {
            prompt.markKeyboardDone()
            null
        }
        is PreOutingIntent.OnOtherAmountChange -> {
            prompt.typeOtherAmount(intent.input)
            null
        }
    }

    private suspend fun applyCutIntent(intent: PreOutingIntent.CutIntent): PreOutingEffect? = when (intent) {
        PreOutingIntent.OnArrivedClick -> changeWithPromptClosed { open(LiveOutingPrompt.Cut) }
        PreOutingIntent.OnCutDismiss -> {
            prompt.close()
            null
        }
        PreOutingIntent.OnNotYetClick -> {
            prompt.closeUnlessSecondTap()
            null
        }
        PreOutingIntent.OnWristbandCut -> change {
            attempt { cutAndRequestResult() }.onFailure { prompt.close() }.getOrThrow()
            null
        }
    }

    private suspend fun changeWithPromptClosed(block: suspend () -> PreOutingEffect?): PreOutingEffect? {
        if (prompt.hasJustClosed) return null
        return change {
            val outing = observeLiveOuting().first()
            if (outing != null && prompt.isOpenFor(outing.id)) null else block()
        }
    }

    private suspend fun change(block: suspend () -> PreOutingEffect?): PreOutingEffect? = changesInTapOrder.withLock {
        attempt { block() }.getOrElse { PreOutingEffect.ActionFailed }
    }

    private suspend fun logDrinkAtLastPrice(): PreOutingEffect? {
        val price = observeLiveOuting().first()?.drinkPrice ?: return open(AskedAmount.DRINK_PRICE)
        return logExpense(price, isDrink = true).toEffect()
    }

    private suspend fun open(opened: LiveOutingPrompt): PreOutingEffect? {
        val outing = observeLiveOuting().first() ?: return PreOutingEffect.ActionFailed
        prompt.open(outing.id, opened)
        return null
    }

    private suspend fun logAskedAmount(amount: Money): PreOutingEffect? {
        val askedAmount = prompt.askedAmount ?: return null
        if (prompt.isIgnoringTaps) return null
        val hasTypedAmount = prompt.hasTypedAmount
        prompt.close()
        return change {
            attempt { logExpense(amount, isDrink = askedAmount == AskedAmount.DRINK_PRICE) }
                .onFailure { if (hasTypedAmount) prompt.reopenLastClosed() }
                .getOrThrow()
                .toEffect()
        }
    }
}

private fun LogOutingExpenseResult.toEffect(): PreOutingEffect? = when (this) {
    LogOutingExpenseResult.Logged -> null
    LogOutingExpenseResult.NonPositiveAmount,
    LogOutingExpenseResult.AmountAboveMaximum,
    LogOutingExpenseResult.NoLiveOuting,
    -> PreOutingEffect.ActionFailed
}
