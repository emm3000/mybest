---
paths:
  - "**"
---

# Evidence per change

Report what you ran and its result. "Should work" is not evidence, and a step you skipped is named as skipped.

| Changed | Evidence before the PR |
|---|---|
| Any Kotlin or Gradle file | The gate of `CLAUDE.md`, green |
| A rule, a use case, a ViewModel | The new test's red run and its green run, quoted in the PR |
| A pure refactor | No test removed and no assertion changed except for renames |
| A screen or shared component | Screenshots of every affected screen (`docs/agents/peer.md`) |
| Room schema | The new file in `app/schemas/` and a migration test from the previous version |
| `di/AppModule.kt` | The app starts and the affected screen opens. Device tests cover only part of the graph: `OutingGraphTest` resolves some use cases, and `FirstLaunchTest` opens the home, the weigh-in and the debts |
| Reminders, capture, backup | The matching case in `docs/qa/`, run on an emulator |
| `scripts/` | `scripts/test-mybest` exits 0 |
| Only `.md` files | Every path, name and link exists |

While iterating, run only the tests the change touches: `./gradlew :app:testDebugUnitTest --tests "<package>.*"`. The full gate runs before each commit that changes code.
