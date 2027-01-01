package com.emm.mybest.features.home.presentation

import com.emm.mybest.core.money.formatPen
import com.emm.mybest.domain.models.InstallmentShare
import com.emm.mybest.domain.models.PhotoType
import com.emm.mybest.domain.models.ProgressPhoto
import com.emm.mybest.domain.models.WeightEntry
import kotlinx.datetime.LocalDate

internal fun computeLastWeight(weights: List<WeightEntry>): Float? =
    weights.lastOrNull()?.weight

internal fun computePreviousWeight(weights: List<WeightEntry>): Float? =
    if (weights.size >= 2) weights[weights.size - 2].weight else null

internal fun computeLastPhotoType(photos: List<ProgressPhoto>): PhotoType? =
    latestPhoto(photos)?.type

internal fun computeLastPhotoDaysAgo(photos: List<ProgressPhoto>, today: LocalDate): Int? {
    val lastDate = latestPhoto(photos)?.date ?: return null
    return (today.toEpochDays() - lastDate.toEpochDays()).coerceAtLeast(0).toInt()
}

internal fun computeShortcuts(hasPendingCheckIn: Boolean): List<HomeShortcut> =
    HomeShortcut.entries.filter { hasPendingCheckIn || it != HomeShortcut.CHECK_IN }

internal fun computeNextInstallment(share: InstallmentShare?): HomeInstallment? = share?.let {
    HomeInstallment(it.paymentDate.formatShortMonthDay(), it.debtName, it.installment.formatPen())
}

private fun latestPhoto(photos: List<ProgressPhoto>): ProgressPhoto? =
    photos.maxWithOrNull(compareBy({ it.date }, { it.createdAt }))
