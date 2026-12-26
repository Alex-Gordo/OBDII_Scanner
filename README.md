# OBDII Scanner

Lexus Hybrid OBD starter for the IS 300h and ES 300h. This repository is the home of the app.

Starter Android app for a Veepeak OBDCheck BLE+ (ELM327 v2.2, BLE + Classic SPP) on:

- 2019 Lexus IS 300h (XE30, 2AR-FSE)
- 2019+ / 2021 Lexus ES 300h (XZ10, A25A-FXS) via a selectable profile
- Generic OBD-II (Mode 01 only)

The phone target is a OnePlus 12 (Android 14+). Business logic lives in a Kotlin Multiplatform `shared` module so an iOS client can reuse it later.

This app is **read-only**. It never clears codes and never sends write/actuation services.

## Modules

| Module | Role |
| --- | --- |
| `shared` | KMP `commonMain`: ELM327 session/queue, ISO-TP, parsers, PIDs, vehicle profiles, CSV, mock adapter, alerts, battery health, trips, fuel cost, used-car check, PID explorer, power-flow, audio FFT/RTA/advisor, Kotlin V10 fallback synth. Unit tests in `commonTest`. |
| `app` | Android UI (Jetpack Compose), BLE + Classic SPP transports, foreground trip service, notifications, local files/PDF. |

`shared` also declares `jvm()`, `iosArm64()`, and `iosSimulatorArm64()` and an XCFramework named `Shared`. Android talks to the car through the common `ObdTransport` interface.

## Build

Requirements: JDK 17+, Android SDK with platform 37.

```bash
# from the repo root
./gradlew :shared:jvmTest
./gradlew assembleDebug
```

Debug APK: `app/build/outputs/apk/debug/app-debug.apk`

Sideload:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

On the phone: enable install from unknown sources for the file manager or `adb`, then open **Lexus Hybrid OBD**. Grant Bluetooth Scan/Connect (Android 12+) and Notifications (Android 13+).

## Use

1. Pick a vehicle profile: IS 300h (2019), ES 300h (2019+), or Generic OBD-II.
2. Plug in the Veepeak, ignition/READY on.
3. **Scan** and connect over BLE, or pair Classic SPP in Android Bluetooth settings (PIN usually `1234`) and connect.
4. **Demo adapter** runs the same UI with simulated IS/ES/generic replies. After a short warm-up the demo cycles EV → assist → charge → regen so Overview and power-flow move.
5. **Overview** is a one-screen engine + hybrid view (ICE/MG RPM and torque, inverter temps, SOC, HV V/A/kW) plus a power-flow sketch. **HV** is the block monitor with a voltage-diff lamp. Missing PIDs show `no response`.
6. Raw terminal accepts AT commands and read requests. Write/clear/security services are blocked.
7. CSV session log can be shared from the Log screen.

### Extra tools (More)

Priority implemented in this starter:

1. **Alerts** — new DTCs (Mode 03/07/0A, optional Toyota Mode 13), HV temperature, 12 V low, block-delta drift. Thresholds are editable. Local notifications. Codes are never cleared.
2. **Auto-start** — toggle on the Link screen. A `connectedDevice` foreground service keeps the trip log running. `ACL_CONNECTED` tries to start it when a saved/likely OBD adapter connects. Android may still require the app to have been opened recently.
3. **Battery health** — guided rest → hard acceleration (only when safe) → rest. Saves dated scores, compares over time and across profiles, and can share a test certificate PDF. Score and outlook are local heuristics, not a dealer diagnosis or remaining-years prediction.
4. **Used-car check** — one tap: MIL, readiness (`0101`), stored/pending/permanent DTCs, distance since clear (`0131`), hybrid snapshot. Share PDF or text.
5. **EV-mode / trips** — % time and distance with RPM ≈ 0 while moving. Regen Wh estimate from pack current/voltage when those community PIDs respond.
6. **Fuel cost in ₪** — liters from `015E` fuel rate, else MAF estimate. Price per liter is user-set. Default **7.00 ₪/L is a labelled placeholder**, not a claim about the current regulated 95-octane price. Yearly CSV export.
7. **CAN/PID explorer** — poll a header + request (optional Mode 21 scan range), highlight changing bytes, annotate, export CSV. Read-only: modes 01/03/07/09/0A/21/22. Blocks 2E, 2F, 31, 3B, 3D, 10, 27, 14, 04 with a clear message.

Family dashboard / cloud sync is intentionally omitted.

## Architecture

```
Compose UI / Foreground service
        │
   ObdRuntime (Android)
        │
   Elm327Session  ── ObdTransport
        │                 ├── BleObdTransport (app)
        │                 ├── ClassicSppObdTransport (app)
        │                 └── MockObdTransport (shared)
   parsers / profiles / trip / health / alerts / explorer   ← shared commonMain
```

