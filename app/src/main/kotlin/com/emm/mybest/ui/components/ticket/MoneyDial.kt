package com.emm.mybest.ui.components.ticket

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.setValue
import com.emm.mybest.core.money.Money
import kotlin.math.roundToInt

internal class MoneyDial(initialMoney: Money) {

    var position by mutableFloatStateOf(nearestNotch(initialMoney))
        private set

    val money: Money get() = STEP * position.roundToInt()

    fun turnBy(notches: Float): Float {
        val start = position
        position = (start + notches).coerceIn(FIRST_NOTCH, LAST_NOTCH)
        return position - start
    }

    fun turnTo(target: Money) {
        position = nearestNotch(target)
    }

    private fun nearestNotch(money: Money): Float =
        (money.cents.toFloat() / STEP.cents).roundToInt().toFloat().coerceIn(FIRST_NOTCH, LAST_NOTCH)

    companion object {
        const val FIRST_NOTCH = 1f
        const val LAST_NOTCH = 200f
        val STEP = Money(10 * Money.CENTS_PER_SOL)
        val LOWEST = STEP * FIRST_NOTCH.toInt()
        val HIGHEST = STEP * LAST_NOTCH.toInt()

        val Saver = Saver<MoneyDial, Long>(
            save = { it.money.cents },
            restore = { MoneyDial(Money(it)) },
        )
    }
}
