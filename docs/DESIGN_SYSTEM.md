# Design system

The app has two looks, both dark.

| Look | Screens |
|---|---|
| [Wristband](#wristband-look) | The home, the limits screen, the live outing and the result of an outing |
| Atelier Dark | Every other screen, among them Más, Resumen and the check-in form, also when the app opens on one of them |

The code is the source for every value. This file says what each token and component is for. The rules for writing UI are in [`.claude/rules/ui.md`](../.claude/rules/ui.md).

`AtelierTheme` wraps the whole app and always applies the same colors; there is no light theme.

## Atelier Dark

Editorial. Bone text on near-black, serif numbers, mono micro labels, hairline rules, square corners and one sage accent. The principles, color, type and components in this section are for this look. The Wristband screens share two things with it: the snackbar (`HSnackbarHost`, in these colors) and Geist.

### Principles

- **Hierarchy from opacity.** Text is bone at different strengths, not different hues.
- **Sage is the only accent.** It marks what is done, kept or selected, and the main action of a screen. Never use it for a problem.
- **Error always comes with words.** It marks broken limits, relapses, invalid input and destructive actions, with text next to it. The calendar marks are the exception; they have a legend.
- **Hairlines and square corners.** Dividers are 1 dp and every Material shape has a 0 dp radius. Two components differ: `HSwitch` is a pill, and the time picker has a rounded selection band and a shadow.

### Color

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
| `AtelierBackgroundElevated` | Dialogs, snackbars and `HBottomSheet` by default. The sheets of Historia use the page color |
| `AtelierDone` | The accent |
| `AtelierWarm` | Won nights, relapse labels in the Logbook, calls to set something, and "Ir al inicio" |

The error color is private to `Theme.kt`: use `MaterialTheme.colorScheme.error`.

### Type

Instrument Serif for numbers and headlines, Geist for copy, Geist Mono for uppercase micro labels. The full scale is in the KDoc of `ui/theme/Type.kt`.

### Components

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
| `LimitRow`, `LimitInput`, `LimitTimeValue` | Rows for money, drinks and return time, in the check-in |
| `LimitOutcomeState.message()` | The sentence for a kept or exceeded limit |
| `ReminderTimePickerDialog` | Time picker, used for reminders and return times |
| `rememberPhotoCameraHandler` | Camera permission and capture, shared by Photos and Historia |

In `ui/components/atelier/`:

| Composable | Purpose |
|---|---|
| `MicroLabel` | Mono label. Pass text that is already uppercase; `MicroLabelTone` picks the color |
| `DisplayNumber` | Serif number with tabular digits |
| `Hairline` | 1 dp divider |
| `AtelierCaret` | Decorative chevron |

#### Time picker

Two behaviors in `ReminderTimePickerDialog.kt` are easy to break:

- The selected value is the row nearest the center of the wheel, not the first visible one.
- While a tap scrolls the wheel, the rows that pass the center are ignored. Otherwise they would overwrite the tapped value.

## Wristband look

The look of the outing flow: one loud color on its own dark ground, a wide display font and woven material.

Tokens, in `ui/theme/`:

| Token | Use |
|---|---|
| `WristbandColor` | The five colors of an outing. `fill` is the wristband, the material and the main button; `ground` is the screen behind them. `ofOuting` picks one from the outing number, so two outings in a row never share a color |
| `WristbandInk` | Text and lines printed on a `fill` color. Text on a `ground` is white. A screen filled with a `fill` color also needs dark status bar icons |
| `WristbandWhite` | The band of a won night, which has no wristband and so no color of its own |
| `WristbandType.title` | The question or statement that opens a screen |
| `WristbandType.lead` | The line above a fitted number, or the one sentence that matters |
| `WristbandType.body`, `WristbandType.label` | Copy, and short labels or quiet actions |
| `WristbandType.button` | The text of `WristbandButton` |
| `WristbandType.value` | A limit the user is choosing, such as drinks or return time |
| `WristbandType.print` | Small uppercase text printed on a wristband. The caller sets its size |
| `WristbandType.number` | A number that fills the width: the longer it is, the narrower the font. Use it through `FittedNumber` |

Title, button, value, print and number use Anybody, a variable font (`res/font/anybody.ttf`, license in `assets/licenses/anybody-ofl.txt`). Lead, body and label use Geist.

Components, in `ui/components/wristband/`:

| Composable | Purpose |
|---|---|
| `Wristband` | The outing as an object: its number, the return time and one tab per drink left. The caller picks its end, `WristbandEnd`: clean, a straight cut, or torn, an uneven edge with a pale border. Each tab that is torn while the wristband is on screen falls once; a tab that comes back does not. It reads the drinks left and the return time aloud. With a `WristbandCut` it can be cut in two. Its text ignores the font scale because its height is fixed |
| `WristbandCut` | The state of a cut: how deep it is, how far apart the halves are and how much of the screen the color covers. The caller sends it the drag and the release, or finishes it at once for TalkBack. It reports the cut once, when the animation ends; `reset` makes the wristband whole again |
| `FittedNumber` | One amount on one line, as large as the width allows. It ignores the font scale because it is sized to the width. While an amount rolls, `sizedFor` holds the longest text, so the size does not jump |
| `WristbandButton` | The main actions; the caller picks both colors |
| `QuietButton` | The secondary action below them, text only |
| `Modifier.wristbandMaterial` | The woven wristband color as the background of a card or a whole screen |
| `Modifier.perforatedTop`, `Modifier.perforatedStart` | The dashed line where a ticket tears. Given the color of the ground, `perforatedTop` also punches a half circle at each end |

The cut is the one gesture that closes an outing. The wristband slides until its cutting line is centered, and the scissors follow the finger down. The phone ticks along the way and confirms at the end. Then the halves fall, and the wristband color floods the screen and becomes the ground of the result, which opens with no transition of its own. With animations off in the system, the cut goes straight to the result.

In `ui/components/ticket/`:

| Composable | Purpose |
|---|---|
| `LimitsTicket` | The ticket where the user sets money, drinks and return time. The caller owns the drinks and the return time and answers each step down or up. The ticket owns the money: it starts at `initialMoney`, moved to the nearest step, and `onMoneyChange` reports that first amount and every later one |
| `MoneyCell` | The money dial: the amount under the needle of a ruler, in fixed steps between two ends, both set in `MoneyDial`. The user drags the ruler; TalkBack sets it as a progress bar |
| `CheckTicket` | One daily check as a small ticket: a tap punches today, and the week shows as seven marks from Monday to Sunday, with today as a ring until it is done. The caller passes the color behind it, which shows through the holes, and one name size for all the tickets of a row. With an `offReason` it is dimmed and cannot be tapped. TalkBack reads the name, that reason, the days done this week and the state |
| `LimitStepper` | One limit with its two buttons. The caller says what each button does, and TalkBack announces each new value. Its value follows the font scale and shrinks only when it does not fit |

In `ui/components/pastouting/`, for the list of past outings:

| Composable | Purpose |
|---|---|
| `PastOutingBand` | One past outing as a strip that opens it. The caller passes the highest spend shown, which sets the length, and the end: torn when the outing is a relapse. Color, tilt and edge come from the outing number, so they never change. Bands stack without spacing and overlap a little. The text ignores the font scale, as in `Wristband` |
| `WonNightBand` | A won night in the same list: white, short, with a clean end, and not a button |
| `PastOutingsEmptyState` | What the list shows with nothing in it: the promise of the app around a sample wristband, and a paragraph that follows the font scale. The caller scrolls it, and can move the sample wristband apart from the words with `wristbandModifier` |

## Splash and system bars

`res/values/themes.xml` and `res/values-night/themes.xml` set a black window, black system bars and light icons, so the app never flashes white at launch.
