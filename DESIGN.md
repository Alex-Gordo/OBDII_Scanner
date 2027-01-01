# Design

## The dial

The owner chose the F-Sport / LFA direction, then confirmed the pictures and video in `docs/Mockups` as the look to build. The dial is now the screen the app opens on, and every other page shares its look (28 December 2026). Details are in [docs/LFA_CLUSTER.md](docs/LFA_CLUSTER.md).

Differences from the mockups, on purpose: missing values read `—`, the gear is not invented at a standstill, the odometer is left out on a real car, which does not report it, and the outdoor temperature made way for the engine state. The inverter temperature is left out until the car first answers it, then a lost answer shows `—`.

The launcher icon follows `docs/Mockups/icon.jpeg`: a machined ring, white ticks, blue and red arcs, and a white needle on black. It is an adaptive icon with a monochrome layer, and the notification icon uses the same shape. `designshots/make_icon.py` draws all three. It does not use a Lexus emblem.

**Nothing moves when a value changes.** Only the number itself changes. Digits have equal widths, numbers end at their unit, the big numbers have fixed columns, changing sentences keep room for the longest one, and a lost answer leaves dashes in place instead of removing a section. `SteadyPagesTest` plays a drive and fails if a label or unit moves. The display font got a `tnum` feature (equal-width digits, made from its own digits) for this.
