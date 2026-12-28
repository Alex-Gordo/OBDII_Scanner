# OBDII Scanner

Lexus Hybrid OBD app for the IS 300h and ES 300h. This repository is the home of the app.

Android app for a Veepeak OBDCheck BLE+ (ELM327 v2.2, BLE + Classic SPP) on:

- 2019 Lexus IS 300h (XE30, 2AR-FSE)
- 2019+ / 2021 Lexus ES 300h (XZ10, A25A-FXS) via a selectable profile
- Generic OBD-II fallback (Mode 01)

The phone target is a OnePlus 12 (Android 14+). Business logic lives in a Kotlin Multiplatform `shared` module so an iOS client can reuse it later.

This app is **read-only**. It never clears codes and never sends write, coding, or actuation services.

## Modules

| Module | Role |
| --- | --- |
| `shared` | KMP `commonMain`: ELM327 session/queue, ISO-TP, parsers, PIDs, vehicle profiles, CSV, mock adapter, alerts, battery health, trips, fuel cost, used-car check, PID explorer, power-flow, audio FFT/RTA/advisor, LFA math, engine-sound policy, Kotlin V10 fallback synth. Unit tests in `commonTest`. |
| `app` | Android UI (Jetpack Compose), the dial, classic screens, BLE + Classic SPP transports, foreground trip service, notifications, local files/PDF, native firing-order engine sound. |
| `designshots` | Desktop Compose renders and the needle-plate check. Reuses the `app` dial sources. Also draws the launcher icon. |

`shared` also declares `jvm()`, `iosArm64()`, and `iosSimulatorArm64()` and an XCFramework named `Shared`. Android talks to the car through the common `ObdTransport` interface.

## Build

Requirements: JDK 17+, Android SDK with platform 37. The native engine sound also needs the NDK and CMake versions declared in `app/build.gradle.kts`.

```bash
# from the repo root
./gradlew :shared:jvmTest
./gradlew :app:testDebugUnitTest
./gradlew assembleDebug
./gradlew :designshots:needlePlateCheck
./scripts/check-file-length.sh
```

`:app:testDebugUnitTest` includes tests of the connection logic and of the real screens. They run on the JVM with Robolectric and the demo adapter, so they need no phone or emulator. The first run downloads an Android image.

`check-file-length.sh` fails when a code file has more than 100 lines. Split the file instead of raising the limit. Third-party code is not checked.

GitHub Actions runs the same five steps on every pull request and on `main` (`.github/workflows/ci.yml`). Each run keeps the debug APK as an artifact.

Debug APK: `app/build/outputs/apk/debug/app-debug.apk`

Sideload:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### Updating an installed debug build

Android installs a newer APK over an older one only when both have the same signing key, and every computer makes its own debug key. To keep one key across computers, pass a debug keystore with the standard Android debug passwords:

```bash
./gradlew assembleDebug -PobdDebugKeystore=/path/to/debug.keystore
```

The environment variable `OBD_DEBUG_KEYSTORE` does the same. Without either, the build uses this computer's own debug key, and so does GitHub Actions. Never commit the keystore: this repository is public.

If an install fails with `INSTALL_FAILED_UPDATE_INCOMPATIBLE`, the installed app has another key. The emulator may only say "Could not parse error string". Uninstall the app once, which also deletes its saved trips and settings, and install again:

```bash
adb uninstall dev.is300h.obd
```

On the phone: enable install from unknown sources for the file manager or `adb`, then open **OBDII Scanner**. Grant Bluetooth Scan/Connect (Android 12+) and Notifications (Android 13+).

## Use

The app opens on the dial and plays a demo drive until a car is connected. Tap **Connect**, then:

