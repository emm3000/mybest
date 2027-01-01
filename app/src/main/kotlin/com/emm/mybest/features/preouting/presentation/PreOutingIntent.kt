package com.emm.mybest.features.preouting.presentation

import com.emm.mybest.core.money.Money

sealed interface PreOutingIntent {
    data class OnMoneyChange(val money: Money) : PreOutingIntent
    data class OnDrinksStep(val step: Int) : PreOutingIntent
    data class OnReturnTimeStep(val step: Int) : PreOutingIntent
    data object OnGoalPromptClick : PreOutingIntent
    data object OnPutOnWristbandClick : PreOutingIntent
    data object OnStayInClick : PreOutingIntent

    sealed interface LiveOutingIntent : PreOutingIntent
    data object OnDrinkClick : LiveOutingIntent
    data class OnDrinkPriceClick(val price: Money) : LiveOutingIntent
    data object OnDrinkPriceDismiss : LiveOutingIntent
    data object OnUndoClick : LiveOutingIntent
}
