package com.emm.mybest.features.settings.presentation.goals

import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.models.DailyCheckType
import com.emm.mybest.domain.models.Setup
import com.emm.mybest.domain.usecase.ObserveSetupUseCase
import com.emm.mybest.domain.usecase.UpdateSetupUseCase
import com.emm.mybest.domain.validation.SetupValidationError
import com.emm.mybest.features.settings.presentation.SettingsEffect
import com.emm.mybest.features.settings.presentation.SettingsIntent
import com.emm.mybest.testing.FakeSetupRepository
import com.emm.mybest.testing.SlowSetupRepository
import com.emm.mybest.testing.failingUpdateSetupUseCase
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.fail
import org.junit.Test

private const val SLOW_SAVE_MS = 1_000L

class GoalEditorTest {

    private val setupRepository = FakeSetupRepository()

    @Test
    fun `typing during a slow rejected save keeps the typed value`() = runTest {
        val slowUpdate = mockk<UpdateSetupUseCase>()
        coEvery { slowUpdate(any()) } coAnswers {
            delay(SLOW_SAVE_MS)
            listOf(SetupValidationError.TargetWeightOutOfRange)
        }
        val editor = GoalEditor(ObserveSetupUseCase(setupRepository), slowUpdate)

        editor.applyIntent(SettingsIntent.OnGoalOpen(GoalField.TARGET_WEIGHT))
        editor.applyIntent(SettingsIntent.OnGoalInputChange("0"))
        launch { editor.applyIntent(SettingsIntent.OnGoalSave) }
        runCurrent()
        editor.applyIntent(SettingsIntent.OnGoalInputChange("72"))
        advanceUntilIdle()

        assertEquals("72", editor.goals.first().draft?.input)
    }

    @Test
    fun `an out-of-range target weight is rejected and nothing is stored`() = runTest {
        val repository = FakeSetupRepository(Setup(targetWeightKg = 70f))
        val editor = editorOn(repository)

        val effect = saveTargetWeight(editor, "9999")

        assertEquals(null, effect)
        assertEquals(
            GoalDraft(GoalField.TARGET_WEIGHT, "9999", GoalInputError.WEIGHT_OUT_OF_RANGE),
            editor.goals.first().draft,
        )
        assertEquals(emptyList<Setup>(), repository.saved)
    }

    @Test
    fun `scientific notation is an invalid number and nothing is stored`() = runTest {
        val repository = FakeSetupRepository(Setup(targetWeightKg = 70f))
        val editor = editorOn(repository)

        val effect = saveTargetWeight(editor, "1e3")

        assertEquals(null, effect)
        assertEquals(GoalInputError.INVALID_NUMBER, editor.goals.first().draft?.error)
        assertEquals(emptyList<Setup>(), repository.saved)
    }

    @Test
    fun `a target weight with a decimal comma is stored`() = runTest {
        val repository = FakeSetupRepository()
        val editor = editorOn(repository)

        val effect = saveTargetWeight(editor, "75,5")

        assertEquals(SettingsEffect.GoalSaved, effect)
        assertEquals(75.5f, repository.observe().first().targetWeightKg)
    }

    @Test
    fun `clearing the target weight stores null`() = runTest {
        val repository = FakeSetupRepository(Setup(targetWeightKg = 70f))
        val editor = editorOn(repository)

        editor.applyIntent(SettingsIntent.OnGoalOpen(GoalField.TARGET_WEIGHT))
        val effect = editor.applyIntent(SettingsIntent.OnGoalClear)

        assertEquals(SettingsEffect.GoalSaved, effect)
        assertEquals(null, repository.observe().first().targetWeightKg)
    }

    @Test
    fun `saving a second goal during a slow save keeps both goals`() = runTest {
        val repository = SlowSetupRepository(SLOW_SAVE_MS)
        val editor = GoalEditor(ObserveSetupUseCase(repository), UpdateSetupUseCase(repository))

        editor.applyIntent(SettingsIntent.OnGoalOpen(GoalField.MONTHLY_OUTING_LIMIT))
        editor.applyIntent(SettingsIntent.OnGoalInputChange("3"))
        launch { editor.applyIntent(SettingsIntent.OnGoalSave) }
        runCurrent()
        editor.applyIntent(SettingsIntent.OnGoalOpen(GoalField.WEEKLY_GYM))
        editor.applyIntent(SettingsIntent.OnGoalInputChange("4"))
        launch { editor.applyIntent(SettingsIntent.OnGoalSave) }
        advanceUntilIdle()

        assertEquals(
            Setup(monthlyOutingLimit = 3, weeklyTargets = mapOf(DailyCheckType.GYM to 4)),
            repository.observe().first(),
        )
    }

    @Test
    fun `a slow successful save does not close the goal opened meanwhile`() = runTest {
        val repository = SlowSetupRepository(SLOW_SAVE_MS)
        val editor = GoalEditor(ObserveSetupUseCase(repository), UpdateSetupUseCase(repository))

        openSecondGoalDuringSlow(editor, SettingsIntent.OnGoalSave)

        assertEquals(GoalDraft(GoalField.WEEKLY_GYM, "4"), editor.goals.first().draft)
    }

    @Test
    fun `a slow rejected save does not show its error on the goal opened meanwhile`() = runTest {
        val editor = GoalEditor(ObserveSetupUseCase(setupRepository), rejectingSlowUpdate())

        openSecondGoalDuringSlow(editor, SettingsIntent.OnGoalSave)

        assertEquals(GoalDraft(GoalField.WEEKLY_GYM, "4"), editor.goals.first().draft)
    }

