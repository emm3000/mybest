# Architecture

How the code is organized and how data moves through it. One Gradle module (`app`), Jetpack Compose, Room, WorkManager and Koin.

The rules for writing code (what each layer may import, the State / Intent / Effect contract, dependency injection) are in [`.claude/rules/architecture.md`](../.claude/rules/architecture.md). What each screen does is in [`FEATURES.md`](FEATURES.md).

## Packages

Paths are relative to `app/src/main/kotlin/com/emm/mybest/`.

| Package | Holds |
|---|---|
| `features/<name>/presentation/` | One folder per screen: composables, ViewModel, `State`, `Intent`, `Effect`, and the mapping from domain models to state |
| `domain/models/` | Plain Kotlin models with their own small rules (`Debt`, `Outing`, `Setup`) |
| `domain/outing/` | The live outing with its expenses, how it is found, and the contracts that store them and show its notification |
| `domain/usecase/<name>/` | One class per rule or action. Setup and backup use cases sit directly in `domain/usecase/` |
| `domain/repository/` | The contracts that `data/` implements |
| `data/` | Repository implementations, the Room database, backup, WorkManager reminders and the notification listener |
| `core/` | App-day clock, money, coroutine and flow helpers, notification channels, permission rule |
| `core/navigation/` | The navigation graph. It is the one part of `core/` that imports `features/` |
| `ui/` | Theme and shared components, see [the design system](DESIGN_SYSTEM.md) |
| `di/AppModule.kt` | Every binding |

## How a screen gets its data

The flow is one way. A tap becomes an `Intent`; the ViewModel calls a use case; the use case writes through a repository; Room emits the changed rows as a `Flow`; the use cases that observe them recompute; the ViewModel maps the result to a new `State`. Screens never ask for a reload.

