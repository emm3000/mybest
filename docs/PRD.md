# MyBest: win the weekend

Why the app exists, what it covers and the rules it must keep. What each screen does is in [`FEATURES.md`](FEATURES.md). Terms are in [`GLOSSARY.md`](../GLOSSARY.md). Test cases cite the numbered sections as `§n`, so never renumber them.

## Problem

The owner works a regular week but goes out to a night club on Friday or Saturday. The night follows a chain: going out, drinking, spending with no control (Yape, Plin, credit cards), next-day regret about money and debts, diet and gym lost for the following days, "start again on Monday".

The strongest pain is **money regret**: what could have been bought or paid instead of one night. Body goals, English study for a better-paid job and alcohol control all depend on breaking the same chain.

## Goal

Break the weekend chain using money as the motivator, and make returning after a relapse fast instead of punishing it.

One user, the owner. One Android device, Spanish (Peru), soles (PEN).

## Principles

- Logging any item takes at most 5 seconds; the next-day check-in about 10.
- No punishing streaks. Measure the time to return after a relapse ([ADR 0005](adr/0005-return-time-instead-of-streaks.md)).
- No forced defaults. Goals, limits, reminder times and the weigh-in day are unset until the user chooses them, and no reminder is scheduled before that.
- All data stays on the device ([ADR 0001](adr/0001-all-data-stays-on-device.md)).
- The day ends at 05:00, not midnight ([ADR 0003](adr/0003-app-day-ends-at-5am.md)).

## Scope

### 1. Setup

- The user can enter, in any order and edit later: debts, a purchase goal, a target weight, a monthly outing limit, a typical outing cost, a weekly target for each daily check, the reminder times and the weigh-in day.
- Acceptance: every field is editable from Settings. An empty field never crashes a screen that reads it, and that screen shows a call to set it.

### 2. Daily checks

- Four yes/no checks per day: gym, diet, English and alcohol ("did you drink today?"). Each has a weekly target.
- Acceptance: one tap toggles a check; a check made at 02:00 belongs to the previous day.

### 3. Pre-outing screen

- The pre-outing screen is the limits screen. It is opened from the home or from the pre-outing reminder.
- One decision per app day: going out or staying in.
- It shows one line of context, the first that applies: the outing would go over the monthly outing limit; what the money on the dial is of the purchase goal, as a share or as enough to pay it; what share it is of the nearest installment. With none of them, it asks the user to set a goal.
- **Going out**: the user sets three limits (money, drinks, return time). This records a planned outing. Return times offered go from 18:00 to 04:30 in steps of 30 minutes.
- **Staying in** on a Friday or Saturday records a won night and adds the estimated outing cost to "not spent this month (estimated)".
- **Estimated outing cost**: the typical cost from setup until three outings have a check-in, then the average spent in those outings. Only a check-in records what was spent, so the expenses of a live outing count once its check-in is saved.
- Acceptance: the line of context recomputes from stored data; a won night never changes a debt balance or the purchase goal.

### 4. Next-day check-in

