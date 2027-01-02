# Features

What each screen does today. Why, scope and rules are in [`PRD.md`](PRD.md); terms in [`GLOSSARY.md`](../GLOSSARY.md); code layout in [`ARCHITECTURE.md`](ARCHITECTURE.md).

Each screen lives in `features/<name>/presentation/`, under `app/src/main/kotlin/com/emm/mybest/`. The folder is given after each title.

## Getting around

The app opens on the home, with nothing to set first. Every other screen opens on top of it, and Back returns to what was there. For a moment after a screen opens it ignores taps and scrolls, so a double tap does nothing on the screen it opened. "Más" on the home lists the screens that are not part of an outing.

A notification opens its own screen, once: limits, live outing, check-in, debts, weigh-in or photos. The launcher icon has shortcuts to the weigh-in and photos.

## Home (`home`)

The app can open on something else:

| When | Opens on |
|---|---|
| Any hour, during a live outing | Live outing |
| 05:00–12:00, with a check-in to answer | Check-in |
| 18:00–05:00 on a Sunday app day | Weekly summary |
| Any other time | The home |

Back leaves any of the three for the home, and so does "Ir al inicio" under the check-in and the summary. The app also leaves the check-in by itself once its outing is closed from another screen.

Header:

- The month of the app day with the spend of its closed outings, how many there were and how many ended clean.
- The purchase goal and how much of its price is covered, when there is one.

Past outings:

- One band per closed outing and per won night, newest first. The longest band is the highest spend of the list.
- A torn end is a relapse, for any of its reasons. A clean one is not.
- A tap on an outing opens its result. A won night is not a button.
- The bands slide in once, when the home opens. They stay still with animations off in the system.
- With nothing to list, the promise of the app and a sample wristband take the place of the header and the bands.

Below the bands, always in sight:

- While a check-in waits, one line opens it: "Tienes una pulsera sin cerrar." for an outing that was not closed, or "¿Saliste anoche?" for a weekend evening without an answer.
- A title over the checks. After a relapse it counts the days since then and says what makes the return; on the day of the return it says how many days it took. Otherwise it names the day, or "Los demás días" while the list is empty.
- "Salgo hoy" opens the limits screen. During a live outing it is "Tu noche", which opens it. Once the app day has a closed outing or a won night there is no button.
- With little height for the font size, such as in landscape, the line, the title and the checks scroll with the list and only the buttons stay.

Check tickets:

- Gym, Dieta and "No tomo", and Inglés when it has a weekly target. Without one, its past marks stay stored.
- One tap marks today and a second one removes the mark. "No tomo" answers the alcohol check with no; without the mark the day is unanswered. The home never records that the user drank: closing an outing does.
- Once an outing of today is closed with a drink, "No tomo" is off and a line below says why. During a live outing it can be tapped, and closing the outing with a drink replaces the answer.
- Each ticket shows its week from Monday to Sunday. The counts against the weekly targets are in Resumen, and the targets in Ajustes.
- With names too large for one row, the tickets go in pairs.
- If a mark cannot be saved, a message says so and the ticket stays as it was.

## Limits screen (`preouting`)

- Asks "¿Hasta dónde hoy?" on the limits ticket: money, drinks and return time. They start from the last planned outing, each moved to the nearest value offered. With no planned outing, they start on the fixed values of `OfferedLimits.firstTime`.
- What the user changes on the ticket stays until the screen is closed or the app day ends, also when the system kills the app.
- Below the ticket, one context line for the money on the dial: the outing goes over the monthly limit, its share of the purchase goal or that it already pays it, or its share of the nearest installment. With none of them, a prompt opens the purchase goal.
- With little height for the font size, such as in landscape, the buttons scroll with the limits. Otherwise they stay in sight below them.
- "Ponerme la pulsera" plans the outing with the limits on the ticket.
- "Hoy me quedo en casa" appears only on Friday and Saturday app days. The won night keeps the estimated outing cost of that moment.
- One decision per app day. Once it is made, the screen shows the live outing, the won night with its estimate, or, after the cut, that the outing is closed, with a button that opens its result.
- The color is the one of the next outing.

## Live outing (`preouting/live`)

