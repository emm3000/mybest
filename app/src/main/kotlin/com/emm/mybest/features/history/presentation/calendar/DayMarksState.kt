package com.emm.mybest.features.history.presentation.calendar

import com.emm.mybest.domain.usecase.history.DaySummary
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

/**
 * What a calendar cell draws: [checkCount] daily checks done (0 to 4), then one mark per record in [marks].
 */
data class DayMarksState(
    val checkCount: Int,
    val marks: ImmutableList<MarkKind>,
) {
    companion object {
        val NONE = DayMarksState(checkCount = 0, marks = persistentListOf())
    }
}

internal fun DaySummary.toMarks(): DayMarksState = DayMarksState(
    checkCount = doneCheckCount,
    marks = listOfNotNull(
        outingMark(),
        MarkKind.WON_NIGHT.takeIf { hasWonNight },
        MarkKind.WEIGHT.takeIf { hasWeight },
        MarkKind.PHOTO.takeIf { hasPhoto },
    ).toImmutableList(),
)

private fun DaySummary.outingMark(): MarkKind? = when {
    isRelapse -> MarkKind.RELAPSE
    hasOuting -> MarkKind.OUTING
    else -> null
}