1. Pick a vehicle profile: IS 300h (2019), ES 300h (2019+), or Generic OBD-II.
2. Plug in the Veepeak, ignition/READY on.
3. **Scan** and connect over BLE, or pair Classic SPP in Android Bluetooth settings (PIN usually `1234`) and connect.
4. **Demo adapter** runs the same UI with simulated IS/ES/generic replies. After a short warm-up the demo cycles EV → assist → charge → regen so Overview and power-flow move. The demo car stores the code P0420, so the alerts and the fault check have something to show. Demo trips and battery scores are not saved, and demo reports are marked DEMO.
5. **Overview** is a one-screen engine + hybrid view (ICE/MG RPM and torque, inverter temps, SOC, HV V/A/kW) plus a power-flow sketch. **HV** is the block monitor with a voltage-diff lamp. Missing PIDs show `no response`.
6. Raw terminal accepts AT commands and read requests. Write/clear/security services are blocked. After `ATZ` the app sets the adapter up again.
7. CSV session log can be shared from the Log screen.
8. Once connected, the app returns to the dial. **Menu** opens Hybrid, Battery, Alerts, Trip, and Settings in place. The screens above are under **Menu → Settings → Switch to classic UI**, and **Dial** goes back. See [docs/LFA_CLUSTER.md](docs/LFA_CLUSTER.md).
9. Optional **Engine sound** with simulated gears that follow road speed and the pedal. See [docs/ENGINE_SOUND.md](docs/ENGINE_SOUND.md).

### Extra tools (More)

1. **Alerts** — new DTCs (Mode 03/07/0A, optional Toyota Mode 13), hot engine coolant (from 105 °C), HV temperature, 12 V low, block-delta drift. A hot engine or inverter (110 °C), a hybrid battery from 50 °C, a low 12 V battery while driving, and dangerous codes such as misfires are **urgent**: they pop up with sound, remind every five minutes, and stay on the dial as a red banner while the reading lasts. If the car does not answer a reading, the alerts page says which warnings cannot come. Thresholds are editable, with a decimal point or comma. Local notifications. Codes are never cleared.
2. **Why is the light on?** — asks the car whether its own engine light is on, lists each code as confirmed, suspected, or waiting for a retest, and shows the speed, engine speed, and temperatures the car saved when it stored a fault (Mode 02 freeze frame). Also: distance driven with the light on, distance and warm-ups since codes were cleared, and unfinished self-tests. On the hybrids it also asks the brake and airbag units for their codes, only while the car stands still. It tries Toyota Mode 13 first, and UDS `19 02` if a unit does not answer that. Neither is confirmed on these cars, so a unit may stay silent. Share it as a PDF. Also reachable from **Menu → Alerts** on the dial.
3. **Early engine warnings** — shows the car's own self-test results (Mode 06): misfires per cylinder for this drive and on average, and which tests passed, came close, or fell outside their limits. These numbers move before a trouble code appears. A test that has not run says so. Sends `0600` to `06A0` to list the tests, then one `06xx` read for each. It starts no test.
4. **12 V battery** — each time the app connects, it reads the voltage at the plug from the adapter (`ATRV`) before it asks the car anything. If the car is not charging and was not in use in the last hour, the reading is saved as a resting voltage: good from 12.4 V, getting low from 12.1 V, weak below that, with an alert. After six readings the screen says whether the battery is falling. The adapter can be off by a few tenths of a volt. Demo readings are not saved.
5. **Auto-start** — toggle on the Link screen. A `connectedDevice` foreground service keeps the trip log running. `ACL_CONNECTED` tries to start it when a saved/likely OBD adapter connects. Android may still require the app to have been opened recently. The service connects only when nothing is connected or connecting. After a lost link it tries again, waiting 1 to 30 seconds between attempts, until you press **Cancel**.
6. **Battery health** — guided rest → hard acceleration (only when safe) → rest. A score needs cell readings at rest and under load. Without them the test reports "not enough data". The test stops if the connection ends. Saves dated scores, compares over time and across profiles, and can share a test certificate PDF. Score and outlook are local heuristics, not a dealer diagnosis or remaining-years prediction.
7. **Used-car check** — one tap: MIL, readiness (`0101`), stored/pending/permanent DTCs, distance since clear (`0131`), hybrid snapshot. Share PDF or text.
8. **EV-mode / trips** — % time and distance with RPM ≈ 0 while moving. Regen Wh is estimated from pack current and voltage while the car moves with the engine off, because charging from the engine is not regen. It needs those community PIDs to respond.
9. **Fuel cost in ₪** — liters from `015E` fuel rate, else MAF estimate. Price per liter is user-set. Default **7.00 ₪/L is a labelled placeholder**, not a claim about the current regulated 95-octane price. Yearly CSV export.
10. **CAN/PID explorer** — poll a header + request (optional Mode 21 scan range), highlight bytes that change between two replies to the same request, annotate, export CSV. `7DF` asks every ECU. Any other header needs an allowed reply address, which is the header plus 8. The last 5,000 samples are kept. Read-only: modes 01/03/07/09/0A/13/21/22.

