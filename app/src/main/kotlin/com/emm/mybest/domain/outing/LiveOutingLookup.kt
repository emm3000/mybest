package com.emm.mybest.domain.outing

import com.emm.mybest.domain.models.Outing
import com.emm.mybest.domain.models.OutingKind
import com.emm.mybest.domain.repository.OutingRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

fun OutingRepository.observeLiveOutingOn(appDay: LocalDate): Flow<Outing?> =
    observeRange(appDay, appDay).map { outings -> outings.firstOrNull { it.isLive() } }

private fun Outing.isLive(): Boolean = kind == OutingKind.PLANNED && isPendingCheckIn
