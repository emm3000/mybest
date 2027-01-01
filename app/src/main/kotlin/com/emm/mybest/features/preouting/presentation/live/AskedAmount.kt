package com.emm.mybest.features.preouting.presentation.live

enum class AskedAmount : LiveOutingPrompt {
    DRINK_PRICE,
    OTHER_EXPENSE,
    ;

    override val askedAmount: AskedAmount get() = this
}
