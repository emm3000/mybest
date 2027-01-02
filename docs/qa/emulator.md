# Drive the app on an emulator

Install the app, move the clock, fire reminders, post notifications and load data with `adb`.

*Proven* means the command was run on the image below (build `e2315235`, 2026-10-26). *Unconfirmed* means standard `adb` or read from the code, with no recorded run.

In every command `S` is the device serial (`emulator-5554`) and `PKG` is `com.emm.mybest`.

## Set up

The image is `google_apis_playstore`, API 36: a user build, so there is no `adb root`.

Create the AVD once per port. `avdmanager` leaves the GPU off and the device then never finishes booting, so set `hw.gpu.enabled=yes`, `hw.gpu.mode=host` and `hw.ramSize=4G` in its `config.ini`.

```sh
avdmanager create avd -n Medium_Phone_5554 -k "system-images;android-36;google_apis_playstore;arm64-v8a" -d medium_phone
emulator -avd Medium_Phone_5554 -port 5554 -no-window -no-audio -gpu host -no-snapshot-save -timezone America/Lima &
adb -s $S shell getprop sys.boot_completed      # wait for 1 before anything else
ANDROID_SERIAL=$S ./gradlew :app:installDebug   # without ANDROID_SERIAL it installs on every device
adb -s $S shell pm clear $PKG                   # fresh state
adb -s $S shell pm grant $PKG android.permission.POST_NOTIFICATIONS
adb -s $S shell am start -n $PKG/.MainActivity
```

- The emulator runs without a window. To watch it, drop `-no-window`.
- Lima is UTC-5 with no daylight saving, so there are no clock-change edge cases.
- `pm clear` also drops the notification permission and the listener grant. Grant them again after every clear.
- Use `installDebug`, not `installQa`: the two builds can be signed with different keys, and then the install fails with `INSTALL_FAILED_UPDATE_INCOMPATIBLE`.
- `monkey -p $PKG -c android.intent.category.LAUNCHER 1` exits with 251 and does not start the app on this image (proven).

## Look and tap

- Find a node with `adb -s $S shell uiautomator dump /sdcard/ui.xml && adb -s $S pull /sdcard/ui.xml`, then tap the center of its `bounds` with `adb -s $S shell input tap X Y`. Never guess coordinates from a screenshot.
- Type with `adb -s $S shell input text '80,5'`. A space is `%s`.
- Screenshot: `adb -s $S exec-out screencap -p > <file>.png`.
- The dump sometimes fails with "null root node" or a UiAutomation timeout. Delete `/sdcard/ui.xml` and retry. The timeout writes a FATAL EXCEPTION from the uiautomator process to `logcat -b crash`; it is not an app crash.
- Compose switches dump as `View` with `checked="false"` whatever their state. Judge selection and switches from the screenshot.

## Clock

The device clock is the only time source: `di/AppModule.kt` binds `Clock.System`, and there is no debug override. The app day follows a change of time zone at once; reminders follow it when the process starts, when the app comes to the front, or after their next run. Waits inside the app do not react to a clock jump.

**After every clock or time-zone change, force-stop and relaunch:** `adb -s $S shell am force-stop $PKG`. Only the cases that test a live rollover (A-001, C-007) skip this and wait in real time.

### Set the clock

| ID | Method | Status |
|---|---|---|
| M1 | `adb -s $S shell settings put global auto_time 0`, then `adb -s $S shell cmd alarm set-time <epoch_ms>` | Proven. Use this one |
| M3 | `adb -s $S shell am start -a android.settings.DATE_SETTINGS`, turn automatic time off and use the pickers | Proven, slow. Fallback for M1 |
| M4 | An AVD on the non-Play image `system-images;android-36;google_apis;arm64-v8a`, `adb -s $S root`, `adb -s $S shell date 110620002026.00` (`MMDDhhmmCCYY.ss`) | Unconfirmed. Needs another image download |

