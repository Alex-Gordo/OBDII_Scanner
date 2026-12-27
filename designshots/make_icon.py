#!/usr/bin/env python3
"""Draws the launcher icon once and writes it as Android vectors plus an SVG preview.

Based on docs/Mockups/icon.jpeg: machined ring, white ticks, blue and red arcs, white needle.
Run from the repo root: python3 designshots/make_icon.py [preview.svg]
minSdk is 26, so the adaptive vectors are the only launcher art the app needs.
"""
import sys
from pathlib import Path

from icon_shapes import band, bar, circle, needle, path_xml, vector

RES = Path("app/src/main/res/drawable")
RING, INNER = 33.0, 27.2
# Clock-style ticks, 30 degrees apart. Red runs from 1 to 3 o'clock, blue from 6 to 9.
TICKS = [d for d in range(0, 360, 30)]
RED = (-60, 0)
BLUE = (90, 180)
NEEDLE_DEG = -44

# (path, fill): fill is a colour, or (x1, y1, x2, y2, [(offset, colour), ...]).
diagonal = (30, 24, 78, 84)
LAYERS = [
    (circle(RING), (*diagonal, [(0, "#FFFFFF"), (0.28, "#A4A9AF"), (0.5, "#6C7177"), (0.74, "#DDE0E3"), (1, "#7A7F85")])),
    (circle(RING - 3.6), (78, 84, 30, 24, [(0, "#F2F4F5"), (0.4, "#7B8086"), (1, "#3B3F44")])),
    (circle(INNER), "#05070A"),
    (circle(INNER - 0.9), (36, 32, 72, 78, [(0, "#2A3038"), (0.5, "#0C0F13"), (1, "#1B2026")])),
    # Glow under each arc, then the arc.
    (band(25.6, 20.4, RED[0] - 2, RED[1] + 2), "#40FF3B24"),
    (band(25.6, 20.4, BLUE[0] - 2, BLUE[1] + 2), "#4063C3F5"),
    (band(24.6, 21.6, RED[0] + 4, RED[0] + 26), "#FF3B24"),
    (band(24.6, 21.6, RED[0] + 34, RED[1] - 4), "#FF3B24"),
    (band(24.6, 21.6, BLUE[0] + 4, BLUE[0] + 26), "#63C3F5"),
    (band(24.6, 21.6, BLUE[0] + 34, BLUE[0] + 56), "#63C3F5"),
    (band(24.6, 21.6, BLUE[0] + 64, BLUE[1] - 4), "#63C3F5"),
]
for d in TICKS:
    red = d in (300, 330, 0)
    LAYERS.append((bar(24.6, 18.6, d, 1.7), "#FF6A55" if red else "#F1F4F6"))
LAYERS += [
    (needle(20.6, 3, 3.6, NEEDLE_DEG), "#5563C3F5"),
    (needle(20.0, 3, 2.5, NEEDLE_DEG), "#FFFFFF"),
    (circle(6.2), (48, 48, 60, 60, [(0, "#F4F5F6"), (0.5, "#878C92"), (1, "#C9CCD0")])),
    (circle(4.7), (60, 60, 48, 48, [(0, "#E6E8EA"), (0.5, "#8C9197"), (1, "#B4B8BD")])),
]

RING_ONLY = circle(RING) + circle(RING - 4.4)
MONO = [RING_ONLY, band(24.6, 21.2, -60, 0), needle(20.0, 3, 2.8, NEEDLE_DEG), circle(5.6)] + [
    bar(24.6, 18.6, d, 2.2) for d in range(90, 300, 30)
]


def mono_body():
    return "".join(f'    <path android:fillColor="#FFFFFFFF" android:fillType="evenOdd" android:pathData="{d}" />\n' for d in MONO)


def svg():
    defs, body = [], []
    for i, (d, fill) in enumerate(LAYERS):
        if isinstance(fill, str):
            alpha, rgb = (int(fill[1:3], 16) / 255, "#" + fill[3:]) if len(fill) == 9 else (1, fill)
            body.append(f'<path d="{d}" fill="{rgb}" fill-opacity="{alpha:.2f}"/>')
        else:
            x1, y1, x2, y2, stops = fill
            items = "".join(f'<stop offset="{o}" stop-color="{c}"/>' for o, c in stops)
            defs.append(f'<linearGradient id="g{i}" gradientUnits="userSpaceOnUse" x1="{x1}" y1="{y1}" x2="{x2}" y2="{y2}">{items}</linearGradient>')
            body.append(f'<path d="{d}" fill="url(#g{i})"/>')
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="18 18 72 72"><defs>{"".join(defs)}</defs><rect width="108" height="108" fill="#07090C"/>{"".join(body)}</svg>'


(RES / "ic_launcher_foreground.xml").write_text(vector("".join(path_xml(d, f) for d, f in LAYERS)))
(RES / "ic_launcher_monochrome.xml").write_text(vector(mono_body()))
# Status bar version of the same shape, cropped to the ring.
crop = f'    <group android:translateX="-20" android:translateY="-20">\n{mono_body()}    </group>\n'
(RES / "ic_stat_dial.xml").write_text(vector(crop, size=24, view=68))
if len(sys.argv) > 1:
    Path(sys.argv[1]).write_text(svg())
