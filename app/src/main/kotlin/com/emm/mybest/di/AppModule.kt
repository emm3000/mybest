package com.emm.mybest.di

import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.compose.ui.graphics.toArgb
import androidx.room.Room
import androidx.work.WorkManager
import com.emm.mybest.core.coroutines.APP_SCOPE_NAME
import com.emm.mybest.core.coroutines.CoroutineDispatchers
import com.emm.mybest.core.coroutines.DefaultCoroutineDispatchers
import com.emm.mybest.core.datetime.AppDayClock
import com.emm.mybest.core.navigation.HomeVisibleDestination
import com.emm.mybest.data.AppDatabase
import com.emm.mybest.data.AppRestarterImpl
import com.emm.mybest.data.BackupRepositoryImpl
import com.emm.mybest.data.DailyCheckRepositoryImpl
import com.emm.mybest.data.DebtRepositoryImpl
import com.emm.mybest.data.NoteRepositoryImpl
import com.emm.mybest.data.NotificationCaptureRepositoryImpl
import com.emm.mybest.data.OutingRepositoryImpl
import com.emm.mybest.data.PhotoRepositoryImpl
import com.emm.mybest.data.PurchaseGoalRepositoryImpl
import com.emm.mybest.data.SetupRepositoryImpl
import com.emm.mybest.data.WeightRepositoryImpl
import com.emm.mybest.data.capture.InstalledAppsRepositoryImpl
import com.emm.mybest.data.capture.NotificationAccessCheckerImpl
import com.emm.mybest.data.media.ArrivalImageFilesImpl
import com.emm.mybest.data.media.PhotoCaptureFilesImpl
import com.emm.mybest.data.media.PhotoFileNames
import com.emm.mybest.data.outing.OutingExpenseRepositoryImpl
import com.emm.mybest.data.outing.OutingTransactionImpl
import com.emm.mybest.data.outing.notification.LiveOutingNotifierImpl
import com.emm.mybest.data.outing.notification.NotificationDismissalsImpl
import com.emm.mybest.data.outing.reminder.ReturnAlarmImpl
import com.emm.mybest.data.outing.reminder.ReturnReminderNotifierImpl
import com.emm.mybest.data.outing.reminder.ReturnReminderStatusesImpl
import com.emm.mybest.data.reminder.CheckInReminderSchedulerImpl
import com.emm.mybest.data.reminder.DebtReminderSchedulerImpl
import com.emm.mybest.data.reminder.PreOutingReminderSchedulerImpl
import com.emm.mybest.data.reminder.ReminderNotifier
import com.emm.mybest.data.reminder.ReminderWorkScheduler
import com.emm.mybest.data.reminder.WeightReminderSchedulerImpl
import com.emm.mybest.data.withAppMigrations
import com.emm.mybest.domain.media.ArrivalImageFiles
import com.emm.mybest.domain.media.PhotoCaptureFiles
import com.emm.mybest.domain.outing.LiveOutingNotifier
import com.emm.mybest.domain.outing.NotificationDismissals
import com.emm.mybest.domain.outing.OutingExpenseRepository
import com.emm.mybest.domain.outing.OutingTransaction
import com.emm.mybest.domain.reminder.CheckInReminderScheduler
import com.emm.mybest.domain.reminder.DebtReminderScheduler
import com.emm.mybest.domain.reminder.PreOutingReminderScheduler
import com.emm.mybest.domain.reminder.ReminderRecovery
import com.emm.mybest.domain.reminder.ReminderSchedulers
import com.emm.mybest.domain.reminder.ReturnAlarm
import com.emm.mybest.domain.reminder.ReturnReminderNotifier
import com.emm.mybest.domain.reminder.ReturnReminderStatuses
import com.emm.mybest.domain.reminder.WeekendReminderSchedulers
import com.emm.mybest.domain.reminder.WeightReminderScheduler
import com.emm.mybest.domain.repository.AppRestarter
import com.emm.mybest.domain.repository.BackupRepository
import com.emm.mybest.domain.repository.DailyCheckRepository
import com.emm.mybest.domain.repository.DebtRepository
import com.emm.mybest.domain.repository.InstalledAppsRepository
import com.emm.mybest.domain.repository.NoteRepository
import com.emm.mybest.domain.repository.NotificationAccessChecker
import com.emm.mybest.domain.repository.NotificationCaptureRepository
import com.emm.mybest.domain.repository.OutingRepository
import com.emm.mybest.domain.repository.PhotoRepository
import com.emm.mybest.domain.repository.PurchaseGoalRepository
import com.emm.mybest.domain.repository.SetupRepository
import com.emm.mybest.domain.repository.WeightRepository
import com.emm.mybest.domain.usecase.ExportDatabaseBackupUseCase
import com.emm.mybest.domain.usecase.ObserveSetupUseCase
import com.emm.mybest.domain.usecase.RestoreDatabaseBackupUseCase
import com.emm.mybest.domain.usecase.UpdateSetupUseCase
import com.emm.mybest.domain.usecase.capture.CaptureNotificationUseCase
import com.emm.mybest.domain.usecase.capture.ObserveCaptureOverviewUseCase
import com.emm.mybest.domain.usecase.capture.ObserveCaptureSummaryUseCase
import com.emm.mybest.domain.usecase.checkin.ObserveCheckInTaskUseCase
import com.emm.mybest.domain.usecase.checkin.RecordNoOutingUseCase
import com.emm.mybest.domain.usecase.checkin.RecordUnplannedOutingUseCase
import com.emm.mybest.domain.usecase.checkin.SaveCheckInUseCase
import com.emm.mybest.domain.usecase.dailycheck.ObserveCheckWeeksUseCase
import com.emm.mybest.domain.usecase.dailycheck.ObserveWeekProgressUseCase
import com.emm.mybest.domain.usecase.dailycheck.ToggleDailyCheckUseCase
import com.emm.mybest.domain.usecase.debts.MarkInstallmentPaidUseCase
import com.emm.mybest.domain.usecase.debts.ObserveDebtListUseCase
import com.emm.mybest.domain.usecase.debts.ObserveDebtSummaryUseCase
import com.emm.mybest.domain.usecase.debts.SaveDebtUseCase
import com.emm.mybest.domain.usecase.goal.AddGoalContributionUseCase
import com.emm.mybest.domain.usecase.goal.KeepOutingLeftoverUseCase
import com.emm.mybest.domain.usecase.goal.ObserveGoalProgressUseCase
import com.emm.mybest.domain.usecase.goal.ObserveOutingLeftoverUseCase
import com.emm.mybest.domain.usecase.goal.SavePurchaseGoalUseCase
import com.emm.mybest.domain.usecase.history.GetHistoryUseCase
import com.emm.mybest.domain.usecase.history.GetLogbookUseCase
import com.emm.mybest.domain.usecase.history.HistoryBodySources
import com.emm.mybest.domain.usecase.history.HistoryNightSources
import com.emm.mybest.domain.usecase.history.LogbookMoneySources
import com.emm.mybest.domain.usecase.history.LogbookSources
import com.emm.mybest.domain.usecase.home.ObservePastEveningsUseCase
import com.emm.mybest.domain.usecase.home.ResolveHomeDestinationUseCase
import com.emm.mybest.domain.usecase.note.AddNoteUseCase
import com.emm.mybest.domain.usecase.note.DeleteNoteUseCase
import com.emm.mybest.domain.usecase.note.UpdateNoteUseCase
import com.emm.mybest.domain.usecase.outing.CutWristbandUseCase
import com.emm.mybest.domain.usecase.outing.DismissLiveNotificationUseCase
import com.emm.mybest.domain.usecase.outing.LogDrinkFromNotificationUseCase
import com.emm.mybest.domain.usecase.outing.LogOutingExpenseUseCase
import com.emm.mybest.domain.usecase.outing.ObserveLiveOutingUseCase
import com.emm.mybest.domain.usecase.outing.ObserveMinutesToReturnUseCase
import com.emm.mybest.domain.usecase.outing.ObserveOutingResultUseCase
import com.emm.mybest.domain.usecase.outing.SyncLiveNotificationUseCase
import com.emm.mybest.domain.usecase.outing.SyncReturnReminderUseCase
import com.emm.mybest.domain.usecase.outing.UndoLastOutingExpenseUseCase
import com.emm.mybest.domain.usecase.outing.UpdateLiveNotificationUseCase
import com.emm.mybest.domain.usecase.outing.UpdateReturnReminderUseCase
import com.emm.mybest.domain.usecase.photo.DeletePhotoUseCase
import com.emm.mybest.domain.usecase.photo.GetPhotosOverviewUseCase
import com.emm.mybest.domain.usecase.photo.ObservePhotosUseCase
import com.emm.mybest.domain.usecase.photo.ReplacePhotoUseCase
import com.emm.mybest.domain.usecase.photo.SavePhotosUseCase
import com.emm.mybest.domain.usecase.preouting.GetEstimatedOutingCostUseCase
import com.emm.mybest.domain.usecase.preouting.HasDecisionOnUseCase
import com.emm.mybest.domain.usecase.preouting.ObserveContextInputsUseCase
import com.emm.mybest.domain.usecase.preouting.ObserveInstallmentInputsUseCase
import com.emm.mybest.domain.usecase.preouting.ObserveNotSpentThisMonthUseCase
import com.emm.mybest.domain.usecase.preouting.ObserveOutingMonthUseCase
import com.emm.mybest.domain.usecase.preouting.ObserveTonightUseCase
import com.emm.mybest.domain.usecase.preouting.PlanOutingUseCase
import com.emm.mybest.domain.usecase.preouting.PreOutingDecisionUseCases
import com.emm.mybest.domain.usecase.preouting.RecordWonNightUseCase
import com.emm.mybest.domain.usecase.relapse.ObserveRelapsesUseCase
import com.emm.mybest.domain.usecase.relapse.ObserveReturnTimesUseCase
import com.emm.mybest.domain.usecase.reminder.GetInstallmentRemindersUseCase
import com.emm.mybest.domain.usecase.reminder.IsCheckInReminderDueUseCase
import com.emm.mybest.domain.usecase.reminder.IsPhotoReminderDueUseCase
import com.emm.mybest.domain.usecase.reminder.SyncRemindersUseCase
import com.emm.mybest.domain.usecase.summary.ObserveWeekDebtUseCase
import com.emm.mybest.domain.usecase.summary.ObserveWeekMoneyUseCase
import com.emm.mybest.domain.usecase.summary.ObserveWeekOutingsUseCase
import com.emm.mybest.domain.usecase.summary.ObserveWeekRelapsesUseCase
import com.emm.mybest.domain.usecase.summary.ObserveWeeklySummaryUseCase
import com.emm.mybest.domain.usecase.summary.WeeklySummarySections
import com.emm.mybest.domain.usecase.weight.DeleteWeightByDateUseCase
import com.emm.mybest.domain.usecase.weight.GetNearestWeightOnDateUseCase
import com.emm.mybest.domain.usecase.weight.ObserveWeighInTrendUseCase
import com.emm.mybest.domain.usecase.weight.SaveWeightUseCase
import com.emm.mybest.features.capture.presentation.NotificationCaptureUseCases
import com.emm.mybest.features.capture.presentation.NotificationCaptureViewModel
import com.emm.mybest.features.checkin.presentation.CheckInUseCases
import com.emm.mybest.features.checkin.presentation.CheckInViewModel
import com.emm.mybest.features.checkin.presentation.result.OutingResultViewModel
import com.emm.mybest.features.debts.presentation.DebtsUseCases
import com.emm.mybest.features.debts.presentation.DebtsViewModel
import com.emm.mybest.features.goal.presentation.PurchaseGoalUseCases
import com.emm.mybest.features.goal.presentation.PurchaseGoalViewModel
import com.emm.mybest.features.history.presentation.HistoryViewModel
import com.emm.mybest.features.history.presentation.daydetail.PhotoEditor
import com.emm.mybest.features.history.presentation.notes.NoteEditor
import com.emm.mybest.features.home.presentation.HomeUseCases
import com.emm.mybest.features.home.presentation.HomeViewModel
import com.emm.mybest.features.home.presentation.pastoutings.PastOutingsUseCases
import com.emm.mybest.features.more.presentation.MoreViewModel
import com.emm.mybest.features.photo.presentation.ComparePhotosViewModel
import com.emm.mybest.features.photo.presentation.PhotosViewModel
import com.emm.mybest.features.photo.presentation.viewer.PhotoViewerViewModel
import com.emm.mybest.features.preouting.presentation.ChosenLimits
import com.emm.mybest.features.preouting.presentation.PreOutingViewModel
import com.emm.mybest.features.preouting.presentation.cut.CutAndRequestResult
import com.emm.mybest.features.preouting.presentation.cut.OutingResultRequest
import com.emm.mybest.features.preouting.presentation.live.CurrentPrompt
import com.emm.mybest.features.preouting.presentation.live.LiveOutingLog
import com.emm.mybest.features.preouting.presentation.live.LiveOutingPromptRequest
import com.emm.mybest.features.settings.presentation.SettingsViewModel
import com.emm.mybest.features.settings.presentation.backup.BackupFileNames
import com.emm.mybest.features.settings.presentation.backup.BackupTransfer
import com.emm.mybest.features.settings.presentation.goals.GoalEditor
import com.emm.mybest.features.settings.presentation.reminders.ReminderEditor
import com.emm.mybest.features.summary.presentation.SummaryViewModel
import com.emm.mybest.features.weight.presentation.AddWeightViewModel
import com.emm.mybest.ui.theme.WristbandColor
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.datetime.TimeZone
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.module
import kotlin.time.Clock

