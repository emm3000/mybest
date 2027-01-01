package com.emm.mybest.features.home.presentation.pastoutings

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.models.DailyCheckType
import com.emm.mybest.domain.usecase.dailycheck.CheckWeek
import com.emm.mybest.domain.usecase.home.PastEvening
import com.emm.mybest.features.home.presentation.checks.ChecksTitle
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private val SATURDAY = LocalDate(2026, 12, 26)
private val WON_FRIDAY = LocalDate(2026, 12, 18)
private const val ENTRANCE_MILLIS = 3_000L

class PastOutingsContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val openedResults = mutableListOf<Long>()

    private fun show(evenings: List<PastEvening>, fontScale: Float = 1f) {
        composeRule.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, fontScale)) {
                PastOutingsContent(
                    state = stateWith(evenings),
                    onOpenResult = { openedResults += it },
                    onOpenOuting = {},
                    onOpenCheckIn = {},
                    onOpenMore = {},
                    onToggleCheck = {},
                )
            }
        }
    }

    private fun firstBand() = composeRule.onNodeWithContentDescription("Sábado 26 de diciembre, S/ 80, corte limpio.")

    private fun leftOfFirstBand(): Dp = firstBand().getUnclippedBoundsInRoot().left

    private fun scrollToItem(index: Int) {
        composeRule.onNode(hasScrollToIndexAction()).performScrollToIndex(index)
        composeRule.mainClock.advanceTimeByFrame()
    }

    private fun stateWith(evenings: List<PastEvening>) = PastOutingsState(
        today = DayOfWeek.THURSDAY,
        outingNumber = 99,
        mainAction = MainAction.GO_OUT,
        month = MonthState("Diciembre", "S/ 80", outingCount = 1, cleanCount = 1),
        goal = null,
        evenings = evenings,
        highestSpent = Money(80_00),
        waitingCheckIn = null,
        checksTitle = ChecksTitle.Today(DayOfWeek.THURSDAY),
        checkWeeks = listOf(DailyCheckType.GYM, DailyCheckType.DIET, DailyCheckType.ALCOHOL)
            .map { CheckWeek(it, keptDays = emptySet(), canBeAnswered = true) },
    )

    private fun outing(id: Long, appDay: LocalDate) =
        PastEvening.ClosedOuting(appDay, id, spent = Money(80_00), isRelapse = false)

    @Test
    fun a_band_opens_its_result_and_a_won_night_is_not_a_button() {
        show(listOf(outing(7, SATURDAY), PastEvening.StayedIn(WON_FRIDAY)))

        firstBand().assertHasClickAction().performClick()
        composeRule.onNodeWithContentDescription("Viernes 18 de diciembre, en casa.").assertHasNoClickAction()

        assertEquals(listOf(7L), openedResults)
    }

    @Test
    fun a_touch_between_the_checks_does_not_open_the_band_behind_them() {
        show(List(30) { outing(it + 1L, SATURDAY.minus(it, DateTimeUnit.DAY)) })

        composeRule.onNodeWithText("Hoy, jueves").assertIsDisplayed().performTouchInput { click() }

        assertEquals(emptyList<Long>(), openedResults)
    }

    @Test
    fun the_bands_slide_in_once_and_scrolling_back_does_not_repeat_it() {
        composeRule.mainClock.autoAdvance = false
        show(List(30) { outing(it + 1L, SATURDAY.minus(it, DateTimeUnit.DAY)) })
        composeRule.mainClock.advanceTimeByFrame()
        assertTrue(leftOfFirstBand() < 0.dp)

        composeRule.mainClock.advanceTimeBy(ENTRANCE_MILLIS)
        assertEquals(0.dp, leftOfFirstBand())

        scrollToItem(30)
        firstBand().assertDoesNotExist()
        scrollToItem(0)
        assertEquals(0.dp, leftOfFirstBand())
    }

    @Test
    fun at_double_font_scale_the_checks_scroll_and_the_buttons_stay_in_sight() {
        show(listOf(outing(7, SATURDAY)), fontScale = 2f)

        composeRule.onNodeWithText("Hoy, jueves").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Salgo hoy").assertIsDisplayed()
        composeRule.onNodeWithText("Más").assertIsDisplayed()
    }
}
