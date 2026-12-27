#!/usr/bin/env python3
"""LFA-style launcher icon: raster masters plus matching Android vectors."""
from __future__ import annotations

import math
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = Path("/agent/repos/OBDII_Scanner")
RES = ROOT / "app/src/main/res"
OUT = Path("/tmp/lfa-icon")
OUT.mkdir(parents=True, exist_ok=True)

CX = CY = 54.0
# Outer chrome stays inside the 66 dp adaptive safe circle (radius 33).
CHROME_OUT = 31.6
CHROME_IN = 24.7
BAND_OUT = 23.85
BAND_IN = 18.9

# y-down degrees from east. Redline sits on the upper-right of the band.
RED_START = -70.0
RED_END = 6.0
AMBER_START = -82.0

HUB = (54.0, 60.4)
NEEDLE_DEG = -32.0
NEEDLE_TIP_R = 18.35  # from dial center, just inside the white band
NEEDLE_BASE_W = 5.0
NEEDLE_TIP_W = 1.8


def polar(cx, cy, r, deg):
    rad = math.radians(deg)
    return cx + math.cos(rad) * r, cy + math.sin(rad) * r


def punch_circle(img, cx, cy, r, scale):
    mask = Image.new("L", img.size, 0)
    ImageDraw.Draw(mask).ellipse(
        [(cx - r) * scale, (cy - r) * scale, (cx + r) * scale, (cy + r) * scale],
        fill=255,
    )
    img.paste((0, 0, 0, 0), mask=mask)


def fill_ring(img, r_out, r_in, color, scale):
    d = ImageDraw.Draw(img)
    d.ellipse(
        [(CX - r_out) * scale, (CY - r_out) * scale, (CX + r_out) * scale, (CY + r_out) * scale],
        fill=color,
    )
    punch_circle(img, CX, CY, r_in, scale)


def arc_band(img, r_out, r_in, start, end, color, scale):
    overlay = Image.new("RGBA", img.size, (0, 0, 0, 0))
    ImageDraw.Draw(overlay).pieslice(
        [(CX - r_out) * scale, (CY - r_out) * scale, (CX + r_out) * scale, (CY + r_out) * scale],
        start,
        end,
        fill=color,
    )
    punch_circle(overlay, CX, CY, r_in, scale)
    img.alpha_composite(overlay)


def needle_points():
    # Aim from the lowered hub at a point on the inner band.
    tx, ty = polar(CX, CY, NEEDLE_TIP_R, NEEDLE_DEG)
    hx, hy = HUB
    dx, dy = tx - hx, ty - hy
    length = math.hypot(dx, dy)
    ux, uy = dx / length, dy / length
    px, py = -uy, ux
    base = (hx + ux * 1.1, hy + uy * 1.1)
    tip = (tx, ty)
    return [
        (base[0] + px * NEEDLE_BASE_W / 2, base[1] + py * NEEDLE_BASE_W / 2),
        (tip[0] + px * NEEDLE_TIP_W / 2, tip[1] + py * NEEDLE_TIP_W / 2),
        (tip[0] - px * NEEDLE_TIP_W / 2, tip[1] - py * NEEDLE_TIP_W / 2),
        (base[0] - px * NEEDLE_BASE_W / 2, base[1] - py * NEEDLE_BASE_W / 2),
    ]


def draw_needle_and_hub(img, scale, color):
    d = ImageDraw.Draw(img)
    d.polygon([(x * scale, y * scale) for x, y in needle_points()], fill=color)
    d.rounded_rectangle(
        [45.6 * scale, 58.7 * scale, 62.4 * scale, 62.15 * scale],
        radius=1.6 * scale,
        fill=color,
    )