Family dashboard / cloud sync is intentionally omitted.

## The dial

The start screen: a rev dial with speed, mode, four side gauges, and warning lamps, in portrait and landscape. Normal and Sport faces. Details: [docs/LFA_CLUSTER.md](docs/LFA_CLUSTER.md). Design history: [DESIGN.md](DESIGN.md).

## Engine sound

Optional, off by default, parked-only by default. Six simulated gears that follow road speed and the pedal, native firing-order synthesis with a Kotlin fallback, Bluetooth A2DP media routing, and latency sync. Details: [docs/ENGINE_SOUND.md](docs/ENGINE_SOUND.md).

## Architecture

```
Compose UI / Foreground service
        │
   ObdRuntime (Android), one class per part of the app
        │
   Elm327Session  ── ObdTransport
        │                 ├── BleObdTransport (app)
        │                 ├── ClassicSppObdTransport (app)
        │                 └── MockObdTransport (shared)
   parsers / profiles / trip / health / alerts / explorer   ← shared commonMain
```

ELM init: `ATZ`, `ATE0`, `ATL0`, `ATS0`, `ATH1`, `ATAT1`, `ATCAF1`, `ATSP6`. One command at a time, wait for `>`. Hybrid queries set `ATSH` / `ATCRA` / flow control, then restore automatic flow control (`ATFCSM0`) and functional `7DF`.

Not every value is read equally often. Engine speed is read again several times per cycle while a tachometer is on screen. Temperatures, inverter coolant, block resistance, and the fan mode change slowly, so they are read every fourth cycle and shown again in between. A CSV log or a battery test reads all of them in every cycle.

BLE serial characteristics are **detected**, not hardcoded: FFF0/FFF1/FFF2, FFE0/FFE1, 18F0, then any notify+write pair.

## Add a PID or profile

1. Add a decoder in `shared/src/commonMain/kotlin/dev/is300h/obd/pid/`.
2. Append a `HybridQuery` (header, request, decoder) to a `VehicleProfile` (`LexusIs300h.kt`, `LexusEs300h.kt`, or a new one listed in `VehicleProfiles.kt`), and handle its decoder kind in `HybridQueryDecoder.kt`.
3. Teach the demo car (`MockMode01.kt`, `MockMode21.kt`, or `MockMode22.kt`) a canned reply if you want the demo to show it.
4. Add a `commonTest` case.

Keep new PIDs read-only. Mark anything that is not SAE J1979 as community-sourced until it is verified on the car.

## PID provenance

Full tables, sources, and confidence levels are in [PIDS.md](PIDS.md).

**Verified as SAE J1979 formulas** (still confirm the car supports the PID):

- Mode 01: `0104` load, `0105` coolant, `010C` RPM, `010D` speed, `010F` IAT, `0110` MAF, `0111` throttle, `012F` fuel level, `0131` distance since clear, `0142` module voltage, `0149` accelerator pedal (engine sound only), `015E` fuel rate, `019A` HEV V/A when supported
- Mode 01 PID `0101` MIL / readiness
- Mode 01 PIDs `0121` distance with the light on, `0130` warm-ups since clear
- Mode 02 freeze frame 0
- Mode 03 / 07 / 0A DTCs

**Community-sourced, unverified on the owner's cars:**

