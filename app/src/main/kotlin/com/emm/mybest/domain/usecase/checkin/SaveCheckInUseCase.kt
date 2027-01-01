package com.emm.mybest.domain.usecase.checkin

import com.emm.mybest.domain.models.CHECK_IN_MOOD_RANGE
import com.emm.mybest.domain.models.CheckIn
import com.emm.mybest.domain.models.Outing
import com.emm.mybest.domain.models.OutingKind
import com.emm.mybest.domain.repository.OutingRepository

class SaveCheckInUseCase(
    private val outingRepository: OutingRepository,
) {

    suspend operator fun invoke(outing: Outing, draft: CheckInDraft): SaveCheckInResult {
        rejection(outing.kind, draft)?.let { return it }
        val checkIn = draft.toCheckIn(outing.kind) ?: return SaveCheckInResult.MissingSpend
        store(outing.id, checkIn)
        return SaveCheckInResult.Saved(outing.copy(checkIn = checkIn))
    }

    private suspend fun store(outingId: Long, checkIn: CheckIn) {
        if (!checkIn.hasDrinks) return outingRepository.saveCheckIn(outingId, checkIn)
        outingRepository.saveCheckInRecordingDrinking(outingId, checkIn)
    }

    private fun rejection(kind: OutingKind, draft: CheckInDraft): SaveCheckInResult? =
        commonRejection(draft) ?: plannedRejection(kind, draft)

    private fun commonRejection(draft: CheckInDraft): SaveCheckInResult? = when {
        draft.mood != null && draft.mood !in CHECK_IN_MOOD_RANGE -> SaveCheckInResult.InvalidMood
        draft.totalSpent == null -> SaveCheckInResult.MissingSpend
        draft.totalSpent.isNegative -> SaveCheckInResult.NegativeSpend
        else -> null
    }

    private fun plannedRejection(kind: OutingKind, draft: CheckInDraft): SaveCheckInResult? = when {
        kind != OutingKind.PLANNED -> null
        draft.drinks == null -> SaveCheckInResult.MissingDrinks
        draft.returnTime == null -> SaveCheckInResult.MissingReturnTime
        else -> null
    }

    private fun CheckInDraft.toCheckIn(kind: OutingKind): CheckIn? {
        val spent = totalSpent ?: return null
        val isPlanned = kind == OutingKind.PLANNED
        return CheckIn(spent, drinks.takeIf { isPlanned }, returnTime.takeIf { isPlanned }, mood)
    }
}
