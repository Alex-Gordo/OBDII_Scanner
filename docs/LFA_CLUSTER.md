# LFA Cluster 1.2

The classic Compose dashboard stays the default. Settings and More both have an **LFA cluster theme** switch. When it is on, `ObdApp` shows `LfaHost`.

The cluster is drawn in Compose. It does not use Lexus artwork.

## Faces

Settings in the cluster menu, and the demo face switcher on the dashboard, choose the face. The choice is stored as `lfa_sport`.

- **Normal:** dark dial, metallic ring, white ticks, drive-mode badge (`EV` / `CHG` / `ECO` / `NORMAL` / `PWR`), and a redline glow from 6,000 r/min.
- **Sport:** bright white ring. Ticks sit on the outer rim of that ring, and the `0`–`8` numerals sit inside them. A live rev-band runs green through the mid-range, then amber, then red toward 8,000 r/min.

Scale is 0–8 ×1000. 0 sits at the bottom and the numerals run clockwise. Below 400 r/min the dial shows EV.

## Layout

The activity uses `fullSensor`, so the cluster works in portrait and landscape.

- Side gauges are thin arcs with outer ticks, a red warning tip, and a segmented fill. Coolant and fuel sit on the left; HV battery and 12 V sit on the right.
- Gap readouts sit between the arcs: outdoor temperature or hybrid status on the left, clock on the right. A connected car uses the phone clock. Missing live values show `—`.
- Landscape menu-open keeps the two left arcs and hides the two right arcs, with a wide gap before the menu panel.
- Portrait menu-open drops a drawer below the cluster. The battery, check-engine, and coolant lamps under the fuel arc stay visible above that drawer.
- Portrait dashboard cards wrap their content so subtitles and both alert rows stay unclipped, including with system bars visible.

## Warning lamps

Three lamps sit under the fuel arc:

| Lamp | Lights when |
| --- | --- |
| 12 V battery | a 12 V alert is active, or the live voltage is below 12.1 V |
| Check engine | a new stored DTC alert is active |
| Coolant | live coolant is at least 105 °C |

One alert lights only its own lamp. The Alerts preview lights all three.

Live connected-car readings do not fall back to demo alerts, demo block voltages, or the demo clock. Empty alerts show **No active alerts**. Empty HV blocks show **Waiting for HV block data**.

## Motion

Startup lasts 5 s: ticks appear as dots, the ring joins, the needle sweeps to the redline, then the side gauges fade in. The menu slide peaks at 870 ms with about 25% overshoot and settles by 1.2 s. The needle is drawn from the pivot and stays under the centre readouts.

## Code

| File | Role |
| --- | --- |
| `app/src/main/kotlin/dev/is300h/obd/ui/LfaHost.kt` | Host, demo drive, live readings, menu gestures |
| `app/src/main/kotlin/dev/is300h/obd/lfa/LfaCluster.kt` | Cluster drawing, menus, lamps |
| `app/src/main/kotlin/dev/is300h/obd/lfa/LfaModels.kt` | Reading and pose models |
| `shared/src/commonMain/kotlin/dev/is300h/obd/cluster/LfaMath.kt` | Scale, startup, slide, needle spring |

## Render and check

`:designshots` compiles the same `lfa` sources for desktop renders.

```bash
./gradlew :designshots:needlePlateCheck
./gradlew :designshots:renderLfaCluster -Pstills
./gradlew :designshots:renderLfaCluster -Pmotion
```

`needlePlateCheck` fails if the tach needle paints over the centre readouts or breaks along its axis. `check` depends on that task. Stills and frames land in `designshots/build/lfa-shots/`.
