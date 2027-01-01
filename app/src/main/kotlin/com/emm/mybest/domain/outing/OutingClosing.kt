package com.emm.mybest.domain.outing

import com.emm.mybest.domain.models.CheckIn
import com.emm.mybest.domain.repository.OutingRepository

suspend fun OutingRepository.close(outingId: Long, checkIn: CheckIn) {
    if (!checkIn.hasDrinks) return saveCheckIn(outingId, checkIn)
    saveCheckInRecordingDrinking(outingId, checkIn)
}
