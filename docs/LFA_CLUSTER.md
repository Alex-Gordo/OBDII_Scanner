# The dial

The app opens on the dial. Its look follows `docs/Mockups`, mainly `video.mp4`: a metal bezel, a slanted display font, a glowing trail behind the needle, and menus that push the dial aside. Everything is drawn in Compose. It uses no Lexus artwork.

The other pages share its look. The same five tabs lead to all of them: **Dial**, **Hybrid**, **Battery**, **Trip**, and **Tools**. **Open on the dial** in **Tools → Settings** chooses whether the app starts on the dial or on a page (`open_on_dial`, on by default).

## Getting to a car

Until an adapter connects, the dial plays a demo drive. **DEMO Connect** above the clock panel, or under it when the phone lies on its side, opens the adapter list with one tap. Once connected, the app returns to the dial by itself. If the link drops, it says **Not connected** and every live value shows `—`. The trip numbers stay until the app stops trying to reconnect. The demo does not come back over a real drive.

**SOUND** beside it switches the [engine sound](ENGINE_SOUND.md) and says what it does now. A long press opens its settings. Both look like the other small readouts, without a box, but react to a touch within 48 dp.

## What it shows

- **Dial:** 0–8 ×1000 r/min, 0 at the lower left, 4 at the top, 8 at the lower right. The speed sits in the middle. Below 400 r/min the mode reads EV.
- **Trail:** blue at low revs, then amber, then red. It lags behind a fast needle and an electric streak fills the gap. The bezel glows red near the redline, and faintly when a warning lamp is lit.
- **Side gauges:** coolant and fuel on the left, hybrid battery and 12 V on the right.
- **Clock and driving info:** see below. In portrait they share the panel at the foot. When the phone lies on its side, the dial moves left and they stand on its right. A short split screen has no room for the panel, so there only the clock stays, on the bottom line.
- **Bottom line:** whether the engine runs, and the inverter temperature. It also shows the time while a details page or the urgent banner hides the clock.
- **Sport** (Tools → Settings, or the details beside the dial) changes only colours: the trail turns amber at 2,600 r/min instead of 4,700 and red at 5,000 instead of 6,000, and the glow starts earlier. Below 1,200 r/min both look almost the same: only the faint sheen on the face is warmer in Sport. The choice is stored as `lfa_sport`.

The screen stays on while the dial shows a car that is on, or waits up to 15 minutes for a lost adapter (`keep_screen_on`, on by default, in **Tools → Settings**). During the demo drive before the first car, and with the car off, the phone goes dark as usual.

The app does not ask the car for its gear. The box shows `D` while the car moves and `—` at a standstill. While the [simulated gears](ENGINE_SOUND.md) are playing it adds their number, such as `D3`, and the needle follows them. A value the car does not answer shows `—`. The odometer is hidden on a connected car, because it does not report it. The inverter temperature appears after the car first answers it, and a lost answer then leaves a dash.

## Clock and driving info

The clock is the phone's. A tap on the panel goes to the next page, and the app remembers the last one (`dial_info`):

| Page | Shows |
| --- | --- |
| This trip | distance, time, and average speed including stops |
| Fuel, L/100 km | use now, use on this trip, and the estimated cost at the price in Settings |
| Electric drive | the share and distance driven with the engine off |
| Power now | the charge / eco / power bar, from the hybrid battery's power |

Fuel use comes from the car's fuel rate or, without one, from the air flow, which is an estimate. **Now** shows `—` below 5 km/h, because use per distance has no meaning at a standstill. Fuel use and average speed of the trip appear after the first 200 m.

## Getting around

- **Tabs:** at the foot of every page, or down the left side when the phone lies on its side. On the dial they fade away after five seconds, so it has the screen to itself. Any touch brings them back. They stay while a screen reader is on.
- **Swipe:** a sideways swipe does the same as a tap on the next tab, or on the one before. A page opened from Tools is left with Back.
- **Details beside the dial:** a tap on the dial moves it aside and opens Hybrid, Battery, Audio, Alerts, Trip, or Settings next to it. In portrait the arrows step through them, in landscape they are one list. Another tap on the dial, or Back, closes them.
- **Alerts:** an amber sign with a number is at the top left while there are alerts, and opens them.
- **Connection:** the small button at the top right of every page shows it and opens the Connect page. **Disconnect** is only there.

## The hybrid page

The Hybrid tab shows where the power goes: orange from the engine, blue from the electric motors, green into the battery. The wheels turn with the speed, slower than real ones, because real spokes seem to stand still on a screen. The bars run faster with more power. The IS drives its rear wheels and the ES its front wheels, and both show the outline of an IS. The picture stands still when the car does, and when Android is set to remove animations.

