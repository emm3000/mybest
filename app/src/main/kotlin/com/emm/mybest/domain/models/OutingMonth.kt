package com.emm.mybest.domain.models

data class OutingMonth(
    val count: Int,
    val limit: Int?,
) {
    val isNextOutingOverLimit: Boolean get() = limit != null && count + 1 > limit
}
