# QA

Manual test cases for the app, run on an emulator.

| File | Holds |
|---|---|
| [emulator.md](emulator.md) | How to install, move the clock, fire reminders, capture notifications and load data |
| [smoke.md](smoke.md) | P0 cases for a new build, and the R regression pass |
| [suite-a-weekend.md](suite-a-weekend.md) | Outings, won nights, check-ins, relapses, weekly summary |
| [suite-b-money.md](suite-b-money.md) | Setup, debts, purchase goal, backup |
| [suite-c-body.md](suite-c-body.md) | Daily checks, weigh-ins, photos, calendar, capture, reminder settings |

Start with the smoke cases. The three suites use separate data, so they can run in parallel with one emulator each.

## How to read a case

- **ID**: permanent. Never reuse or renumber one.
- **P**: P0 blocks a release, P1 major, P2 normal, P3 minor.
- **Type**: F functional, E edge, N negative, R regression, X cross-cutting.
- **Pre**: what must be true first. `K3` is a [clock preset](emulator.md#clock-presets), `S-A1` a [seed](emulator.md#seeds), `FX-AW` a [fixture](emulator.md#fixtures), and a case ID means "right after that case". Without a seed, use the base seed of the suite.
- **Steps**: "home" is the list of past outings; when the app opens on something else, "Ir al inicio" or Back shows it. A screen of Más named without a path opens from there. `W2` is a [reminder method](emulator.md#reminders), `N1` a [notification source](emulator.md#notification-capture).
- **Expected**: facts seen on screen. Spanish copy is quoted from `app/src/main/res/values/strings.xml`. `§n` is a section of the [PRD](../PRD.md).
- **Ev**: the screenshot to take, saved as `<ID>-<sha>.png`, where the SHA is the short commit of the build. "—" means none.

File a failure as an issue titled `[QA <case ID>] <symptom>` with the label `needs-triage`.

When the app changes on purpose, change the expected result in the same pull request.
