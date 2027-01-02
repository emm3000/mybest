package com.emm.mybest.data.reminder

import android.content.Context
import androidx.work.WorkManager
import com.emm.mybest.domain.models.Setup
import com.emm.mybest.domain.repository.SetupRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.TimeZone
import kotlin.time.Clock

fun noReminderWorkScheduler(context: Context): ReminderWorkScheduler =
    ReminderWorkScheduler(WorkManager.getInstance(context), NoSetup, Clock.System) { TimeZone.UTC }

private object NoSetup : SetupRepository {

    override fun observe(): Flow<Setup> = flowOf(Setup())

    override suspend fun save(setup: Setup) = Unit
}
