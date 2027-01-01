# MyBest

A personal Android app that helps one person break the weekend chain of going out, drinking and overspending, using money as the motivator, while tracking gym, diet, English and alcohol as daily checks.

## Weekend

**Outing**:
A night out, recorded either as planned (through the limits screen) or as unplanned (reported at the next-day check-in).
_Avoid_: Party, night, event

**Limits**:
The three caps set before a planned outing: money, drinks and return time.
_Avoid_: Budget, rules, caps

**Limits ticket**:
The visual object where the user sets the limits before putting on the wristband.
_Avoid_: Form, card

**Context line**:
The one sentence under the limits ticket that says what the money on it means for the monthly outing limit, the purchase goal or the nearest installment.
_Avoid_: Hint, tip, warning

**Won night**:
A Friday or Saturday evening where the user chose not to go out.
_Avoid_: Saved night, skipped outing

**Check-in**:
The record that closes an outing, saved by the cut, or by the user from the next morning on: total spent, limits kept or exceeded, and an optional mood.
_Avoid_: Review, log, journal

**Live outing** (tu noche):
A planned outing with no check-in yet, during its own app day.
_Avoid_: Night, active outing, session

**Outing expense** (trago, otro gasto):
One amount logged during a live outing, marked as a drink or not.
_Avoid_: Payment, transaction, purchase

**Wristband** (pulsera):
The visual object of an outing: its number, drinks left as tear-off tabs and the return time.
_Avoid_: Bracelet, band, ticket

**Band**:
The strip that stands for one past outing or won night in a list. For an outing its length is the spend, and a torn end marks a relapse; the band of a won night has a fixed length.
_Avoid_: Wristband (the object of a live outing), card, row

**Cut** (cortar la pulsera):
Closing a live outing on arrival; it saves the check-in.
_Avoid_: Finish, end, checkout

## Consistency

**Daily check**:
A yes/no mark for one day on gym, diet, English or alcohol.
_Avoid_: Habit, toggle, task

**Weekly target**:
The number of days per week a daily check should be done, set by the user. For alcohol it is a maximum.
_Avoid_: Goal (reserved for money and weight)

**Relapse**:
An outing that broke a limit, exceeded the monthly outing limit, or was unplanned.
_Avoid_: Failure, slip, fall

**Return**:
The first day after a relapse with diet done and no alcohol.
_Avoid_: Recovery, comeback

**Return time**:
Days from a relapse to its return.
_Avoid_: Streak

**App day**:
The 24 hours from 05:00 to 05:00 that every record belongs to.
_Avoid_: Calendar day, date

## Money

**Debt**:
A loan or credit with a balance, a monthly installment and a payment day.
_Avoid_: Loan, credit, letra

**Installment**:
The monthly amount due on a debt.
_Avoid_: Fee, quota, cuota

**Purchase goal**:
One durable item the user wants, with a price, funded only by real contributions.
_Avoid_: Savings goal, wish

**Leftover**:
The part of the money limit that a closed, planned outing did not spend. Real money, kept at most once per outing as a contribution to the purchase goal.
_Avoid_: Savings, not spent (the estimate of the won nights)

**Estimated outing cost**:
The expected spend of one outing. How it is computed: [PRD section 3](docs/PRD.md#3-pre-outing-screen).
_Avoid_: Average night

**Not spent (estimated)**:
The monthly sum of estimated outing costs from won nights; never real money.
_Avoid_: Savings

## Body

**Weigh-in**:
The weight record of one app day. The user picks one day of the week for its reminder.
_Avoid_: Weight entry

## Logbook

**Logbook** (bitácora):
The second view of Historia: one month of notes and recorded events, newest app day first. Daily checks are not part of it.
_Avoid_: Journal, diary, feed, timeline

**Note** (nota):
Free text the user writes in the Logbook, stamped with the moment it was written and the app day it belongs to. Not the optional text saved with a weigh-in.
_Avoid_: Entry, memo, comment