- The morning after a planned outing, the app opens on the check-in. An outing closed by cutting the wristband ([section 13](#13-live-outing)) already has its check-in, so the app does not ask for one the next morning.
- On Saturday and Sunday mornings with no recorded outing, it asks "did you go out last night?". Yes records an **unplanned outing**.
- It records the total spent, whether each limit was kept and by how much it was exceeded, and optionally a mood from 1 to 5.
- An outing is closed by the cut or by this check-in. Closing it with at least one drink records the alcohol check of its app day as drank, so that day never counts as a return. Logging or undoing a drink during the outing does not touch the check.
- A return time from 18:00 to 23:59 belongs to the evening of the outing, and one from 00:00 to 17:59 to the next day.
- Acceptance: at most four inputs for a planned outing; skipping it leaves the outing pending, never deleted.

### 5. Relapse and return

- A **relapse** is an outing that broke at least one limit, went over the monthly outing limit, or was unplanned.
- A **return** is the first day after a relapse with diet done and no alcohol. An unanswered alcohol check counts as no alcohol.
- The app shows the days from the latest relapse to its return, and the history of that number.
- Acceptance: no screen shows a streak counter that resets to zero.

### 6. Money

- **Debts**: name, balance, monthly installment and payment day. One tap marks the installment due next as paid and lowers the balance, never below zero. A reminder fires three days before an unpaid installment.
- **Purchase goal**: one item with a price. Progress moves only with real contributions entered by the user.
- **Not spent (estimated)**: a separate monthly counter fed by won nights, always labeled as an estimate.
- Acceptance: estimated amounts are never added to a real balance or goal.

### 7. Body

- A weigh-in with a target weight and a trend, and a weekly reminder on the day the user chose.
- Progress photos (trunk, face) with a before/after comparison, and an optional reminder every 4 weeks on the weigh-in day, off by default.

### 8. Weekly summary

- One screen, shown on Sunday evening: outings and spend, limits kept, relapses and return time, checks against targets, weight trend, debt and goal progress.

### 9. Calendar

- A month view that marks outings (relapses flagged), checks and weigh-ins. Tapping a day shows its detail.
- A Logbook of the same month lists its events, with free-text notes.

### 10. Notification capture

- The user picks which apps to capture (Yape, Plin, bank apps). Their notifications are stored unmodified and never parsed ([ADR 0002](adr/0002-capture-notifications-now-parse-later.md)).
- The user can view them, delete them all and turn capture off.

### 11. Backup

- Manual export and restore of the database to a file the user chooses. A failed restore never damages the current data.

### 12. Data safety

- Every schema change ships a migration that keeps the user's data, with a test.

### 13. Live outing

A planned outing with no check-in yet is live during its own app day ([ADR 0006](adr/0006-live-outing-and-wristband.md)).

- It is shown as the money left above a wristband with the drinks left and the return time. The wristband's number and color come from the id of the outing.
- While it is live, the app opens on it at any hour, before anything else.
- One tap logs a drink or another expense, and the last one logged can be undone.
- The price of a drink is the amount of the last drink logged in that outing. It is not stored apart. The first drink has no previous amount, so the app asks for its price.
- A notification shows what is left on the lock screen and offers the same logging. Its actions work with the phone locked and the app process dead.
- A notification the user dismissed is not posted again.
- A reminder fires before the return time and survives a reboot.
- **Cut**: on arrival the user cuts the wristband. This closes the outing, saves its check-in and shows how it went. The total spent and the drinks come from what was logged, the return time is the moment of the cut, and the mood is not asked. A cut in the daytime saves no return time.
- After the cut, the user can tell friends they arrived by sharing an image.
- Acceptance: an expense logged by mistake can be undone; a cut outing already has its check-in, so the app does not ask for one the next morning.

### 14. Home

- The app opens on the home, on Friday and Saturday evenings too. Sections [4](#4-next-day-check-in), [8](#8-weekly-summary) and [13](#13-live-outing) say when it opens on something else.
- Past outings are bands: the length is the spend, a torn end means a relapse and a clean end means there was none.
- Below them, one-tap daily checks: gym, diet and "No tomo" (the alcohol check answered no). English shows only when it has a weekly target.
- "Más" holds debts, the purchase goal, weigh-in, progress photos, weekly summary, calendar, Logbook, notification capture, backup and settings.
- Acceptance: "No tomo" is not needed to return; the rule of section 5 stands.

## Out of scope

- Parsing captured notifications into expenses (planned next, once there are real samples).
- English lessons or content; only the daily study check.
- Detailed meal or workout logging ([ADR 0004](adr/0004-drop-diet-and-exercise-plans.md)).
- Logging payments one by one, except the expenses of a live outing.
- Any backend, account, sync or cloud.
- Currencies other than PEN.

## Success after 6 months

Target weight reached or trending toward it; debts lower; outings within the monthly limit; weekly targets met most weeks. After one month of data, the owner decides whether limits work or outings pause for a while.

## Open questions

- Should the weekly summary have a Sunday notification? Today only the app opens on it.
- Should a backup include photos? Today it holds only the database, so a restore on a new phone loses the pictures.
