package com.emm.mybest.domain.usecase.home

import app.cash.turbine.test
import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.models.CheckIn
import com.emm.mybest.domain.models.Limits
import com.emm.mybest.domain.models.Outing
import com.emm.mybest.domain.models.OutingKind
import com.emm.mybest.domain.models.Setup
import com.emm.mybest.domain.models.WonNight
import com.emm.mybest.testing.FakeOutingRepository
import com.emm.mybest.testing.FakeSetupRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

private val FRIDAY = LocalDate(2026, 10, 23)
private val SATURDAY = LocalDate(2026, 10, 24)
private val NEXT_FRIDAY = LocalDate(2026, 10, 30)
private val LIMITS = Limits(Money(100_00), drinks = 3, returnTime = LocalTime(2, 0))
private val KEPT = CheckIn(Money(80_00), drinks = 2, returnTime = LocalTime(1, 30), mood = null)
private val OVERSPENT = KEPT.copy(totalSpent = Money(130_00))

class ObservePastEveningsUseCaseTest {

    private fun observe(outings: FakeOutingRepository, setup: Setup = Setup()) =
        ObservePastEveningsUseCase(outings, FakeSetupRepository(setup))()

    private suspend fun relapsedIds(outings: List<Outing>, setup: Setup = Setup()): List<Long> =
        observe(FakeOutingRepository(outings), setup).first()
            .filterIsInstance<PastEvening.ClosedOuting>()
            .filter { it.isRelapse }
            .map { it.outingId }

    private fun planned(id: Long, appDay: LocalDate, checkIn: CheckIn?) =
        Outing(id, appDay, OutingKind.PLANNED, LIMITS, checkIn)

    @Test
    fun `closed outings and won nights come newest first and an outing still open is left out`() = runTest {
        val outings = FakeOutingRepository(
            initialOutings = listOf(planned(1, FRIDAY, KEPT), planned(2, NEXT_FRIDAY, checkIn = null)),
            initialWonNights = listOf(WonNight(SATURDAY, estimatedCost = null)),
        )

        assertEquals(
            listOf(
                PastEvening.StayedIn(SATURDAY),
                PastEvening.ClosedOuting(FRIDAY, outingId = 1, spent = Money(80_00), isRelapse = false),
            ),
            observe(outings).first(),
        )
    }

    @Test
    fun `an outing is a relapse for a broken limit, for going over the monthly limit and for being unplanned`() =
        runTest {
            val broken = listOf(planned(1, FRIDAY, KEPT), planned(2, SATURDAY, OVERSPENT))
            val overTheMonth = listOf(planned(1, FRIDAY, KEPT), planned(2, SATURDAY, KEPT))
            val unplanned = listOf(
                planned(1, FRIDAY, KEPT),
                Outing(
                    2,
                    SATURDAY,
                    OutingKind.UNPLANNED,
                    limits = null,
                    checkIn = CheckIn(Money(50_00), null, null, null),
                ),
            )

            assertEquals(
                List(3) { listOf(2L) },
                listOf(
                    relapsedIds(broken),
                    relapsedIds(overTheMonth, Setup(monthlyOutingLimit = 1)),
                    relapsedIds(unplanned),
                ),
            )
        }

    @Test
    fun `an outing closed over a limit never shows first as kept`() = runTest {
        val outings = FakeOutingRepository(initialOutings = listOf(planned(1, FRIDAY, checkIn = null)))

        observe(outings).test {
            assertEquals(emptyList<PastEvening>(), awaitItem())
            outings.saveCheckIn(1, OVERSPENT)

            assertEquals(
                listOf(PastEvening.ClosedOuting(FRIDAY, outingId = 1, spent = Money(130_00), isRelapse = true)),
                awaitItem(),
            )
        }
    }
}
