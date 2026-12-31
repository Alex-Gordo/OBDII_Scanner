# Architecture

How the app is put together, which rules hold it together, and where to change things. For what the app does, see the [README](../README.md).

## The whole picture

```mermaid
flowchart TD
    UI["Dial and pages<br/>lfa, ui"]
    SVC["Foreground service<br/>and Bluetooth auto-start"]
    RT["ObdRuntime<br/>one per process"]
    LOCAL["Storage, notifications,<br/>engine sound"]
    POLL["Pollers and readers"]
    LOGIC["Decoders, alerts,<br/>trips, reports"]
    ELM["Elm327Session<br/>with SafetyFilter"]
    BT["BLE or Classic Bluetooth transport"]
    MOCK["MockObdTransport<br/>the demo car"]
    CAR["Adapter and car"]

    UI <-->|"actions down, ObdUiState up"| RT
    SVC --> RT
    RT --> LOCAL
    RT --> POLL
    RT --> LOGIC
    POLL --> LOGIC
    POLL --> ELM
    ELM -->|ObdTransport| BT
    ELM -->|ObdTransport| MOCK
    BT --> CAR

    classDef shared fill:#d5f0e6,stroke:#2a7f62,color:#10231c
    classDef app fill:#dce8fb,stroke:#3d6cb0,color:#101c30
    class UI,SVC,RT,LOCAL,BT app
    class POLL,LOGIC,ELM,MOCK shared
```

Blue is the Android module `app`. Green is `shared`, which knows nothing about Android.

Four ideas explain most of the code:

1. **One connection, one runtime.** `ObdRuntime` belongs to the application object, not to a screen. The screens and the foreground service share it.
2. **One screen state.** Everything the screens show is in one immutable `ObdUiState`. The runtime replaces it, and Compose draws it.
3. **One way to the car.** Every request, also one typed in the terminal, goes through `Elm327Session.send` and `SafetyFilter`.
4. **Missing is not zero.** A value that the car did not answer is `null`. The screens show `—` or `no response`, never an old or invented number.

## Modules

| Module | What it holds | May depend on |
| --- | --- | --- |
| `shared` | Everything that needs no phone: adapter protocol, decoders, vehicle profiles, alerts, reports, sound maths, the demo car. Tests are in `commonTest`. | Kotlin and coroutines only |
| `app` | Compose screens, Bluetooth, notifications, storage, PDF, audio, the foreground service. Tests run on the JVM with Robolectric. | `shared` |
| `designshots` | Desktop renders of the dial, the needle check that CI runs, and the launcher icon script. | `shared`, and the `lfa` sources of `app` |

Two boundaries matter when you add code:

- `shared` has no Android imports. It also builds for the JVM, which runs its tests, and has iOS targets.
- The `lfa` package draws the dial from plain values (`ClusterReading`, `ClusterPose`, `ClusterActions`). It must not use the runtime, the view model, or Android resources, because `designshots` compiles the same files on a desktop. `ui/LfaHost.kt` connects the two sides.

### Packages in `shared`

| Package | Role |
| --- | --- |
| `connection` | `ObdTransport`, the byte pipe to an adapter, and the demo car (`Mock*`) |
| `elm` | ELM327 session, command queue, ISO-TP frames, `SafetyFilter` |
| `session` | Pollers and readers: which requests to send, and when |
| `pid` | Decoders for Mode 01, Toyota Mode 21 and 22, trouble codes, readiness, power flow |
| `vehicle` | Vehicle profiles: which control unit to ask, what to ask, how to decode |
| `alerts` | Alert rules, and the explanations of alerts and trouble codes |
| `sensors` | The "All sensors" page: extra standard readings, limits, and rows |
| `faults`, `selftest`, `battery` | "Why is the light on?", Mode 06 self-tests, the 12 V battery at rest |
| `cartest` | "Test my car": the questions, what counts as an answer, the turns, and the text of the file |
| `health`, `check`, `trip`, `fuel`, `stats` | Hybrid battery test, used-car check, trips, fuel cost, driving statistics |
| `explorer`, `logging` | CAN/PID explorer, CSV log rows |
| `cluster` | Scale, start-up, slide, and light maths of the dial |
| `audio` | Car audio analysis, simulated gears, sound rules, fallback synth |

### Packages in `app`

