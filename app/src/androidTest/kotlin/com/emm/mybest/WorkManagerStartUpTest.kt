package com.emm.mybest

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.database.sqlite.SQLiteFullException
import androidx.startup.InitializationProvider
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.WorkManager
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Test

class WorkManagerStartUpTest {

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext

    @Test
    fun a_start_up_check_that_finds_the_disk_full_does_not_throw() {
        val diskFull = IllegalStateException("WorkManager cannot access its data", SQLiteFullException("disk is full"))

        val failureHandler = WorkManager.getInstance(context).configuration.initializationExceptionHandler

        assertNotNull("WorkManager ends the process when its start-up check fails", failureHandler)
        failureHandler?.accept(diskFull)
    }

    @Test
    fun work_manager_does_not_start_before_the_app() {
        val provider = ComponentName(context, InitializationProvider::class.java)
        val metadata = context.packageManager.getProviderInfo(provider, PackageManager.GET_META_DATA).metaData

        assertFalse(metadata.containsKey("androidx.work.WorkManagerInitializer"))
    }
}
