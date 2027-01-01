package com.emm.mybest.di

import androidx.test.platform.app.InstrumentationRegistry
import com.emm.mybest.domain.usecase.goal.KeepOutingLeftoverUseCase
import com.emm.mybest.domain.usecase.goal.ObserveOutingLeftoverUseCase
import com.emm.mybest.domain.usecase.outing.CutWristbandUseCase
import com.emm.mybest.domain.usecase.outing.DismissLiveNotificationUseCase
import com.emm.mybest.domain.usecase.outing.LogDrinkFromNotificationUseCase
import com.emm.mybest.domain.usecase.outing.LogOutingExpenseUseCase
import com.emm.mybest.domain.usecase.outing.ObserveLiveOutingUseCase
import com.emm.mybest.domain.usecase.outing.SyncLiveNotificationUseCase
import com.emm.mybest.domain.usecase.outing.SyncReturnReminderUseCase
import com.emm.mybest.domain.usecase.outing.UndoLastOutingExpenseUseCase
import org.junit.After
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.koinApplication

class OutingGraphTest {

    private val appGraph = koinApplication {
        androidContext(InstrumentationRegistry.getInstrumentation().targetContext.applicationContext)
        modules(appModule)
    }

    @After
    fun tearDown() = appGraph.close()

    @Test
    fun the_app_graph_resolves_the_live_outing_use_cases() {
        assertNotNull(appGraph.koin.get<LogOutingExpenseUseCase>())
        assertNotNull(appGraph.koin.get<UndoLastOutingExpenseUseCase>())
        assertNotNull(appGraph.koin.get<ObserveLiveOutingUseCase>())
        assertNotNull(appGraph.koin.get<CutWristbandUseCase>())
    }

    @Test
    fun the_app_graph_resolves_the_live_notification() {
        assertNotNull(appGraph.koin.get<SyncLiveNotificationUseCase>())
        assertNotNull(appGraph.koin.get<LogDrinkFromNotificationUseCase>())
        assertNotNull(appGraph.koin.get<DismissLiveNotificationUseCase>())
    }

    @Test
    fun the_app_graph_resolves_the_return_reminder() {
        assertNotNull(appGraph.koin.get<SyncReturnReminderUseCase>())
    }

    @Test
    fun the_app_graph_resolves_the_use_cases_of_a_leftover() {
        assertNotNull(appGraph.koin.get<ObserveOutingLeftoverUseCase>())
        assertNotNull(appGraph.koin.get<KeepOutingLeftoverUseCase>())
    }
}
