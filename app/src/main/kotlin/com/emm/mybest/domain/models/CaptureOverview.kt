package com.emm.mybest.domain.models

data class CaptureOverview(
    val apps: List<CaptureAppOption>,
    val entries: List<CapturedNotificationEntry>,
    val summary: CaptureSummary,
)