- Takes the place of the limits screen from the moment the user puts on the wristband until the cut or 05:00. At 05:00 the limits screen is back and the check-in asks about the outing.
- Shows the money left and its limit ("Te quedan"), or the amount over ("Te pasaste"). The wristband has the return time and one tab per drink left. Number and color come from the outing.
- Logging a drink tears its tab, which falls off the screen. With a drink logged the wristband ends torn, also when the limit is no drinks; undoing the only drink leaves the end clean.
- One line of advice: the time left until the return time, updated every minute; that no drinks are left; or that it is time to return. The last one wins over the others.
- "Trago" asks the price of the first drink in a panel of fixed amounts. From then on the button carries that price and logs a drink with one tap. Each quick tap counts.
- A long click on the drink button opens that panel again. The amount chosen logs a drink and is the price of the next ones.
- "Otro gasto" opens a panel with amounts of its own. It lowers the money left, and changes neither the drinks nor their price.
- After the fixed amounts, both panels offer "Otro monto": a field in the same panel, with the decimal keyboard, for soles with up to two decimals, with a dot or a comma. "Anotar" stays off while the field is empty, zero, above the highest amount or not an amount. The amount counts like a fixed one of that panel. Closing the panel forgets what was typed; if the amount cannot be saved, the field comes back with it.
- The highest amount of one drink or other expense is S/ 99,999.99. A drink stored with more, from before this limit, sets no price, so "Trago" asks it again.
- The last drink or other expense logged is shown with "Deshacer", which removes it. Undoing the only drink asks the price again.
- For a moment after a panel closes, the buttons under it ignore taps, so a slow double tap does nothing more. For a moment after it opens, its amounts, "Cerrar", a tap outside and "Otro monto" are ignored too, so that tap does not log, close it or open the field. So are its amounts, "Anotar", "Cerrar" and a tap outside right after the keyboard's "Listo". Back always closes it.
- The buttons stay in sight below the rest, which scrolls when it does not fit.
- "Ya llegué a casa" opens the cut: the user drags down the line across the wristband. Letting go past the middle finishes the cut; before it, the wristband goes back. TalkBack offers it as one action, "Cortar". "Todavía no" and Back leave the outing live. Back does it at once; "Todavía no" is ignored for a moment after the cut opens, so a double tap does not close it.
- The cut saves the check-in and opens the result. The spend is the sum of the logged expenses, the drinks are counted, and the return time is that moment. There is no mood. With nothing logged, it saves no spend and no drinks.
- A cut in the daytime saves no return time, because no return limit falls there.
- If 05:00 passes before the cut, nothing is saved and the check-in asks about the outing.

## Live notification

Shown during a live outing, on the lock screen and in the shade, without sound. Its code is in `data/outing/notification/`, not in a screen.

- The title is the money left ("Te quedan") or over ("Te pasaste"). Below it, the drinks left and the return time, a bar with the share of the limit already spent, and a clock that counts down to the return time. Its color is the one of the wristband.
- "Trago" logs a drink at the price of the last one, without opening the app or unlocking the phone. Each quick tap counts. Before the first drink there is no price, so it opens the price panel.
- When a drink cannot be saved, the line of the drinks left says that it was not logged. "Trago" tries again. The line stays until the outing changes or the app starts again, and it does not bring back a dismissed notification.
- "Otro gasto" opens its panel in the app and "Ya llegué" opens the cut. A tap on the rest opens the live outing. With the phone locked, these ask to unlock it first.
- From Android 16 it asks to be a Live Update, with the money left in the status bar. On older versions it is a normal notification with a progress bar.
- It goes away at the cut and at 05:00. After a reboot or an app update it comes back by itself.
- Once dismissed, it is not shown again for that outing. After a restore it starts over: an outing planned then, or one that came live with the backup, has its own. Before Android 14 the system does not let the user dismiss it.
- Without the notification permission it is not shown, and logging in the app works the same.

## Return reminder

Shown once per outing, a while before its return time, so the user can ask for a taxi. It sounds and vibrates, and its code is in `data/outing/reminder/`.

- It says the return time ("Vuelves a las 2:00") and the money left at that moment. With nothing left, or over the limit, it does not speak of money.
- An outing planned too close to its return time has none.
- A tap opens the live outing. The cut cancels it, and removes it when it is already on screen.
- It stands on its own in the shade, next to the live notification and the other reminders, so they do not silence it or take its tap.
- It follows a change of clock or time zone. After a reboot it is scheduled again; if its moment passed with the phone off, it is shown on the next start, unless the return time passed too.
- It does not depend on the live notification: dismissing that one does not stop it. Without the notification permission it is not shown.
- After a restore it starts over: an outing planned then, or one that came live with the backup, has its own.

## Check-in (`checkin`)

- Opens on the oldest pending outing. With none pending, on Saturday and Sunday app days it asks about the evening before, unless the user already said they stayed in.
- A planned outing asks for spend, drinks and return time. An unplanned one asks for spend. The mood is optional in both; without one, Historia and the Logbook show no mood.
- The form of a planned outing starts from its logged expenses: their sum as the spend, and how many were drinks. Both can be edited. With nothing logged, both start empty. The return time is always asked.
- For a planned outing of the evening before, the form says "Anoche no cerraste tu pulsera.". For an older one, only its day tells which outing it is.
- A check-in with at least one drink, saved here or by the cut, records the alcohol check of the outing's app day as drank, replacing an earlier answer. With no drinks, or on an unplanned outing, the check stays as it was.
- Answering "Sí" for an evening saved as a won night replaces it with the outing.
- Saving opens the result, in the color of the outing. Its headline is the money left ("Te sobraron"), what was spent when it was exactly the limit ("Cerraste justo en") or the excess ("Te pasaste"). Over the money it adds the days it took to return, or a line that invites to return while there is none.
- Money left can go to the purchase goal with one tap, "Guardar para" and its name. After that the result says how much of the price is covered, also when it is opened again. With no goal, "¿Para qué los guardas?" opens the purchase goal, and Back returns to the same result, which now offers to keep the money. There is no button with nothing left, over the limit, on an unplanned outing or when the goal is already paid. If it cannot be saved, a message says so and the button stays.
- The result marks money, drinks and return time as kept, broken or not recorded. An unplanned outing has no limits, so it shows only its spend ("Gastaste").
- The result names the most expensive hour when expenses were logged in two or more hours and one of them has the highest sum alone.
- After a cut that saved the return time, "Avisar que llegué" stays on the result until that app day ends. It opens the system share sheet with the text "Ya llegué a casa" and the time, and an image for other people: that sentence, the time, the day and the app's name, and no money, drinks, limits or goal. The image looks the same at any screen size and font scale. If it cannot be shared, a message says so and the result stays.
- The result is a screen of its own, after the check-in and after a cut. "Listo" and Back close it: after a cut they go to the home, after a check-in to where its form was opened.
- "Ahora no" leaves the outing pending.