ELM init: `ATZ`, `ATE0`, `ATL0`, `ATS0`, `ATH1`, `ATAT1`, `ATCAF1`, `ATSP6`. One command at a time, wait for `>`. Hybrid queries set `ATSH` / `ATCRA` / flow control, then restore functional `7DF`.

BLE serial characteristics are **detected**, not hardcoded: FFF0/FFF1/FFF2, FFE0/FFE1, 18F0, then any notify+write pair.

## Add a PID or profile

1. Add a decoder in `shared/src/commonMain/kotlin/dev/is300h/obd/pid/`.
2. Append a `HybridQuery` (header, request, decoder) to a `VehicleProfile` in `VehicleProfiles.kt`.
3. Teach `MockObdTransport` a canned reply if you want the demo to show it.
4. Add a `commonTest` case.

Keep new PIDs read-only. Mark anything that is not SAE J1979 as community-sourced until it is verified on the car.

## PID provenance

Full tables, sources, and confidence levels are in [PIDS.md](PIDS.md).

**Verified as SAE J1979 formulas** (still confirm the car supports the PID):

- Mode 01: `0104` load, `0105` coolant, `010C` RPM, `010D` speed, `010F` IAT, `0110` MAF, `0111` throttle, `012F` fuel level, `0131` distance since clear, `0142` module voltage, `015E` fuel rate, `019A` HEV V/A when supported
- Mode 01 PID `0101` MIL / readiness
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

Guided loop: connect the phone to the car over Bluetooth audio, set a reference volume, hold the phone at the driver head, play pink noise, record the mic, compare a 1/3-octave RTA to the selected curve, then set the head unit by hand and measure again. Left-only and right-only noise estimate balance. Named sessions such as `stock + JBL dash (before doors)`, `after Helix + deadening`, and `after 1 week` are saved per vehicle profile, and any two can be overlaid by session id. A measurement exports as CSV (`frequency_hz,spl_db`) or REW-compatible text (`frequency SPL`, comment lines start with `*`).

Validation tools: polarity A/B plays mono bass and tones at about 300/500/700 Hz and 2.5–4 kHz, then recommends the louder door-woofer polarity; a left/right mono-bass check is included. Max clean volume steps use a ~70 Hz tone and phone-mic THD; the reading is approximate, stop if anything sounds strained, and keep volumes reasonable. The rattle finder sweeps ~20–200 Hz, logs non-harmonic buzz spikes, and accepts a `Rattle heard` mark. After break-in, the Stage 2 helper reports energy below ~50 Hz versus the 60–100 Hz band; ears still decide. DSP mode is Stage 3 only and proposes up to 10 parametric filters. Phone-mic values are relative dB written in the SPL column. A REW-style `Hz dB` calibration file can be pasted. `RECORD_AUDIO` is requested only when a live measure starts. Demo mode does not open the mic.

The dashboard shows a Mode 01 `0142` 12 V trend. That reading is relevant if a Stage 2 amp is added, because the IS 300h has no alternator and a DC-DC converter feeds the aux battery.

## Safety

Allowed: AT commands, Mode 01/03/07/09/0A, Toyota Mode 21 reads, UDS Mode 22 reads.

Blocked: `04`/`14` clear, `10` programming session, `11` reset, `27` security access, `2E`/`3B`/`3D` writes, `2F` IO control, `31` routines, `34`/`36`/`37` download.

## Engine sound

