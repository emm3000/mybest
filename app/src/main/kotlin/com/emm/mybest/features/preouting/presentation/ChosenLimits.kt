package com.emm.mybest.features.preouting.presentation

import androidx.lifecycle.SavedStateHandle
import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.models.Limits
import com.emm.mybest.domain.models.Tonight
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private const val LIMITS_OF_DAY = "limits_of_day"

class ChosenLimits(private val savedState: SavedStateHandle) {

    private val saved: StateFlow<String?> = savedState.getStateFlow(LIMITS_OF_DAY, null)

    fun observeOn(tonight: Tonight): Flow<Limits> = saved.map { it.limitsOn(tonight) }

    fun on(tonight: Tonight): Limits = saved.value.limitsOn(tonight)

    fun choose(tonight: Tonight, limits: Limits) {
        val limitsOfDay = LimitsOfDay(tonight.appDay, limits.money.cents, limits.drinks, limits.returnTime)
        savedState[LIMITS_OF_DAY] = Json.encodeToString(limitsOfDay)
    }

    private fun String?.limitsOn(tonight: Tonight): Limits =
        this?.let { Json.decodeFromString<LimitsOfDay>(it) }
            ?.takeIf { it.appDay == tonight.appDay }
            ?.limits
            ?: tonight.startingLimits
}

@Serializable
private data class LimitsOfDay(
    val appDay: LocalDate,
    val moneyCents: Long,
    val drinks: Int,
    val returnTime: LocalTime,
) {
    val limits: Limits get() = Limits(Money(moneyCents), drinks, returnTime)
}