- Epoch milliseconds on macOS: `date -j -f "%Y-%m-%d %H:%M:%S %z" "2026-11-06 20:00:00 -0500" +%s`, times 1000.
- `cmd time_detector suggest_manual_time` and `cmd time_zone_detector suggest_manual_time_zone` fail with a SecurityException on this image (proven).
- Time zone: use the boot flag, or `adb -s $S shell cmd alarm set-timezone America/Lima` (proven).
- Back to normal: `adb -s $S shell settings put global auto_time 1`.

### Clock presets

"K3" in a case means: set this local time, confirm it with `adb -s $S shell date`, force-stop and relaunch.

| ID | Local time | App day | Why |
|---|---|---|---|
| K1 | Wed 2026-11-04 20:00 | Wed | weekday evening |
| K2 | Fri 2026-11-06 17:58 | Fri | 2 min before evening |
| K3 | Fri 2026-11-06 20:00 | Fri | Friday evening |
| K4 | Sat 2026-11-07 02:00 | Fri | night, still Friday |
| K5 | Sat 2026-11-07 04:58 | Fri | 2 min before rollover |
| K6 | Sat 2026-11-07 09:00 | Sat | Saturday morning |
| K7 | Sat 2026-11-07 12:30 | Sat | past morning |
| K8 | Sat 2026-11-07 20:00 | Sat | Saturday evening |
| K9 | Sun 2026-11-08 09:00 | Sun | Sunday morning |
| K10 | Sun 2026-11-08 19:00 | Sun | Sunday evening |
| K11 | Mon 2026-11-09 03:00 | Sun | still Sunday |
| K12 | Mon 2026-11-09 09:00 | Mon | Monday morning |
| K13 | Tue 2026-11-10 10:00 | Tue | mid-month weekday |
| K14 | Fri 2026-11-27 10:00 | Fri | 3 days before Nov 30 |
| K15 | Mon 2026-11-30 10:00 | Mon | month end |
| K16 | Tue 2026-12-01 10:00 | Tue | new month |
| K17 | Wed 2026-12-30 10:00 | Wed | year end, 3 days before Jan 2 |
| K18 | Thu 2027-02-25 10:00 | Thu | 3 days before Feb 28 (2027 is not a leap year) |
| K19 | Fri 2026-10-30 20:00 | Fri | previous month's Friday |

## Reminders

Each reminder is unique periodic work named `pre_outing_reminder_friday`, `pre_outing_reminder_saturday`, `check_in_reminder`, `weight_reminder` or `debt_reminder`. It is scheduled at app start, when its time changes, and when the app comes to the front in another time zone. Its date is at the hour of Ajustes, also after a late run. A date that is already right is kept, so after a clock jump the reminder waits for its old date until the time is changed in Ajustes. The check-in, debt and photo reminders check their condition again when they run.

| ID | Method | Status |
|---|---|---|
| W1 | Set the clock a few minutes early and relaunch. In Ajustes pick a different time 2–3 min ahead. Keep the screen on and wait up to 15 min | Unconfirmed. Slow |
| W2 | Schedule the reminder and move the clock past it without a force-stop. Find the job with `adb -s $S shell dumpsys jobscheduler $PKG` (`androidx.work.systemjobscheduler:u0a<uid>/<jobId>`), then `adb -s $S shell cmd jobscheduler run -f -n androidx.work.systemjobscheduler $PKG <jobId>`. Without `-n` it answers "Could not find job" | Proven. Use this one |
| W3 | List queued work: `adb -s $S shell am broadcast -a androidx.work.diagnostics.REQUEST_DIAGNOSTICS -p $PKG`, then `adb -s $S logcat -d -s WM-DiagnosticsWrkr`. Tags read `reminder-time:<HH:MM>@<zone>` | Proven |
| W4 | Open the screen a notification opens: `adb -s $S shell am start -f 0x20000000 -n $PKG/.MainActivity -a com.emm.mybest.<ACTION>` with `ACTION_PRE_OUTING`, `ACTION_CHECK_IN`, `ACTION_DEBTS`, `ACTION_ADD_WEIGHT`, `ACTION_ADD_PHOTO` or `ACTION_WEEKLY_SUMMARY`. During a live outing, also `ACTION_DRINK_PRICE`, `ACTION_OTHER_EXPENSE` and `ACTION_CUT_WRISTBAND` | Proven. Tests the routing, not the worker. The flag is `FLAG_ACTIVITY_SINGLE_TOP`, which the notifications use: without it a second activity opens over the first |

