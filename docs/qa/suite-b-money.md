# Suite B: money and setup

Covers setup, debts, payments, the purchase goal and backup. Base seed: S-B0. Clock K13 unless the case says otherwise. How to read a case: [README](README.md).

| ID | Title | P | Type | Pre | Steps | Expected | Ev |
|---|---|---|---|---|---|---|---|
| B-001 | First run | P0 | F | fresh, POST_NOTIFICATIONS not granted | Launch | Permission dialog over the home | B-001 |
| B-002 | Deny notifications | P2 | N | B-001 | Deny; rotate | App continues; the dialog does not come back after the rotation | — |
| B-007 | Editor sheet survives rotation | P2 | X | S-B0 | Ajustes: open GYM, type 5, rotate | Sheet stays open with 5 | B-007 |
| B-011 | Nothing set by default | P1 | F | S-B0 | Open Ajustes, then Más | Ajustes: every METAS Y LÍMITES row and every RECORDATORIOS row "Sin definir"; photo switch off. Más: "Deudas" and "Meta de compra" read "Sin definir"; "Captura de notificaciones" reads "Desactivada" (§1, principles) | B-011 |
| B-012 | Empty fields never crash | P0 | F | S-B0, K3 | Visit the home, limits screen, Más, Resumen, Historia, Pesaje, Deudas, Meta de compra, Captura | Each opens; each missing input shows its call to set (texts as in A-009, A-051, C-011, "Agrega tu primera deuda", "Define tu meta de compra") (§1 acceptance) | — |
| B-013 | Target weight input | P1 | N | S-B0 | PESO OBJETIVO: `72,5`; then `0`, `-3`, `abc`, empty; "Borrar" | "72.5 kg"; "Peso fuera de rango. Acepta 20–500 kg." for 0; "Escribe un número válido." for -3, abc and empty; Borrar → "Sin definir" | — |
| B-014 | Target weight range | P3 | E | S-B0 | Enter `1e3`, then `9999` | `1e3`: "Escribe un número válido."; `9999`: "Peso fuera de rango. Acepta 20–500 kg."; the row keeps its old value in both cases (weigh-in range 20–500) | — |
| B-015 | Monthly outing limit input | P2 | N | S-B0 | `0`, `-1`, `2.5`, `99999999999` | 0 saved; "El valor no puede ser negativo."; "Escribe un número válido." twice | — |
| B-016 | Typical cost input | P2 | N | S-B0 | `120,5`, `120.505`, `1,234.50`, `-10`, `0` | "S/ 120.50"; invalid number for the next two; `-10` shows an error (code shows "Escribe un número válido.", the negative message is unreachable); `0` saves "S/ 0.00" | — |
| B-017 | Weekly targets 0..7 | P2 | N | S-B0 | GYM `7`, `8`, `-1`, empty | 7 saved; "Elige entre 0 y 7 días." for 8 and -1; invalid number for empty; alcohol row label "ALCOHOL · MÁX. DÍAS POR SEMANA" | — |
| B-018 | Clearing a value in use | P2 | E | S-B0 cost 100, K3, won night recorded | Borrar typical cost; open Meta de compra; K8 "Hoy me quedo en casa" | S/ 100.00 not spent is kept; the second won night reads "Queda como noche ganada."; no crash | — |
| B-019 | Double tap Guardar in Ajustes | P3 | X | S-B0 editor open | Double tap "Guardar" | One save; sheet closes; one "Guardado" snackbar | — |
| B-020 | Font scale 2.0 in Ajustes and Deudas | P2 | X | S-B0 with one debt, font 2.0 | Scroll both screens | Labels and values readable; "Borrar", "EDITAR", "MARCAR CUOTA PAGADA" reachable | B-020 |
| B-021 | Empty debts | P2 | F | S-B0 | Open Deudas | "Agrega tu primera deuda" and "Agregar deuda" | — |
| B-022 | Create a debt | P0 | F | S-B0, K13 | "Agregar deuda": Banco, 2000, 400, 15; "Guardar" | Row "Banco" "S/ 400.00 · día 15 · saldo S/ 2,000.00"; Más "1 deuda · S/ 2,000.00" (§6) | B-022 |
| B-023 | Debt validation | P1 | N | Deudas form | Save with: name spaces; balance empty; balance `-5`; cuota `0`; día `0`, `32`, `abc` | "Escribe un nombre"; "Escribe el saldo"; "El saldo no puede ser negativo"; "La cuota debe ser mayor que cero"; "El día de pago va de 1 a 31"; several errors show together; nothing saved. Balance 0 and cuota > saldo are accepted | — |
| B-024 | Edit a debt | P1 | F | B-022 | "EDITAR": cuota 500 | Title "EDITAR DEUDA", fields prefilled 2000 / 400 / 15; row shows S/ 500.00 | — |
| B-025 | Delete a debt | P1 | F | B-022 | "ELIMINAR": cancel, then confirm | "¿Eliminar deuda?" "Se borrará Banco con sus pagos registrados."; cancel keeps; "Eliminar" removes; the row of Más reads "Sin definir" again | — |
| B-026 | Double tap Guardar on a new debt | P1 | X | Deudas form filled | Double tap "Guardar" | Exactly one "Banco" row | B-026 |
| B-027 | Mark the installment paid | P0 | F | B-022, K13 | "MARCAR CUOTA PAGADA" | Saldo S/ 1,600.00; row "CUOTA PAGADA"/"PAGADO", mark button gone; Resumen "Cuotas pagadas este mes" 1 (§6) | B-027 |
| B-028 | No double payment | P1 | X | B-022 | Double tap "MARCAR CUOTA PAGADA"; relaunch | Saldo S/ 1,600.00 (one deduction) | — |
| B-029 | Last partial installment | P1 | E | debt saldo 250, cuota 400 | Mark paid | Saldo S/ 0.00, never negative | — |
| B-030 | Paid-off debt | P3 | E | B-029 | Next month (K16): look at the row | The row shows "SALDADA" and no "MARCAR CUOTA PAGADA" | — |
| B-031 | New month resets paid | P1 | F | B-027, then K16 | Open Deudas | "MARCAR CUOTA PAGADA" back; saldo still S/ 1,600.00 | — |
| B-032 | Payment on the last day books the next installment | P1 | F | Clock K15 (Mon 30 Nov): debt "Tarjeta", saldo 1000, cuota 200, día 2 | 1) The limits screen ends in "del 2."; Deudas shows "MARCAR CUOTA PAGADA" 2) Tap it (saldo S/ 800.00) 3) Clock K16 (Tue 1 Dec), open Deudas | The tap paid the installment shown as next (2 Dec, §6): on 1 Dec the row reads "CUOTA PAGADA", there is no mark button and the saldo stays S/ 800.00. | B-032 |
| B-033 | Payment day 31 in a 30-day month | P1 | E | debt día 31, K13 | The limits screen, without a purchase goal | "…de tu cuota de <name> del 30." | — |
| B-034 | Payment day 29–31 in February | P2 | E | debts día 29, 30, 31, K18 | One debt at a time, the limits screen without a purchase goal | "…del 28." for all three | — |
| B-035 | Nearest of several debts | P1 | F | debts día 5 and día 20, K13 | The limits screen without a purchase goal; mark día-20 paid; the limits screen again | First "…del 20."; then "…del 5." | — |
| B-036 | Paid-off debt is never the nearest | P2 | E | B-029 debt (saldo 0) with día 12 plus another día 25, K13 | The limits screen, without a purchase goal | The S/ 0.00 debt is skipped: the cuota is the one "del 25." | — |
| B-038 | Installment reminder 3 days before | P0 | F | debt "Banco" 2000/400 día 30; reminder "CUOTAS POR VENCER" 10:05; K14 | W2 | "Cuota por vencer" / "Tu cuota de Banco (S/ 400.00) vence el 30"; tap opens Deudas (§6) | B-038 |
| B-039 | Reminder skips paid, zero and off-days | P1 | N | B-038 setup | a) mark paid then W2 at K14; b) saldo 0; c) W2 at Nov 26 and Nov 28 | No notification in a, b, c | — |
| B-040 | Reminder uses the smaller balance | P3 | E | saldo 250, cuota 400, día 30, K14 | W2 | Text shows "(S/ 250.00)" | — |
| B-041 | February reminder | P2 | E | debt día 31, K18 | W2 | "…vence el 28" | — |
| B-042 | No reminder until a time is chosen | P1 | F | S-B0 with one debt | W3 | No `debt_reminder` work enqueued (principles: no forced defaults) | — |
| B-043 | Goal empty and validation | P1 | N | S-B0 | Meta de compra: save empty; name only; price `0`, `abc` | "Define tu meta de compra"; "Escribe qué quieres comprar"; "El precio debe ser mayor que cero" | — |
| B-044 | Save a goal | P0 | F | S-B0 | "Zapatillas", 450, "Guardar meta" | "META · ZAPATILLAS", 0%, "Precio S/ 450.00", "Aportado S/ 0.00", "Te falta S/ 450.00", "Aún no hay aportes"; Más "Zapatillas · S/ 450.00" (§6) | B-044 |
| B-045 | Double tap "Guardar meta" | P2 | X | form filled | Double tap | One goal; no error snackbar | — |
| B-046 | Add a contribution | P0 | F | B-044, K13 | "Agregar aporte" 100, "Guardar" | 22%, "Aportado S/ 100.00", "Te falta S/ 350.00"; row date "Martes 10 noviembre", S/ 100.00 (§6) | B-046 |
| B-047 | Contribution validation | P2 | N | B-044 | Amounts `0`, `-5`, `abc`, empty | "El aporte debe ser mayor que cero"; nothing added | — |
| B-048 | Double tap contribution save | P1 | X | contribution 100 typed | Double tap "Guardar" | One contribution | B-048 |
| B-049 | Over-funded goal | P2 | E | B-044 | Contributions 300 + 200 | 100%, "Te falta S/ 0.00" | — |
| B-050 | Delete a contribution | P2 | F | B-046 | Row "ELIMINAR" | Totals recompute. The row goes at once, with no confirmation | — |
| B-051 | Remove the goal | P2 | F | B-046 | "QUITAR META", cancel, then "Quitar" | "¿Quitar la meta?" "Se borrará Zapatillas con todos sus aportes."; define form returns | — |
| B-052 | Edit the goal later | P2 | F | B-046 | "EDITAR META", price 500, save | Price S/ 500.00, 20%, "Te falta S/ 400.00"; the contribution is still listed (§1) | — |
| B-053 | Not spent never feeds the goal | P0 | F | B-046, K3, "Hoy me quedo en casa" with typical cost 100 | Open Meta de compra | "NO GASTADO ESTE MES (ESTIMADO)" S/ 100.00 + "Es un estimado, no dinero real. No suma a tu meta."; Aportado still S/ 100.00, 22% (§6 acceptance) | B-053 |
| B-054 | Not spent resets by month | P2 | E | won night at K19 | K16 (or any November day) open Meta de compra | Counter S/ 0.00 in November | — |
| B-055 | Export | P0 | F | S-B0 with debt, goal, setup | BACKUP "Exportar" → Downloads | "Backup exportado correctamente"; pulled file > 0 bytes, header `SQLite format 3` (§11) | — |
| B-056 | Export, clear, import | P0 | F | B-055 file | `pm clear`; "+ Importar" pick file; wait for the app to relaunch itself | "Backup restaurado"; the app relaunches itself; setup, debts, payments, goal, contributions all back (§11) | B-056 |
| B-057 | Use the app right after restore | P1 | E | B-056, during the 1.5 s before the relaunch and right after it | Toggle a check on the home, open Deudas | No crash; after the relaunch both screens work on the restored data | — |
| B-058 | Other-version backup | P1 | N | FX-V9 and FX-HASH ([fixtures](emulator.md#fixtures)) | Import each | "Este backup es de otra versión de la app y no se puede restaurar"; current data unchanged (§11) | — |
| B-059 | Not a database | P2 | N | a `.txt` file in Downloads | Import it | "No se pudo importar. Elige un backup de MyBest."; data unchanged | — |
| B-060 | Restore fails after the DB is closed | P1 | E | — | Run `BackupRepositoryImplRestoreTest` with `connectedDebugAndroidTest` (move forced to fail by `moveFile`) and `SettingsBackupRestoreTest` | Restore reports not restored; after the restart the live rows are there and a write succeeds; Settings shows 'No se pudo restaurar el backup. Tus datos no cambiaron; la app se va a reiniciar.' and relaunches once | — |
| B-061 | Huge amounts | P2 | E | S-B0 | Balance `9999999999999999` (16 digits); then 17 digits; typical cost 16 digits, "Hoy me quedo en casa" at K3 | 16 digits saved and formatted with commas; 17 digits rejected; the estimate fits on one line; no crash | — |
| B-062 | No INTERNET permission | P1 | X | installed debug APK | `dumpsys package` and `aapt2 dump permissions` | Only CAMERA and POST_NOTIFICATIONS (plus library-internal ones); no `android.permission.INTERNET` (ADR 0001) | — |
| B-063 | Dark theme only | P2 | X | S-B0 | `cmd uimode night no`; launch; open Ajustes, Deudas, a sheet | App stays Atelier Dark; no white flash on launch; status bar icons legible | B-063 |
| B-064 | Deep link to Deudas from a cold start | P2 | X | B-022, app force-stopped | W4 `ACTION_DEBTS`; back | Deudas opens; back goes to the home | — |
| B-065 | Keyboard on the debt sheet | P2 | X | Deudas form | Focus each field | Field and "Guardar" stay visible above the keyboard | B-065 |
| B-066 | Process death with the debt sheet open | P3 | X | form half filled | [process death](emulator.md#other-device-controls) | No crash; no partial debt saved | — |
| B-067 | Export with the disk almost full | P1 | N | A database of a few MB (insert rows in `captured_notification`); with the picker open, about 100 KB free on `/data` ([fill the disk](emulator.md#other-device-controls)) | BACKUP "Exportar" → Downloads, new name | "No se pudo exportar el backup"; the new file is not in Downloads; the backups already there keep their checksum; the app stays open (§11) | B-067 |
| B-068 | Export over an existing backup | P0 | N | B-055 file, its `sha256sum` noted | BACKUP "Exportar", pick that file, accept the system's overwrite question | "Ese archivo ya existe y no se cambió. Exporta con otro nombre."; the file has the same `sha256sum` (§11) | B-068 |
| B-069 | Backup from an older schema | P0 | F | S-A1 on a debug build of an older schema (`e7f961da`, version 12), exported to Downloads | Install the build under test, `pm clear`, "+ Importar" pick the file; wait for the app to relaunch itself; open Historia | "Backup restaurado"; the app relaunches itself; Historia has the outing of Fri 6 Nov; the exported file keeps its `sha256sum` (§11) | B-069 |
| B-070 | Launch action on a first launch | P1 | F | fresh | W4 `ACTION_ADD_WEIGHT`; back. Again after `pm clear` with `ACTION_DEBTS` | Pesaje, then Deudas, opens at once; back goes to the home | B-070 |
| B-071 | Leave Ajustes during a restore | P0 | E | FX-BIG in Downloads; `logcat -b crash -c` | 1) "+ Importar" FX-BIG and press Back at once, until the home 2) Touch nothing until the app relaunches itself 3) Import it again, Back, open Ajustes again and tap "Exportar" before the relaunch | 1) and 2) The app relaunches itself with the data of FX-BIG: Deudas lists "Banco"; `logcat -b crash` has nothing of the app 3) "Ya hay un backup en curso. Espera a que termine.", no file picker, and the same relaunch (§11) | B-071 |
