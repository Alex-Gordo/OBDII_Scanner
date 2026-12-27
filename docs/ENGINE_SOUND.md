# V10 engine sound

Optional cabin sound that follows the tach. It is off by default.

## Sources

The default source is [Meenic/firing-order](https://github.com/Meenic/firing-order) 1.3.0, MIT, Copyright (c) 2026 Meenic. The vendored copy is `app/src/main/cpp/third_party/firing-order/`. It is compiled with `FIRING_ORDER_NO_APP`. The only local source change is `FO_OUTPUT_RATE`. The default output is 48 kHz stereo; the simulation runs at twice that rate.

JNI lives in `app/src/main/cpp/`. `engine_core.*` has no Android headers. Oboe plays the stream and uses AAudio when the phone provides it. If `libengine_sound.so` fails to load, the app falls back to the Kotlin `V10Synth` in `shared`, played with `AudioTrack`. That fallback is a lightweight procedural V10, not the firing-order simulation.

Exotic V10 is the default engine. Previous / Next selects any firing-order engine.

The app does not use recordings of the Lexus LFA.

## Policy

`EngineSoundPolicy` in `shared` decides when the sound may play.

- Engine sound off: silent, except a demo rev while parked.
- **Parked only** and **Play while driving** stay inverses. The default pair mutes the sound whenever speed is above 0.5 km/h.
- Offline demo drive reports parked speed, so Demo rev can play under the default parked-only setting. A connected car uses live speed, so a moving car still respects parked only.
- In EV the real engine is often off. The sound stays silent unless **Virtual engine** maps speed and pack power to a synthetic RPM.
- Load follows throttle, then engine load, then pack power.

## Playback and routing

The player uses `USAGE_MEDIA` and `CONTENT_TYPE_MUSIC`. It does not change `AudioManager.mode` and does not open a SCO voice link, so a BLE OBD connection can stay up beside A2DP.

Pair the phone to the Lexus head unit and set the head unit to **Bluetooth audio**. Settings and the LFA Settings menu show the current output. **Choose output** opens the system output switcher on Android 14 and later.

Audio focus is requested as media. A duckable prompt lowers the sound. A call or another exclusive prompt pauses it. Focus changes are pushed to the native stream immediately.

Start and stop run on the `engine-sound-ctl` thread, not the main thread. The sound stops when the activity stops, and `ObdViewModel.onCleared()` stops the player and unregisters the route callback. A saved “sound on” preference does not start audio on a cold launch until the activity is in the foreground.

## Latency sync

Bluetooth A2DP usually adds delay. Auto sync, the default, leads the synth RPM by the measured output latency times the recent RPM slope, capped at ±900 r/min. The manual slider runs from 0 to 400 ms and turns auto off.

A steady RPM schedules one follow-up sync after 420 ms so the lead drops back to the live tach. The settle job is cancelled when the lead is already gone, when audio stops, and when the runtime closes.

## Code

| File | Role |
| --- | --- |
| `app/src/main/kotlin/dev/is300h/obd/audio/EngineSoundPlayer.kt` | Focus, route, native or fallback playback |
| `app/src/main/kotlin/dev/is300h/obd/audio/NativeEngineSound.kt` | JNI entry |
| `app/src/main/kotlin/dev/is300h/obd/ui/EngineSoundPanel.kt` | Settings controls |
| `app/src/main/kotlin/dev/is300h/obd/runtime/ObdRuntime.kt` | Policy, lead RPM, lifecycle |
| `shared/src/commonMain/kotlin/dev/is300h/obd/audio/EngineSoundPolicy.kt` | Play / mute rules |
| `shared/src/commonMain/kotlin/dev/is300h/obd/audio/EngineSoundSync.kt` | Latency lead |
| `shared/src/commonMain/kotlin/dev/is300h/obd/audio/V10Synth.kt` | Kotlin fallback |

```bash
./gradlew :designshots:renderEngineDemo
```

That task writes a demo WAV and matching frames under `designshots/build/engine-demo/`.
