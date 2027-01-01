# MyBest

A personal Android app for one person who wants to break a weekend chain: going out, drinking, overspending and losing the week that follows.

Before a night out it shows what the night costs in terms of the next debt installment and the thing they are saving for. The next morning it asks how it went. During the week it tracks gym, diet, English and alcohol with one tap each.

It is an Android phone app with a Spanish interface and amounts in soles. All data stays on the device: there is no account and no server.

## Build, test and run

You need JDK 17 and the Android SDK. Run everything from the repository root.

```sh
./gradlew :app:installDebug                      # build and install on a connected device or emulator
./gradlew :app:testDebugUnitTest                 # unit tests
./gradlew :app:detekt                            # static analysis; it may reformat files
./gradlew :app:compileDebugAndroidTestKotlin     # check that the device tests compile
./gradlew :app:connectedDebugAndroidTest         # run the device tests
./gradlew :app:assembleQa                        # signed like a release, without minification
```

A pull request must pass Detekt, the unit tests, the device-test compile, a debug build and the tests of `scripts/`. A push to `main` builds the release APK and sends it through Firebase App Distribution.

Signing is optional for local work: without `keystore.properties` the builds use the debug key.

## Where to look

Code paths start at `app/src/main/kotlin/com/emm/mybest/`.

| Looking for | Go to |
|---|---|
| A screen, its state and its ViewModel | `features/<name>/presentation/` |
| A business rule | `domain/usecase/`, `domain/models/` |
| The database, reminders, backup, notification capture | `data/` |
| Which screen opens when | `core/navigation/`, `domain/usecase/home/` |
| What counts as "today" | `core/datetime/` |
| Shared components and theme | `ui/` |
| How the pieces are wired | `di/AppModule.kt` |
| Text shown to the user | `app/src/main/res/values/strings.xml` |
| Unit tests and device tests | `app/src/test/kotlin/`, `app/src/androidTest/kotlin/` |
| Database schema of each version | `app/schemas/` |
| Dependency versions | `gradle/libs.versions.toml` |

## One tap, from the screen to the database

Marking "Gym" as done on the Diario tab:

1. `features/home/presentation/checks/CheckTickets.kt`: the ticket is tapped.
2. `features/home/presentation/HomeLazyItems.kt`: the tap becomes `HomeIntent.ToggleDailyCheck`.
3. `features/home/presentation/HomeViewModel.kt`: `onIntent` calls the use case with the current app day.
4. `domain/usecase/dailycheck/ToggleDailyCheckUseCase.kt`: refuses "No tomo" once an outing of the day was closed with a drink, and otherwise toggles the mark.
5. `domain/repository/DailyCheckRepository.kt`: the contract, implemented by `data/DailyCheckRepositoryImpl.kt`.
6. `data/entities/DailyCheckDao.kt`: stores the mark in the `daily_check` table, or deletes it if it was already there.

The way back needs no extra call. The same DAO emits the changed rows, `ObserveCheckWeeksUseCase` passes them on, `HomeViewModel` builds a new `HomeState`, and `HomeScreen.kt` redraws.

Every screen works this way.

## Read next

1. [GLOSSARY.md](GLOSSARY.md): the words used in the code and the docs, such as outing, won night and app day.
2. [docs/PRD.md](docs/PRD.md): why the app exists and the rules it must keep.
3. [docs/FEATURES.md](docs/FEATURES.md): what each screen does today.
4. [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md): how the code is organized and how data flows.

When you need them: [docs/DESIGN_SYSTEM.md](docs/DESIGN_SYSTEM.md) for UI work, [docs/adr/](docs/adr/) for past decisions, [docs/qa/](docs/qa/README.md) for manual testing, and [docs/agents/](docs/agents/multi-session.md) with [CLAUDE.md](CLAUDE.md) for working with Claude Code.