- IS 300h hybrid ECU `7E2`→`7EA`: `2181` blocks, `2187` temps, `2101`/`015B` SOC, `2198` current, MG `2161`/`2162`/`2167`/`2168`, inverter `2170`/`2171`/`2175`, IR `2195`, fan mode `219B`
- ES 300h: same Mode 21 set, plus `7D2` `221F5B` / `2210A0`/`2210A1`/`2210A4`/`2210A5`/`2210B2` and `747` Mode 22 `1819` / `182E` / `1814` / `181D` / `227A76` / `227A53`
- Toyota Mode 13 enhanced DTCs on `7E2`
- Regen estimate, EV-mode score, and power-flow derived from those live values

## Conceptual UX borrowings

Ideas only. No code, assets, or proprietary data were copied.

- **Dr. Prius / Dr. Hybrid:** real-time block chart, voltage-diff lamp with public ~0.1–0.3 V owner guidance, guided full-battery test, shareable test certificate, dated local reports. Reverse-beep and similar toggles are writes, so they are documented and not implemented.
- **Hybrid Assistant:** one-screen ICE + MG1/MG2 RPM and torque, inverter/motor temps, SOC, HV current/power, and a power-flow view.
- **Car Scanner ELM OBD2:** profile-based dashboards and compact gauge cards.
- **Torque Pro:** public Toyota hybrid extended-PID lists used as a formula cross-check, not as copied PID files.

2019+ Toyotas often put a Central Gateway on the OBD port. Requests usually pass, but some addresses differ and polling is slower. Missing PIDs show `no response`. Use the terminal or explorer.

## Car audio tuning

Independent of OBD. The factory IS/ES head unit only exposes Bass/Mid/Treble (about −5..+5), Balance, Fader, and ASL. The app cannot change those settings.

The IS 300h presets follow the owner's stages: Stage 1 is head-unit power only (Helix Ci3 doors, JBL Club 34F dash, deadened doors, no amp/sub/DSP), Stage 2 is sub plus mono amp, Stage 3 is DSP. Stage 1 recommendations stay within Bass, Mid, Treble, Balance, Fader, and ASL. The head unit has no crossover. Target curves are flat, car house, and rock/metal punchy (gentle 60–100 Hz emphasis, no sub-40 Hz chase, smooth 2.5–4 kHz presence).

Guided loop: connect the phone to the car over Bluetooth audio, set a reference volume, hold the phone at the driver head, play pink noise, record the mic, compare a 1/3-octave RTA to the selected curve, then set the head unit by hand and measure again. The RTA averages the recording, and a flat system reads flat. Curves saved by older versions show too much bass, so measure again before you compare them. Left-only and right-only noise estimate balance. Named sessions such as `stock + JBL dash (before doors)`, `after Helix + deadening`, and `after 1 week` are saved per vehicle profile, and any two can be overlaid by session id. A measurement exports as CSV (`frequency_hz,spl_db`) or REW-compatible text (`frequency SPL`, comment lines start with `*`).

Validation tools: polarity A/B plays mono bass and tones at about 300/500/700 Hz and 2.5–4 kHz, then recommends the louder door-woofer polarity; a left/right mono-bass check is included. Max clean volume steps use a ~70 Hz tone and phone-mic THD; the reading is approximate, stop if anything sounds strained, and keep volumes reasonable. The rattle finder sweeps ~20–200 Hz, logs non-harmonic buzz spikes, and accepts a `Rattle heard` mark. After break-in, the Stage 2 helper reports energy below ~50 Hz versus the 60–100 Hz band; ears still decide. DSP mode is Stage 3 only and proposes up to 10 parametric filters. Phone-mic values are relative dB written in the SPL column. A REW-style `Hz dB` calibration file can be pasted. `RECORD_AUDIO` is requested only when a live measure starts. Demo mode does not open the mic.

The dashboard shows a Mode 01 `0142` 12 V trend. That reading is relevant if a Stage 2 amp is added, because the IS 300h has no alternator and a DC-DC converter feeds the aux battery.

## Safety

`SafetyFilter` is a read allowlist; the list itself is in `SafetyRules.kt`. Anything not on it is rejected, including services that were only on older denylists.

