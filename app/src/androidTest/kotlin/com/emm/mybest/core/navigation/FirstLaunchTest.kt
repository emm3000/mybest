package com.emm.mybest.core.navigation

import android.Manifest
import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.emm.mybest.MainActivity
import com.emm.mybest.R
import com.emm.mybest.di.appModule
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin

private const val SCREEN_TIMEOUT_MILLIS = 10_000L

@OptIn(ExperimentalTestApi::class)
class FirstLaunchTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context: Context = instrumentation.targetContext.applicationContext

    @Before
    fun setUp() {
        instrumentation.uiAutomation.grantRuntimePermission(context.packageName, Manifest.permission.POST_NOTIFICATIONS)
        if (GlobalContext.getOrNull() != null) return
        startKoin {
            androidContext(context)
            modules(appModule)
        }
    }

    @Test
    fun a_first_launch_opens_on_the_home_or_on_what_it_routes_to() {
        launch(Intent.ACTION_MAIN).use {
            composeRule.waitUntilAtLeastOneExists(
                hasText(context.getString(R.string.home_go_out)) or hasText(context.getString(R.string.home_go_home)),
                SCREEN_TIMEOUT_MILLIS,
            )
        }
    }

    @Test
    fun the_weigh_in_shortcut_opens_the_weigh_in_on_a_first_launch() {
        launch(ACTION_ADD_WEIGHT).use {
            composeRule.waitUntilAtLeastOneExists(
                hasText(context.getString(R.string.add_weight_field_label)),
                SCREEN_TIMEOUT_MILLIS,
            )
        }
    }

    @Test
    fun the_debt_notification_opens_the_debts_on_a_first_launch() {
        launch(ACTION_DEBTS).use {
            composeRule.waitUntilAtLeastOneExists(
                hasText(context.getString(R.string.debts_empty)),
                SCREEN_TIMEOUT_MILLIS,
            )
        }
    }

    private fun launch(action: String): ActivityScenario<MainActivity> =
        ActivityScenario.launch(Intent(context, MainActivity::class.java).setAction(action))
}