An optional cabin sound follows the tach. The default source is [Meenic/firing-order](https://github.com/Meenic/firing-order) 1.3.0, an MIT C++ engine simulation (Copyright (c) 2026 Meenic). The app compiles that core with `FIRING_ORDER_NO_APP`, drives it from JNI, and plays it with Oboe, which uses AAudio when the phone provides it. Output is 48 kHz stereo; the simulation itself runs at 96 kHz. Exotic V10 is the default engine, and Previous/Next picks any of the firing-order engines. The portable C API in `app/src/main/cpp/engine_core.*` has no Android headers, so an iOS client can compile the same core later.

The sound is off by default. Parked-only is the default: the sound mutes while speed is above zero unless you explicitly turn on Play while driving. In the IS 300h the real engine is often off; the sound stays silent in EV unless Virtual engine maps speed and pack power to a synthetic RPM. RPM from the tach is held on the simulator, and throttle follows engine load.

If `libengine_sound.so` fails to load, the app falls back to the Kotlin `V10Synth` in `shared`, played with `AudioTrack`. That fallback is a lightweight procedural V10, not the firing-order simulation.

The vendored source is `app/src/main/cpp/third_party/firing-order/`. The MIT license text is in that folder. The only local source change is `FO_OUTPUT_RATE`, so a slower phone can be rebuilt at a lower output rate. The default stays 48000. The Oboe stream asks for that same rate and will not start if the opened stream reports a different rate, so the Kotlin fallback plays instead of a pitched-wrong simulation.

### Bluetooth speakers

The player uses `USAGE_MEDIA` and `CONTENT_TYPE_MUSIC`, so Android routes it to the connected A2DP device automatically. Pair the phone to the Lexus head unit as a Bluetooth media device, then set the head unit to its **Bluetooth audio** source. If the head unit is on radio, USB, or another source, the car speakers stay silent even though the phone is paired.

Settings and the LFA cluster menu show the current output: **Phone speaker**, or the Bluetooth device name when A2DP is the route. **Choose output** opens the system output switcher on Android 14 and later, and Bluetooth settings on older phones. Route changes are followed while the sound is playing: unplugging or disconnecting the head unit falls back to the phone speaker, and connecting A2DP moves the stream to the car.

Audio focus is requested as media. A navigation prompt that allows ducking lowers the engine sound. A call or another exclusive prompt pauses it. The sound returns when focus comes back.

Bluetooth A2DP usually adds about 150–300 ms. While the firing-order stream is playing, the app reads the Oboe output latency. The Kotlin fallback reads `AudioTrack.getTimestamp` and compares presented frames with frames already written. **Auto sync**, the default, leads the synth RPM by that measured latency times the recent RPM slope, so the speakers line up with the tach. If the reading only covers the phone buffer while Bluetooth is the route, auto uses 200 ms until a larger measurement arrives. The slider sets the lead by hand from 0 to 400 ms and turns auto off.

The Veepeak stays on Bluetooth LE GATT. Engine sound stays on A2DP media and never starts a SCO voice link or `MODE_IN_COMMUNICATION`, so the OBD connection and car audio can run together. Classic SPP shares the Bluetooth radio with A2DP more tightly; BLE is the adapter path to use with the head unit.

The app does not use recordings of the Lexus LFA. firing-order is a simulation, not a sample of that car.

### Real-time headroom

Measured on this Linux VM, Exotic V10, cabin mic, RPM held from 900 upward:

| Build | Output rate | Render time for 4.0 s of audio | Real-time factor | One-core load |
| --- | --- | --- | --- | --- |
| Host x86_64 `-O2` | 48 kHz | 1.41 s | 2.84x | 35% |
| Host x86_64 `-O2` | 24 kHz | 0.60 s | 6.66x | 15% |
| qemu-aarch64 static `-O2` | 48 kHz | 21.2 s | 0.19x | n/a, emulated |
| qemu-aarch64 static `-O2` | 24 kHz | 11.7 s | 0.34x | n/a, emulated |

This VM has no ARM phone and no KVM, so the qemu rows are not OnePlus 12 timings. A floating-point loop on the same VM was 11.8x slower under qemu-aarch64 than native x86_64. Scaling the qemu 48 kHz result by that factor puts a native ARM build near 2.2x real time, in the same range as the host. Treat that as an estimate. Confirm on the phone: if the audio callback underruns, rebuild with `-DFO_OUTPUT_RATE=32000` or `24000`, or leave the Kotlin fallback in place. The 24 kHz sim still cleared real time on the host with margin.

Do not use this app to actuate the car.

## iOS later

iOS allows **BLE only**. There is no Classic SPP API. The Veepeak OBDCheck BLE+ supports BLE, so the same adapter can work.

Keep using `shared`:

1. On a Mac, `./gradlew :shared:assembleSharedXCFramework` (or the `Shared` XCFramework task) produces `Shared.xcframework` from `iosArm64` + `iosSimulatorArm64`.
2. An iOS app implements `ObdTransport` with CoreBluetooth: scan for `VEEPEAK` / `OBDII` / `IOS-Vlink`, discover the serial service, subscribe to the notify characteristic, write to the write characteristic, and expose bytes as the incoming flow.
3. Create `Elm327Session` with that transport and call the same pollers, profiles, and formatters.
4. UI can be SwiftUI calling the XCFramework, or Compose Multiplatform if you later add an iOS UI target. This repo does **not** include an iOS app.

On this Linux VM, `compileKotlinIosArm64` and `compileKotlinIosSimulatorArm64` succeed, so `commonMain` is iOS-clean. Linking `Shared.xcframework` is skipped here because Apple frameworks need macOS/Xcode. Run `./gradlew :shared:assembleSharedXCFramework` on a Mac. Android `jvmTest`, `testAndroidHostTest`, and `assembleDebug` are the required green checks on Linux.

## Remaining car tests

- Confirm BLE UART UUIDs on the owner's Veepeak BLE+.
- Confirm Classic SPP pairing and RFCOMM.
- Verify IS 300h `2181` block count and formula on the car, plus MG/inverter Mode 21 PIDs.
- Verify ES 300h chemistry (NiMH vs Li-ion), headers (`7E2` vs `7D2`/`747`), mixed sense-block widths, and CGW behaviour.
- Confirm whether `019A` answers on `7E2` for each car.
- Confirm `015E` / `0110` support for fuel cost.
- Confirm Toyota Mode 13 enhanced DTCs.
- Drive the battery-health and EV-mode screens on a safe route.
