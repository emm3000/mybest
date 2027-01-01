# Architecture

How the code is organized and how data moves through it. One Gradle module (`app`), Jetpack Compose, Room, WorkManager and Koin.

The rules for writing code (what each layer may import, the State / Intent / Effect contract, dependency injection) are in [`.claude/rules/architecture.md`](../.claude/rules/architecture.md). What each screen does is in [`FEATURES.md`](FEATURES.md).

## Packages

Paths are relative to `app/src/main/kotlin/com/emm/mybest/`.

| Package | Holds |
|---|---|
| `features/<name>/presentation/` | One folder per screen or tab: composables, ViewModel, `State`, `Intent`, `Effect`, and the mapping from domain models to state |
| `domain/models/` | Plain Kotlin models with their own small rules (`Debt`, `Outing`, `Setup`) |
| `domain/outing/` | The live outing with its expenses, how it is found, and the contract that stores them |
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

Navigation 3, in `core/navigation/`. `Screen` lists every destination, `AppNavigation` maps each one to its composable, and `AppRoot` shows onboarding until it is completed.

Each back stack entry has its own saved state and ViewModel store, so a ViewModel lives as long as its entry.

A notification or launcher shortcut starts `MainActivity` with an action from `NavigationActions.kt`. `LaunchActionRule` picks the screen and makes sure an action runs once.

## Time

Every record belongs to an app day that runs from 05:00 to 05:00 ([ADR 0003](adr/0003-app-day-ends-at-5am.md)). `AppDayClock` gives the current app day and emits again when it changes. It also gives the current minute for the countdown of the live outing. Its waits do not count the time the phone sleeps, so `MainActivity` and Diario tell it when the app is back in the foreground. The other cutoffs are next to it in `core/datetime/`: morning ends at 12:00 and evening starts at 18:00.

## Persistence

| Data | Where |
|---|---|
| All records | Room database `my_best_db`, tables below |
| Photos | JPEG files in the app's `files/photos/`; `progress_photo` keeps the address of each file |
| Onboarding finished | DataStore file `user_preferences` |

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

## Notification capture

`NotificationCaptureService` receives every posted notification and hands it to `CaptureNotificationUseCase`, which keeps those from the selected apps. They are stored unmodified and nothing parses them ([ADR 0002](adr/0002-capture-notifications-now-parse-later.md)).

## Backup

`BackupRepositoryImpl` copies the database file out and back in. An export looks at the chosen document before writing: it refuses one with content, reports success only once the bytes are on disk, and after a failure it deletes only one it saw empty. A restore works on a private copy in the cache. It accepts schema versions from `AppDatabase.V1_SCHEMA_VERSION` to the current one: `migrateBackupCopy` takes an older copy through `withAppMigrations()`, and a copy that cannot be migrated is not imported. Only when the copy passes `PRAGMA integrity_check` and has the current version and identity does the restore close the database, swap the file and relaunch the app, because the open connection cannot be reused.