See what was posted with `adb -s $S shell dumpsys notification --noredact` (look for `pkg=com.emm.mybest`). Open the shade with `adb -s $S shell cmd statusbar expand-notifications`. Channels: `weight_reminder`, `pre_outing_reminder`, `check_in_reminder`, `photo_reminder`, `debt_reminder`, `live_outing`, `return_reminder`.

`uiautomator dump` fails while the countdown of the live notification is on screen: take its coordinates from a screenshot.

A reboot puts the emulator back on the time zone of its boot flag. With `auto_time 1` it also goes back to the host's clock. With `auto_time 0` it keeps the clock that was set (proven). To miss a reminder with the phone off, set the clock 20 minutes behind the host, schedule the reminder 5 minutes ahead, and run `adb -s $S shell 'settings put global auto_time 1; sleep 3; reboot'` before it is due. Without the pause the setting can be lost, and the old clock stays. To test one during a live outing, plan it on the real app day. Before 05:00, boot with a zone where it is already later.

Moving the clock past 05:00 makes the app remove the live notification. To see the system remove it without the app, set the clock first, let the app post it, and wait.

Revoke the permission with `adb -s $S shell pm revoke $PKG android.permission.POST_NOTIFICATIONS`.

### Return reminder

It is an alarm of `AlarmManager`, not a job. A force-stop drops it, and opening the app sets it again. The system can take some seconds to finish a force-stop, so list the alarm before you go on. Kill the process with `adb -s $S shell am kill $PKG`, which keeps it.

- List it: `adb -s $S shell dumpsys alarm`, and look for `ACTION_UPDATE_RETURN_REMINDER`. It is set for half of the time left until the last minutes, so its time is not the time of the reminder.
- Force Doze: `adb -s $S shell dumpsys battery unplug`, screen off, then `adb -s $S shell dumpsys deviceidle force-idle`. Check it with `adb -s $S shell dumpsys deviceidle get deep`, which must say `IDLE` until the end. Undo it with `dumpsys deviceidle unforce` and `dumpsys battery reset`.

## Notification capture

Grant the listener (proven), or revoke it with `disallow_listener`. By hand: Más > Captura de notificaciones > "Abrir ajustes".

```sh
adb -s $S shell cmd notification allow_listener $PKG/com.emm.mybest.data.capture.NotificationCaptureService
```

The capture list only shows apps with a launcher icon, so a test notification must come from one of them.

