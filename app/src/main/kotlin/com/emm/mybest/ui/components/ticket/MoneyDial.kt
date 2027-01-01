package com.emm.mybest.ui.components.ticket

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.setValue
import com.emm.mybest.core.money.Money
import com.emm.mybest.core.money.MoneyLimitScale
import kotlin.math.roundToInt

internal class MoneyDial(initialMoney: Money) {

    var position by mutableFloatStateOf(nearestNotch(initialMoney))
        private set

    val money: Money get() = MoneyLimitScale.STEP * position.roundToInt()

    fun turnBy(notches: Float): Float {
        val start = position
        position = (start + notches).coerceIn(FIRST_NOTCH, LAST_NOTCH)
        return position - start
    }

    fun turnTo(target: Money) {
        position = nearestNotch(target)
    }

    private fun nearestNotch(money: Money): Float =
        MoneyLimitScale.nearestTo(money).cents.toFloat() / MoneyLimitScale.STEP.cents

    companion object {
        const val FIRST_NOTCH = 1f
        val LAST_NOTCH = MoneyLimitScale.HIGHEST.cents.toFloat() / MoneyLimitScale.STEP.cents

        val Saver = Saver<MoneyDial, Long>(
            save = { it.money.cents },
            restore = { MoneyDial(Money(it)) },
        )
    }
}
