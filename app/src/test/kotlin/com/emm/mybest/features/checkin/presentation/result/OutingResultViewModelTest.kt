package com.emm.mybest.features.checkin.presentation.result

import app.cash.turbine.test
import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.media.ArrivalImageFiles
import com.emm.mybest.domain.media.PngImage
import com.emm.mybest.domain.models.CheckIn
import com.emm.mybest.domain.models.GoalContribution
import com.emm.mybest.domain.models.Limits
import com.emm.mybest.domain.models.Outing
import com.emm.mybest.domain.models.OutingKind
import com.emm.mybest.domain.models.PurchaseGoal
import com.emm.mybest.domain.repository.PurchaseGoalRepository
import com.emm.mybest.domain.usecase.goal.KeepOutingLeftoverUseCase
import com.emm.mybest.domain.usecase.goal.ObserveGoalProgressUseCase
import com.emm.mybest.domain.usecase.goal.ObserveOutingLeftoverUseCase
import com.emm.mybest.domain.usecase.outing.ObserveOutingResultUseCase
import com.emm.mybest.domain.usecase.relapse.ObserveRelapsesUseCase
import com.emm.mybest.domain.usecase.relapse.ObserveReturnTimesUseCase
import com.emm.mybest.features.checkin.presentation.result.leftover.LeftoverState
import com.emm.mybest.testing.FakeDailyCheckRepository
import com.emm.mybest.testing.FakeOutingExpenseRepository
import com.emm.mybest.testing.FakeOutingRepository
import com.emm.mybest.testing.FakePurchaseGoalRepository
import com.emm.mybest.testing.FakeSetupRepository
import com.emm.mybest.testing.FixedClock
import com.emm.mybest.testing.MainDispatcherRule
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.IOException

private val LIMA = TimeZone.of("America/Lima")
private val SATURDAY = LocalDate(2026, 11, 7)
private val GOAL = PurchaseGoal("Bicicleta", Money(1_500_00))
private val CLOSED = Outing(
    id = 7,
    appDay = LocalDate(2026, 11, 6),
    kind = OutingKind.PLANNED,
    limits = Limits(money = Money(100_00), drinks = 3, returnTime = LocalTime(2, 0)),
    checkIn = CheckIn(totalSpent = Money(60_00), drinks = 2, returnTime = LocalTime(1, 30), mood = null),
)

private class UnreliableGoalRepository(
    private val delegate: PurchaseGoalRepository,
) : PurchaseGoalRepository by delegate {

    var isFailing = true

    override suspend fun addOutingLeftoverOnce(outingId: Long, appDay: LocalDate, amount: Money): Boolean {
        if (isFailing) throw IOException("disk full")
        return delegate.addOutingLeftoverOnce(outingId, appDay, amount)
    }
}

private const val IMAGE_URI = "content://arrival"
private const val DRAWING_MILLIS = 100L

private class FakeArrivalImageFiles : ArrivalImageFiles {

    val saved = mutableListOf<String>()
    var isFailing = false

    override suspend fun save(image: PngImage): String {
        if (isFailing) throw IOException("disk full")
        saved += ByteArrayOutputStream().also(image::writeTo).toString()
        return IMAGE_URI
    }
}

private fun shareIntent(drawn: String = "card") = OutingResultIntent.OnShareArrivalClick {
    PngImage { output -> output.write(drawn.toByteArray()) }
}

class OutingResultViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val goals = FakePurchaseGoalRepository(GOAL, listOf(GoalContribution(1, SATURDAY, Money(50_50))))

    private val images = FakeArrivalImageFiles()

    private fun TestScope.openResult(
        goalRepository: PurchaseGoalRepository = goals,
        openedAt: LocalTime = LocalTime(10, 0),
    ): OutingResultViewModel {
        val clock = AppDayClock(FixedClock(LocalDateTime(SATURDAY, openedAt).toInstant(LIMA)), LIMA)
        val outings = FakeOutingRepository(listOf(CLOSED))
        val relapses = ObserveRelapsesUseCase(outings, FakeSetupRepository())
        val returnTimes = ObserveReturnTimesUseCase(relapses, FakeDailyCheckRepository(), clock)
        val viewModel = OutingResultViewModel(
            outingId = CLOSED.id,
            observeResult = ObserveOutingResultUseCase(outings, FakeOutingExpenseRepository(), returnTimes, clock),
            observeLeftover = ObserveOutingLeftoverUseCase(outings, ObserveGoalProgressUseCase(goalRepository)),
            keepOutingLeftover = KeepOutingLeftoverUseCase(goalRepository, clock),
            arrivalImageFiles = images,
        )
        backgroundScope.launch { viewModel.state.collect {} }
        advanceUntilIdle()
        return viewModel
    }

    private fun TestScope.tap(viewModel: OutingResultViewModel, vararg intents: OutingResultIntent): LeftoverState? {
        intents.forEach(viewModel::onIntent)
        advanceUntilIdle()
        return viewModel.state.value?.leftover
    }

    private suspend fun keptContributions(): List<GoalContribution> =
        goals.observeContributions().first().filter { it.outingId == CLOSED.id }

    private suspend fun keptAmounts(): List<Money> = keptContributions().map { it.amount }

    @Test
    fun `one tap keeps the leftover for the goal, and the result says so when it is opened again`() = runTest {
        val viewModel = openResult()
        assertEquals(LeftoverState.Keep("Bicicleta"), viewModel.state.value?.leftover)

        val kept = tap(viewModel, OutingResultIntent.OnKeepLeftoverClick)

        assertEquals(LeftoverState.Kept("S/ 90.50", "S/ 1,500", "Bicicleta"), kept)
        assertEquals(listOf(Money(40_00)), keptAmounts())
        assertEquals(kept, openResult().state.value?.leftover)
    }

    @Test
    fun `with no goal the tap opens Meta de compra, and the same result then offers to keep the leftover`() = runTest {
        goals.clearGoal()
        val viewModel = openResult()
        assertEquals(LeftoverState.ChooseGoal, viewModel.state.value?.leftover)

        viewModel.effect.test {
            viewModel.onIntent(OutingResultIntent.OnChooseGoalClick)
            assertEquals(OutingResultEffect.OpenPurchaseGoal, awaitItem())
        }
        goals.saveGoal(GOAL)
        advanceUntilIdle()

        assertEquals(LeftoverState.Keep("Bicicleta"), viewModel.state.value?.leftover)
    }

    @Test
    fun `two quick taps add one contribution`() = runTest {
        val viewModel = openResult()

        tap(viewModel, OutingResultIntent.OnKeepLeftoverClick, OutingResultIntent.OnKeepLeftoverClick)

        assertEquals(listOf(Money(40_00)), keptAmounts())
    }

    @Test
    fun `deleting the contribution in Meta de compra offers the leftover again`() = runTest {
        val viewModel = openResult()
        tap(viewModel, OutingResultIntent.OnKeepLeftoverClick)

        keptContributions().forEach { goals.deleteContribution(it.id) }
        advanceUntilIdle()

        assertEquals(LeftoverState.Keep("Bicicleta"), viewModel.state.value?.leftover)
    }

    @Test
    fun `a write that fails says so once and leaves the button, which works later`() = runTest {
        val unreliable = UnreliableGoalRepository(goals)
        val viewModel = openResult(unreliable)

        viewModel.effect.test {
            val failed = tap(viewModel, OutingResultIntent.OnKeepLeftoverClick, OutingResultIntent.OnKeepLeftoverClick)
            assertEquals(OutingResultEffect.KeepFailed, awaitItem())
            expectNoEvents()
            assertEquals(LeftoverState.Keep("Bicicleta"), failed)
        }

        unreliable.isFailing = false
        tap(viewModel, OutingResultIntent.OnKeepLeftoverClick)
        assertEquals(listOf(Money(40_00)), keptAmounts())
    }

    @Test
    fun `sharing the arrival saves the image and opens the share sheet with its time`() = runTest {
        val viewModel = openResult(openedAt = LocalTime(2, 0))

        viewModel.effect.test {
            viewModel.onIntent(shareIntent("card"))
            advanceUntilIdle()
            assertEquals(OutingResultEffect.OpenShareSheet(IMAGE_URI, "1:30"), awaitItem())
        }

        assertEquals(listOf("card"), images.saved)
    }

    @Test
    fun `two quick taps on share save one image and open one share sheet`() = runTest {
        val viewModel = openResult(openedAt = LocalTime(2, 0))

        viewModel.effect.test {
            viewModel.onIntent(slowShareIntent())
            viewModel.onIntent(slowShareIntent())
            advanceUntilIdle()
            assertEquals(OutingResultEffect.OpenShareSheet(IMAGE_URI, "1:30"), awaitItem())
            expectNoEvents()
        }

        assertEquals(listOf("card"), images.saved)
    }

    @Test
    fun `an image that cannot be written says so and can be shared later`() = runTest {
        val viewModel = openResult(openedAt = LocalTime(2, 0))
        images.isFailing = true

        viewModel.effect.test {
            viewModel.onIntent(shareIntent())
            advanceUntilIdle()
            assertEquals(OutingResultEffect.ShareFailed, awaitItem())

            images.isFailing = false
            viewModel.onIntent(shareIntent())
            advanceUntilIdle()
            assertEquals(OutingResultEffect.OpenShareSheet(IMAGE_URI, "1:30"), awaitItem())
        }
    }

    @Test
    fun `an image that cannot be drawn says so`() = runTest {
        val viewModel = openResult(openedAt = LocalTime(2, 0))

        viewModel.effect.test {
            viewModel.onIntent(OutingResultIntent.OnShareArrivalClick { error("no layer") })
            advanceUntilIdle()
            assertEquals(OutingResultEffect.ShareFailed, awaitItem())
        }
    }
}

private fun slowShareIntent() = OutingResultIntent.OnShareArrivalClick {
    delay(DRAWING_MILLIS)
    PngImage { output -> output.write("card".toByteArray()) }
}
