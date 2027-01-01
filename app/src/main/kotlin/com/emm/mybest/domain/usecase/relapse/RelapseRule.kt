package com.emm.mybest.domain.usecase.relapse

import com.emm.mybest.core.datetime.YearMonthValue
import com.emm.mybest.domain.models.Outing
import com.emm.mybest.domain.models.OutingKind
import com.emm.mybest.domain.models.Relapse
import com.emm.mybest.domain.models.RelapseReason

internal fun relapsesAmong(outings: List<Outing>, monthlyOutingLimit: Int?): List<Relapse> {
    val overLimitIds = idsOverMonthlyLimit(outings, monthlyOutingLimit)
    return outings.mapNotNull { outing -> relapseOf(outing, outing.id in overLimitIds) }
}

private fun idsOverMonthlyLimit(outings: List<Outing>, limit: Int?): Set<Long> {
    if (limit == null) return emptySet()
    return outings
        .groupBy { YearMonthValue.from(it.appDay) }
        .values
        .flatMap { month -> month.sortedBy { it.appDay }.drop(limit) }
        .mapTo(mutableSetOf()) { it.id }
}

private fun relapseOf(outing: Outing, isOverMonthlyLimit: Boolean): Relapse? {
    val reasons = reasonsOf(outing, isOverMonthlyLimit)
    return if (reasons.isEmpty()) null else Relapse(outing, reasons)
}

private fun reasonsOf(outing: Outing, isOverMonthlyLimit: Boolean): Set<RelapseReason> = buildSet {
    if (outing.kind == OutingKind.UNPLANNED) add(RelapseReason.UNPLANNED)
    if (outing.hasBrokenLimit) add(RelapseReason.BROKE_LIMIT)
    if (isOverMonthlyLimit) add(RelapseReason.OVER_MONTHLY_LIMIT)
}
