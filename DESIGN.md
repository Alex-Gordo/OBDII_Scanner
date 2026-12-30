# Design directions

## The dial (shipping)

The owner chose the F-Sport / LFA direction, then confirmed the pictures and video in `docs/Mockups` as the look to build. The dial is now the screen the app opens on, and every other page shares its look (28 December 2026). Details are in [docs/LFA_CLUSTER.md](docs/LFA_CLUSTER.md).

Differences from the mockups, on purpose: missing values read `—`, the gear is not invented at a standstill, the odometer is left out on a real car, which does not report it, and the outdoor temperature made way for the engine state. The inverter temperature is left out until the car first answers it, then a lost answer shows `—`.

The launcher icon follows `docs/Mockups/icon.jpeg`: a machined ring, white ticks, blue and red arcs, and a white needle on black. It is an adaptive icon with a monochrome layer, and the notification icon uses the same shape. `designshots/make_icon.py` draws all three. It does not use a Lexus emblem.

The earlier exploration directions below are historical. They are not the shipping UI.

**Nothing moves when a value changes.** Only the number itself changes. Digits have equal widths, numbers end at their unit, the big numbers have fixed columns, changing sentences keep room for the longest one, and a lost answer leaves dashes in place instead of removing a section. `SteadyPagesTest` plays a drive and fails if a label or unit moves. The display font got a `tnum` feature (equal-width digits, made from its own digits) for this.

## F-Sport Cluster

Inspired by the Lexus LFA / F Sport moving-ring cluster. Dark face, red accent, ring tach with redline. Strong night identity. Red-on-black needs care in sunlight.

## Classic Analog

Inspired by twin-dial instrument clusters and Torque-style needle gauges. Chrome-like ticks, serif labels, warm dark cabin. Familiar and glanceable. Warm low-contrast tones are weaker in bright sun than a light dial.

## Telemetry Pro

Inspired by AiM / MoTeC and Car Scanner gauge grids. Amber arc tach, cyan data, monospace values, sparklines. Best for dense driving data. Motorsport contrast is excellent at night and still readable by day if brightness is high.

## Hybrid Energy Monitor

Inspired by the Toyota/Lexus energy monitor and Hybrid Assistant. Labeled ENGINE / MG1 / MG2 / BATTERY / WHEELS flow with kW. Best explanation of hybrid state. Green-on-dark is calm at night; confirm sunlight contrast on the thinner arrows.

## Glass Cockpit

Inspired by aviation glass and Polestar/Tesla energy graphs. Dark cyan panels, arc gauges, structured readouts. Modern and readable at night. Thin cyan lines can glare on a sunny dash.

## Minimal Pro Light

Inspired by clean Car Scanner light layouts, kept data-rich. Light dials and labeled metrics. Best daytime readability. A dark variant would still be needed for night driving.