| Package | Role |
| --- | --- |
| `runtime` | `ObdRuntime` and one class per part of the app |
| `connection` | BLE and Classic SPP transports, device scan |
| `ui`, `ui/screens`, `ui/audio`, `ui/energy` | State, view model, the pages, and the host of the dial |
| `ui/kit`, `ui/theme` | The shared look of the pages: buttons, tiles, colours, fonts |
| `lfa` | The drawing of the dial and its menus |
| `service` | Foreground service and Bluetooth auto-start |
| `store`, `logging`, `report` | Settings and CSV files, session log, PDF |
| `alerts` | Notifications |
| `audio`, and `src/main/cpp` | Microphone and speaker for car audio tuning, engine sound |

## The runtime

`LexusObdApp` creates one `ObdRuntime`. It builds a `RuntimeCore` with the things that every part needs (coroutine scope, state, store, clock, and the open connection), and hands it to one small class per job:

- **Connection:** `ConnectionControl` allows one attempt at a time. `Connector` opens and closes a connection with everything on it. `LinkWatch` notices a lost link, and `Reconnect` tries again.
- **Reading:** `PollLoop` repeats `PollCycle`. `HybridReadings` decides which hybrid queries a cycle needs.
- **Results:** `TripControl`, `AlertControl`, `HealthTestControl`, and `SessionLog` are fed by every cycle.
- **On request:** `FaultControl`, `SelfTestControl`, `ReportControl`, `ExplorerControl`, and `TerminalControl` run when the user asks.
- **Sound:** `EngineSoundControl` and its helpers, and the `Cabin*` classes for car audio tuning.

The scope uses the main thread, so the parts can share state without locks. Work that blocks for long, such as Classic Bluetooth sockets and microphone recordings, runs on the IO dispatcher instead.

The scope has no exception handler. Start adapter work from a button with `launchReporting`, which shows a failure as a status text. A plain `launch` would close the app when the adapter drops out.

## Connecting

`Connector.open` runs these steps in order:

1. Close the old connection and clear its readings, so nothing from the demo or another car carries over.
2. Open the transport and send `ATZ`, `ATE0`, `ATL0`, `ATS0`, `ATH1`, `ATAT1`, `ATCAF1`, `ATSP6`. An adapter that does not answer as expected ends the attempt.
3. Start watching for a lost link.
4. Read the voltage at the plug with `ATRV`, before anything wakes the car.
5. Start the trip and the poll loop.

A first BLE attempt that Android fails is tried once more after 0.6 seconds. An adapter that does not answer in 15 seconds is not. When the link is ready, the app asks the phone for the fast connection interval. The adapter can ask for a slower one later, so `LinkPace` times an `ATRV` every 15 seconds. That question never reaches the car. Two slow answers in a row (150 ms or more) make the app ask for the fast link again.

BLE serial characteristics are found, not hardcoded. `BleSerialProfile` tries the services `FFF0`, `FFE0`, and `18F0` first, then any service with a notify and a write characteristic.

When a link drops, the readings are cleared at once. `Reconnect` tries the saved adapter again after 1, 2, 4 seconds and so on, up to 30, until it works, the user cancels, or 15 minutes have passed. With auto-start on it has no time limit. A link that drops again during an attempt counts as a failed attempt.

## One poll cycle

| Step | Requests | How often |
| --- | --- | --- |
| Dashboard | `010C`, `010D`, `0105`, `010F`, `0104`, `0111`, `0142`, `012F`, up to six in one request | Every cycle |
| Trip | `0110`, `015E`, `0131` in one request, with engine speed and speed | Every cycle |
| Hybrid battery and motors | The queries of the vehicle profile | Every cycle, except the slow ones below. Every second cycle while the engine-speed dial is shown and groups work. Motor speed and torque only on the hybrid screens |
| Slow hybrid values | Temperatures, inverter coolant, block resistance, fan mode | Every fourth time the hybrid queries run, and at once after a screen change |
| Trouble codes and engine light | `03`, `07`, `0A`, Toyota `13`, `0101` | In the eighth cycle, then once a minute |
| Extra standard sensors | `0100` and its follow-up lists once, then up to eight of the readings that the car offers | Every cycle, only while the "All sensors" page is open |
| Extra engine values | Up to three `22` reads at `700`, for profiles with `engineReads`. One that never answered is not repeated until the page is opened again | Every cycle, only while the "All sensors" page is open |
| Alerts, trip, log | None. They use the readings of this cycle | Every cycle |

