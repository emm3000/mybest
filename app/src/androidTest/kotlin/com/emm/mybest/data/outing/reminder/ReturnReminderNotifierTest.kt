package com.emm.mybest.data.outing.reminder

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.graphics.Color
import android.service.notification.StatusBarNotification
import androidx.test.platform.app.InstrumentationRegistry
import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.core.money.Money
import com.emm.mybest.core.navigation.ACTION_PRE_OUTING
import com.emm.mybest.data.openAppIntent
import com.emm.mybest.data.outing.notification.LiveOutingNotifierImpl
import com.emm.mybest.data.reminder.awaitActiveNotifications
import com.emm.mybest.domain.models.Limits
import com.emm.mybest.domain.outing.LiveOuting
import com.emm.mybest.domain.outing.OutingExpense
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import kotlin.time.Clock
import kotlin.time.Instant

private const val RETURN_REMINDER_NOTIFICATION_ID = 1006
private const val GROUP_SUMMARY_NOTIFICATION_ID = 1007
private const val LIVE_OUTING_NOTIFICATION_ID = 1005
private const val SYSTEM_REGROUP_DELAY_MS = 4_000L
private const val SHOW_TIMEOUT_MS = 5_000L
private const val SHOW_INTERVAL_MS = 50L
private val LIMA_CLOCK = AppDayClock(Clock.System) { TimeZone.of("America/Lima") }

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

    private fun isGroupSummary(posted: StatusBarNotification): Boolean = posted.id == GROUP_SUMMARY_NOTIFICATION_ID

    private fun isLiveOuting(posted: StatusBarNotification): Boolean = posted.id == LIVE_OUTING_NOTIFICATION_ID

    private suspend fun shownAfterSpending(cents: Long, returnTime: LocalTime = LocalTime(2, 0)): Notification =
        postUntilShown(::isReminder) { notifier.show(outingAfterSpending(cents, returnTime)) }.notification

    private fun outingAfterSpending(cents: Long, returnTime: LocalTime = LocalTime(2, 0)): LiveOuting {
        val spent = OutingExpense(Money(cents), isDrink = false, loggedAt = Instant.parse("2026-11-07T02:00:00Z"))
        val limits = Limits(Money(100_00), drinks = 3, returnTime)
        return LiveOuting(id = 1, LIMA_CLOCK.today(), limits, listOf(spent))
    }

    private suspend fun postUntilShown(
        isExpected: (StatusBarNotification) -> Boolean,
        post: () -> Unit,
    ): StatusBarNotification = withTimeout(SHOW_TIMEOUT_MS) {
        var shown: StatusBarNotification? = null
        while (shown == null) {
            post()
            delay(SHOW_INTERVAL_MS)
            shown = system.activeNotifications.firstOrNull(isExpected)
        }
        shown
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
    fun it_stays_out_of_the_group_the_system_makes_with_the_live_notification() = runBlocking {
        val outing = outingAfterSpending(25_00)
        val liveNotifier = LiveOutingNotifierImpl(context, LIMA_CLOCK) { Color.GREEN }
        postUntilShown(::isLiveOuting) { liveNotifier.show(outing, hasDrinkFailed = false) }

        postUntilShown(::isReminder) { notifier.show(outing) }
        delay(SYSTEM_REGROUP_DELAY_MS)

        val reminder = system.activeNotifications.first(::isReminder)
        assertEquals("0|${context.packageName}|g:return_reminder", reminder.groupKey)
    }

    @Test
    fun the_summary_of_its_group_alerts_nothing_and_a_tap_on_it_opens_the_live_outing_too() = runBlocking {
        val reminder = shownAfterSpending(25_00)

        val summary = system.awaitActiveNotifications { it.any(::isGroupSummary) }.first(::isGroupSummary).notification

        assertEquals(reminder.contentIntent, summary.contentIntent)
        assertEquals(Notification.GROUP_ALERT_CHILDREN, summary.groupAlertBehavior)
        assertEquals(Notification.FLAG_AUTO_CANCEL, summary.flags and Notification.FLAG_AUTO_CANCEL)
    }

    @Test
    fun nothing_of_it_stays_once_removed() = runBlocking {
        shownAfterSpending(25_00)
        system.awaitActiveNotifications { it.any(::isGroupSummary) }

        notifier.remove()

        assertEquals(emptyList<Int>(), system.awaitActiveNotifications { it.isEmpty() }.map { it.id })
    }
}
