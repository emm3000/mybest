# Suite C: body, records and system

Covers daily checks, weigh-ins, photos, the calendar, notification capture and reminder settings. Base seed: S-C0. How to read a case: [README](README.md).

| ID | Title | P | Type | Pre | Steps | Expected | Ev |
|---|---|---|---|---|---|---|---|
| C-001 | Fresh Diario | P1 | F | S0, K13 | Open Diario | One row of three tickets, "Gym", "Dieta" and "No tomo", none punched, with today as a ring in the second place of the week. No "Inglés", no count and no weekly targets (§14) | C-001 |
| C-002 | One tap toggles | P0 | F | S-C0, K13 | Tap Gym; open Historia Tue 10; go back to Diario, tap Gym again; open Historia Tue 10 | The ticket turns to paper with today punched, and Historia has Gym "Sí"; then the ring is back, and Historia says "Sin actividad" (§2) | C-002 |
| C-003 | "No tomo" answers and unanswers | P0 | F | S-C0, K13 | Tap "No tomo"; open Historia Tue 10; go back to Diario, tap "No tomo" again; open Historia Tue 10 | "¿Tomaste hoy?" reads "No"; then the day says "Sin actividad", never "Sí" (§14) | C-003 |
| C-004 | Week of the tickets and weekly targets | P1 | F | S-C0 | 1) Clock K12: tap Gym and "No tomo" 2) Clock K13: tap Gym; open Resumen | Gym has Monday and today punched; "No tomo" has Monday punched and today as a ring. Resumen: Gym "2 de 4", Alcohol "0 · máx. 2" (§2) | C-004 |
| C-005 | 02:00 counts for the previous day | P0 | E | S-C0, Clock Tue 2026-11-10 02:00 | Tap Dieta; then K13; Historia tap Mon 9 and Tue 10 | Mon 9 detail shows Dieta "Sí"; Tue 10 Dieta unchecked (§2, ADR 0003) | C-005 |
| C-006 | 04:58 vs 05:00 | P1 | E | S-C0, K5 | "Ver mis checks de hoy", tap Inglés at 04:58; set Sat 05:00; relaunch, "Ver mis checks de hoy" | Inglés belongs to Fri 6; Sat shows no ticket punched today | — |
| C-007 | Live rollover at 05:00 | P2 | E | S-C0, K5, Diario open | "Ver mis checks de hoy", wait 3 min real time, "Ver mis checks de hoy" again | Diario resets to the new day without relaunch | — |
| C-059 | New day after returning to the app | P0 | E | S-C0, K1 | 1) Tap Gym, go to the launcher, note `pidof $PKG` 2) Set Thu 2026-11-05 09:00 with M1, no force-stop 3) Reopen, note `pidof $PKG` 4) Tap Dieta; Historia tap Wed 4 and Thu 5 | Same process in 1) and 3); Diario reopens with Thursday as the ring and Gym punched on Wednesday; Thu 5 has Dieta "Sí" and Wed 4 keeps Gym "Sí" (ADR 0003) | — |
| C-008 | Week runs Monday to Sunday | P2 | E | S-C0 | Gym at K11 (Mon 03:00), after "Ver mis checks de hoy", and at K12 | K11 tap counts in week Nov 2–8; K12 tap starts a new week: the ticket shows only Monday punched | — |
| C-009 | Fast repeated toggles | P3 | X | S-C0 | Tap Gym 5 times fast | Final state checked (odd count); History day matches | — |
| C-010 | Check labels for accessibility | P3 | X | S-C0 | uiautomator dump of the checks | Each ticket is one checkable node that reads its name, how many days it was done this week and its state | — |
| C-060 | English only with a weekly target | P1 | F | S-C0, K13 | 1) Tap Inglés 2) Ajustes: "Borrar" on the target of INGLÉS 3) Diario 4) Set the target again 5) Diario | The ticket goes away in 3) and is back in 5) with today still punched (§14) | C-060 |
| C-061 | Tickets at font scale 2.0 | P2 | X | S-C0, K13, font scale 2.0 | Open Diario; repeat on S0 | Every name is whole, with the tickets in pairs when one row is too narrow | C-061 |
| C-011 | Empty Pesaje | P1 | F | S0 | Diario "REGISTRAR" | "¿Cuánto pesas hoy?", "Define tu peso objetivo", "Define tu día de pesaje" (both open Ajustes); save disabled while empty (§1) | C-011 |
| C-012 | Weight validation | P1 | N | S-C0 | Enter `19.99`, `500.01`, `72.`, `72,456`, `abc`, then `20`, `500` | "Peso fuera de rango. Acepta 20–500 kg." for the first two; "Ingresa un peso valido. Ejemplo: 72.4 o 72,4" for the next three; save disabled; 20 and 500 accepted | — |
| C-013 | Save and same-day replace | P0 | F | S-C0, K13 | Save `80,4`; save `80.0` again same day | Diario shows 80.0; Historia day has one weight 80.0 (§7) | C-013 |
| C-014 | Trend and target | P1 | F | C-013 on Tue; Wed 2026-11-11 save 79.5 | Open Pesaje and Resumen | "−0.5 kg desde el último pesaje", "Te faltan 4.5 kg", "Meta: 75.0 kg"; Resumen PESO "Último peso" 79.5, "Cambio" "−0.5 kg", "Para tu meta" 4.5 kg (§7, §8) | C-014 |
| C-015 | Below target and upward | P3 | E | weights 74.0 then 74.6 | Pesaje | "+0.6 kg desde el último pesaje"; no "Te faltan" line | — |
| C-016 | Weigh-in at 02:00 | P2 | E | S-C0, Clock Wed 2026-11-11 02:00 | Save 79.0 | Historia puts it on Tue 10 Nov (replacing any Tue entry), nothing on Wed 11 | — |
| C-017 | Weigh-in day shown | P2 | F | S-C0 | Ajustes "DÍA DE PESAJE" Domingo; open Pesaje | "Tu día de pesaje: domingo" | — |
| C-018 | Empty photos | P2 | F | S0 | Diario "FOTO" | Tabs "Tronco"/"Cara"; empty placeholder; compare not available | — |
| C-019 | Take a trunk photo | P0 | F | S0, K13 | "TOMAR FOTO · TRONCO", allow permission, shoot, accept | Photo in Tronco timeline; Diario photo caption "Tronco · hoy" (§7) | C-019 |
| C-020 | Camera permission denied | P2 | N | fresh | Tap "TOMAR FOTO · TRONCO", deny once; tap it again and deny "don't ask again" | "Se necesita acceso a la cámara para tomar fotos."; then "Habilita el permiso de cámara en Ajustes." with "Ajustes" opening app info | — |
| C-021 | Cancel the camera | P3 | N | S0 | Open camera, back | No photo added | — |
| C-022 | Face photo from the Tronco tab | P1 | F | S0 | With tab "Tronco" selected, tap "TOMAR FOTO · CARA", shoot, accept | Saved under Cara, not Tronco; the tab switches to "Cara" | — |
| C-023 | Compare two photos | P1 | F | Tronco photos on K12 and Clock Sat 2026-11-21 10:00, weights near both dates | "COMPARAR ↗" | Before "ANTES" / after "AHORA" with "12 DÍAS · −x KG" (or "— DÍAS · — KG" without weights) (§7) | C-023 |
| C-024 | Process death during camera | P2 | X | S0, notification listener revoked (a bound listener keeps the process alive and `am kill` does nothing) | "TOMAR FOTO · CARA"; `am kill $PKG` from another shell; shoot; accept | Photo saved as Cara | — |
| C-025 | Rotation on Fotos | P3 | X | C-022 | Rotate | Selected tab and timeline kept | — |
| C-026 | Delete a photo from History | P2 | F | C-019 | Historia > day > "Eliminar foto" > confirm | Photo gone from day detail and Fotos timeline; its IMG_*.jpg is gone from files/photos (run-as ls) | — |
| C-056 | Replace a photo | P1 | F | S0; Tronco photo on K12, then clock K13 | Fotos > tile 09/11 > "REEMPLAZAR", shoot, accept | "Foto reemplazada"; viewer still "9 de noviembre, 2026" · "Tronco"; "TIMELINE · 1 FOTO"; one IMG_*.jpg in files/photos, with a new name | — |
| C-057 | Cancel a replacement | P2 | N | C-056 | "REEMPLAZAR", back in the camera | Same photo, no snackbar, same IMG_*.jpg | — |
| C-058 | Replace the ANTES photo | P2 | F | S0; Tronco photos on K12 and K13 | Tile 09/11 > "REEMPLAZAR", shoot, accept | Tiles still 09/11 then 10/11; ANTES is the new 09/11 photo, AHORA the 10/11 one | — |
| C-027 | Calendar header and legend | P1 | F | FX-C, K13 | Open Historia | Month title, day 10 drawn as the outlined today cell, legend "PESO REGISTRADO", "FOTO", "CHECKS HECHOS", "SALIDA", "RECAÍDA", "NOCHE GANADA"; "SALIDAS 3 · NOCHES GANADAS 1"; "2 PESAJES · 0 FOTOS" (§9) | C-027 |
| C-028 | Day marks | P0 | F | FX-C, K13 | Inspect the grid | Days with checks, weights, the outing, the relapse outing (flagged differently) and the won night carry their marks; unmarked days plain (§9) | C-028 |
| C-029 | Day detail content | P1 | F | FX-C, K13 | Tap Fri 6 Nov, Sat 7 Nov, Mon 9 Nov, Tue 3 Nov | Fri 6: "Salida" "Planeada", "Gasto" S/ 150.00, Dinero exceeded, "Ánimo" "2 de 5", "Recaída" "Rompiste un tope". Sat 7: "Noche ganada" "S/ 100.00 (estimado)", checks Dieta "Sí", alcohol "No". Mon 9: "No planeada", "Salida no planeada". Tue 3: Gym and Dieta "Sí", others "—" (§9) | C-029 |
| C-030 | Empty day | P3 | F | FX-C | Tap a day with nothing | "Sin actividad" | — |
| C-031 | Month navigation | P2 | F | FX-C | Go back 2 months and forward 2 past today | No crash; past months show their data; future months empty | — |
| C-032 | Delete a weight from History | P2 | F | C-013 | Day detail "Eliminar peso" | Mark gone; Diario weight shows the previous value or "—" | — |
| C-033 | Rotation with day detail open | P2 | X | C-029 | Rotate | Detail stays open on the same day | — |
| C-034 | Calendar at font scale 2.0 | P2 | X | FX-C, font 2.0 | Open Historia | Day numbers and marks legible; no overlap that hides a mark | C-034 |
| C-035 | Capture without access | P1 | F | S0, listener not granted | Más > "Captura de notificaciones" | Privacy text; "ACCESO A NOTIFICACIONES" + "Abrir ajustes" opens the system list containing MyBest (§10) | C-035 |
| C-036 | Grant access and list apps | P1 | F | C-035 | Grant the [listener](emulator.md#notification-capture); back to the app | Access block gone on resume; "APPS A CAPTURAR" alphabetical launcher apps incl. Messages and MyBest | — |
| C-037 | Capture from a selected app | P0 | F | C-036 | Select Messages; N1 SMS | Más "Activa · 1 app"; entry "MESSAGES" (app label) with title, text and date/time under "NOTIFICACIONES GUARDADAS" (§10) | C-037 |
| C-038 | Stored unmodified | P1 | F | C-037 | N1 with `"Yapeaste S/ 12.50 a José — ¡gracias! 😀"` and a 300-char text; read the [database](emulator.md#read-or-replace-the-database) | `title` and `text` columns equal the posted strings byte for byte (ADR 0002) | — |
| C-039 | Unselected apps ignored | P1 | N | C-037 | N2 shell post; deselect Messages and send SMS | Neither stored | — |
| C-040 | Delete all | P1 | F | entries exist | "BORRAR TODO": cancel, then "Borrar" | "¿Borrar todo?" "Se borrarán todas las notificaciones guardadas. No se puede deshacer."; cancel keeps; Borrar → "Aún no hay notificaciones guardadas" (§10) | — |
| C-041 | Turn capture off | P1 | F | entries exist, Messages selected | "DESACTIVAR CAPTURA"; send SMS | All apps unselected; Más "Desactivada"; new SMS not stored; old entries still listed (§10) | — |
| C-042 | Access revoked | P2 | N | C-037 | `disallow_listener`; resume the screen; send SMS | Access block returns; nothing stored; no crash | — |
| C-043 | Capture after process death | P2 | X | C-037 | `am kill $PKG` (app in background); send SMS | Captured (system rebinds the listener) | — |
| C-044 | Reminder rows and picker | P1 | F | S0 | Set each RECORDATORIOS time; cancel the picker once; "Borrar" one | Values "HH:MM"; cancel keeps the old value; Borrar → "Sin definir"; "DÍA DE PESAJE" lists Lunes..Domingo | C-044 |
| C-045 | Nothing scheduled by default | P1 | F | S0 | W3 | No reminder work enqueued (principles) | — |
| C-046 | Weigh-in reminder needs day and time | P1 | F | S0 | Only HORA DE PESAJE 10:05: W3; then DÍA DE PESAJE Martes, clock K13 near 10:05: W2 | No `weight_reminder` with time only; with both, "Hoy te toca pesarte" / "Toca para registrar tu pesaje"; tap opens Pesaje (§7) | C-046 |
| C-047 | Photo reminder off by default, then on | P1 | F | C-046 setup, no photos | W2 with switch off; switch "FOTO DE PROGRESO CADA 4 SEMANAS" on; W2 next Tuesday | Off: only the weigh-in notification. On: also "Toca tu foto de progreso" / "Tómala hoy junto a tu pesaje."; tap opens Fotos (§7) | — |
| C-048 | Photo every 28 days | P2 | E | photo dated Tue 2026-11-10; switch on; weigh-in Martes | W2 on Tue Dec 1 (21 d) and Tue Dec 8 (28 d) | Dec 1: no photo notification; Dec 8: photo notification | — |
| C-049 | Picker survives rotation | P3 | X | S0 | Open a reminder picker; rotate | Picker still open or cleanly closed; no crash | — |
| C-050 | Notifications permission revoked | P2 | X | C-046 setup | `pm revoke` POST_NOTIFICATIONS; W2 | No notification; no crash | — |
| C-051 | Changing a reminder time replaces it | P3 | F | C-046 | Change HORA DE PESAJE to 11:00; W3 | One `weight_reminder` with tag `reminder-time:TUESDAY 11:00@America/Lima` | — |
| C-052 | Reinstall over existing data | P1 | X | S-C0 with weights and checks | `installDebug` again (no clear) | All data kept | — |
| C-053 | Edge-to-edge and nav modes | P2 | X | S-C0 | Gesture nav then 3-button nav: Diario, Más, Historia, Pesaje with keyboard | No content under the status or navigation bar; the bottom bar of Diario and Más above the system bar; keyboard does not cover the save button | C-053 |
| C-054 | Process death on a screen of Más | P3 | X | S-C0, Más > Historia | [process death](emulator.md#other-device-controls), then Back | Relaunches on Historia with its data; Back goes to Más | — |
| C-055 | Restore without photo files | P2 | E | B-style export with photos, then `pm clear`, import | Open Fotos, Historia | No crash; missing images show a placeholder (backup holds only the DB) | — |