Allowed reads: Mode `01`, `02`, `03`, `05`, `06`, `07`, `09`, `0A`, Toyota `13`, Toyota `21`, and UDS `22`. Of UDS `19`, which reads codes, only the exact request `19020D` passes (failing, pending, and confirmed codes).

AT commands are a short allowlist too: the init and ECU-selection commands above, plus `ATI`, `ATRV`, `ATDP`, and `ATDPN`. Everything else is rejected, because some adapter settings change what reaches the car. After `ATCAF0`, for example, the engine-load request `0104` becomes a clear-codes frame. `ATPP` (permanent adapter settings) is blocked as well. A line break is rejected so a second request cannot follow.

CAN headers must be 11-bit diagnostic addresses, `700` to `7FF`, in the explorer and in `ATSH` / `ATCRA` / `ATFCSH`. `750` is blocked: Toyota reads the first byte there as an ECU number, so a read could arrive as a clear-codes request.

Explorer, used-car, and health tools may send only `01` / `03` / `07` / `09` / `0A` / `13` / `21` / `22`. They do not send AT commands.

Blocked examples: `04` / `14` clear, `08` component control, `10` programming session, `11` reset, `27` security access, `28` communication control, `2E` / `3B` / `3D` writes, `2F` IO control, `31` routines, `34` / `36` / `37` download.

## iOS later

iOS allows **BLE only**. There is no Classic SPP API. The Veepeak OBDCheck BLE+ supports BLE, so the same adapter can work.

Keep using `shared`:

1. On a Mac, `./gradlew :shared:assembleSharedXCFramework` produces `Shared.xcframework` from `iosArm64` + `iosSimulatorArm64`.
2. An iOS app implements `ObdTransport` with CoreBluetooth: scan for `VEEPEAK` / `OBDII` / `IOS-Vlink`, discover the serial service, subscribe to the notify characteristic, write to the write characteristic, and expose bytes as the incoming flow.
3. Create `Elm327Session` with that transport and call the same pollers, profiles, and formatters.
4. UI can be SwiftUI calling the XCFramework, or Compose Multiplatform if you later add an iOS UI target. This repo does **not** include an iOS app.

On this Linux VM, `compileKotlinIosArm64` and `compileKotlinIosSimulatorArm64` succeed, so `commonMain` is iOS-clean. Linking `Shared.xcframework` is skipped here because Apple frameworks need macOS/Xcode. Run `./gradlew :shared:assembleSharedXCFramework` on a Mac. Android `:shared:jvmTest`, `:shared:testAndroidHostTest`, and `assembleDebug` are the required green checks on Linux.

## Real-car verification

Use this when the Veepeak OBDCheck BLE+ arrives. Do not send write or clear commands.

- Confirm BLE UART UUIDs, then Classic SPP pairing and RFCOMM.
- Verify IS 300h `2181` block count and formula, plus MG/inverter Mode 21 PIDs.
- Verify ES 300h chemistry (NiMH vs Li-ion), headers (`7E2` vs `7D2`/`747`), mixed sense-block widths, and CGW behaviour.
- Confirm whether `019A` answers on `7E2` for each car.
- Confirm `015E` / `0110` support for fuel cost.
- Confirm Toyota Mode 13 enhanced DTCs.
- Drive the battery-health and EV-mode screens on a safe route.
- On a connected car, confirm the dial shows live values or `—`, never **Demo**, demo alerts, or demo block voltages.
- Unplug the adapter while connected and confirm the dial says **Not connected** with every value at `—`.
- Confirm the dial stays readable in sunlight and at night, and that the needle keeps up with the car's own tachometer.
- Confirm a single live alert lights only its matching warning lamp.
- Pair the head unit, play engine sound on Bluetooth audio, and confirm the Veepeak BLE link stays up.
- With **Simulated gears** and **Play while driving** on, have a passenger confirm that the car answers `0149`, that the sound follows speed without obvious steps, and that the other readings still update.
- With Parked only on, confirm the sound mutes once the car moves, and that Demo rev does not play while a connected car is moving.
