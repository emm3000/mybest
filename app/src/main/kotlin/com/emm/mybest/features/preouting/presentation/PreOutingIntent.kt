package com.emm.mybest.features.preouting.presentation

import com.emm.mybest.core.money.Money
import com.emm.mybest.features.preouting.presentation.live.LiveOutingPrompt

sealed interface PreOutingIntent {
    sealed interface LimitsIntent : PreOutingIntent
    data class OnMoneyChange(val money: Money) : LimitsIntent
    data class OnDrinksStep(val step: Int) : LimitsIntent
    data class OnReturnTimeStep(val step: Int) : LimitsIntent

    data object OnGoalPromptClick : PreOutingIntent
    data object OnPutOnWristbandClick : PreOutingIntent
    data object OnStayInClick : PreOutingIntent
    data object OnSeeResultClick : PreOutingIntent
    data class OnPromptRequested(val prompt: LiveOutingPrompt) : PreOutingIntent

    sealed interface LiveOutingIntent : PreOutingIntent
    data object OnDrinkClick : LiveOutingIntent
    data object OnDrinkLongClick : LiveOutingIntent
    data object OnOtherExpenseClick : LiveOutingIntent
    data object OnUndoClick : LiveOutingIntent

    sealed interface AmountIntent : LiveOutingIntent
    data class OnAmountClick(val amount: Money) : AmountIntent
    data object OnAmountDismiss : AmountIntent
    data object OnAmountCloseClick : AmountIntent
    data object OnOtherAmountClick : AmountIntent
    data class OnOtherAmountChange(val input: String) : AmountIntent
    data object OnOtherAmountKeyboardDone : AmountIntent

    sealed interface CutIntent : LiveOutingIntent
    data object OnArrivedClick : CutIntent
    data object OnCutDismiss : CutIntent
    data object OnNotYetClick : CutIntent
    data object OnWristbandCut : CutIntent
}
