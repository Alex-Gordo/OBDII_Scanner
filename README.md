# OBDII Scanner

An Android app that shows live data and checks faults on Lexus hybrids, through a Veepeak OBDCheck BLE+ adapter. It opens on an LFA-style dial, and it works without a car in demo mode.

- **Cars:** 2019 Lexus IS 300h, 2019+ Lexus ES 300h, and a basic profile for any OBD-II car.
- **Phone:** Android 8 or newer. The target is a OnePlus 12 with Android 14+.
- **Read-only:** it never clears codes and never sends write, coding, or actuation commands. See [Safety](#safety).

> **Status:** not yet tried on a real car or adapter. The hybrid readings come from public community lists and are unverified on these cars. See [Real-car verification](#real-car-verification).

## Screenshots

The dial and the hybrid system play as short videos. Everything here shows demo mode, so the numbers are made up.

![The dial with the phone sideways: engine speed, road speed, clock and trip](docs/screenshots/dial-landscape.webp)

<table>
  <tr>
    <td align="center" width="33%"><img src="docs/screenshots/dial.png" alt="The dial with the phone upright"><br><b>The dial</b></td>
    <td align="center" width="33%"><img src="docs/screenshots/hybrid-system.webp" alt="A drawing of the car with the power flow between battery, motors, engine and wheels"><br><b>Hybrid system</b></td>
    <td align="center" width="33%"><img src="docs/screenshots/hybrid-battery.png" alt="Charge, power, voltages and temperatures of the hybrid battery"><br><b>Hybrid battery</b></td>
  </tr>
  <tr>
    <td align="center" width="33%"><img src="docs/screenshots/all-sensors.png" alt="A list of sensor values with status marks"><br><b>All sensors</b></td>
    <td align="center" width="33%"><img src="docs/screenshots/engine-light.png" alt="Trouble code P0420 explained in plain words, with what to do"><br><b>Why is the light on?</b></td>
    <td align="center" width="33%"><img src="docs/screenshots/statistics.png" alt="Distance, time, fuel and engine-off share over all trips, with example numbers"><br><b>Statistics</b></td>
  </tr>
</table>

## Documentation

| Document | What it covers |
| --- | --- |
| [Architecture](docs/ARCHITECTURE.md) | Modules, connection, polling, safety, storage, and how to add a reading or a car |
| [The dial](docs/LFA_CLUSTER.md) | The start screen, its menus, warning lamps, and motion |
| [Engine sound](docs/ENGINE_SOUND.md) | The LFA-style V10, simulated gears, and Bluetooth audio |
| [PID tables](PIDS.md) | Every request to the car, its formula, source, and confidence level |
| [Roadmap](docs/ROADMAP.md) | Accepted ideas for later |
| [Design history](DESIGN.md) | Why the dial looks as it does |

## Modules

| Module | Role |
| --- | --- |
| `shared` | Kotlin Multiplatform code without Android: adapter protocol, decoders, vehicle profiles, alerts, reports, sound maths, demo car |
| `app` | The Android app: Compose screens, Bluetooth, notifications, storage, native engine sound |
| `designshots` | Desktop renders of the dial, the needle check, and the launcher icon script |

## Build

Requirements: JDK 17+, and the Android SDK with platform 37 and the NDK and CMake versions in `app/build.gradle.kts`.

```bash
# from the repository root
./gradlew :shared:jvmTest
./gradlew :app:testDebugUnitTest
./gradlew assembleRelease
./gradlew :designshots:needlePlateCheck
./scripts/check-file-length.sh
```

`:app:testDebugUnitTest` includes tests of the connection logic and of the real screens. They run on the JVM with Robolectric and the demo adapter, so they need no phone or emulator. The first run downloads an Android image.

`check-file-length.sh` fails when a code file has more than 200 lines. Split the file instead of raising the limit. Third-party code is not checked.

GitHub Actions runs the same five steps on every pull request and on `main` (`.github/workflows/ci.yml`). Each run keeps the APK as an artifact.

### Download the latest build

Every merge to `main` publishes its APK on one page, [Latest build](https://github.com/Alex-Gordo/OBDII_Scanner/releases/tag/latest-build), replacing the one before. The [direct link](https://github.com/Alex-Gordo/OBDII_Scanner/releases/download/latest-build/obdii-scanner.apk) never changes. This repository is public, so anyone can download it without a GitHub account.

These builds are signed with the shared key, so each one installs over the last. The key is the repository secret `OBD_DEBUG_KEYSTORE_BASE64`, which holds the keystore file as base64. Without it, the run shows a warning and publishes nothing. To publish again without a merge, open **Actions → CI → Run workflow** on `main`.

`assembleRelease` makes the optimized APK that GitHub publishes. R8 removes the code that nothing uses, which makes it less than half the size of a debug build, and Android runs it faster. It keeps the names, so error reports stay readable. `assembleDebug` is quicker to build and can be used with a debugger. Both use the same key, so either one installs over the other. The unit tests run on code that R8 has not touched, so after a change to `proguard-rules.pro`, to native code, or to a library, open the app from the optimized APK once.

Optimized APK: `app/build/outputs/apk/release/app-release.apk`

Sideload:

```bash
adb install -r app/build/outputs/apk/release/app-release.apk
```

### Updating an installed build

Android installs a newer APK over an older one only when both have the same signing key, and every computer makes its own debug key. To keep one key across computers, pass a debug keystore with the standard Android debug passwords:

```bash
./gradlew assembleRelease -PobdDebugKeystore=/path/to/debug.keystore
```

The environment variable `OBD_DEBUG_KEYSTORE` does the same. Without either, the build uses this computer's own debug key, and so do the artifacts of GitHub Actions runs. Never commit the keystore: this repository is public.

If an install fails with `INSTALL_FAILED_UPDATE_INCOMPATIBLE`, the installed app has another key. The emulator may only say "Could not parse error string". Uninstalling the app deletes its saved trips and settings, so first save a [backup](#backup) if the app still opens. Then uninstall it once and install again:

```bash
adb uninstall dev.is300h.obd
```

On the phone: enable install from unknown sources for the file manager or `adb`, then open **OBDII Scanner**. Grant Bluetooth Scan/Connect (Android 12+) and Notifications (Android 13+). Older versions ask for location, which Android needed for Bluetooth scans.

## Use

The app opens on the dial and plays a demo drive until a car is connected. Tap **Connect**, then:

1. Pick a vehicle profile: IS 300h (2019), ES 300h (2019+), or Generic OBD-II.
2. Plug in the Veepeak, ignition/READY on.
3. **Scan** and connect over BLE, or pair Classic SPP in Android Bluetooth settings (PIN usually `1234`) and connect. A scan asks for the Bluetooth permission when it is missing, says so when Bluetooth is off, and ends after 30 seconds.
4. **Demo adapter** runs the same UI with simulated IS/ES/generic replies. After a short warm-up the demo cycles EV → assist → charge → regen so Overview and power-flow move. The demo car stores the code P0420, so the alerts and the fault check have something to show. Demo trips and battery scores are not saved, and demo reports are marked DEMO.
5. **Hybrid** shows the power flow as a moving picture, with engine and motor speed and torque, inverter temperatures, charge, and battery power. **Battery** is the block monitor with a voltage-diff lamp. A dash means that the car gave no answer.
6. Raw terminal accepts AT commands and read requests. Write/clear/security services are blocked. After `ATZ` the app sets the adapter up again.
7. CSV session log can be shared from the Log screen.
8. Once connected, the app returns to the dial. The tabs **Dial**, **Hybrid**, **Battery**, **Trip**, and **Tools** are on every page, and a sideways swipe does the same. A tap on the dial shows details beside it. See [docs/LFA_CLUSTER.md](docs/LFA_CLUSTER.md).
9. The screen stays on while the dial shows a car that is on. With the car off, or without one, it goes dark as usual. **Tools → Settings → Keep the screen on** switches this off.
10. When you switch the car off, the dial says **Car is off** and the trip is saved. The app starts again by itself when the car is on.
11. Optional **engine sound**, switched with **Sound** on the dial (a long press opens its settings), with simulated gears that follow road speed and the pedal. See [docs/ENGINE_SOUND.md](docs/ENGINE_SOUND.md).

### Extra tools

The **Tools** tab lists the tools. Trips and fuel cost are on the **Trip** screen, the yearly fuel export is on **CSV session log**, and auto-start is on the **Connect** page, behind the small button at the top right.

1. **Alerts** — new DTCs (Mode 03/07/0A, optional Toyota Mode 13), hot engine coolant (from 105 °C), HV temperature, 12 V low, block-delta drift. A hot engine or inverter (110 °C), a hybrid battery from 50 °C, a low 12 V battery while driving, and dangerous codes such as misfires are **urgent**: they pop up with sound. A reading that stays dangerous sounds again every five minutes and keeps a red banner on the dial. Codes do not use the banner. If the car does not answer a reading, the alerts page says which warnings cannot come. Thresholds are editable, with a decimal point or comma. Local notifications. Codes are never cleared.
2. **Why is the light on?** — asks the car whether its own engine light is on, lists each code as confirmed, suspected, or waiting for a retest, and shows the speed, engine speed, and temperatures the car saved when it stored a fault (Mode 02 freeze frame). Also: distance driven with the light on, distance and warm-ups since codes were cleared, and unfinished self-tests. On the hybrids it also asks the brake and airbag units for their codes, only while the car stands still. It tries Toyota Mode 13 first, and UDS `19 02` if a unit does not answer that. Neither is confirmed on these cars, so a unit may stay silent. About 8,600 standard engine, hybrid, and network codes come with likely causes, signs to notice, and a longer text, offline. Those are general texts for all makes, so the app's own words come first. Share it as a PDF. Also reachable from the alerts beside the dial, and from **All sensors** while the light is on.
3. **Early engine warnings** — shows the car's own self-test results (Mode 06): misfires per cylinder for this drive and on average, and which tests passed, came close, or fell outside their limits. These numbers move before a trouble code appears. A test that has not run says so. Sends `0600` to `06A0` to list the tests, then one `06xx` read for each. It starts no test.
4. **12 V battery** — each time the app connects, it reads the voltage at the plug from the adapter (`ATRV`) before it asks the car anything. If the car is not charging and was not in use in the last hour, the reading is saved as a resting voltage: good from 12.4 V, getting low from 12.1 V, weak below that, with an alert. After six readings the screen says whether the battery is falling. The adapter can be off by a few tenths of a volt. Demo readings are not saved.
5. **Auto-start** — toggle on the Link screen. A `connectedDevice` foreground service keeps the trip log running. `ACL_CONNECTED` tries to start it when a saved/likely OBD adapter connects. Android may still require the app to have been opened recently. The service connects only when nothing is connected or connecting.
6. **Recording in the background** — while a real adapter is connected, the same service keeps the trip going with the screen off or another app open, also with auto-start off. A notification shows that. After a lost link the app tries again, waiting 1 to 30 seconds between attempts, for 15 minutes or until you press **Cancel**. With auto-start on it goes on after that.
7. **Battery health** — guided rest → hard acceleration (only when safe) → rest. A score needs cell readings at rest and under load. Without them the test reports "not enough data". The test stops if the connection ends. Saves dated scores, compares over time and across profiles, and can share a test certificate PDF. Score and outlook are local heuristics, not a dealer diagnosis or remaining-years prediction.
8. **Used-car check** — one tap: MIL, readiness (`0101`), stored/pending/permanent DTCs, distance since clear (`0131`), hybrid snapshot. Share PDF or text.
9. **Test my car** — one button, one drive, one file. Also in the Hybrid details beside the dial. While the car stands still, it asks once for every reading: the standard ones that the car lists, every hybrid reading known from public lists, and the extra engine readings. Then it says that you can drive, and it records the raw replies until you stop. Speed and engine speed are read in every turn, so each hybrid value can be checked against what the car was doing. The phone needs no touch meanwhile: the screen can be off, a lost adapter comes back by itself, and the test ends five minutes after the car goes quiet, or after two hours. If you drive off early, the open questions wait for the next stop. It only reads. An answer does not prove that a value is right. The hybrid and engine lists are adapted from [OBDb](https://github.com/OBDb/Lexus-ES-300h), [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/). **Replay this drive** plays a saved drive back in the whole app, and **Open a recording** does the same with a file from another phone, for example in an emulator. The dial then says **Replay**, and nothing is saved as a trip.
10. **EV-mode / trips** — % time and distance with RPM ≈ 0 while moving. Regen Wh is estimated from pack current and voltage while the car moves with the engine off, because charging from the engine is not regen. It needs those community PIDs to respond.
11. **Fuel cost in ₪** — liters from `015E` fuel rate, else MAF estimate. Price per liter is user-set. Default **7.00 ₪/L is a labelled placeholder**, not a claim about the current regulated 95-octane price. Yearly CSV export.
12. **CAN/PID explorer** — poll a header + request (optional Mode 21 scan range), highlight bytes that change between two replies to the same request, annotate, export CSV. `7DF` asks every ECU. Any other header needs an allowed reply address, which is the header plus 8. The last 5,000 samples are kept. Read-only: modes 01/03/07/09/0A/13/21/22.

There is no cloud sync, and the app has no internet permission.

### All sensors

**Tools → All sensors**, or the Hybrid details beside the dial. One page with every value the app can read from the car.

- **Colour and word:** OK, Watch, or Not OK, with the limit next to it. Problems are named at the top.
- **Only where a limit is known:** engine light, fault codes, coolant, hybrid battery temperature, inverter, 12 V, the gap between battery blocks, and the long-term fuel trim. Fault codes cover the engine and hybrid units, not brakes and airbags. They are general or owner figures, not Lexus limits. All other values stay without a verdict.
- **Extra standard sensors:** the car is asked which Mode 01 readings it has (`0100`, `0120`, and so on). The page reads the ones it can decode, such as outside air, oil temperature, fuel trims, and odometer, a few in each round and only while it is open.
- **Extra engine readings on the ES 300h:** oil pressure, electric coolant pump, thermostat and fan effort, fuel pressures, misfires per cylinder, and learned corrections. They answered on another 2019 ES 300h, not yet on the owner's car, so they get no verdict. Adapted from [OBDb](https://github.com/OBDb/Lexus-ES-300h), [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/). See [PIDS.md](PIDS.md).
- **What your car offers:** the end of the page lists what this car does not have, and the raw bytes of readings that the app cannot decode yet.

### Statistics

**Trip → Statistics**, or **Tools → Statistics**. It adds up the saved trips for this month, this year, or all time, for one car profile or all: distance, time, fuel, cost, engine-off share, records, and a few facts. **Show an example** fills the page with made-up numbers until the first trip is saved.

- Only trips made with the app connected count. The car's own counter of km since codes were cleared (`0131`) is saved with each trip and shows about how far the car went without the app. Clearing the codes restarts it, so that stretch is left out. So is a jump that is too big to be real, such as after a change of car.
- Trips of the same car less than five minutes apart count as one, because a lost link ends a saved trip.
- A trip without a fuel reading is shown as unknown, not as 0 L.
- Acceleration and braking are averages over about three seconds, because speed arrives in whole km/h. A trip saved by an older version has none.
- Everything stays on the phone and out of Android's own backups, so uninstalling the app deletes it. Save a backup first.

### Backup

**Tools → Settings → Backup**. **Save a backup** writes one text file to a place you choose, such as Downloads or Google Drive. **Restore a backup** reads it on a new install or another phone.

- **In the file:** trips, battery tests, 12 V readings, sound measurements, and settings. Statistics are added up from the trips, so they come back too.
- **Not in the file:** the adapter, auto-start, a trip that is still running, recordings of **Test my car**, session logs, and reports.
- Restoring adds what is missing and deletes nothing, so a second restore changes no trips. Settings change to those in the file. Disconnect the adapter first.
- The file is not encrypted. It shows when and how far you drove, but no location.
- Nothing is saved by itself. Make a new backup now and then.

## Conceptual UX borrowings

Ideas only. No code, assets, or proprietary data were copied.

- **Dr. Prius / Dr. Hybrid:** real-time block chart, voltage-diff lamp with public ~0.1–0.3 V owner guidance, guided full-battery test, shareable test certificate, dated local reports. Reverse-beep and similar toggles are writes, so they are documented and not implemented.
- **Hybrid Assistant:** one-screen ICE + MG1/MG2 RPM and torque, inverter/motor temps, SOC, HV current/power, and a power-flow view.
- **Car Scanner ELM OBD2:** profile-based dashboards and compact gauge cards.
- **[obd2-reader](https://github.com/zakwakian/obd2-reader):** several readings in one request, a fast Bluetooth link, a second connection attempt, and leaving a car alone that is switched off.
- **Torque Pro:** public Toyota hybrid extended-PID lists used as a formula cross-check, not as copied PID files.

2019+ Toyotas often put a Central Gateway on the OBD port. Requests usually pass, but some addresses differ and polling is slower. Use the terminal or explorer to look for missing readings.

## Code descriptions

The general descriptions of standard codes come from [OBDex](https://github.com/foerbsnavi/OBDex) (CC0-1.0), version of 7 November 2026, commit `9ba1ffa`. They add about 3 MB to the app. Repair costs and the do-it-yourself flag are left out. OBDex has no Toyota-only codes, such as P1604 or C1252, so `DtcMeanings.kt` still explains those. Its chassis (C) and body (B) codes are left out too, because Toyota uses many of them for something else: the standard name of B0116 is a camera washer, but Toyota used it for an airbag.

To update them, run `./scripts/build-code-library.py <OBDex checkout>` (Python 3 with PyYAML).

## Car audio tuning

Independent of OBD. The factory IS/ES head unit only exposes Bass/Mid/Treble (about −5..+5), Balance, Fader, and ASL. The app cannot change those settings.

The IS 300h presets follow the owner's stages: Stage 1 is head-unit power only (Helix Ci3 doors, JBL Club 34F dash, deadened doors, no amp/sub/DSP), Stage 2 is sub plus mono amp, Stage 3 is DSP. Stage 1 recommendations stay within Bass, Mid, Treble, Balance, Fader, and ASL. The head unit has no crossover. Target curves are flat, car house, and rock/metal punchy (gentle 60–100 Hz emphasis, no sub-40 Hz chase, smooth 2.5–4 kHz presence).

**Check my speakers** does the whole check with one tap: connect the phone to the car over Bluetooth audio, hold it where your head is, and choose 1, 3, or 5 phone positions. At each one the app plays a rising tone on the left, the right, both, and the left again, about 10 seconds in all. A recording that is silent, too loud, too noisy, or that changed halfway is repeated, up to three times and at another loudness. If it still can't be used, the page says why and gives no advice. Music and the engine sound pause meanwhile.

The result is the average of the positions: a 1/3-octave curve against the selected target, the Bass/Mid/Treble and Balance steps to set by hand, and the findings below. Another target sound judges the same recording anew.

- which side is quieter or silent, and the pitch where the sides differ most
- which side arrives later, as milliseconds for a DSP. The factory radio can't correct this
- whether the bass of the two sides adds up or cancels, which can mean swapped wires
- the deepest bass, and bass hidden by noise
- distortion, which includes that of the phone's microphone
- how much later the sound is heard than the phone reports. **Auto sync** of the engine sound then uses it on that Bluetooth output

The findings are shown for the last check only and are not saved with a session. The calculation is tested on simulated speakers, not yet on a phone or in a car. Named sessions such as `stock + JBL dash (before doors)`, `after Helix + deadening`, and `after 1 week` are saved per vehicle profile, and any two can be overlaid by session id. Sessions from before this check were measured with noise instead of sweeps, so measure again before you compare. A measurement exports as CSV (`frequency_hz,spl_db`) or REW-compatible text (`frequency SPL`, comment lines start with `*`).

Validation tools: polarity A/B plays mono bass and tones at about 300/500/700 Hz and 2.5–4 kHz, then recommends the louder door-woofer polarity; a left/right mono-bass check is included. Max clean volume steps use a ~70 Hz tone and phone-mic THD; the reading is approximate, stop if anything sounds strained, and keep volumes reasonable. The rattle finder starts with a chirp to learn how late the speakers play, sweeps ~20–200 Hz, logs non-harmonic buzz spikes, and accepts a `Rattle heard` mark. After break-in, the Stage 2 helper reports energy below ~50 Hz versus the 60–100 Hz band; ears still decide. DSP mode is Stage 3 only and proposes up to 10 parametric filters. Phone-mic values are relative dB written in the SPL column. A REW-style `Hz dB` calibration file can be pasted. `RECORD_AUDIO` is requested only when a live measure starts. Demo mode does not open the mic.

**Tools → 12 V battery** shows a Mode 01 `0142` 12 V trend. That reading is relevant if a Stage 2 amp is added, because the IS 300h has no alternator and a DC-DC converter feeds the 12 V battery.

## Safety

Every request to the car passes one allowlist, `SafetyFilter`. What is not on the list is not sent, also when typed in the raw terminal.

- **Allowed reads:** modes `01`, `02`, `03`, `05`, `06`, `07`, `09`, `0A`, Toyota `13` and `21`, and UDS `22`. Of UDS `19`, only the exact request `19020D`, which lists trouble codes.
- **Blocked, for example:** `04` and `14` clear codes, `08` component control, `10` programming session, `11` reset, `27` security access, `28` communication control, `2E` / `3B` / `3D` writes, `2F` IO control, `31` routines, `34` / `36` / `37` transfers.
- **Adapter commands** are a short allowlist too, because some of them change what reaches the car.
- **Addresses** must be `700` to `7FF`. `750` is blocked, because a read sent there could arrive as a clear request.
- **The explorer** has a shorter list: `01`, `03`, `07`, `09`, `0A`, `13`, `21`, `22`, and no adapter commands.

The reasons and the full list are in [Architecture](docs/ARCHITECTURE.md#safety).

## Real-car verification

Still to do, with the Veepeak OBDCheck BLE+ in a car:

- Confirm BLE UART UUIDs, then Classic SPP pairing and RFCOMM.
- In the raw terminal, compare `010C0D05` with `010C`, `010D`, and `0105`, to see whether each car answers several readings in one request.
- Switch the car off with the adapter plugged in. Confirm that the dial says **Car is off** within about 15 seconds, or a minute if the voltage stays high, that the trip is saved, and that the readings return when the car is on again. Leave it overnight once and check the 12 V battery.
- Verify IS 300h `2181` block count and formula, plus MG/inverter Mode 21 PIDs.
- Verify ES 300h chemistry (NiMH vs Li-ion), headers (`7E2` vs `7D2`/`747`), mixed sense-block widths, and CGW behaviour.
- On the ES 300h, open **All sensors** and compare the extra engine readings with what the engine is doing.
- Run **Test my car** on each car: start it parked in READY, drive for about 20 minutes, and share the file. It shows which of the unproven hybrid readings exist, and its raw replies show whether the formulas are right.
- Confirm whether `019A` answers on `7E2` for each car.
- Confirm `015E` / `0110` support for fuel cost, and compare the fuel on the Statistics page with a full-tank refill.
- Confirm that `0131` answers and moves with the odometer.
- Confirm Toyota Mode 13 enhanced DTCs on `7E2`.
- While parked, run **Why is the light on?** and note whether the brake (`7B0`) and airbag (`780`) units answer Mode 13, `19020D`, or neither.
- Run **Early engine warnings** and note which Mode 06 tests the car lists.
- Compare the adapter's 12 V reading with a multimeter at the battery.
- Drive the battery-health and EV-mode screens on a safe route.
- On a connected car, confirm the dial shows live values or `—`, never **Demo**, demo alerts, or demo block voltages.
- Unplug the adapter while connected and confirm the dial says **Not connected** with every value at `—`.
- Confirm the dial stays readable in sunlight and at night, and that the needle keeps up with the car's own tachometer.
- Confirm a single live alert lights only its matching warning lamp.
- Pair the head unit, play engine sound on Bluetooth audio, and confirm the Veepeak BLE link stays up.
- With **Simulated gears** and **Play while driving** on, have a passenger confirm that the car answers `0149`, that the sound follows speed without obvious steps, and that the other readings still update.
- With **Play while driving** off, confirm the sound mutes once the car moves, and that Demo rev does not play while a connected car is moving.
