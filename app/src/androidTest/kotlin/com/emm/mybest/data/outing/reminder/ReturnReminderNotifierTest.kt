package com.emm.mybest.data.outing.reminder

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.graphics.Color
import android.service.notification.StatusBarNotification
import androidx.test.platform.app.InstrumentationRegistry
import com.emm.mybest.core.money.Money
import com.emm.mybest.core.navigation.ACTION_PRE_OUTING
import com.emm.mybest.data.openAppIntent
import com.emm.mybest.data.reminder.awaitActiveNotifications
import com.emm.mybest.domain.models.Limits
import com.emm.mybest.domain.outing.LiveOuting
import com.emm.mybest.domain.outing.OutingExpense
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.time.Instant

private const val RETURN_REMINDER_NOTIFICATION_ID = 1006
private const val SHOW_TIMEOUT_MS = 5_000L
private const val SHOW_INTERVAL_MS = 50L

class ReturnReminderNotifierTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context: Context = instrumentation.targetContext
    private val system = context.getSystemService(NotificationManager::class.java)
    private val notifier = ReturnReminderNotifierImpl(context) { Color.GREEN }

    @Before
    fun setUp() {
        instrumentation.uiAutomation.grantRuntimePermission(context.packageName, Manifest.permission.POST_NOTIFICATIONS)
        system.cancelAll()
    }

    @After
    fun tearDown() = system.cancelAll()

    private fun isReminder(posted: StatusBarNotification): Boolean = posted.id == RETURN_REMINDER_NOTIFICATION_ID

    private suspend fun shownAfterSpending(cents: Long, returnTime: LocalTime = LocalTime(2, 0)): Notification {
        val spent = OutingExpense(Money(cents), isDrink = false, loggedAt = Instant.parse("2026-11-07T02:00:00Z"))
        val limits = Limits(Money(100_00), drinks = 3, returnTime)
        val outing = LiveOuting(id = 1, LocalDate(2026, 11, 6), limits, listOf(spent))
        return showAgainUntilPosted(outing).notification
    }

    private suspend fun showAgainUntilPosted(outing: LiveOuting): StatusBarNotification =
        withTimeout(SHOW_TIMEOUT_MS) {
            var reminder: StatusBarNotification? = null
            while (reminder == null) {
                notifier.show(outing)
                delay(SHOW_INTERVAL_MS)
                reminder = system.activeNotifications.firstOrNull(::isReminder)
            }
            reminder
        }

    private fun Notification.words(): List<String> =
        listOf(Notification.EXTRA_TITLE, Notification.EXTRA_TEXT).map { extras.getCharSequence(it).toString() }

    @Test
    fun it_says_the_return_time_and_the_money_left() = runBlocking {
        assertEquals(
            listOf("Vuelves a las 2:00", "Pide tu taxi con tiempo. Te quedan S/ 75."),
            shownAfterSpending(25_00).words(),
        )
    }

    @Test
    fun a_return_at_one_reads_in_the_singular() = runBlocking {
        assertEquals("Vuelves a la 1:30", shownAfterSpending(25_00, LocalTime(1, 30)).words().first())
    }

    @Test
    fun with_nothing_left_it_only_says_to_ask_for_a_taxi() = runBlocking {
        assertEquals(listOf("Vuelves a las 2:00", "Pide tu taxi con tiempo."), shownAfterSpending(100_00).words())
    }

    @Test
    fun a_tap_opens_the_live_outing() = runBlocking {
        val opensLiveOuting = context.openAppIntent(ACTION_PRE_OUTING, RETURN_REMINDER_NOTIFICATION_ID)

        assertEquals(opensLiveOuting, shownAfterSpending(25_00).contentIntent)
    }

    @Test
    fun it_is_removed() = runBlocking {
        shownAfterSpending(25_00)

        notifier.remove()

        assertTrue(system.awaitActiveNotifications { it.none(::isReminder) }.none(::isReminder))
    }
}