    @Test
    fun `a slow successful clear does not close the goal opened meanwhile`() = runTest {
        val repository = SlowSetupRepository(SLOW_SAVE_MS)
        val editor = GoalEditor(ObserveSetupUseCase(repository), UpdateSetupUseCase(repository))

        openSecondGoalDuringSlow(editor, SettingsIntent.OnGoalClear)

        assertEquals(GoalDraft(GoalField.WEEKLY_GYM, "4"), editor.goals.first().draft)
    }

    @Test
    fun `a slow rejected clear does not show its error on the goal opened meanwhile`() = runTest {
        val editor = GoalEditor(ObserveSetupUseCase(setupRepository), rejectingSlowUpdate())

        openSecondGoalDuringSlow(editor, SettingsIntent.OnGoalClear)

        assertEquals(GoalDraft(GoalField.WEEKLY_GYM, "4"), editor.goals.first().draft)
    }

    @Test
    fun `a cancelled save rethrows the cancellation instead of reporting a failure`() = runTest {
        val cancellation = CancellationException("stop")
        val editor = GoalEditor(ObserveSetupUseCase(setupRepository), failingUpdateSetupUseCase(cancellation))

        try {
            saveTargetWeight(editor, "72")
            fail("expected CancellationException")
        } catch (thrown: CancellationException) {
            assertSame(cancellation, thrown)
        }
    }

    @Test
    fun `a save after a cancelled save still completes`() = runTest {
        val update = mockk<UpdateSetupUseCase>()
        coEvery { update(any()) } throws CancellationException("stop") andThen emptyList()
        val editor = GoalEditor(ObserveSetupUseCase(setupRepository), update)

        runCatching { saveTargetWeight(editor, "72") }
        val effect = editor.applyIntent(SettingsIntent.OnGoalSave)

        assertEquals(SettingsEffect.GoalSaved, effect)
    }

    @Test
    fun `a failed save reports a goal save failure`() = runTest {
        val editor =
            GoalEditor(
                ObserveSetupUseCase(setupRepository),
                failingUpdateSetupUseCase(IllegalStateException()),
            )

        val effect = saveTargetWeight(editor, "72")

        assertEquals(SettingsEffect.GoalSaveFailed, effect)
    }

    @Test
    fun `an error from another stored field fails the save and keeps the typed input`() = runTest {
        val repository = FakeSetupRepository(Setup(typicalOutingCost = Money(-100)))
        val editor = editorOn(repository)

        val effect = saveTargetWeight(editor, "72")

        assertEquals(SettingsEffect.GoalSaveFailed, effect)
        assertEquals(emptyList<Setup>(), repository.saved)
        assertEquals(GoalDraft(GoalField.TARGET_WEIGHT, "72"), editor.goals.first().draft)
    }

    @Test
    fun `a stored out-of-range weekly target fails a save of another weekly goal without a field error`() = runTest {
        val repository = FakeSetupRepository(Setup(weeklyTargets = mapOf(DailyCheckType.GYM to 9)))
        val editor = editorOn(repository)

        editor.applyIntent(SettingsIntent.OnGoalOpen(GoalField.WEEKLY_DIET))
        editor.applyIntent(SettingsIntent.OnGoalInputChange("3"))
        val effect = editor.applyIntent(SettingsIntent.OnGoalSave)

        assertEquals(SettingsEffect.GoalSaveFailed, effect)
        assertEquals(null, editor.goals.first().draft?.error)
    }

    @Test
    fun `an out-of-range weekly target is shown on its own field`() = runTest {
        val editor = editorOn(FakeSetupRepository())

        editor.applyIntent(SettingsIntent.OnGoalOpen(GoalField.WEEKLY_GYM))
        editor.applyIntent(SettingsIntent.OnGoalInputChange("9"))
        val effect = editor.applyIntent(SettingsIntent.OnGoalSave)

        assertEquals(null, effect)
        assertEquals(GoalInputError.OUT_OF_RANGE, editor.goals.first().draft?.error)
    }

    private fun editorOn(repository: FakeSetupRepository) =
        GoalEditor(ObserveSetupUseCase(repository), UpdateSetupUseCase(repository))

    private suspend fun saveTargetWeight(editor: GoalEditor, input: String): SettingsEffect? {
        editor.applyIntent(SettingsIntent.OnGoalOpen(GoalField.TARGET_WEIGHT))
        editor.applyIntent(SettingsIntent.OnGoalInputChange(input))
        return editor.applyIntent(SettingsIntent.OnGoalSave)
    }

    private fun rejectingSlowUpdate(): UpdateSetupUseCase {
        val slowUpdate = mockk<UpdateSetupUseCase>()
        coEvery { slowUpdate(any()) } coAnswers {
            delay(SLOW_SAVE_MS)
            listOf(SetupValidationError.TargetWeightOutOfRange)
        }
        return slowUpdate
    }

    private suspend fun TestScope.openSecondGoalDuringSlow(
        editor: GoalEditor,
        slowIntent: SettingsIntent.GoalIntent,
    ) {
        editor.applyIntent(SettingsIntent.OnGoalOpen(GoalField.MONTHLY_OUTING_LIMIT))
        editor.applyIntent(SettingsIntent.OnGoalInputChange("3"))
        launch { editor.applyIntent(slowIntent) }
        runCurrent()
        editor.applyIntent(SettingsIntent.OnGoalOpen(GoalField.WEEKLY_GYM))
        editor.applyIntent(SettingsIntent.OnGoalInputChange("4"))
        advanceUntilIdle()
    }
}