def metal_ring(img, scale):
    size = img.size[0]
    metal = Image.new("RGBA", img.size, (0, 0, 0, 0))
    md = ImageDraw.Draw(metal)
    for y in range(size):
        t = y / max(size - 1, 1)
        if t < 0.38:
            u = t / 0.38
            col = (int(232 - 28 * u), int(238 - 26 * u), int(242 - 22 * u), 255)
        elif t < 0.62:
            u = (t - 0.38) / 0.24
            col = (int(204 - 30 * u), int(212 - 30 * u), int(220 - 28 * u), 255)
        else:
            u = (t - 0.62) / 0.38
            col = (int(174 - 46 * u), int(182 - 48 * u), int(192 - 46 * u), 255)
        md.line([(0, y), (size, y)], fill=col)
    mask = Image.new("L", img.size, 0)
    mk = ImageDraw.Draw(mask)
    mk.ellipse(
        [(CX - CHROME_OUT) * scale, (CY - CHROME_OUT) * scale, (CX + CHROME_OUT) * scale, (CY + CHROME_OUT) * scale],
        fill=255,
    )
    hole = Image.new("L", img.size, 0)
    ImageDraw.Draw(hole).ellipse(
        [(CX - CHROME_IN) * scale, (CY - CHROME_IN) * scale, (CX + CHROME_IN) * scale, (CY + CHROME_IN) * scale],
        fill=255,
    )
    mask.paste(0, mask=hole)
    img.paste(metal, mask=mask)

    edge = Image.new("RGBA", img.size, (0, 0, 0, 0))
    ed = ImageDraw.Draw(edge)
    w_out = max(2, int(round(1.35 * scale)))
    w_in = max(1, int(round(0.85 * scale)))
    ed.ellipse(
        [(CX - CHROME_OUT) * scale, (CY - CHROME_OUT) * scale, (CX + CHROME_OUT) * scale, (CY + CHROME_OUT) * scale],
        outline=(36, 42, 48, 255),
        width=w_out,
    )
    ed.ellipse(
        [(CX - (CHROME_IN + 0.15)) * scale, (CY - (CHROME_IN + 0.15)) * scale,
         (CX + (CHROME_IN + 0.15)) * scale, (CY + (CHROME_IN + 0.15)) * scale],
        outline=(22, 26, 30, 255),
        width=w_in,
    )
    img.alpha_composite(edge)
    # Machined highlight along the upper-left chamfer, and a cooler lip on the lower right.
    arc_band(img, CHROME_OUT - 0.7, CHROME_OUT - 2.35, 205, 325, (250, 252, 255, 230), scale)
    arc_band(img, CHROME_IN + 1.85, CHROME_IN + 0.45, 15, 145, (232, 238, 242, 170), scale)


def render_foreground(size: int, monochrome: bool = False) -> Image.Image:
    scale = size / 108.0
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    if monochrome:
        fill_ring(img, CHROME_OUT, CHROME_IN, (255, 255, 255, 255), scale)
        fill_ring(img, BAND_OUT, BAND_IN, (255, 255, 255, 255), scale)
        draw_needle_and_hub(img, scale, (255, 255, 255, 255))
        return img

    metal_ring(img, scale)

    glow = Image.new("RGBA", img.size, (0, 0, 0, 0))
    ImageDraw.Draw(glow).ellipse(
        [(CX - BAND_OUT - 1.6) * scale, (CY - BAND_OUT - 1.6) * scale,
         (CX + BAND_OUT + 1.6) * scale, (CY + BAND_OUT + 1.6) * scale],
        fill=(186, 226, 255, 80),
    )
    punch_circle(glow, CX, CY, BAND_IN - 0.2, scale)
    glow = glow.filter(ImageFilter.GaussianBlur(radius=max(1.0, 1.15 * scale)))
    img.alpha_composite(glow)

    fill_ring(img, BAND_OUT, BAND_IN, (248, 252, 255, 255), scale)
    arc_band(img, BAND_OUT + 0.05, BAND_IN - 0.05, AMBER_START, RED_START + 1.5, (255, 146, 48, 255), scale)
    arc_band(img, BAND_OUT + 0.05, BAND_IN - 0.05, RED_START, RED_END, (255, 52, 14, 255), scale)
    draw_needle_and_hub(img, scale, (255, 255, 255, 255))
    return img


