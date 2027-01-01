# V10 engine sound

Optional cabin sound with simulated gears. It is off by default. **Sound** on the dial switches it with one tap, and a long press opens its settings.

## Sources

The default source is [Meenic/firing-order](https://github.com/Meenic/firing-order) 1.3.0, MIT, Copyright (c) 2026 Meenic. The vendored copy is `app/src/main/cpp/third_party/firing-order/`. It is compiled with `FIRING_ORDER_NO_APP`. The only local source change is `FO_OUTPUT_RATE`. The default output is 48 kHz stereo; the simulation runs at twice that rate.

JNI lives in `app/src/main/cpp/`. `engine_core.*` has no Android headers. Oboe plays the stream and uses AAudio when the phone provides it. It keeps up to 40 ms of sound ready, so a short hiccup on a busy phone leaves no gap. If `libengine_sound.so` fails to load, the app falls back to the Kotlin `V10Synth` in `shared`, played with `AudioTrack`. That fallback is a lightweight procedural V10, not the firing-order simulation.

The LFA-style V10 is the default engine. Previous / Next selects any other one, including the library's Exotic V10, which was the default before. An engine saved by a version older than the dial button is forgotten once, so those phones move to the LFA-style V10 too. A choice made since then is kept.

## LFA-style V10

`lfa_engine.h` describes the engine to the simulation and `lfa_voice.h` adds what the simulation leaves out. It starts from published facts:

- 4,805 cc, 88.0 x 79.0 mm, 12.0:1, 72 degrees ([Motor Fan](https://motor-fan.jp/article/1395343/)), even firing, 9,000 r/min.
- The silencer valve opens at 3,000 r/min ([Lexus](https://media.lexus.co.uk/sounds-spectacular/)). Below that the sound is softer and darker.
- An intake duct is tuned to 500 Hz ([Yamaha](https://archive.yamaha.com/en/news_release/2009/20091021.html)).

The rest is fitted to a recording of a real LFA. The recording is not in the app or the repository, only numbers measured from it:

- Outside at full throttle, the firing note (order 5 of engine speed) leads, 1 to 4 dB below the whole sound. Its octave (order 10) is mostly 7 to 9 dB below the whole.
- The orders in between add up to 12 to 14 dB below the whole. That is the growl. In the cabin they are far louder, but the app follows the outside sound.
- Lifting off gives only a few faint pops.

Pipe sizes, header lengths and mixture variation came from a search for the closest harmonics between 5,000 and 8,100 r/min. They are not the car's real sizes. The recording has little below 300 Hz and starts at about 4,600 r/min, so lower revs are not matched to anything. `host_lfa_check.cpp` compares the engine with the measured numbers on a desktop:

```bash
cd app/src/main/cpp
g++ -std=c++17 -O2 -I. host_lfa_check.cpp engine_core.cpp -o /tmp/lfa_check && /tmp/lfa_check
```

The app does not use recordings of the Lexus LFA.

The studio uses the library's Outside microphone. The Cabin microphone filters out almost everything above 1 kHz, and the listener is already sitting in a car.

## Simulated gears

The hybrids have an eCVT. Real RPM has no gear steps, and it is zero in EV. **Simulated gears** (on by default) ignores real RPM and lets `VirtualGearbox` work out RPM from road speed and pedal. While the gears are playing, the needle and the gear number on the dial show the simulated engine too, so what you see matches what you hear. When the sound is off, muted, at zero volume or paused by a call, the needle goes back to the real engine. Demo rev always moves the needle. The live values, logs and the EV label always use the real engine.

- Six gears, with road speeds at the redline of 58, 92, 132, 178, 230 and 290 km/h. RPM scales to the idle and redline of the selected engine.
- Light throttle shifts early. Heavy throttle holds the gear, and flooring it drops one. Braking shifts down with a throttle blip.
- An upshift takes 200 ms, the quickest Lexus [quotes](https://global.toyota/en/detail/308263) for the LFA. The spark is cut for the first 100 ms, the sound falls about 12 dB and the revs hang. Then the new gear grips and pulls the revs down within 100 ms, and they dip and settle. The recorded LFA does the same, but holds the gap for about 0.4 s.
- The needle skips its usual spring and reads the gearbox on every frame, delayed by the audio output latency (`RevHistory`), so it drops when the shift is heard. Engines that rev past the dial's 8,000 are scaled to fit.
- Between readings, speed carries on along its recent trend for up to 0.5 s. The Bluetooth sync delay is added to that.
- Load follows accelerator pedal PID `0149`. The sensor rests above zero, so `PedalScale` learns the resting point. A car that answers speed but refuses the pedal three times in a row is not asked again on that connection, and the pedal is estimated from acceleration and pack power.
- No road speed for more than 3 seconds means no sound.

While this is playing, `DriveSampler` reads speed and pedal after every slower PID, and the hybrid queries run every fourth cycle instead of every cycle. Logging and the health test keep them at every cycle, and a screen change runs them straight away. The trip regen estimate skips repeated pack readings. Both PIDs are read-only Mode 01 requests. Pedal support and the real update rate are not yet verified on a Lexus.

Demo rev runs a 17 second pull through four gears and brakes back to a stop. With simulated gears off it is the older rev up to 6,400 r/min.

## Policy

`EngineSoundPolicy` in `shared` decides when the sound may play.

- Engine sound off: silent, except a demo rev while parked.
- **Parked only** and **Play while driving** stay inverses. Play while driving is the default. Parked only mutes the sound whenever speed is above 0.5 km/h.
- Offline demo drive reports parked speed, so Demo rev can play with parked only on. A connected car uses live speed, so a moving car still respects parked only.
- When the car does not answer a speed reading, the last one counts for up to 3 seconds from the first missed answer (`SpeedHold`), so one missed reply does not cut the sound off.
- Before the first car, the engine idles on the pages other than the dial, so switching the sound on in the settings is heard at once.
- With simulated gears on, the sound also plays in EV. With them off it follows real RPM and is silent in EV.
- With gears off, load follows throttle, then engine load, then pack power. Regeneration counts as no load.

## Playback and routing

The player uses `USAGE_MEDIA` and `CONTENT_TYPE_MUSIC`. It does not change `AudioManager.mode` and does not open a SCO voice link, so a BLE OBD connection can stay up beside A2DP.

Pair the phone to the Lexus head unit and set the head unit to **Bluetooth audio**. Settings and the LFA Settings menu show the current output. **Choose output** opens the system output switcher on Android 14 and later.

Audio focus is requested as media. A duckable prompt lowers the sound. A call or another exclusive prompt pauses it. Focus changes are pushed to the native stream immediately. If Android refuses the focus, for example during a call, the app asks again every 2 seconds. If another app takes it for good, such as a music player, the sound stays paused until **Sound** on the dial is tapped or the app is opened again, so it never cuts off the music by itself.

When the sound is on but silent, the dial button says why: Parked only, Paused, Volume 0, No car data, or Engine off (`SoundStatusOf.kt`).

Start and stop run on the `engine-sound-ctl` thread, not the main thread. The sound stops when the activity stops, and `ObdViewModel.onCleared()` stops the player and unregisters the route callback. A saved “sound on” preference does not start audio on a cold launch until the activity is in the foreground.

## Latency sync

Bluetooth A2DP usually adds delay. With simulated gears, the gearbox runs ahead by the output latency. With gears off, auto sync, the default, leads the synth RPM by the measured output latency times the recent RPM slope, capped at ±900 r/min. The manual slider runs from 0 to 400 ms and turns auto off. After the speaker check on a Bluetooth output, auto sync adds the delay that the microphone heard on top of what the phone reports, instead of guessing 200 ms. It applies to that output only.

A steady RPM schedules one follow-up sync after 420 ms so the lead drops back to the live tach. The settle job is cancelled when the lead is already gone, when audio stops, and when the runtime closes.

## Code

| File | Role |
| --- | --- |
| `app/.../audio/EngineSoundPlayer.kt` | Start, stop and route |
| `app/.../audio/EngineVoice.kt` | Worker loops that feed the native core or the fallback |
| `app/.../audio/GearboxDriver.kt` | Runs the simulated gearbox in real time |
| `app/.../audio/EngineAudioFocus.kt`, `EngineAudioRoute.kt` | Audio focus, output device |
| `app/.../audio/FallbackTrack.kt`, `KeepOpen.kt` | `AudioTrack` output for the Kotlin fallback, opened again when it fails |
| `app/.../lfa/SoundButton.kt`, `SoundStatus.kt`, `app/.../ui/SoundStatusOf.kt` | Button on the dial and what it says |
| `app/.../audio/NativeEngineSound.kt` | JNI entry |
| `app/.../ui/EngineSoundPanel.kt`, `EngineSoundSections.kt`, `EngineSoundRules.kt` | Settings controls |
| `app/.../runtime/EngineSoundControl.kt`, `CarInput.kt`, `EngineOutput.kt`, `EngineLead.kt` | Policy, lead RPM, lifecycle |
| `app/.../runtime/EngineSoundSettings.kt`, `EngineDemoRev.kt`, `EngineRouteWatcher.kt` | Settings, demo rev, Bluetooth output changes |
| `app/src/main/cpp/engine_core.cpp`, `engine_state.h` | Native core, no Android headers |
| `app/src/main/cpp/lfa_engine.h`, `lfa_voice.h`, `host_lfa_check.cpp` | LFA-style V10 and its desktop check |
| `app/src/main/cpp/oboe_player.cpp`, `oboe_stream.cpp`, `oboe_callback.h` | Oboe stream |
| `shared/.../audio/EngineSoundPolicy.kt` | Play / mute rules |
| `shared/.../audio/VirtualGearbox.kt`, `ShiftMotion.kt` | Simulated gears, how revs move in a shift |
| `shared/.../audio/RevHistory.kt` | Recent revs, so the needle matches the delayed sound |
| `shared/.../audio/SpeedTracker.kt`, `ShiftSchedule.kt` | Smooth road speed, shift points |
| `shared/.../audio/PedalScale.kt`, `PedalEstimate.kt` | Pedal sensor to 0..1, or an estimate |
| `shared/.../audio/EngineDemoRun.kt` | Demo rev speed and pedal |
| `shared/.../session/DriveSampler.kt` | Quick speed and pedal readings |
| `shared/.../session/HybridSchedule.kt` | When the slower hybrid queries run |
| `shared/.../audio/EngineSoundSync.kt` | Latency lead |
| `shared/.../audio/V10Synth.kt`, `V10Pulses.kt`, `V10Overtones.kt`, `RevLimiter.kt`, `RevDrop.kt` | Kotlin fallback |

```bash
./gradlew :designshots:renderEngineDemo
```

That task writes a demo WAV and matching frames under `designshots/build/engine-demo/`.
