package com.emm.mybest.features.checkin.presentation.result

import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.models.CheckIn
import com.emm.mybest.domain.models.LimitKind
import com.emm.mybest.domain.models.Limits
import com.emm.mybest.domain.outing.CostliestHour
import com.emm.mybest.domain.outing.OutingLeftover
import com.emm.mybest.domain.outing.OutingResult
import com.emm.mybest.ui.theme.WristbandColor
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

private val LIMITS = Limits(Money(120_00), drinks = 3, returnTime = LocalTime(2, 0))
private val KEPT = OutingResult(
    outingId = 7,
    appDay = LocalDate(2026, 11, 6),
    limits = LIMITS,
    checkIn = CheckIn(Money(39_50), drinks = 1, returnTime = LocalTime(1, 40), mood = null),
    costliestHour = null,
    daysToReturn = null,
    arrivalToShare = null,
)

class OutingResultStateTest {

    private fun spending(money: Money) = KEPT.copy(checkIn = KEPT.checkIn.copy(totalSpent = money))

    @Test
    fun `below the money limit the headline is the money left`() {
        assertEquals(ResultHeadline.Left("S/ 80.50"), KEPT.toState(OutingLeftover.NotOffered).headline)
    }

    @Test
    fun `at the money limit the headline is what was spent`() {
        assertEquals(
            ResultHeadline.Exact("S/ 120"),
            spending(Money(120_00)).toState(OutingLeftover.NotOffered).headline,
        )
    }

    @Test
    fun `over the money limit the headline is the excess`() {
        assertEquals(
            ResultHeadline.Over("S/ 30", daysToReturn = null),
            spending(Money(150_00)).toState(OutingLeftover.NotOffered).headline,
        )
    }

    @Test
    fun `over the money limit the headline carries the days to return once there are some`() {
        val returned = spending(Money(150_00)).copy(daysToReturn = 2)

        assertEquals(
            ResultHeadline.Over("S/ 30", daysToReturn = 2),
            returned.toState(OutingLeftover.NotOffered).headline,
        )
    }

    @Test
    fun `an unplanned outing shows its spend and no marks`() {
        val unplanned = KEPT.copy(
            limits = null,
            checkIn = CheckIn(Money(200_00), drinks = null, returnTime = null, mood = null),
        )

        assertEquals(ResultHeadline.Unplanned("S/ 200"), unplanned.toState(OutingLeftover.NotOffered).headline)
        assertEquals(emptyList<LimitMark>(), unplanned.toState(OutingLeftover.NotOffered).marks)
    }

    @Test
    fun `each limit that was kept is marked as kept`() {
        assertEquals(
            listOf(
                LimitMark(LimitKind.MONEY, "S/ 120", RecordedValue("S/ 39.50", isKept = true)),
                LimitMark(LimitKind.DRINKS, "3", RecordedValue("1", isKept = true)),
                LimitMark(LimitKind.RETURN_TIME, "2:00", RecordedValue("1:40", isKept = true)),
            ),
            KEPT.toState(OutingLeftover.NotOffered).marks,
        )
    }

    @Test
    fun `each limit that was exceeded is marked as broken`() {
        val broken = KEPT.copy(checkIn = CheckIn(Money(150_00), drinks = 4, LocalTime(2, 1), mood = null))

        assertEquals(
            listOf(
                LimitMark(LimitKind.MONEY, "S/ 120", RecordedValue("S/ 150", isKept = false)),
                LimitMark(LimitKind.DRINKS, "3", RecordedValue("4", isKept = false)),
                LimitMark(LimitKind.RETURN_TIME, "2:00", RecordedValue("2:01", isKept = false)),
            ),
            broken.toState(OutingLeftover.NotOffered).marks,
        )
    }

    @Test
    fun `a limit whose value was not recorded has no data`() {
        val withoutReturnTime = KEPT.copy(checkIn = KEPT.checkIn.copy(returnTime = null))

        assertEquals(
            LimitMark(LimitKind.RETURN_TIME, "2:00", recorded = null),
            withoutReturnTime.toState(OutingLeftover.NotOffered).marks.find { it.kind == LimitKind.RETURN_TIME },
        )
    }

    @Test
    fun `the arrival to share reads on the twelve hour clock`() {
        val arrived = KEPT.copy(arrivalToShare = LocalTime(0, 30))

        assertEquals("12:30", arrived.toState(OutingLeftover.NotOffered).arrivalTimeLabel)
    }

    @Test
    fun `the color comes from the outing id`() {
        assertEquals(WristbandColor.PINK, WristbandColor.ofOuting(KEPT.toState(OutingLeftover.NotOffered).outingNumber))
    }

    @Test
    fun `the most expensive hour reads in the formats of the new look`() {
        val hour = CostliestHour(LocalTime(23, 0), LocalTime(0, 0), Money(55_00))

        assertEquals(
            CostliestHourLabels(start = "11:00", end = "12:00", amount = "S/ 55"),
            KEPT.copy(costliestHour = hour).toState(OutingLeftover.NotOffered).costliestHour,
        )
    }
}
