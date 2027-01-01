package com.emm.mybest.features.preouting.presentation.live

import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.outing.OutingExpense

sealed interface LiveOutingPrompt {
    val askedAmount: AskedAmount?

    data object Cut : LiveOutingPrompt {
        override val askedAmount: AskedAmount? = null
    }

    data class OtherAmount(override val askedAmount: AskedAmount, val input: String) : LiveOutingPrompt {
        val amount: Money?
            get() = Money.parseOrNull(input)?.takeIf { it > Money.ZERO && it <= OutingExpense.MAX_AMOUNT }
    }
}
