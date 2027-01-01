package com.emm.mybest.testing

import com.emm.mybest.domain.models.DailyCheck
import com.emm.mybest.domain.repository.DailyCheckRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

class FakeDailyCheckRepository(
    initial: List<DailyCheck> = emptyList(),
    private val isRangeIgnored: Boolean = false,
) : DailyCheckRepository {

    private val checks = MutableStateFlow(initial)

    val stored: List<DailyCheck> get() = checks.value

    override fun observeRange(from: LocalDate, to: LocalDate): Flow<List<DailyCheck>> =
        checks.map { all -> if (isRangeIgnored) all else all.filter { it.appDay in from..to } }

    override suspend fun toggle(mark: DailyCheck) {
        if (mark in stored) checks.value -= mark else replaceWith(mark)
    }

    fun replaceWith(mark: DailyCheck) {
        checks.value = stored.filterNot { it.appDay == mark.appDay && it.type == mark.type } + mark
    }
}