## Explanations

Tap an alert to see what it means and what to do. The first one starts open. Repeats of an alert become one line with the newest reading, the time, and the count. A warning lamp that is lit by a live value also gets a line, so a lit lamp always has a reason. The texts are in `shared/.../alerts/AlertGuide.kt`, and the meanings of common trouble codes in `DtcGuide.kt`. A code that is not in that short list is described only by its system, and the app says so.

**Why is the light on?** under the alerts opens the fault check of the connected car.

Tap the battery score to see its meaning, each reason it is below 100, and a link to the battery test. It shows the latest test of the chosen car model, also after a restart. The score is the app's own estimate.

**Audio** shows the latest sound measurement of the chosen car model against its target curve, with the head-unit advice. After a restart it shows the last saved session. It leads to the car audio tuning screen, also without a car. Until something is measured, the demo dial shows an example that says so.

## Warning lamps

| Lamp | Lights when |
| --- | --- |
| 12 V battery | a 12 V alert is active, or the live voltage is below 12.1 V |
| Check engine | the car says that its own engine light is on. If the car does not answer that, a new trouble code lights it |
| Coolant | live coolant is at least 105 °C. The phone also shows a notification. |

One alert lights only its own lamp.

## Urgent banner

A red bar with a few words appears on the dashboard while a reading is dangerous: engine coolant from 105 °C, inverter from 110 °C, hybrid battery from 50 °C, or a low 12 V battery on the move. It takes the place of the clock panel in portrait, and of the bottom line in landscape and in a short split screen. A tap opens the alerts. The most dangerous problem is shown first, and the bar goes away when the reading is normal again. Trouble codes do not use the bar, because a code can stay stored long after its fault. The rules are in `shared/.../alerts/AlertRules.kt`, which the phone notifications use too.

## Motion

The start-up show lasts 2.6 s: dots run round the dial, the ring joins, the needle sweeps to the redline and back, and the side gauges fade in. It plays once per app start. The menu slide peaks at 870 ms with about 25% overshoot and settles by 1.2 s.

To save power, the bezel and scale are painted once and reused. Only the two layers with the light and the needle repaint while the needle moves, and nothing repaints when it rests.

## Code

| File | Role |
| --- | --- |
| `app/.../ui/DialTabs.kt`, `PageMoves.kt` | Tabs on the dial, swipes, and the move between pages |
| `app/.../ui/energy/` | The moving car on the hybrid page |
| `app/.../ui/kit/`, `ui/theme/` | Buttons, tiles, and colours of all pages |
| `app/.../ui/LfaHost.kt` | Feeds the dial and handles Back and leaving for other screens |
| `app/.../ui/ClusterReadings.kt`, `DemoReading.kt` | Live and demo values |
| `app/.../ui/ClusterExplanations.kt` | Alerts and battery score with their explanations |
| `app/.../ui/ClusterSounds.kt` | The sound measurement on the Audio page |
| `app/.../ui/ClusterMotion.kt`, `NeedleMotion.kt` | Start-up, menu slide, needle and trail |
| `app/.../lfa/LfaCluster.kt` | Puts the layers together |
| `app/.../lfa/Dial*.kt` | Bezel, scale, trail, streak, needle, readouts, and position |
| `app/.../lfa/Info*.kt` | The clock and the driving info |
| `app/.../lfa/Menu*.kt` | The details beside the dial |
| `shared/.../cluster/Lfa*.kt` | Scale, start-up, slide, and light maths |

The font is a subset of Saira (SIL Open Font License 1.1, text in `app/src/main/assets/licenses/Saira-OFL.txt`).

## Render and check

`:designshots` compiles the same `lfa` sources for desktop renders.

```bash
./gradlew :app:testDebugUnitTest
./gradlew :designshots:needlePlateCheck
./gradlew :designshots:renderLfaCluster -Pstills
./gradlew :designshots:renderLfaCluster -Pstills -Ponly=portrait-battery,redline
./gradlew :designshots:renderLfaCluster -Pmotion
```

The app tests include ease-of-use checks on a 360 × 640 dp phone in both orientations, at text sizes up to 200%: every control is named and at least 48 dp, menu text is not cut off, text contrast is at least 4.5 to 1, and nothing covers the dial or the lamps. The dial follows the phone's text size up to 130%. Text painted on the gauges grows with the dial instead.

`needlePlateCheck` fails if anything that moves with the revs paints over the centre readouts, or if the needle has a dark gap. Stills and frames land in `designshots/build/lfa-shots/`.

`python3 designshots/make_icon.py` redraws the launcher icon.
