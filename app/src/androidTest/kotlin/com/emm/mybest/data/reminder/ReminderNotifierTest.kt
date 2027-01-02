package com.emm.mybest.data.reminder

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.graphics.Color
import android.service.notification.StatusBarNotification
import androidx.test.platform.app.InstrumentationRegistry
import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.core.money.Money
import com.emm.mybest.core.navigation.ACTION_DEBTS
import com.emm.mybest.data.openAppIntent
import com.emm.mybest.data.outing.notification.LiveOutingNotifierImpl
import com.emm.mybest.domain.models.Debt
import com.emm.mybest.domain.models.InstallmentReminder
import com.emm.mybest.domain.models.Limits
import com.emm.mybest.domain.outing.LiveOuting
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import kotlin.time.Clock

private const val LIVE_OUTING_NOTIFICATION_ID = 1005
private const val CARD_NOTIFICATION_ID = 2001
private const val LOAN_NOTIFICATION_ID = 2002
private const val SYSTEM_REGROUP_DELAY_MS = 4_000L
private val LIMA_CLOCK = AppDayClock(Clock.System) { TimeZone.of("America/Lima") }
private val CARD = Debt(id = 1, name = "Tarjeta", balance = Money(90_000), installment = Money(15_000), paymentDay = 15)
private val LOAN = CARD.copy(id = 2, name = "Préstamo")

class ReminderNotifierTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context: Context = instrumentation.targetContext
    private val system = context.getSystemService(NotificationManager::class.java)
    private val shade = NotificationShade(instrumentation.uiAutomation)
    private val notifier = ReminderNotifier(context)

    @Before
    fun setUp() {
        instrumentation.uiAutomation.grantRuntimePermission(context.packageName, Manifest.permission.POST_NOTIFICATIONS)
        system.cancelAll()
    }

    @After
    fun tearDown() {
        system.cancelAll()
        shade.close()
    }

    private suspend fun show(debt: Debt) {
        val reminder = InstallmentReminder(debt, LocalDate(2026, 10, 15)).toReminderNotification()
        system.postUntilActive({ it.id == reminder.notificationId }) { notifier.show(reminder) }
    }

    private suspend fun showLiveOuting() {
        val limits = Limits(Money(100_00), drinks = 3, returnTime = LocalTime(2, 0))
        val outing = LiveOuting(id = 1, LIMA_CLOCK.today(), limits, expenses = emptyList())
        val liveNotifier = LiveOutingNotifierImpl(context, LIMA_CLOCK) { Color.GREEN }
        system.postUntilActive({ it.id == LIVE_OUTING_NOTIFICATION_ID }) {
            liveNotifier.show(outing, hasDrinkFailed = false)
        }
    }

    private fun groupsOfReminders(): Map<Int, String> = system.activeNotifications
        .filter { it.id in listOf(CARD_NOTIFICATION_ID, LOAN_NOTIFICATION_ID) && !it.isGroupSummary }
        .associate { it.id to it.groupKey }

    private fun isCardSummary(posted: StatusBarNotification): Boolean =
        posted.id == CARD_NOTIFICATION_ID && posted.isGroupSummary

    @Test
    fun each_reminder_keeps_a_group_of_its_own_next_to_the_live_notification() = runBlocking {
        showLiveOuting()

        show(CARD)
        show(LOAN)
        delay(SYSTEM_REGROUP_DELAY_MS)

        val expected = mapOf(
            CARD_NOTIFICATION_ID to "0|${context.packageName}|g:reminder_2001",
            LOAN_NOTIFICATION_ID to "0|${context.packageName}|g:reminder_2002",
        )
        assertEquals(expected, groupsOfReminders())
    }

    @Test
    fun the_summary_of_its_group_alerts_nothing_and_a_tap_on_it_opens_the_same_screen() = runBlocking {
        show(CARD)

        val summary = system.awaitActiveNotifications { it.any(::isCardSummary) }.first(::isCardSummary).notification

        assertEquals(Notification.GROUP_ALERT_CHILDREN, summary.groupAlertBehavior)
        assertEquals(context.openAppIntent(ACTION_DEBTS, CARD_NOTIFICATION_ID), summary.contentIntent)
        assertEquals(Notification.FLAG_AUTO_CANCEL, summary.flags and Notification.FLAG_AUTO_CANCEL)
    }

    @Test
    fun a_swipe_removes_its_summary_and_leaves_the_other_reminder() = runBlocking {
        show(CARD)
        show(LOAN)
        system.awaitActiveNotifications { active -> active.count { it.isGroupSummary } == 2 }

        shade.swipeAway("Tarjeta")

        val active = system.awaitActiveNotifications { active -> active.none { it.id == CARD_NOTIFICATION_ID } }
        assertEquals(listOf(LOAN_NOTIFICATION_ID, LOAN_NOTIFICATION_ID), active.map { it.id })
    }
}
