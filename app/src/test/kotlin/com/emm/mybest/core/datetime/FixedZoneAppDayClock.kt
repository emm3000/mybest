package com.emm.mybest.core.datetime

import kotlinx.datetime.TimeZone
import kotlin.time.Clock

fun AppDayClock(clock: Clock, timeZone: TimeZone): AppDayClock = AppDayClock(clock) { timeZone }