| ID | Source | Status |
|---|---|---|
| N1 | SMS: `adb -s $S emu sms send 5551234 "Yapeaste S/ 12.50 a José"`. Open Messages once first (`adb -s $S shell am start -a android.intent.action.MAIN -c android.intent.category.APP_MESSAGING`, "Use Messages without an account"). The stored title is `555-1234` | Proven. Use this one |
| N2 | Shell: `adb -s $S shell cmd notification post -S bigtext -t "Plin" qa1 "Recibiste S/ 30.00"`. Shell has no launcher icon, so this only serves "not selected, not captured" | Unconfirmed |
| N3 | MyBest: fire one of its reminders. The capture list does not offer it, so this only serves "never captured". To test a selection of an earlier version: revoke the listener, add `INSERT INTO capture_app (package_name) VALUES ('com.emm.mybest')` ([replace the database](#read-or-replace-the-database)), open the app and only then grant the listener. With the listener granted, the system starts the app halfway and it keeps writing to the old file | Proven |
| N4 | Clock timer: `adb -s $S shell am start -a android.intent.action.SET_TIMER --ei android.intent.extra.alarm.LENGTH 5 --ez android.intent.extra.alarm.SKIP_UI true`. Clock posts an ongoing "Firing" notification after 5 s. Stop it with `adb -s $S shell am force-stop com.google.android.deskclock` | Proven |

## Other device controls

| Need | Command |
|---|---|
| Rotation | `adb -s $S shell settings put system accelerometer_rotation 0`, then `settings put system user_rotation 1` (landscape) or `0` (portrait) |
| Process death | `adb -s $S shell input keyevent KEYCODE_HOME`, `adb -s $S shell am kill $PKG`, then reopen from Recents (`input keyevent KEYCODE_APP_SWITCH`, tap the card). `am kill` does nothing for a few seconds after HOME: repeat it until `pidof $PKG` prints nothing |
| Lock with a PIN | `adb -s $S shell locksettings set-pin 1234`, then `input keyevent KEYCODE_SLEEP` and `KEYCODE_WAKEUP`; remove it with `locksettings clear --old 1234` (proven). To unlock, open the PIN screen and type it with `input text 1234` and `input keyevent ENTER`; that screen is black in a screenshot |
| Font scale | `adb -s $S shell settings put system font_scale 1.3` (or `2.0`); reset to `1.0` |
| System dark or light | `adb -s $S shell cmd uimode night yes` or `no` |
| 3-button navigation | `adb -s $S shell cmd overlay enable com.android.internal.systemui.navbar.threebutton` (gestures: `...navbar.gestural`) |
| Back | `adb -s $S shell input keyevent KEYCODE_BACK` |
| Double tap | `adb -s $S shell "input tap X Y; input tap X Y"` in one call |
| Permissions list | `adb -s $S shell dumpsys package $PKG`, section `requested permissions`; or `aapt2 dump permissions app/build/outputs/apk/debug/app-debug.apk` |
| TalkBack | `adb -s $S shell settings put secure enabled_accessibility_services com.google.android.marvin.talkback/com.google.android.marvin.talkback.TalkBackService` (installed on this image, proven); or read `content-desc` and `text` in the dump. What it says: TalkBack settings > Advanced > Developer settings > Log output level > VERBOSE, then `Speaking fragment` in a running `adb -s $S logcat`. Swipe and tap with `adb -s $S emu event mouse X Y 0 1` (finger down or moved) and `... 0 0` (up), because `input swipe` and `input tap` skip TalkBack. `uiautomator dump` turns it off while it runs (proven) |
| Almost full disk | `adb -s $S shell df -k /data`, then `adb -s $S shell fallocate -l <bytes> /data/local/tmp/fill` with the free bytes minus what must stay free (multiply on the computer: the shell of the device overflows above 2 GB); `adb -s $S shell rm /data/local/tmp/fill` when done. Android frees some space by itself after a few seconds: to keep nothing free, append to a second file in a loop while the case runs. A file written on a full disk can look complete until a reboot: compare `ls -s` with its size |
| Fold the WAL of WorkManager | Without it, the start-up check may not fail on a full disk, because its writes fit in the WAL. With space, capture off (`cmd notification disallow_listener`, or the process does not die) and the process dead: `adb -s $S exec-out run-as $PKG cat no_backup/androidx.work.workdb > w.db`, the same for `-wal`, `sqlite3 w.db "PRAGMA wal_checkpoint(TRUNCATE)"`, `adb -s $S push w.db /data/local/tmp/w.db`, then `adb -s $S shell "run-as $PKG sh -c 'cp /data/local/tmp/w.db no_backup/androidx.work.workdb && rm -f no_backup/androidx.work.workdb-wal no_backup/androidx.work.workdb-shm'"` (proven) |
| Files for the picker | `adb -s $S push f /sdcard/Download/`, then `adb -s $S shell content call --uri content://media --method scan_volume --arg external_primary` (proven) |

## Read or replace the database

Read it: copy the main file and its `-wal`, because the main file alone is nearly empty (proven).

```sh
adb -s $S exec-out run-as $PKG cat databases/my_best_db > db
adb -s $S exec-out run-as $PKG cat databases/my_best_db-wal > db-wal
sqlite3 db "SELECT title, text FROM captured_notification"
```

Replace it without the import screen (proven):

```sh
adb -s $S push fx.db /data/local/tmp/x.db
adb -s $S shell am force-stop $PKG
adb -s $S shell run-as $PKG sh -c 'cp /data/local/tmp/x.db databases/my_best_db && rm -f databases/my_best_db-wal databases/my_best_db-shm'
```

## Seeds

Data entered through the UI. For data over several days, repeat the action at each clock preset. An app day holds one outing or one won night.

| Seed | Steps |
|---|---|
| S0 | `pm clear`, grant POST_NOTIFICATIONS, launch |
| S-A0 | S0. Ajustes: "COSTO TÍPICO DE UNA SALIDA" 100, "LÍMITE DE SALIDAS AL MES" 4, GYM 4, DIETA 5, INGLÉS 3, ALCOHOL 2. Deudas: "Banco", saldo 2000, cuota 400, día 15. Meta de compra: "Zapatillas", 450 |
| S-A1 | S-A0. At K3, set S/ 100, 3 and 2:00 on the limits screen, then "Ponerme la pulsera". Leaves a planned outing pending on Fri 6 Nov |
| S-B0 | S0 |
| S-C0 | S0. Ajustes: PESO OBJETIVO 75, GYM 4, DIETA 5, INGLÉS 3, ALCOHOL 2 |

Photos cannot be seeded by fixture, because the rows point at files in app storage. Take them through the UI.

## Fixtures

A fixture is an exported backup edited with `sqlite3` on the host, so it always has the schema of the build under test. The import path is proven.

1. On S0, Ajustes > BACKUP "Exportar" to Downloads as `base.db`, then `adb -s $S pull /sdcard/Download/base.db`.
2. `cp base.db fx.db && sqlite3 fx.db < fx.sql`, where `fx.sql` is the blocks below that the fixture needs.
3. Push `fx.db` to Downloads and scan it (see [Other device controls](#other-device-controls)).
4. "+ Importar" and pick `fx.db`. The app relaunches itself after about 1.5 s. Or replace the database directly, as above.

Column facts: dates are `YYYY-MM-DD`; money is in cents; times are minutes since midnight (02:00 = 120); a pending outing has `spent_cents` NULL; `mood` is NULL when pending or left out; `is_done` 1 on `ALCOHOL` means drank; `weigh_in_day` is the ISO number (Monday = 1).

Every fixture except FX-V9 and FX-HASH starts with `setup.sql`:

```sql
-- setup.sql
INSERT OR REPLACE INTO user_setup (id, target_weight_kg, monthly_outing_limit, typical_outing_cost_cents,
  gym_weekly_target, diet_weekly_target, english_weekly_target, alcohol_weekly_target,
  pre_outing_reminder_minutes, check_in_reminder_minutes, weigh_in_day, weigh_in_reminder_minutes,
  is_photo_reminder_enabled, debt_reminder_minutes)
VALUES (1, 75.0, 4, 10000, 4, 5, 3, 2, NULL, NULL, NULL, NULL, 0, NULL);
INSERT INTO debt (name, balance_cents, installment_cents, payment_day) VALUES ('Banco', 200000, 40000, 15);
INSERT OR REPLACE INTO purchase_goal (id, name, price_cents) VALUES (1, 'Zapatillas', 45000);
```

| Fixture | Content |
|---|---|
| FX-A3 | Three checked-in outings: 90, 120 and 150 soles |
| FX-A2P | FX-A3 with the 10-16 row's `spent_cents, drinks, return_minutes, mood` set to NULL |
| FX-A3U | FX-A3 with the 10-23 row replaced by `('2026-10-23','UNPLANNED',NULL,NULL,NULL,30000,NULL,NULL,2)`. Average (90+120+300)/3 = S/ 170.00 |
| FX-A2PEND | Two pending outings, Wed 4 and Fri 6 Nov |
| FX-AW | The week Nov 2–8 |
| FX-C | FX-AW plus an unplanned outing on Mon 9 Nov |
| FX-A60 | 60 checked-in outings, one every three days back from 9 Nov, the spend growing with the age |
| FX-BIG | 4,500,000 captured notifications, so a restore takes seconds (about 480 MB: it needs 1.5 GB free on `/data`) |
| FX-V9 | `base.db`, then `PRAGMA user_version = 9;` |
| FX-HASH | `base.db`, then `UPDATE room_master_table SET identity_hash = 'qa-other-hash' WHERE id = 42;` |

```sql
-- FX-A3
INSERT INTO outing (app_day, kind, limit_money_cents, limit_drinks, limit_return_minutes, spent_cents, drinks, return_minutes, mood) VALUES
  ('2026-10-09','PLANNED',10000,3,120,9000,2,90,4),
  ('2026-10-16','PLANNED',10000,3,120,12000,4,150,2),
  ('2026-10-23','PLANNED',10000,3,120,15000,3,100,3);
```

```sql
-- FX-A2PEND
INSERT INTO outing (app_day, kind, limit_money_cents, limit_drinks, limit_return_minutes, spent_cents, drinks, return_minutes, mood) VALUES
  ('2026-11-04','PLANNED',10000,3,120,NULL,NULL,NULL,NULL),
  ('2026-11-06','PLANNED',10000,3,120,NULL,NULL,NULL,NULL);
```

```sql
-- FX-AW: the 4 Nov outing kept its limits, the 6 Nov one broke the money limit
INSERT INTO outing (app_day, kind, limit_money_cents, limit_drinks, limit_return_minutes, spent_cents, drinks, return_minutes, mood) VALUES
  ('2026-11-04','PLANNED',10000,3,120,9000,2,90,4),
  ('2026-11-06','PLANNED',10000,3,120,15000,3,100,2);
INSERT INTO won_night (app_day, estimated_cost_cents) VALUES ('2026-11-07', 10000);
INSERT INTO daily_check (app_day, type, is_done) VALUES
  ('2026-11-02','GYM',1), ('2026-11-03','GYM',1), ('2026-11-03','DIET',1),
  ('2026-11-07','DIET',1), ('2026-11-07','ALCOHOL',0), ('2026-11-06','ALCOHOL',1);
INSERT INTO daily_weight (id, date, weight, note, created_at, updated_at) VALUES
  ('w1','2026-11-02',80.4,NULL,0,0), ('w2','2026-11-08',79.9,NULL,0,0);
INSERT INTO debt_payment (debt_id, month, amount_cents) VALUES (1,'2026-11',40000);
UPDATE debt SET balance_cents = 160000 WHERE id = 1;
INSERT INTO goal_contribution (app_day, amount_cents) VALUES ('2026-11-05', 10000);
```

```sql
-- FX-A60
WITH RECURSIVE n(i) AS (SELECT 0 UNION ALL SELECT i + 1 FROM n WHERE i < 59)
INSERT INTO outing (app_day, kind, limit_money_cents, limit_drinks, limit_return_minutes, spent_cents, drinks, return_minutes, mood)
  SELECT date('2026-11-09', (-3 * i) || ' days'), 'PLANNED', 10000, 3, 120, 4000 + 200 * i, 2, 90, NULL FROM n;
```

```sql
-- FX-BIG
WITH RECURSIVE n(i) AS (SELECT 1 UNION ALL SELECT i + 1 FROM n WHERE i < 4500000)
INSERT INTO captured_notification (package_name, title, text, posted_at_epoch_ms, notification_key)
  SELECT 'com.example.bank', 'Aviso ' || i, 'Pagaste S/ ' || i || ' en la tienda', 1793900000000 + i, 'key' || i FROM n;
```

```sql
-- FX-C: FX-AW plus this row
INSERT INTO outing (app_day, kind, limit_money_cents, limit_drinks, limit_return_minutes, spent_cents, drinks, return_minutes, mood) VALUES
  ('2026-11-09','UNPLANNED',NULL,NULL,NULL,20000,NULL,NULL,3);
```
