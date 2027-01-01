package com.emm.mybest.core.storage

import androidx.work.Configuration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor

fun workConfigurationReportingFailures(reportFailure: (String, Throwable) -> Unit): Configuration =
    Configuration.Builder()
        .setInitializationExceptionHandler { reportFailure("WorkManager failed its start-up check", it) }
        .setTaskExecutor(
            DiskFailureReportingExecutor(Dispatchers.Default.asExecutor()) {
                reportFailure("WorkManager lost a task to a disk failure", it)
            },
        )
        .build()
