package com.emm.mybest.data.outing.notification

import android.content.Context
import android.content.Intent
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test

private val SYSTEM_EVENTS = listOf(
    Intent.ACTION_BOOT_COMPLETED,
    Intent.ACTION_MY_PACKAGE_REPLACED,
    Intent.ACTION_TIME_CHANGED,
    Intent.ACTION_TIMEZONE_CHANGED,
)

class OutingNotificationReceiverTest {

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    private fun hears(action: String): Boolean = context.packageManager
        .queryBroadcastReceivers(Intent(action).setPackage(context.packageName), 0)
        .any { it.activityInfo.name == OutingNotificationReceiver::class.java.name }

    @Test
    fun it_hears_the_system_events_that_move_or_remove_a_notification() {
        assertEquals(SYSTEM_EVENTS, SYSTEM_EVENTS.filter(::hears))
    }
}