def render_background(size: int) -> Image.Image:
    img = Image.new("RGB", (size, size), (5, 7, 10))
    px = img.load()
    cx = cy = (size - 1) / 2
    max_r = size * 0.72
    for y in range(size):
        for x in range(size):
            t = min(1.0, math.hypot(x - cx, y - cy) / max_r)
            px[x, y] = (int(14 - 9 * t), int(18 - 11 * t), int(24 - 14 * t))
    return img.convert("RGBA")


def composite(size: int) -> Image.Image:
    bg = render_background(size)
    bg.alpha_composite(render_foreground(size))
    return bg


def squircle_mask(size: int, radius_ratio: float = 0.22) -> Image.Image:
    mask = Image.new("L", (size, size), 0)
    ImageDraw.Draw(mask).rounded_rectangle(
        [0, 0, size - 1, size - 1], radius=int(size * radius_ratio), fill=255
    )
    return mask


def circle_mask(size: int) -> Image.Image:
    mask = Image.new("L", (size, size), 0)
    ImageDraw.Draw(mask).ellipse([0, 0, size - 1, size - 1], fill=255)
    return mask


def masked(img: Image.Image, mask: Image.Image) -> Image.Image:
    out = Image.new("RGBA", img.size, (0, 0, 0, 0))
    out.paste(img, mask=mask)
    return out


def launcher_icon(size: int, round_icon: bool = False) -> Image.Image:
    hi = composite(size * 4).resize((size, size), Image.Resampling.LANCZOS)
    return masked(hi, circle_mask(size) if round_icon else squircle_mask(size))


def save_mipmaps():
    densities = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
    for name, size in densities.items():
        folder = RES / f"mipmap-{name}"
        folder.mkdir(parents=True, exist_ok=True)
        launcher_icon(size, False).save(folder / "ic_launcher.png")
        launcher_icon(size, True).save(folder / "ic_launcher_round.png")
        for stale in ("ic_launcher.webp", "ic_launcher_round.webp"):
            p = folder / stale
            if p.exists():
                p.unlink()


def font(size, bold=False):
    name = "LiberationSans-Bold.ttf" if bold else "LiberationSans-Regular.ttf"
    path = Path("/usr/share/fonts/truetype/liberation") / name
    if path.exists():
        return ImageFont.truetype(str(path), size)
    return ImageFont.load_default()


def tile(size, color):
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    ImageDraw.Draw(img).rounded_rectangle([0, 0, size - 1, size - 1], radius=int(size * 0.22), fill=color)
    return img