One Mode 01 request asks for up to six readings, so the dashboard and trip readings take 3 requests instead of 11. `StandardReader` does this and copes with a car or adapter that does not go along:

- **It refuses groups twice in a row,** although it answers single requests: one reading at a time for the rest of the connection.
- **It leaves a reading out of a group:** that one is asked for alone. If it answers alone twice, it stays alone. If it does not answer, it is only asked for in groups.
- **The reply does not fit byte for byte:** all of it is dropped and asked for one at a time, because the values have no separator and could be mixed up.

After each cycle the loop pauses for 250 ms, or 400 ms for a car that may have a central gateway.

- While the app is on screen, engine speed and speed are part of every Mode 01 request and are read twice during the pause, so the needle keeps moving. The hybrid queries then run in every second cycle, which takes about as long as one cycle did with single requests. For a car without groups, engine speed is read again after each slower reading and once during the pause, and the hybrid queries stay in every cycle.
- While the simulated gears play, speed and pedal are read in between too, and all hybrid queries move to every fourth cycle.
- A CSV log or a battery test reads all hybrid values in every cycle.

The adapter answers one command at a time, so there are two locks. `ElmLink` pairs each command with its own reply. `withBus` keeps a control unit selected for a whole query, because another part of the app could otherwise change the address in the middle. The fault and self-test checks let go of the bus between their questions, so live readings continue while they run. So does "Test my car".

`restoreFunctional` sends nothing when the adapter is already set to ask every control unit. After a timeout, a failed write, or a cancelled command, `ElmLink` waits for the late reply or clears it before the next command, so an old answer is never read as a new one.

Two things keep the hybrid part short:

- **Queries this car never answers:** `SilentQueries` leaves a query out after three silent rounds in which something else answered. A minute after its last try, it is asked again, because a control unit can wake up late and an alert may depend on it. A query that answered once is never left out.
- **Flow control:** `ATFCSD300000` and `ATFCSM1` are the same for every control unit, so `selectEcu` skips them while they are still in place. `ElmLink` forgets that after any doubt, as it does for `restoreFunctional`.

### With the screen off

While a real adapter is connected, `TripKeeper` runs the foreground service and holds a wake lock that ends by itself and is renewed by every round of readings. After a lost link, or when the car goes off, both last 15 minutes. Then the lock ends. The service ends too if the link is still lost. The demo and a replay need neither.

A round that comes more than a minute after the last one means that the app was paused. `TripTracker` then counts no distance, time, or fuel for the gap, because nobody knows what the car did.

### When the car is off

The adapter keeps its power when the car is switched off, so the link stays up. When the adapter works and the car answers no dashboard reading for 10 seconds, `CarAway` reads the voltage at the plug. At 13 V or more the 12 V battery is being charged, so the car is probably on and only quiet, and `CarAway` waits up to a minute. Otherwise it ends the trip at the last answer, clears the readings, and sets `carOff`. The dial and the page header then say **Car is off**.

`CarSleep` waits for the car. It reads the voltage at the plug every 2 seconds, which the adapter measures without the car. It asks the car for its engine speed once at the start, then only every 6 seconds, and every 30 seconds after 5 minutes, so that the car can go to sleep. A change of 0.15 V, as when the car is switched on, makes it ask at once. Then the readings and a new trip start.

An adapter that is stuck is not a car that is off, and does not count as an answer from the car either. "Test my car" listens for the car by itself, so there is no waiting while it runs.

### Test my car

`CarTest` takes turns with the poll loop. Each turn reads engine speed and speed, and then does one of two things:

- **Questions are open and the speed is 0:** it asks up to four new ones. A speed of 0 counts for two seconds, so a car that drives off gets no further new question. An empty reply gets one second try. Pointing the adapter at a control unit takes five commands. If that alone uses up the two seconds in eight turns in a row, the standard questions go first, and then the page says that you can drive (`TOO_SLOW`). The other questions are still tried in every second turn while the car stands still.
- **Otherwise:** it repeats up to six of the requests that this car has answered.

`CarTest` does not belong to a connection. `Connector.close` pauses it and `Connector.open` resumes it, and `Reconnect` works without auto-start while it runs. `ConnectionControl` ends it when the user connects or disconnects. `CarTestRun` appends to the file after every turn. `StayAwake` holds a wake lock and the foreground service.

The file is `car_test_<start>_<profile>.txt` in `logs/`. Each reply is a line `seconds,address,request,reply`, with `|` between the adapter's lines. Lines with `#` are notes. The list of answers comes at the end, so a file without it was cut off.

