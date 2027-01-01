# Smoke and regression

Run this first on a new build. How to read a case: [README](README.md).

## Smoke

| ID | Title | P | Type | Pre | Steps | Expected | Ev |
|---|---|---|---|---|---|---|---|
| P0-01 | Install and first launch | P0 | F | emulator booted, TZ Lima | 1) `installDebug` 2) `pm clear` 3) launch | Notification permission dialog over the home | P0-01 |
| P0-02 | Home and Más | P0 | F | P0-01 | 1) Answer the permission dialog 2) Tap "Más", then its back arrow | The home with "Sal.", "Sin arrepentirte." and "Salgo hoy"; Más lists eight rows, from "Resumen" to "Ajustes"; the home again | P0-02 |
| P0-03 | uiautomator navigation | P0 | F | S0 | Dump, find the "Más" node, tap its bounds center; the same with "Ajustes" | Ajustes opens; dump shows "METAS Y LÍMITES" | — |
| P0-04 | Clock method | P0 | F | S0 | Set K3 with M1, or M3 if it fails ([clock methods](emulator.md#set-the-clock)); `adb shell date`; force-stop; relaunch | `date` shows Fri 6 Nov 2026 20:00 -05; the home has "Salgo hoy", which opens "¿Hasta dónde hoy?" | P0-04 |
| P0-05 | Clock back to a weekday | P0 | F | P0-04 | Apply K13 | The home shows the check tickets, none punched today | — |
| P0-06 | Time zone is Lima | P1 | F | — | `adb shell getprop persist.sys.timezone` | `America/Lima` | — |
| P0-07 | POST_NOTIFICATIONS grant/revoke | P0 | F | S0 | `pm grant`, `dumpsys package` check, `pm revoke`, check, grant again; then `pm clear` and check | Grant state toggles; `pm clear` resets it | — |
| P0-08 | Deep links | P0 | F | S0 | Run W4 for each of the six actions that need no live outing (force-stop between), then Back | Opens: the limits screen, Deudas, check-in ("Nada pendiente"), Resumen de la semana, Pesaje, Fotos. Back goes to the home from each | P0-08 |
| P0-09 | WorkManager listing | P1 | F | S0, Clock K13; check-in reminder set to 10:05 | Run W3 | Logcat lists `check_in_reminder` with tag `reminder-time:10:05@America/Lima` | — |
| P0-10 | Reminder fires (W2) | P0 | F | Seed S-A1 (planned outing on Fri 6 Nov, pending), Clock K6 − 10 min (08:50); check-in reminder 09:00 | Advance clock to 09:01, `cmd jobscheduler run -f` the job | Notification "¿Cómo te fue anoche?" / "Completa tu check-in." If W2 fails, use W1 | P0-10 |
| P0-11 | Notification tap routes | P0 | F | P0-10 | Expand shade, tap the notification | App opens on the check-in form for "VIE · 6 NOV" | — |
| P0-12 | Listener grant | P0 | F | S0 | `allow_listener` ([listener](emulator.md#notification-capture)); open Más > "Captura de notificaciones" | The "ACCESO A NOTIFICACIONES" block is gone; "APPS A CAPTURAR" lists apps. `pm clear` drops the grant | P0-12 |
| P0-13 | SMS capture | P0 | F | P0-12; Messages opened once | Select Messages; `emu sms send` (N1) | Entry under "NOTIFICACIONES GUARDADAS" with the SMS text. If N1 fails, use N3 or N4 | P0-13 |
| P0-14 | Shell post | P2 | F | P0-13 | N2 | Notification visible in shade; not stored in MyBest | — |
| P0-15 | run-as DB read | P1 | F | P0-13 | [Read the database](emulator.md#read-or-replace-the-database) | Query returns the captured row | — |
| P0-16 | Backup export to Downloads | P0 | F | S0 | Ajustes > BACKUP "Exportar" > save the file in Downloads with the name it proposes, `mybest-backup-<yyyy-MM-dd-HHmmss>.db`; `adb pull` it | Snackbar "Backup exportado correctamente"; the name carries the local date and time of the tap; file starts with `SQLite format 3` | — |
| P0-17 | Fixture import path | P0 | F | P0-16 | Build FX-A3 ([fixtures](emulator.md#fixtures)), push, media scan, "+ Importar", pick it; wait for the app to relaunch itself | Snackbar "Backup restaurado"; the app relaunches itself; the fixture data shows (Historia marks Fri 9, 16 and 23 Oct with an outing). The direct `run-as` copy also works | P0-17 |
| P0-18 | Rotation, process death, font scale | P1 | F | S0 | Rotate, kill the process and set font scale 2.0 on the home ([commands](emulator.md#other-device-controls)) | Rotates; relaunch after `am kill` works; text grows at 2.0; reset all | — |
| P0-19 | Camera available | P1 | F | S0 | Fotos > "TOMAR FOTO · TRONCO", allow permission | System camera opens and returns; photo appears | — |
| P0-20 | Screenshots publish | P1 | F | screenshots from P0-01..P0-17 | Follow [Screenshots](../agents/peer.md#screenshots) with the folder `qa-smoke/` | Branch pushed; one raw URL opens | — |

## Regression

A short pass over cases of the other suites, for after a fix or before a release.

| ID | Runs | Note |
|---|---|---|
| R-01 | P0-01, P0-02 | install, first launch, Más |
| R-02 | A-002, A-007, A-130, A-131, A-134 | the home and what the app opens on |
| R-03 | A-010, A-017, A-023, A-024, A-061, A-062, A-066, A-071, A-072, A-075, A-090, A-096 | limits screen decisions, drinks, other expenses and the cut |
| R-04 | A-033, A-034, A-038 | check-in and pending |
| R-05 | A-043, A-047 | unplanned, return time |
| R-06 | A-050 | weekly summary |
| R-07 | B-022, B-027, B-038 | debts and reminder |
| R-08 | B-044, B-046, B-053 | goal and not spent |
| R-09 | B-055, B-056 | backup round trip |
| R-10 | C-002, C-003, C-005, C-013 | checks, app day, weigh-in |
| R-11 | C-019, C-028 | photo, calendar |
| R-12 | C-037 | capture |
| R-13 | Upgrade install | On a device holding an older build with S-A0 + FX-AW data, `installDebug` the new build without clearing: all data kept. If `AppDatabase.SCHEMA_VERSION` changed, `RoomMigrations.ALL_MIGRATIONS` must contain the step (§12) |
| R-14 | B-062 | no INTERNET |
