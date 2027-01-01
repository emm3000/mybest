package com.emm.mybest.domain.usecase.dailycheck

import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.models.CheckIn
import com.emm.mybest.domain.models.DailyCheck
import com.emm.mybest.domain.models.DailyCheckType
import com.emm.mybest.domain.models.Limits
import com.emm.mybest.domain.models.Outing
import com.emm.mybest.domain.models.OutingKind
import com.emm.mybest.domain.models.Setup
import com.emm.mybest.testing.FakeDailyCheckRepository
import com.emm.mybest.testing.FakeOutingRepository
import com.emm.mybest.testing.FakeSetupRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

private val PREVIOUS_SUNDAY = LocalDate(2026, 10, 18)
private val MONDAY = LocalDate(2026, 10, 19)
private val THURSDAY = LocalDate(2026, 10, 22)
private val FRIDAY = LocalDate(2026, 10, 23)
private val SUNDAY = LocalDate(2026, 10, 25)
private val NEXT_MONDAY = LocalDate(2026, 10, 26)
private val WITHOUT_DRINKS = CheckIn(Money(50_00), drinks = 0, LocalTime(1, 0), mood = null)
private val WITH_A_DRINK = WITHOUT_DRINKS.copy(drinks = 1)

class ObserveCheckWeeksUseCaseTest {

    private suspend fun weeksOn(
        today: LocalDate,
        checks: List<DailyCheck> = emptyList(),
        outings: List<Outing> = emptyList(),
        setup: Setup = Setup(),
    ): List<CheckWeek> = ObserveCheckWeeksUseCase(
        FakeDailyCheckRepository(checks),
        FakeSetupRepository(setup),
        FakeOutingRepository(outings),
    )(today).first()

    private fun List<CheckWeek>.of(type: DailyCheckType): CheckWeek = first { it.type == type }

    private fun outingOn(appDay: LocalDate, checkIn: CheckIn?) =
        Outing(1, appDay, OutingKind.PLANNED, Limits(Money(100_00), 3, LocalTime(2, 0)), checkIn)

    @Test
    fun `without a weekly target for English the tickets are gym, diet and No tomo`() = runTest {
        val checks = listOf(DailyCheck(MONDAY, DailyCheckType.ENGLISH, isDone = true))

        val types = weeksOn(FRIDAY, checks).map { it.type }

        assertEquals(listOf(DailyCheckType.GYM, DailyCheckType.DIET, DailyCheckType.ALCOHOL), types)
    }

    @Test
    fun `a weekly target adds English last, with the marks it already had`() = runTest {
        val checks = listOf(DailyCheck(MONDAY, DailyCheckType.ENGLISH, isDone = true))
        val setup = Setup(weeklyTargets = mapOf(DailyCheckType.ENGLISH to 3))

        val english = weeksOn(FRIDAY, checks, setup = setup).last()

        assertEquals(CheckWeek(DailyCheckType.ENGLISH, setOf(DayOfWeek.MONDAY), canBeAnswered = true), english)
    }

    @Test
    fun `a ticket holds its done days from Monday to Sunday`() = runTest {
        val days = listOf(PREVIOUS_SUNDAY, MONDAY, THURSDAY, SUNDAY, NEXT_MONDAY)
        val checks = days.map { DailyCheck(it, DailyCheckType.GYM, isDone = true) } +
            DailyCheck(FRIDAY, DailyCheckType.GYM, isDone = false)

        val gym = weeksOn(SUNDAY, checks).of(DailyCheckType.GYM)

        assertEquals(setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY, DayOfWeek.SUNDAY), gym.keptDays)
    }

    @Test
    fun `No tomo is punched only on the days answered no`() = runTest {
        val checks = listOf(
            DailyCheck(MONDAY, DailyCheckType.ALCOHOL, isDone = false),
            DailyCheck(THURSDAY, DailyCheckType.ALCOHOL, isDone = true),
        )

        val noAlcohol = weeksOn(FRIDAY, checks).of(DailyCheckType.ALCOHOL)

        assertEquals(setOf(DayOfWeek.MONDAY), noAlcohol.keptDays)
    }

    @Test
    fun `only No tomo is off once an outing of today was closed with a drink`() = runTest {
        val setup = Setup(weeklyTargets = mapOf(DailyCheckType.ENGLISH to 3))

        val weeks = weeksOn(FRIDAY, outings = listOf(outingOn(FRIDAY, WITH_A_DRINK)), setup = setup)

        assertEquals(listOf(DailyCheckType.ALCOHOL), weeks.filterNot { it.canBeAnswered }.map { it.type })
    }

    @Test
    fun `No tomo stays on during a live outing and after one closed without drinks`() = runTest {
        listOf(null, WITHOUT_DRINKS).forEach { checkIn ->
            val weeks = weeksOn(FRIDAY, outings = listOf(outingOn(FRIDAY, checkIn)))

            assertEquals(true, weeks.of(DailyCheckType.ALCOHOL).canBeAnswered)
        }
    }

    @Test
    fun `an outing of yesterday closed with a drink leaves No tomo on`() = runTest {
        val weeks = weeksOn(FRIDAY, outings = listOf(outingOn(THURSDAY, WITH_A_DRINK)))

        assertEquals(true, weeks.of(DailyCheckType.ALCOHOL).canBeAnswered)
    }
}
