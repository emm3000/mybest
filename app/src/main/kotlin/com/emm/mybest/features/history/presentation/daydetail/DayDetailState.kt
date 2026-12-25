package com.emm.mybest.features.history.presentation.daydetail

import androidx.annotation.StringRes
import com.emm.mybest.R
import com.emm.mybest.core.money.formatPen
import com.emm.mybest.domain.models.DailyCheckType
import com.emm.mybest.domain.models.LimitResult
import com.emm.mybest.domain.models.Outing
import com.emm.mybest.domain.models.PhotoType
import com.emm.mybest.domain.models.RelapseReason
import com.emm.mybest.domain.models.WonNight
import com.emm.mybest.domain.usecase.history.DaySummary
import com.emm.mybest.features.history.presentation.toLabel
import com.emm.mybest.ui.components.toOutcome
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.datetime.LocalDate

data class DayDetailState(
    val date: LocalDate,
    val outing: OutingDetailState? = null,
    val wonNight: WonNightDetailState? = null,
    val checks: ImmutableList<CheckDetailState> = persistentListOf(),
    val weight: WeightRowState? = null,
    val photos: ImmutableList<PhotoRowState> = persistentListOf(),
    val isEmpty: Boolean = true,
)

internal fun toDayDetailState(date: LocalDate, summary: DaySummary?, today: LocalDate): DayDetailState {
    if (summary == null || !summary.hasActivity) return DayDetailState(date = date)
    val canDelete = date == today
    return DayDetailState(
        date = date,
        outing = summary.outing?.toDetail(summary.relapseReasons),
        wonNight = summary.wonNight?.toDetail(),
        checks = summary.toCheckDetails(),
        weight = summary.weight?.let { WeightRowState(it.toLabel(), canDelete) },
        photos = summary.photos.map { PhotoRowState(it, canDelete, it.type.toDescriptionRes()) }.toImmutableList(),
        isEmpty = false,
    )
}

private fun Outing.toDetail(reasons: Set<RelapseReason>): OutingDetailState = OutingDetailState(
    kind = kind,
    isPendingCheckIn = isPendingCheckIn,
    spentLabel = checkIn?.totalSpent?.formatPen(),
    mood = checkIn?.mood,
    outcomes = limitResults().map(LimitResult::toOutcome).toImmutableList(),
    relapseReasons = reasons.sortedBy(RelapseReason::ordinal).toImmutableList(),
)

private fun WonNight.toDetail(): WonNightDetailState =
    estimatedCost?.let { WonNightDetailState.Estimated(it.formatPen()) } ?: WonNightDetailState.Unestimated

private fun DaySummary.toCheckDetails() = DailyCheckType.entries
    .map { type -> CheckDetailState(type, answerFor(type)) }
    .toImmutableList()

private fun DaySummary.answerFor(type: DailyCheckType): CheckAnswer {
    val check = checks.firstOrNull { it.type == type } ?: return CheckAnswer.UNRECORDED
    return if (check.isDone) CheckAnswer.YES else CheckAnswer.NO
}

@StringRes
private fun PhotoType.toDescriptionRes(): Int = when (this) {
    PhotoType.TRUNK -> R.string.history_photo_trunk_description
    PhotoType.FACE -> R.string.history_photo_face_description
}