def glyph_phone(size):
    img = tile(size, (46, 158, 86, 255))
    d = ImageDraw.Draw(img)
    s = size
    d.rounded_rectangle([s * 0.34, s * 0.22, s * 0.66, s * 0.78], radius=s * 0.08, outline=(255, 255, 255, 255), width=max(2, s // 18))
    d.rounded_rectangle([s * 0.42, s * 0.68, s * 0.58, s * 0.72], radius=s * 0.02, fill=(255, 255, 255, 255))
    return img


def glyph_messages(size):
    img = tile(size, (52, 122, 214, 255))
    d = ImageDraw.Draw(img)
    s = size
    d.rounded_rectangle([s * 0.22, s * 0.26, s * 0.78, s * 0.64], radius=s * 0.12, fill=(255, 255, 255, 255))
    d.polygon([(s * 0.34, s * 0.60), (s * 0.30, s * 0.78), (s * 0.50, s * 0.62)], fill=(255, 255, 255, 255))
    return img


def glyph_maps(size):
    img = tile(size, (232, 236, 230, 255))
    d = ImageDraw.Draw(img)
    s = size
    d.polygon([(s * 0.18, s * 0.30), (s * 0.40, s * 0.22), (s * 0.62, s * 0.32), (s * 0.82, s * 0.24),
               (s * 0.82, s * 0.74), (s * 0.60, s * 0.80), (s * 0.38, s * 0.70), (s * 0.18, s * 0.78)], fill=(120, 176, 112, 255))
    d.ellipse([s * 0.42, s * 0.30, s * 0.62, s * 0.50], fill=(214, 64, 56, 255))
    d.polygon([(s * 0.44, s * 0.46), (s * 0.52, s * 0.66), (s * 0.60, s * 0.46)], fill=(214, 64, 56, 255))
    return img


def glyph_camera(size):
    img = tile(size, (58, 62, 70, 255))
    d = ImageDraw.Draw(img)
    s = size
    d.rounded_rectangle([s * 0.20, s * 0.34, s * 0.80, s * 0.74], radius=s * 0.08, fill=(226, 230, 234, 255))
    d.rectangle([s * 0.38, s * 0.26, s * 0.62, s * 0.36], fill=(226, 230, 234, 255))
    d.ellipse([s * 0.38, s * 0.42, s * 0.62, s * 0.66], fill=(58, 62, 70, 255))
    d.ellipse([s * 0.44, s * 0.48, s * 0.56, s * 0.60], fill=(120, 168, 196, 255))
    return img


def glyph_settings(size):
    img = tile(size, (96, 102, 110, 255))
    d = ImageDraw.Draw(img)
    s = size
    cx = cy = s * 0.50
    d.ellipse([cx - s * 0.22, cy - s * 0.22, cx + s * 0.22, cy + s * 0.22], outline=(240, 242, 244, 255), width=max(3, s // 12))
    d.ellipse([cx - s * 0.08, cy - s * 0.08, cx + s * 0.08, cy + s * 0.08], fill=(96, 102, 110, 255))
    for ang in range(0, 360, 45):
        x, y = polar(cx, cy, s * 0.26, ang)
        d.ellipse([x - s * 0.055, y - s * 0.055, x + s * 0.055, y + s * 0.055], fill=(240, 242, 244, 255))
    return img


def glyph_music(size):
    img = tile(size, (188, 62, 74, 255))
    d = ImageDraw.Draw(img)
    s = size
    d.ellipse([s * 0.28, s * 0.58, s * 0.48, s * 0.76], fill=(255, 255, 255, 255))
    d.ellipse([s * 0.54, s * 0.50, s * 0.74, s * 0.68], fill=(255, 255, 255, 255))
    d.rectangle([s * 0.44, s * 0.28, s * 0.50, s * 0.66], fill=(255, 255, 255, 255))
    d.rectangle([s * 0.70, s * 0.22, s * 0.76, s * 0.58], fill=(255, 255, 255, 255))
    d.polygon([(s * 0.44, s * 0.28), (s * 0.76, s * 0.22), (s * 0.76, s * 0.32), (s * 0.44, s * 0.38)], fill=(255, 255, 255, 255))
    return img


def glyph_browser(size):
    img = tile(size, (46, 108, 184, 255))
    d = ImageDraw.Draw(img)
    s = size
    d.ellipse([s * 0.22, s * 0.22, s * 0.78, s * 0.78], outline=(255, 255, 255, 255), width=max(2, s // 16))
    d.arc([s * 0.34, s * 0.22, s * 0.66, s * 0.78], 0, 360, fill=(255, 255, 255, 255), width=max(2, s // 18))
    d.line([(s * 0.24, s * 0.50), (s * 0.76, s * 0.50)], fill=(255, 255, 255, 255), width=max(2, s // 18))
    return img


def glyph_calendar(size):
    img = tile(size, (244, 244, 246, 255))
    d = ImageDraw.Draw(img)
    s = size
    d.rectangle([0, 0, s, s * 0.28], fill=(214, 68, 58, 255))
    d.text((s * 0.50, s * 0.62), "26", font=font(int(s * 0.36), bold=True), fill=(40, 44, 50, 255), anchor="mm")
    clipped = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    clipped.paste(img, mask=squircle_mask(size))
    return clipped


def glyph_clock(size):
    img = tile(size, (28, 32, 38, 255))
    d = ImageDraw.Draw(img)
    s = size
    d.ellipse([s * 0.18, s * 0.18, s * 0.82, s * 0.82], outline=(236, 240, 244, 255), width=max(2, s // 16))
    d.line([(s * 0.50, s * 0.50), (s * 0.50, s * 0.32)], fill=(236, 240, 244, 255), width=max(2, s // 18))
    d.line([(s * 0.50, s * 0.50), (s * 0.66, s * 0.58)], fill=(236, 240, 244, 255), width=max(2, s // 18))
    return img


def glyph_files(size):
    img = tile(size, (214, 164, 56, 255))
    d = ImageDraw.Draw(img)
    s = size
    d.rounded_rectangle([s * 0.24, s * 0.34, s * 0.76, s * 0.74], radius=s * 0.04, fill=(255, 236, 186, 255))
    d.polygon([(s * 0.24, s * 0.40), (s * 0.24, s * 0.30), (s * 0.46, s * 0.30), (s * 0.52, s * 0.40)], fill=(255, 220, 140, 255))
    return img


def glyph_mail(size):
    img = tile(size, (64, 116, 176, 255))
    d = ImageDraw.Draw(img)
    s = size
    d.rounded_rectangle([s * 0.20, s * 0.32, s * 0.80, s * 0.70], radius=s * 0.04, fill=(255, 255, 255, 255))
    d.line([(s * 0.22, s * 0.36), (s * 0.50, s * 0.54), (s * 0.78, s * 0.36)], fill=(64, 116, 176, 255), width=max(2, s // 18))
    return img


def homescreen(path: Path):
    W, H = 1080, 1920
    img = Image.new("RGB", (W, H), (7, 9, 12))
    d = ImageDraw.Draw(img)
    for y in range(H):
        t = y / H
        d.line([(0, y), (W, y)], fill=(int(8 + 10 * t), int(11 + 8 * t), int(16 + 12 * (1 - t))))
    d.text((48, 42), "9:41", font=font(34, bold=True), fill=(236, 240, 244))
    d.text((860, 46), "5G", font=font(26), fill=(210, 216, 222))
    d.rounded_rectangle([980, 50, 1032, 72], radius=4, outline=(210, 216, 222), width=2)
    d.rectangle([1032, 56, 1038, 66], fill=(210, 216, 222))
    d.rectangle([986, 55, 1018, 67], fill=(210, 216, 222))

    makers = [
        ("Phone", glyph_phone),
        ("Messages", glyph_messages),
        ("Maps", glyph_maps),
        ("Camera", glyph_camera),
        ("Settings", glyph_settings),
        ("Music", glyph_music),
        ("Browser", glyph_browser),
        ("Calendar", glyph_calendar),
        ("Clock", glyph_clock),
        ("Files", glyph_files),
        ("OBDII Scanner", None),
        ("Mail", glyph_mail),
    ]
    icon_s = 168
    cols = 4
    gap_x = (W - cols * icon_s) // (cols + 1)
    top = 200
    row_h = 248
    label = font(28)
    app_icon = launcher_icon(icon_s)
    for i, (name, maker) in enumerate(makers):
        col, row = i % cols, i // cols
        x = gap_x + col * (icon_s + gap_x)
        y = top + row * row_h
        tile_img = app_icon if maker is None else maker(icon_s)
        img.paste(tile_img, (x, y), tile_img)
        d.text((x + icon_s / 2, y + icon_s + 26), name, font=label, fill=(232, 236, 240), anchor="mm")

    dock_y = 1628
    d.rounded_rectangle([40, dock_y, W - 40, H - 36], radius=52, fill=(255, 255, 255, 28))
    # rounded rect with alpha needs compositing
    dock = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    ImageDraw.Draw(dock).rounded_rectangle([40, dock_y, W - 40, H - 36], radius=52, fill=(255, 255, 255, 32))
    img = img.convert("RGBA")
    img.alpha_composite(dock)
    dock_items = [("Phone", glyph_phone), ("Messages", glyph_messages), ("OBDII Scanner", None), ("Camera", glyph_camera)]
    for i, (name, maker) in enumerate(dock_items):
        x = 78 + i * 250
        y = dock_y + 28
        tile_img = app_icon if maker is None else maker(icon_s)
        img.paste(tile_img, (x, y), tile_img)
    img.convert("RGB").save(path, quality=95)


def fmt(n):
    return f"{n:.2f}".rstrip("0").rstrip(".")


def annulus_path(r_out, r_in):
    return (
        f"M{fmt(CX)},{fmt(CY - r_out)}"
        f"a{fmt(r_out)},{fmt(r_out)} 0 1 1 0,{fmt(r_out * 2)}"
        f"a{fmt(r_out)},{fmt(r_out)} 0 1 1 0,-{fmt(r_out * 2)}"
        f"M{fmt(CX)},{fmt(CY - r_in)}"
        f"a{fmt(r_in)},{fmt(r_in)} 0 1 0 0,{fmt(r_in * 2)}"
        f"a{fmt(r_in)},{fmt(r_in)} 0 1 0 0,-{fmt(r_in * 2)}"
    )


def sector_path(r_out, r_in, start, end):
    # Android/SVG sweep: use y-down degrees converted to points, large-arc if needed.
    sweep = (end - start) % 360
    large = 1 if sweep > 180 else 0
    x0, y0 = polar(CX, CY, r_out, start)
    x1, y1 = polar(CX, CY, r_out, end)
    x2, y2 = polar(CX, CY, r_in, end)
    x3, y3 = polar(CX, CY, r_in, start)
    return (
        f"M{fmt(x0)},{fmt(y0)}"
        f"A{fmt(r_out)},{fmt(r_out)} 0 {large} 1 {fmt(x1)},{fmt(y1)}"
        f"L{fmt(x2)},{fmt(y2)}"
        f"A{fmt(r_in)},{fmt(r_in)} 0 {large} 0 {fmt(x3)},{fmt(y3)}"
        "Z"
    )


def needle_path():
    pts = needle_points()
    bits = [f"M{fmt(pts[0][0])},{fmt(pts[0][1])}"]
    for x, y in pts[1:]:
        bits.append(f"L{fmt(x)},{fmt(y)}")
    bits.append("Z")
    return "".join(bits)


def write_vectors():
    fg = f'''<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:aapt="http://schemas.android.com/aapt"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <!-- Machined chrome ring. No marque or emblem. -->
    <path
        android:fillType="evenOdd"
        android:pathData="{annulus_path(CHROME_OUT, CHROME_IN)}">
        <aapt:attr name="android:fillColor">
            <gradient
                android:type="linear"
                android:startX="54"
                android:startY="22"
                android:endX="54"
                android:endY="86"
                android:startColor="#E8EEF2"
                android:endColor="#7E878F" />
        </aapt:attr>
    </path>
    <path
        android:fillColor="#00000000"
        android:pathData="M{fmt(CX)},{fmt(CY - CHROME_OUT)}a{fmt(CHROME_OUT)},{fmt(CHROME_OUT)} 0 1 1 0,{fmt(CHROME_OUT * 2)}a{fmt(CHROME_OUT)},{fmt(CHROME_OUT)} 0 1 1 0,-{fmt(CHROME_OUT * 2)}"
        android:strokeWidth="1.3"
        android:strokeColor="#242A30" />
    <path
        android:fillColor="#F4F8FB"
        android:pathData="{sector_path(CHROME_OUT - 0.7, CHROME_OUT - 2.35, 205, 325)}" />
    <!-- Glowing white band -->
    <path
        android:fillColor="#00000000"
        android:pathData="M{fmt(CX)},{fmt(CY - BAND_OUT - 0.7)}a{fmt(BAND_OUT + 0.7)},{fmt(BAND_OUT + 0.7)} 0 1 1 0,{fmt((BAND_OUT + 0.7) * 2)}a{fmt(BAND_OUT + 0.7)},{fmt(BAND_OUT + 0.7)} 0 1 1 0,-{fmt((BAND_OUT + 0.7) * 2)}"
        android:strokeWidth="2.2"
        android:strokeColor="#55B7E7FF" />
    <path
        android:fillColor="#F8FCFF"
        android:fillType="evenOdd"
        android:pathData="{annulus_path(BAND_OUT, BAND_IN)}" />
    <path
        android:fillColor="#FF9230"
        android:pathData="{sector_path(BAND_OUT, BAND_IN, AMBER_START, RED_START + 1.5)}" />
    <path
        android:fillColor="#FF340E"
        android:pathData="{sector_path(BAND_OUT, BAND_IN, RED_START, RED_END)}" />
    <path
        android:fillColor="#FFFFFF"
        android:pathData="{needle_path()}" />
    <path
        android:fillColor="#FFFFFF"
        android:pathData="M47.2,58.7h13.6a1.6,1.6 0 0 1 1.6,1.6v0.25a1.6,1.6 0 0 1 -1.6,1.6h-13.6a1.6,1.6 0 0 1 -1.6,-1.6v-0.25a1.6,1.6 0 0 1 1.6,-1.6z" />
</vector>
'''
    bg = '''<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:aapt="http://schemas.android.com/aapt"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <path android:pathData="M0,0h108v108h-108z">
        <aapt:attr name="android:fillColor">
            <gradient
                android:type="radial"
                android:centerX="54"
                android:centerY="50"
                android:gradientRadius="64"
                android:startColor="#121820"
                android:endColor="#05070A" />
        </aapt:attr>
    </path>
</vector>
'''
    mono = f'''<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <path
        android:fillColor="#FFFFFFFF"
        android:fillType="evenOdd"
        android:pathData="{annulus_path(CHROME_OUT, CHROME_IN)}" />
    <path
        android:fillColor="#FFFFFFFF"
        android:fillType="evenOdd"
        android:pathData="{annulus_path(BAND_OUT, BAND_IN)}" />
    <path
        android:fillColor="#FFFFFFFF"
        android:pathData="{needle_path()}" />
    <path
        android:fillColor="#FFFFFFFF"
        android:pathData="M47.2,58.7h13.6a1.6,1.6 0 0 1 1.6,1.6v0.25a1.6,1.6 0 0 1 -1.6,1.6h-13.6a1.6,1.6 0 0 1 -1.6,-1.6v-0.25a1.6,1.6 0 0 1 1.6,-1.6z" />
</vector>
'''
    (RES / "drawable/ic_launcher_foreground.xml").write_text(fg)
    (RES / "drawable/ic_launcher_background.xml").write_text(bg)
    (RES / "drawable/ic_launcher_monochrome.xml").write_text(mono)


def write_adaptive():
    body = '''<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@drawable/ic_launcher_background" />
    <foreground android:drawable="@drawable/ic_launcher_foreground" />
    <monochrome android:drawable="@drawable/ic_launcher_monochrome" />
</adaptive-icon>
'''
    for folder in ("mipmap-anydpi-v26", "mipmap-anydpi-v33"):
        dest = RES / folder
        dest.mkdir(parents=True, exist_ok=True)
        (dest / "ic_launcher.xml").write_text(body)
        (dest / "ic_launcher_round.xml").write_text(body)


def main():
    preview = launcher_icon(512)
    preview.save(OUT / "preview_512.png")
    composite(512).save(OUT / "full_512.png")
    render_foreground(512).save(OUT / "foreground_512.png")
    mono = Image.new("RGBA", (512, 512), (16, 18, 22, 255))
    mono.alpha_composite(render_foreground(512, monochrome=True))
    mono.save(OUT / "mono_512.png")
    launcher_icon(512, round_icon=True).save(OUT / "round_512.png")

    sheet = Image.new("RGBA", (760, 240), (18, 20, 24, 255))
    x = 20
    for size in (48, 72, 96, 144):
        tile_img = launcher_icon(size)
        sheet.paste(tile_img, (x, 48), tile_img)
        x += size + 32
    sheet.save(OUT / "sizes.png")
    homescreen(OUT / "homescreen.png")
    save_mipmaps()
    write_vectors()
    write_adaptive()
    print("wrote", OUT)


if __name__ == "__main__":
    main()