The [README](../README.md#one-tap-from-the-screen-to-the-database) follows one tap through the real files.

One-shot events, such as a snackbar or opening another screen, are `Effect`s.

## Navigation

Navigation 3, in `core/navigation/`. `Screen` lists every destination and `AppNavigation` maps each one to its composable.

There is one back stack, and the home is always its first entry. `Navigator` is the only code that changes it. A tap names the screen it was made on, so two quick taps never open two screens. `ScreenStack` ignores touches for as long as a double tap takes after a screen opens, or after the home changes what it shows, so the second tap never acts on the new screen and no screen needs a guard of its own.

Each back stack entry has its own saved state and ViewModel store, so a ViewModel lives as long as its entry.

A notification or launcher shortcut starts `MainActivity` with an action from `NavigationActions.kt`. `LaunchActionRule` picks the screen and makes sure an action runs once. It opens nothing when the home already shows that screen. It also picks the panel or the cut that an action of the live notification opens.

An effect is lost when its screen is gone. Four one-shot events cross that gap as a `PendingRequest`, which waits until a screen serves it: the result after a cut, which the root of the app opens because the saved check-in takes the live outing off the home; the result after a check-in, which its ViewModel holds so that a rotation during the save does not lose it, and drops if the form was closed before the save ended; the prompt of a launch action, which the live outing opens once it is on screen; and the result of an import or export, which `BackupTransfer` holds until Ajustes is on screen or another one starts.

## Time

Every record belongs to an app day that runs from 05:00 to 05:00 ([ADR 0003](adr/0003-app-day-ends-at-5am.md)). `AppDayClock` gives the current app day and emits again when it changes. It also gives the current minute for the countdown of the live outing. Its waits do not count the time the phone sleeps, so `MainActivity` and the home tell it when the app is back in the foreground. The other cutoffs are next to it in `core/datetime/`: morning ends at 12:00 and evening starts at 18:00.

## Persistence

| Data | Where |
|---|---|
| All records | Room database `my_best_db`, tables below |
| Photos | JPEG files in the app's `files/photos/`; `progress_photo` keeps the address of each file |
| The outing whose notification was dismissed | Preferences file of `NotificationDismissalsImpl`. It is not a record of the user, so it is not in the database or its backup |
| Whether the return reminder of an app day is pending or shown | Preferences file of `ReturnReminderStatusesImpl`, outside the database and its backup for the same reason |

| Table | Holds |
|---|---|
| `user_setup` | One row with goals, limits, targets and reminder times |
| `daily_check` | One mark per app day and check |
| `outing` | Outings with their limits and check-in; one per app day |
| `outing_expense` | What was spent during a live outing, one row per amount, marked as a drink or not |
| `won_night` | Nights the user stayed in, with the estimate of that moment |
| `no_outing_answer` | "I stayed in" answers from the check-in |
| `debt`, `debt_payment` | Debts, and the installments marked paid per month |
| `purchase_goal`, `goal_contribution` | The goal and its contributions; the one made from the leftover of an outing names that outing, and no outing is named twice |
| `daily_weight` | One weigh-in per app day |
| `progress_photo` | Trunk and face photos |
| `note` | Logbook notes |
| `capture_app`, `captured_notification` | Apps to capture, and what was captured |

Money is stored in cents and times in minutes since midnight. The Logbook has no table: `GetLogbookUseCase` merges the other ones.

Version 10 is the v1 schema. Only older databases are recreated; every later change has a migration in `data/RoomMigrations.kt`. How to change the schema: [`.claude/rules/room.md`](../.claude/rules/room.md).

## Reminders

1. `MyBestApp` starts `SyncRemindersUseCase`, which watches the reminder times in the setup.
2. When a time changes it calls a scheduler: the contract is in `domain/reminder/`, the WorkManager version in `data/reminder/`.
3. When the work runs, the worker posts the notification. The check-in, debt and photo reminders first ask a use case in `domain/usecase/reminder/` whether they still apply.
4. After showing it, the worker asks `ReminderWorkScheduler` for its next date: the next time the hour of Ajustes comes round, in the time zone of the phone. `ReminderHour` computes it from the local day and hour, so neither a late run nor daylight saving moves it.

WorkManager alone would count one period from the end of each run, and every delay would stay. That is the date a run keeps when it fails before step 4 ends. So each sync compares the stored date with the hour:

- A reminder that is due or running is left alone: its own run sets the next date.
- A date less than a minute after its hour is on time and stays, because Ajustes has no seconds. Any other goes back to the first hour since the last run. If that hour has passed, the reminder was missed and it is shown now.
- A date set in another time zone moves to the next time the hour comes round in the current one.

The sync runs when the process starts, when a time changes, and when the app comes to the front in another time zone. A change of zone also starts a dead process, because `OutingNotificationReceiver` hears it. WorkManager never starts a reminder less than 15 minutes after its last run: when the hour comes sooner than that, only that run is late.

`MyBestApp` gives WorkManager its `Configuration`, and the manifest removes the default initializer. WorkManager then starts when `SyncRemindersUseCase` or a system job first asks for it, always after Koin. If its start-up check finds the disk full, the failure is logged and the process goes on. `DiskFailureReportingExecutor` does the same for a system job that starts with the disk full, which that check does not cover. Either one can leave reminders without a system job while the database of WorkManager still says that they are scheduled.

So both failures request a `ReminderRecovery`, and so does a sync that cannot enqueue a reminder, cannot cancel one or cannot read the setup. It starts when `MainActivity` comes to the front with space to write, and `SyncRemindersUseCase` then starts over: a reminder that is still in the database gets its system job back with the date a sync would leave it, one that is not there is scheduled from now, and one that is off is cancelled. Without a request and in the same time zone, coming to the front does nothing.

Every reminder, the return reminder included, is posted with `notifyInItsOwnGroup`: in a group of its own, followed by a summary with the same content, which alerts nothing. The summary has the id of its reminder plus a tag, and no reminder has a tag, so neither can take the place of another.

- Without that, Android 16 puts the notifications of an app that have no group, or a group without a summary, in one group of the system, whose tap only opens the app. One without a group is also silenced when another notification of MyBest is already in the shade, because then it is grouped before it sounds.
- Six of these groups at once are still joined by Android 16, some seconds after they arrive. By then they have alerted, and the row of each one still opens its screen, but a tap on the closed group opens only the app.

The return reminder is the exception in how it is scheduled: it happens once, at an exact moment of an outing, so it uses `AlarmManager` and not WorkManager.

- `UpdateReturnReminderUseCase` decides everything from the stored outing: it sets the alarm, shows the reminder when it is due, or withdraws both when no outing is live. Every event runs the same update: its own alarm, a change of the live outing (`SyncReturnReminderUseCase`), and the system events that `OutingNotificationReceiver` hears.
- The alarm is inexact and allowed in Doze, so it needs no permission. Android may deliver such an alarm late in proportion to its wait, up to an hour. So the update sets it for half of the time left, and again each time it fires, until the wait is short enough.
- `ReturnReminderStatusesImpl` keeps in a preferences file whether the reminder of an app day is pending or shown. Shown means it is never repeated, also when the clock moves back. Pending tells a reminder missed with the phone off, which is still shown, from an outing planned too late for one. [A restore](#backup) forgets it.
- If the outing cannot be read while its reminder is pending, the update sets a near alarm to try again, so one failed read does not lose the reminder.
- Android keeps the alarms of an app through its update, and drops them on a reboot and on a force-stop. After a force-stop the reminder is scheduled again when the app is opened.

## Live notification

- `MyBestApp` starts `SyncLiveNotificationUseCase`, which follows the live outing while the process is alive. `UpdateLiveNotificationUseCase` is the only one that shows or removes the notification: it reads the stored outing each time and runs one update at a time, so an old amount never covers a newer one. It also remembers the outing on which a drink failed, because the process that the tap starts updates the same outing right after and would cover the failure.
- The drink action and the dismissal are broadcasts to `OutingNotificationReceiver`, so they work with the process dead. It holds the broadcast with `goAsync` until the write and the new notification are done. The actions that open the app are activity intents, because Android does not let a receiver start an activity.
- At 05:00 the system removes the notification by itself, through `setTimeoutAfter`: no alarm and no process are needed. That removal also sends the dismissal, so the dismissal names the app day of its own outing.
- A reboot and an app update remove every notification. The same receiver hears both and runs the update, so the live one returns unless it was dismissed.
- That removal at 05:00 counts elapsed time, so the receiver also hears a change of clock or time zone and runs the update with the new 05:00. `AppDayClock` reads the time zone each time, because the process can outlive a change.
- A drink from the notification does not pass through the screen. `LogOutingExpenseUseCase` and `CutWristbandUseCase` each run in one `OutingTransaction`, so a drink is either counted by the cut or refused.

## Notification capture

`NotificationCaptureService` receives every posted notification and hands it to `CaptureNotificationUseCase`, which keeps those from the selected apps. They are stored unmodified and nothing parses them ([ADR 0002](adr/0002-capture-notifications-now-parse-later.md)). `NotificationCaptureRepositoryImpl` leaves MyBest out of the selected apps, so a row of it in `capture_app` stores nothing and is not counted.

## Backup

`BackupRepositoryImpl` copies the database file out and back in. An export looks at the chosen document before writing: it refuses one with content, reports success only once the bytes are on disk, and after a failure it deletes only one it saw empty. A restore works on a private copy in the cache. It accepts schema versions from `AppDatabase.V1_SCHEMA_VERSION` to the current one: `migrateBackupCopy` takes an older copy through `withAppMigrations()`, and a copy that cannot be migrated is not imported. Only when the copy passes `PRAGMA integrity_check` and has the current version and identity does the restore close the database, swap the file and relaunch the app, because the open connection cannot be reused.

- `BackupTransfer` is one per process and runs one import or export at a time. What it started goes on when the user leaves Ajustes, and its result waits until Ajustes is on screen, where it is told once. That result lives in memory: if the app relaunches or its process dies first, it is lost. After a swap it starts nothing else, because the process is about to end.
- Between the swap and the relaunch the user reads the result, and the database is closed: whatever reads it fails. From the moment the result is announced, `AppRestarterImpl` logs that failure and relaunches at once. In the milliseconds before it, the failure still closes the app.
- When a backup replaced the database, `RestoreDatabaseBackupUseCase` forgets the dismissed live notification and the status of the return reminder, because they belong to an outing that is gone. One that cannot be forgotten is logged and does not stop the relaunch. `DismissLiveNotificationUseCase` stores a dismissal only if it can read a live outing of that day, so swiping the old notification away after the swap stores nothing.