### Replay

`CarRecording` reads such a file, and `ReplayTransport` answers the app from it in real time, as an adapter would. The whole app then shows the recorded drive without a car.

- **Start:** 10 seconds before the car first moves, because a recording begins with minutes of standing still.
- **Which reply:** the newest one to the same request at the same address. It counts for about 30 turns of the recording, between one and three minutes, so a value from the parked minutes is not shown for the whole drive. Only what hardly changes stays, such as the lists of readings, the engine light, and the fuel level. When engine speed and speed both got no answer, or nothing was recorded for 20 seconds, everything is silent.
- **What is not in the file:** `NO DATA`. That holds for trouble codes, the voltage at the plug, and requests for several readings at once, so the app reads one at a time.
- **Real data stays apart:** the transport is of the kind `MOCK`, like the demo adapter, so nothing is saved as a trip or a resting voltage. The car profile of the recording is used without changing the setting. The dial and the page header say **Replay**.
- **End:** `linkDrops` tells `ConnectionControl`, which disconnects without trying again.

## Hybrid readings

A `VehicleProfile` is data: a list of `HybridQuery` entries, each with an address, a request, and a decoder kind. `HybridPoller` groups them by control unit, because each change of unit costs five adapter commands.

Each reply becomes a partial `HybridSnapshot`, and the parts are merged. The first good value wins, so a fallback cannot replace it. The ES 300h profile uses this: it asks `7E2` with Mode 21, and also `7D2` and `747` with Mode 22. A query without an answer is marked `no response`, and the rest of the snapshot still arrives.

## Alerts

`AlertRules` judges one set of readings. Notifications and the red banner on the dial both use it, so they cannot disagree. `AlertEngine` adds new trouble codes and keeps a lasting problem from being reported more than once a minute. `NotificationHelper` decides which repeats make a sound: every 5 minutes for an urgent alert, every 30 for others. The texts are in `AlertGuide`, `DtcGuide`, and `DtcMeanings.kt`.

`CodeLibrary` adds general descriptions of about 8,600 standard P and U codes. They are text files in `app/src/main/assets/codes`, one per first three letters of a code. `LexusObdApp` tells the library how to read them, because `shared` cannot open Android assets. The app's own meaning always comes first. Chassis (C) and body (B) codes stay out, because Toyota uses many of them for something else, and a wrong name for a brake or airbag code is worse than none. Which codes are urgent, and what to do, never comes from the library.

## Safety

The app only reads. `SafetyFilter` is an allowlist, and `SafetyRules.kt` holds the list. What is not on it is not sent.

| Checked | Allowed |
| --- | --- |
| Services | `01`, `02`, `03`, `05`, `06`, `07`, `09`, `0A`, Toyota `13` and `21`, UDS `22` |
| Exact requests | `19020D` only, which lists trouble codes. The rest of service `19` is blocked |
| Adapter commands | The setup commands above, `ATAR`, `ATFCSM0`, `ATFCSM1`, `ATFCSD300000`, `ATSH` / `ATCRA` / `ATFCSH` with an allowed address, and the reads `ATI`, `ATRV`, `ATDP`, `ATDPN` |
| Addresses | `700` to `7FF`, except `750` |
| Line breaks | None, so a second request cannot follow the first |

Two of these are less obvious:

- **Adapter commands can be dangerous.** After `ATCAF0` the adapter sends typed bytes as a raw frame, and the harmless `0104` becomes "clear trouble codes".
- **Address `750` is shared** by several Toyota control units, which read the first byte as a unit number. That can turn a read into a clear request as well.

The explorer has a second, shorter list: `01`, `03`, `07`, `09`, `0A`, `13`, `21`, `22`, and no adapter commands.

Adding an entry to `SafetyRules` widens what can reach the car. Treat it as a decision of the owner, not as a code change, and cover it in `SafetyFilterTest`.

## Storage

The app has no internet permission and no cloud sync.

| Data | Place |
| --- | --- |
| Settings, saved adapter | SharedPreferences `obd` |
| Trips, battery tests, 12 V readings, audio sessions | `trips.csv`, `health.csv`, `battery12v.csv`, `audio.csv` in app storage |
| The trip in progress | `trip_running.csv`, replaced about once a minute. The next start moves it to `trips.csv` if the app was ended during a drive |
| Session logs, reports, PDFs, exports | `logs/` in app storage, shared through a `FileProvider` |

