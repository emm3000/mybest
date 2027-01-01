package com.emm.mybest.core.money

object MoneyLimitScale {

    private const val STEPS = 200
    val STEP = Money(10 * Money.CENTS_PER_SOL)
    val LOWEST = STEP
    val HIGHEST = STEP * STEPS

    fun nearestTo(money: Money): Money {
        val reachable = money.coerceIn(LOWEST, HIGHEST)
        return STEP * divideRoundingHalfUp(reachable.cents, STEP.cents).toInt()
    }
}