private const val TAG = "AppModule"
private const val SPACE_TO_RECOVER_BYTES = 1_048_576L

val appModule = module {
    single {
        Room.databaseBuilder(
            androidContext(),
            AppDatabase::class.java,
            AppDatabase.DB_NAME,
        ).withAppMigrations()
            .build()
    }

    single { get<AppDatabase>().dailyWeightDao() }
    single { get<AppDatabase>().progressPhotoDao() }

    single<CoroutineDispatchers> { DefaultCoroutineDispatchers() }

    single { AppDayClock(Clock.System) { TimeZone.currentSystemDefault() } }

    single<WeightRepository> { WeightRepositoryImpl(get(), get()) }
    single<PhotoRepository> { PhotoRepositoryImpl(androidContext(), get(), get()) }
    single<BackupRepository> { BackupRepositoryImpl(androidContext(), get(), get()) }
    single<AppRestarter> { AppRestarterImpl(androidContext(), Handler(Looper.getMainLooper())) }
    single { WorkManager.getInstance(androidContext()) }

    single { get<AppDatabase>().userSetupDao() }
    single { get<AppDatabase>().dailyCheckDao() }
    single<SetupRepository> { SetupRepositoryImpl(get()) }
    single<DailyCheckRepository> { DailyCheckRepositoryImpl(get()) }

    single { get<AppDatabase>().outingDao() }
    single { get<AppDatabase>().wonNightDao() }
    single { get<AppDatabase>().noOutingAnswerDao() }
    single<OutingRepository> { OutingRepositoryImpl(get(), get(), get()) }

    single { get<AppDatabase>().outingExpenseDao() }
    single<OutingExpenseRepository> { OutingExpenseRepositoryImpl(get()) }
    single<OutingTransaction> { OutingTransactionImpl(get()) }
    factory { LogOutingExpenseUseCase(get(), get(), get(), get()) }
    factory { UndoLastOutingExpenseUseCase(get(), get(), get()) }
    factory { CutWristbandUseCase(get(), get(), get(), get()) }
    factory { ObserveLiveOutingUseCase(get(), get(), get()) }
    factory { ObserveMinutesToReturnUseCase(get()) }
    single<NotificationDismissals> { NotificationDismissalsImpl(androidContext(), get()) }
    single<LiveOutingNotifier> {
        LiveOutingNotifierImpl(androidContext(), get()) { WristbandColor.ofOuting(it).fill.toArgb() }
    }
    single { UpdateLiveNotificationUseCase(get(), get(), get()) }
    factory { SyncLiveNotificationUseCase(get(), get()) }
    factory { LogDrinkFromNotificationUseCase(get(), get(), get()) }
    factory { DismissLiveNotificationUseCase(get(), get(), get()) }
    single<ReturnReminderStatuses> { ReturnReminderStatusesImpl(androidContext(), get()) }
    single<ReturnAlarm> { ReturnAlarmImpl(androidContext()) }
    single<ReturnReminderNotifier> {
        ReturnReminderNotifierImpl(androidContext()) { WristbandColor.ofOuting(it).fill.toArgb() }
    }
    single { UpdateReturnReminderUseCase(get(), get(), get(), get(), get()) }
    factory { SyncReturnReminderUseCase(get(), get()) }
    single { OutingResultRequest() }
    single { LiveOutingPromptRequest() }
    factory { LiveOutingLog(get(), get(), get(), get(), CutAndRequestResult(get(), get()), CurrentPrompt()) }

    single { get<AppDatabase>().debtDao() }
    single { get<AppDatabase>().purchaseGoalDao() }
    single<DebtRepository> { DebtRepositoryImpl(get()) }
    single<PurchaseGoalRepository> { PurchaseGoalRepositoryImpl(get()) }

    single { get<AppDatabase>().noteDao() }
    single<NoteRepository> { NoteRepositoryImpl(get()) }
    factory { AddNoteUseCase(get(), get()) }
    factory { UpdateNoteUseCase(get()) }
    factory { DeleteNoteUseCase(get()) }

    single { get<AppDatabase>().notificationCaptureDao() }
    single<NotificationCaptureRepository> { NotificationCaptureRepositoryImpl(get(), androidContext().packageName) }
    single<InstalledAppsRepository> { InstalledAppsRepositoryImpl(androidContext().packageManager, get()) }
    single<NotificationAccessChecker> { NotificationAccessCheckerImpl(androidContext()) }
    factory { CaptureNotificationUseCase(get()) }
    factory { ObserveCaptureOverviewUseCase(get(), get(), androidContext().packageName) }
    factory { ObserveCaptureSummaryUseCase(get()) }
    factory { NotificationCaptureUseCases(get(), get(), get()) }
    viewModel { NotificationCaptureViewModel(get(), get()) }

    factory { ExportDatabaseBackupUseCase(get()) }
    factory {
        RestoreDatabaseBackupUseCase(get(), get(), get()) { Log.e(TAG, "Not forgotten after a restore", it) }
    }

    factory { ObserveCheckWeeksUseCase(get(), get(), get()) }
    factory { ObserveWeekProgressUseCase(get(), get()) }
    factory { ToggleDailyCheckUseCase(get(), get()) }
    factory { PastOutingsUseCases(get(), get(), get(), get(), get()) }
    factory { HomeUseCases(get(), get(), get(), get()) }
    factory { ResolveHomeDestinationUseCase(get(), get(), get()) }
    factory { ObservePastEveningsUseCase(get(), get()) }

    factory { ObserveSetupUseCase(get()) }
    factory { UpdateSetupUseCase(get()) }
    factory { GoalEditor(get(), get()) }
    factory { ReminderEditor(get(), get()) }

    factory { SaveWeightUseCase(get()) }
    factory { DeleteWeightByDateUseCase(get()) }
    factory { ObserveWeighInTrendUseCase(get(), get()) }
    factory { GetNearestWeightOnDateUseCase(get()) }

    factory { SavePhotosUseCase(get()) }
    factory { DeletePhotoUseCase(get()) }
    factory { ReplacePhotoUseCase(get()) }
    factory { ObservePhotosUseCase(get()) }
    factory { GetPhotosOverviewUseCase(get(), get()) }

    factory { GetHistoryUseCase(HistoryBodySources(get(), get()), HistoryNightSources(get(), get()), get()) }
    factory {
        GetLogbookUseCase(
            LogbookSources(
                HistoryBodySources(get(), get()),
                HistoryNightSources(get(), get()),
                get(),
                LogbookMoneySources(get(), get()),
                get(),
                get(),
            ),
        )
    }

    factory { GetEstimatedOutingCostUseCase(get(), get()) }
    factory { ObserveNotSpentThisMonthUseCase(get(), get()) }
    factory { ObserveOutingMonthUseCase(get(), get(), get()) }
    factory { ObserveInstallmentInputsUseCase(get(), get()) }
    factory { ObserveContextInputsUseCase(get(), get(), get()) }
    factory { HasDecisionOnUseCase(get()) }
    factory { PlanOutingUseCase(get(), get(), get()) }
    factory { RecordWonNightUseCase(get(), get(), get(), get()) }
    factory { ObserveTonightUseCase(get(), get()) }
    factory { PreOutingDecisionUseCases(get(), get(), get()) }
    viewModel { PreOutingViewModel(get(), get(), get(), get(), ChosenLimits(get())) }

    single<ArrivalImageFiles> { ArrivalImageFilesImpl(androidContext(), get()) }
    single<PhotoCaptureFiles> {
        PhotoCaptureFilesImpl(androidContext(), PhotoFileNames(Clock.System, TimeZone.currentSystemDefault()), get())
    }

    single { HomeVisibleDestination() }
    viewModel { HomeViewModel(get(), get(), get()) }
    viewModel { AddWeightViewModel(get(), get(), get()) }
    viewModel { PhotosViewModel(get(), get(), get(), get()) }
    factory { PhotoEditor(get(), get()) }
    factory { NoteEditor(get(), get(), get()) }
    viewModel {
        HistoryViewModel(
            get(),
            get(),
            get(),
            get(),
            get(),
            get(),
        )
    }
    viewModel { (beforeId: String, afterId: String) ->
        ComparePhotosViewModel(beforeId, afterId, get())
    }
    viewModel { (initialPhotoId: String) -> PhotoViewerViewModel(initialPhotoId, get(), get()) }
    factory { BackupFileNames(Clock.System, TimeZone.currentSystemDefault()) }
    single { BackupTransfer(get(), get(), get()) }
    viewModel { SettingsViewModel(get(), get(), get()) }

    factory { ObserveDebtListUseCase(get(), get()) }
    factory { ObserveDebtSummaryUseCase(get()) }
    factory { SaveDebtUseCase(get()) }
    factory { MarkInstallmentPaidUseCase(get(), get()) }
    factory { DebtsUseCases(get(), get(), get(), get()) }
    viewModel { DebtsViewModel(get()) }

    factory { ObserveGoalProgressUseCase(get()) }
    factory { SavePurchaseGoalUseCase(get()) }
    factory { AddGoalContributionUseCase(get(), get()) }
    factory { KeepOutingLeftoverUseCase(get(), get()) }
    factory { ObserveOutingLeftoverUseCase(get(), get()) }
    viewModel { MoreViewModel(get(), get(), get()) }
    factory { PurchaseGoalUseCases(get(), get(), get(), get(), get()) }
    viewModel { PurchaseGoalViewModel(get()) }

    factory { ObserveRelapsesUseCase(get(), get()) }
    factory { ObserveReturnTimesUseCase(get(), get(), get()) }

    factory { ObserveCheckInTaskUseCase(get(), get(), get()) }
    factory { SaveCheckInUseCase(get()) }
    factory { RecordUnplannedOutingUseCase(get()) }
    factory { RecordNoOutingUseCase(get()) }
    factory { ObserveOutingResultUseCase(get(), get(), get(), get()) }
    factory { CheckInUseCases(get(), get(), get(), get()) }
    viewModel { CheckInViewModel(get()) }
    viewModel { (outingId: Long) -> OutingResultViewModel(outingId, get(), get(), get(), get()) }

    factory { ObserveWeekOutingsUseCase(get()) }
    factory { ObserveWeekRelapsesUseCase(get(), get()) }
    factory { ObserveWeekDebtUseCase(get(), get()) }
    factory { ObserveWeekMoneyUseCase(get(), get(), get()) }
    factory { WeeklySummarySections(get(), get(), get(), get(), get()) }
    factory { ObserveWeeklySummaryUseCase(get()) }
    viewModel { SummaryViewModel(get(), get()) }

    single<CoroutineScope>(named(APP_SCOPE_NAME)) {
        val handler = CoroutineExceptionHandler { _, error -> Log.e(TAG, "Unhandled error in the app scope", error) }
        CoroutineScope(SupervisorJob() + get<CoroutineDispatchers>().default + handler)
    }
    single { ReminderWorkScheduler(get(), get(), Clock.System) { TimeZone.currentSystemDefault() } }
    single { ReminderNotifier(androidContext()) }
    single<PreOutingReminderScheduler> { PreOutingReminderSchedulerImpl(get()) }
    single<CheckInReminderScheduler> { CheckInReminderSchedulerImpl(get()) }
    factory { WeekendReminderSchedulers(get(), get()) }
    single<WeightReminderScheduler> { WeightReminderSchedulerImpl(get()) }
    factory { ReminderSchedulers(get(), get(), get()) }
    single { ReminderRecovery { androidContext().noBackupFilesDir.usableSpace >= SPACE_TO_RECOVER_BYTES } }
    factory {
        SyncRemindersUseCase(get(), get(), get(), { TimeZone.currentSystemDefault() }) {
            Log.e(TAG, "A reminder could not be synced", it)
        }
    }
    factory { IsPhotoReminderDueUseCase(get(), get(), get()) }
    factory { IsCheckInReminderDueUseCase(get(), get()) }
    single<DebtReminderScheduler> { DebtReminderSchedulerImpl(get()) }
    factory { GetInstallmentRemindersUseCase(get(), get()) }
}
