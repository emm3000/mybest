package com.emm.mybest.features.checkin.presentation.result

import com.emm.mybest.domain.models.LimitKind

data class LimitMark(val kind: LimitKind, val limitLabel: String, val recorded: RecordedValue?)
