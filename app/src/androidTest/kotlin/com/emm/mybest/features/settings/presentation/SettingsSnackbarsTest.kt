package com.emm.mybest.features.settings.presentation

import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.emm.mybest.R
import com.emm.mybest.core.flow.PendingRequest
import com.emm.mybest.core.flow.effectFlow
import com.emm.mybest.ui.components.HSnackbarHost
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class SettingsSnackbarsTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val effects = effectFlow<SettingsEffect>()
    private val backupOutcome = PendingRequest<SettingsEffect>()

    @Before
    fun showSnackbars() {
        val hostState = SnackbarHostState()
        composeRule.setContent {
            SettingsSnackbars(effects, backupOutcome, hostState)
            HSnackbarHost(hostState)
        }
        composeRule.waitForIdle()
    }

    @Test
    fun the_result_of_a_restore_takes_the_place_of_the_refusal_on_screen() {
        effects.tryEmit(SettingsEffect.BackupInProgress)
        composeRule.onNodeWithText(text(R.string.settings_backup_in_progress)).assertIsDisplayed()

        backupOutcome.make(SettingsEffect.BackupRestored)

        composeRule.onNodeWithText(text(R.string.settings_backup_restored)).assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.settings_backup_in_progress)).assertDoesNotExist()
    }

    private fun text(id: Int): String = composeRule.activity.getString(id)
}