## Más (`more`)

The list of the other screens: Resumen, Historia, Peso, Fotos, Deudas, Meta de compra, Captura de notificaciones and Ajustes. Three rows also show a value: how many debts there are and their total, the name and price of the goal, and whether capture is on and for how many apps.

## Resumen (`summary`)

One Monday to Sunday week: outings, limits kept, relapses and return time, checks against targets, weight and money. Two buttons move between weeks. A past week shows today's debt balance and labels it so.

## Historia (`history`)

A month pager with two views:

- **CALENDARIO** marks each day with its checks, outings, relapses, won nights, weigh-ins and photos.
- **BITÁCORA** (the Logbook) lists the month newest day first: outings, won nights, stayed-in answers, returns, weigh-ins, photos, paid installments (on their due date) and goal contributions. Daily checks are left out.

Tapping a day or a row opens the day detail. In the detail of the current app day a weight can be deleted and a photo replaced or deleted.

"Escribir nota" shows in the Logbook of the current month. A note holds up to 500 characters, keeps the time it was written, and is edited or deleted by tapping it.

## Debts (`debts`)

- Add, edit and delete debts. "MARCAR CUOTA PAGADA" books the installment due next and lowers the balance; the button comes back once that due date has passed.
- A debt with no balance reads "SALDADA" and is skipped by the limits screen and the reminder.

## Purchase goal (`goal`)

- One item with a price, its contributions and the percent reached. Editing it keeps the contributions; removing it deletes them after a confirmation.
- What was left of an outing is one more contribution, made from the [result of that outing](#check-in-checkin), on the app day of the tap and at most once per outing. After deleting it, the result offers the money again.
- A single contribution is deleted at once, without a confirmation.
- "No gastado este mes (estimado)" is shown apart and never added.

## Weigh-in (`weight`)

One weight per app day, any day of the week, from 20 to 500 kg. A second one on the same day replaces the first. Shows the change since the last weigh-in and what is left to the target.

## Photos (`photo`)

Trunk and face photos taken with the system camera, in one timeline per type. The viewer can replace a photo, keeping its type and date. The comparison shows two photos with the days and kilos between them.

## Ajustes (`settings`)

Goals and limits, reminder times, the weigh-in day, the photo reminder switch and backup. Any value can be cleared.

## Notification capture (`capture`)

- Needs the system notification access, then the user picks apps from those with a launcher icon, except MyBest.
- Not stored: other apps, MyBest itself, group summaries, empty notifications, and a repost with the same key, title and text. A changed text is a new row.
- If MyBest was selected in an earlier version, it no longer counts: with no other app, capture is off. What was stored of it stays in the list.
- The user can delete everything or turn capture off, which keeps what is stored.

## Backup

Exports and restores the database file from Ajustes. Photo files are not in it.

An export never overwrites: the name it proposes carries the date and time, and a file that already has content is refused and stays as it was. If an export fails, the file it started is deleted, or the user is asked to delete it when the app cannot.

After a restore the app relaunches itself, also when the user left Ajustes in the meantime. Until an import or export ends, another one is refused. If Ajustes is closed when it ends, the result is told once the next time Ajustes is open, unless the app closed first. A backup made since the v1 release is brought up to date and restored with all its rows. A backup made before it or by a newer app, and an unreadable file, are refused and the data stays as it was. If a restore fails after the database was closed, the data stays as it was and the app relaunches too.

## Reminders

Each one is scheduled only after its time is set in Ajustes.

| Reminder | Fires |
|---|---|
| Pre-outing | Friday and Saturday |
| Check-in | Daily, only when yesterday's outing is pending |
| Weigh-in | On the weigh-in day |
| Photo | With the weigh-in reminder, if switched on and there is no photo from the last 28 days |
| Installment | Three days before an unpaid installment |

Each one alerts when it arrives, also with the live notification or another reminder in the shade. Those that arrive together can share one sound, and all of them are seen. A tap opens the screen of that reminder and removes only it.

The [return reminder](#return-reminder) has no time of its own: it follows the return time of each outing.
