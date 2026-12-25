# Design system: Atelier Dark

Dark only, editorial. Bone text on near-black, serif numbers, mono micro labels, hairline rules, square corners and one sage accent.

The code is the source for every value. This file says what each token and component is for. The rules for writing UI are in [`.claude/rules/ui.md`](../.claude/rules/ui.md).

## Principles

- **One dark scheme.** `AtelierTheme` always applies the same colors; there is no light theme.
- **Hierarchy from opacity.** Text is bone at different strengths, not different hues.
- **Sage is the only accent.** It marks what is done, kept or selected, and the main action of a screen. Never use it for a problem.
- **Error always comes with words.** It marks broken limits, relapses, invalid input and destructive actions, with text next to it. The calendar marks are the exception; they have a legend.
- **Staying in comes first.** On the pre-outing screen "Me quedo" is the filled button and "Salgo" the outlined one.
- **Hairlines and square corners.** Dividers are 1 dp and every Material shape has a 0 dp radius. Two components differ: `HSwitch` is a pill, and the time picker has a rounded selection band and a shadow.

## Color

Tokens are in `ui/theme/AtelierColors.kt`; `ui/theme/Theme.kt` maps them to the Material roles. Paths are relative to `app/src/main/kotlin/com/emm/mybest/`.

| Token | Use |
|---|---|
| `AtelierInk` | Primary text |
| `AtelierInkSecondary` | Secondary text |
| `AtelierInkTertiary` | Tertiary text, inactive icons, outlines |
| `AtelierInkMuted` | Future days, faint borders |
| `AtelierHairline` | Dividers |
| `AtelierBackground` | Page |
| `AtelierBackgroundSheet` | Time picker, one step above the page |
| `AtelierBackgroundElevated` | Bottom sheets, dialogs, snackbars |
| `AtelierDone` | The accent |
| `AtelierWarm` | Won nights, relapse labels in the Logbook, and calls to set something |

The error color is private to `Theme.kt`: use `MaterialTheme.colorScheme.error`.

## Type

Instrument Serif for numbers and headlines, Geist for copy, Geist Mono for uppercase micro labels. The full scale is in the KDoc of `ui/theme/Type.kt`.

## Components

In `ui/components/`:

| Composable | Purpose |
|---|---|
| `AtelierAppBar` | Top app bar |
| `HButton`, `HIconButton` | Buttons; `ButtonVariant` picks the look, `HButton` has a loading state |
| `HInput` | Text field with label, helper and error text |
| `HSwitch` | Toggle |
| `HAlertDialog` | Confirm or cancel; `isDangerous` makes the confirm button red |
| `HBottomSheet` | Modal bottom sheet |
| `HSnackbarHost`, `HSnackbar` | Snackbars |
| `HBottomNavigationBar` | The four tabs. The labels share one size and shrink together until all fit on one line |
| `LimitRow`, `LimitInput`, `LimitTimeValue` | Rows for money, drinks and return time, in the pre-outing and the check-in |
| `LimitOutcomeState.message()` | The sentence for a kept or exceeded limit |
| `ReminderTimePickerDialog` | Time picker, used for reminders and return times |
| `rememberPhotoCameraHandler` | Camera permission and capture, shared by Photos and Historia |

In `ui/components/atelier/`:

| Composable | Purpose |
|---|---|
| `MicroLabel` | Mono label. Pass text that is already uppercase; `MicroLabelTone` picks the color |
| `DisplayNumber` | Serif number with tabular digits |
| `Hairline` | 1 dp divider |
| `CompletionCheck` | Done or not-done box |
| `AtelierCaret` | Decorative chevron |

### Time picker

Two behaviors in `ReminderTimePickerDialog.kt` are easy to break:

- The selected value is the row nearest the center of the wheel, not the first visible one.
- While a tap scrolls the wheel, the rows that pass the center are ignored. Otherwise they would overwrite the tapped value.

## Splash and system bars

`res/values/themes.xml` and `res/values-night/themes.xml` set a black window, black system bars and light icons, so the app never flashes white at launch.