Android's own backup may copy the settings. The rules in `res/xml` keep the saved lists and `logs/` out of it. A new list needs an `<exclude>` there, and `BackupRulesTest` fails without one.

**Tools → Settings → Backup** copies the settings and the saved lists to one text file of the user (`BackupFile` in `:shared`, `StoreBackup`, `BackupControl`). It holds the CSV lines as they are stored. Restoring checks each line and value, adds what is missing by its id, and keeps the order of time. `StoreBackupTest` fails when a new setting or list is in neither the backup nor its list of exceptions.

Each saved list is a header line and one line per item. A line that cannot be read is skipped. Demo trips, battery scores, and 12 V readings are not saved.

## The two user interfaces

`ObdApp` shows either the dial or the other pages. Both use the same view model and state. The app opens on the dial unless **Open on the dial** is off. `AppScreen` names the pages, and also tells the runtime which hybrid values are needed.

Before the first connection, `LfaHost` feeds the dial with a made-up drive (`DemoReading.kt`) that does not use the runtime. The **Demo adapter** is something else: it is `MockObdTransport`, a simulated ELM327 and car, and it runs the real connection, polling, and decoding code. After any connection the made-up drive does not return.

Details: [the dial](LFA_CLUSTER.md), [engine sound](ENGINE_SOUND.md).

## Tests and checks

| Check | Covers |
| --- | --- |
| `:shared:jvmTest` | Protocol, decoders, safety rules, alerts, reports, sound maths. Many run a whole session against the demo car or a scripted adapter |
| `:app:testDebugUnitTest` | Connection and reconnect logic, storage, and the real screens, including ease-of-use checks |
| `:designshots:needlePlateCheck` | Nothing that moves with the revs covers the readouts of the dial |
| `scripts/check-file-length.sh` | No code file is longer than 200 lines |

CI runs all of them and builds the optimized APK on every pull request. None of them replaces a real adapter and car. What still needs one is listed under [Real-car verification](../README.md#real-car-verification).

## Where to change things

**Add a hybrid reading or a car**

1. Write the decoder in `shared/.../pid/`.
2. For a new kind of value, add a field to `HybridSnapshot` and a line for it in `merge()`. That function copies each field by hand, so a forgotten field is lost without an error.
3. Add a `HybridDecoderKind` in `VehicleProfile.kt`, and handle it in `HybridQueryDecoder.kt`.
4. Add a `HybridQuery` to `LexusIs300h.kt` or `LexusEs300h.kt`. For a new car, add a profile and list it in `VehicleProfiles.kt`.
5. If the value changes slowly, add its kind to `SlowReadings.DECODERS`, and copy its field in `SlowReadings.keep()`. Without the copy, the value shows for one cycle and is missing for the next three.
6. If an alert depends on it and it is one of the `powertrainQueries`, add its kind to `SlowReadings.WATCHED`. Otherwise it is read only on the hybrid screens.
7. Teach the demo car the reply in `MockMode21.kt` or `MockMode22.kt`.
8. Add a test, and add the source and confidence level to [PIDS.md](../PIDS.md).

**Add a standard Mode 01 reading:** add a line to `StandardSensors.kt` and to [PIDS.md](../PIDS.md). It appears on the "All sensors" page of cars that offer it. Give it a verdict in `SensorLimits.kt` only with a published limit.

**Add an alert:** put the rule in `AlertRules.kt` and its explanation in `AlertGuide.kt`. Meanings of trouble codes belong in `DtcMeanings.kt`.

**Add a check the user starts:** write a reader in `shared/.../session/`, a control class in `app/.../runtime/`, and a screen in `app/.../ui/screens/`. `SelfTestReader`, `SelfTestControl`, and `SelfTestScreen` are a short example. Cancel the check in `Connector.close`.

## iOS later

This repository has no iOS app. iOS offers Bluetooth LE only, not Classic SPP, and the Veepeak OBDCheck BLE+ supports BLE.

1. On a Mac, `./gradlew :shared:assembleSharedXCFramework` builds `Shared.xcframework`. CI does not build the iOS targets.
2. Implement `ObdTransport` with CoreBluetooth: find the serial service, subscribe to the notify characteristic, and write to the write characteristic.
3. Create an `Elm327Session` with it, and use the same pollers, profiles, and alerts. The parts in `app/.../runtime/` are Android code and need an iOS counterpart.
