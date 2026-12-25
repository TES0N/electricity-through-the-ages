#!/usr/bin/env python3
"""0.5.0 art pass: distinct front faces for every generator, and real animated running faces.

Before 0.5.0 each *_front_on.png was a single 16x16 frame, so the .mcmeta animation did nothing.
This script draws each generator family with its own motif and writes a vertical strip of frames
(16 x 16*N) for the running face, so wheels turn, blades spin, pistons pump, and fires flicker.

    python3 tools/generate_050.py            # writes the textures
    python3 tools/generate_050.py --sheet X  # also writes a preview sheet to X
"""

from __future__ import annotations

import json
import math
import random
import sys
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1]
TEX = ROOT / "common/src/main/resources/assets/electricity_through_the_ages/textures/block"

# Palettes by era. Each is (frame dark, frame light, plate, plate shade, accent, accent light).
ERA = {
    "1800s": ((52, 34, 22), (120, 84, 50), (92, 64, 40), (70, 48, 30), (181, 137, 52), (232, 196, 96)),
    "1880s": ((34, 34, 38), (98, 98, 104), (58, 62, 66), (44, 46, 50), (176, 106, 52), (226, 160, 92)),
    "1920s": ((30, 40, 34), (86, 110, 92), (52, 78, 60), (38, 58, 44), (190, 176, 120), (236, 224, 168)),
    "modern": ((70, 76, 84), (196, 202, 208), (150, 158, 166), (118, 126, 134), (40, 120, 200), (110, 186, 246)),
}

N = 16


def px(img, x, y, c):
    if 0 <= x < N and 0 <= y < N:
        img.putpixel((x, y), c + (255,) if len(c) == 3 else c)


def shade(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c)


def base(era: str, rivets=True) -> Image.Image:
    fd, fl, plate, plate_s, _, _ = ERA[era]
    img = Image.new("RGBA", (N, N), plate + (255,))
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, N - 1, N - 1], outline=fd + (255,))
    d.line([1, 1, N - 2, 1], fill=fl + (255,))
    d.line([1, 1, 1, N - 2], fill=fl + (255,))
    d.line([2, N - 2, N - 2, N - 2], fill=plate_s + (255,))
    d.line([N - 2, 2, N - 2, N - 2], fill=plate_s + (255,))
    rnd = random.Random(era)
    for y in range(2, N - 2):
        for x in range(2, N - 2):
            if rnd.random() < 0.12:
                px(img, x, y, shade(plate, 0.9 if rnd.random() < 0.5 else 1.08))
    if rivets:
        for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
            px(img, x, y, fl)
            px(img, x + 1, y + 1, fd)
    return img


def line(img, x0, y0, x1, y1, c):
    steps = int(max(abs(x1 - x0), abs(y1 - y0)) * 2) + 1
    for i in range(steps + 1):
        t = i / steps
        px(img, round(x0 + (x1 - x0) * t), round(y0 + (y1 - y0) * t), c)


def ring(img, cx, cy, r, c, fill=None):
    for y in range(N):
        for x in range(N):
            dist = math.hypot(x + 0.5 - cx, y + 0.5 - cy)
            if fill is not None and dist < r - 0.6:
                px(img, x, y, fill)
            elif abs(dist - r) < 0.6:
                px(img, x, y, c)


# Motifs. Each returns a frame for phase t in [0, 1); t is None for the idle face.

def wheel(era, spokes=4, hub=None, rim=None, crank=False, water=False):
    def draw(t):
        _, _, plate, plate_s, acc, accl = ERA[era]
        img = base(era)
        cx = cy = 8.0
        r = 5.4
        rimc = rim or shade(acc, 0.8)
        ring(img, cx, cy, r, rimc, fill=shade(plate_s, 0.7))
        ring(img, cx, cy, r - 1, shade(rimc, 0.7))
        ang = (t or 0) * (2 * math.pi / spokes)
        for k in range(spokes):
            a = ang + k * 2 * math.pi / spokes
            line(img, cx - 0.5, cy - 0.5, cx - 0.5 + math.cos(a) * (r - 1), cy - 0.5 + math.sin(a) * (r - 1),
                 accl if t is not None else acc)
            if water:
                px(img, round(cx - 0.5 + math.cos(a) * r), round(cy - 0.5 + math.sin(a) * r), (210, 210, 220))
        hc = hub or accl
        for dx, dy in ((0, 0), (-1, 0), (0, -1), (-1, -1)):
            px(img, 8 + dx, 8 + dy, hc)
        if crank:
            a = ang
            hx, hy = cx - 0.5 + math.cos(a) * 3, cy - 0.5 + math.sin(a) * 3
            line(img, cx - 0.5, cy - 0.5, hx, hy, (60, 40, 25))
            px(img, round(hx), round(hy), (150, 100, 60))
        if water:
            for x in range(2, 14):
                wave = 13 if (x + int((t or 0) * 8)) % 4 < 2 else 12
                for y in range(wave, 14):
                    px(img, x, y, (52, 96, 196) if t is not None else (44, 78, 150))
                px(img, x, wave, (120, 170, 240) if t is not None else (80, 120, 190))
        # A small lamp shows the machine runs.
        px(img, 13, 3, (255, 210, 80) if t is not None else (90, 70, 40))
        return img
    return draw


def blades(era, count=3, tower=True):
    def draw(t):
        _, _, plate, plate_s, acc, accl = ERA[era]
        img = base(era)
        sky = (110, 160, 210) if era == "modern" else (120, 150, 170)
        for y in range(2, 14):
            for x in range(2, 14):
                px(img, x, y, shade(sky, 1.0 - y * 0.02))
        if tower:
            for y in range(8, 14):
                px(img, 7, y, (230, 230, 230) if era == "modern" else (110, 80, 50))
                px(img, 8, y, (200, 200, 200) if era == "modern" else (90, 64, 40))
        cx, cy = 8.0, 7.0
        ang = (t or 0) * (2 * math.pi / count)
        bc = (245, 245, 245) if era == "modern" else (220, 210, 180)
        for k in range(count):
            a = ang + k * 2 * math.pi / count - math.pi / 2
            line(img, cx - 0.5, cy - 0.5, cx - 0.5 + math.cos(a) * 5.5, cy - 0.5 + math.sin(a) * 5.5, bc)
            if era != "modern":
                line(img, cx - 0.5 + math.cos(a + 0.25) * 2, cy - 0.5 + math.sin(a + 0.25) * 2,
                     cx - 0.5 + math.cos(a + 0.18) * 5, cy - 0.5 + math.sin(a + 0.18) * 5, shade(bc, 0.8))
        px(img, 7, 6, acc)
        px(img, 8, 6, accl)
        px(img, 13, 3, (255, 210, 80) if t is not None else (90, 70, 40))
        return img
    return draw


def turbine(era, glow):
    def draw(t):
        _, _, plate, plate_s, acc, accl = ERA[era]
        img = base(era)
        cx = cy = 8.0
        ring(img, cx, cy, 5.6, shade(acc, 0.9), fill=(24, 26, 30))
        ring(img, cx, cy, 4.6, (40, 42, 48))
        if t is not None:
            ring(img, cx, cy, 5.6, glow)
        ang = (t or 0) * (2 * math.pi / 8)
        for k in range(8):
            a = ang + k * 2 * math.pi / 8
            c = shade(accl, 1.0 if k % 2 == 0 else 0.75) if t is not None else shade(acc, 0.7)
            line(img, cx - 0.5 + math.cos(a) * 1.2, cy - 0.5 + math.sin(a) * 1.2,
                 cx - 0.5 + math.cos(a + 0.5) * 4.2, cy - 0.5 + math.sin(a + 0.5) * 4.2, c)
        for dx, dy in ((0, 0), (-1, 0), (0, -1), (-1, -1)):
            px(img, 8 + dx, 8 + dy, (200, 200, 210))
        px(img, 13, 3, glow if t is not None else (60, 60, 60))
        return img
    return draw


def engine(era, cylinders=2, fuel=(255, 140, 40)):
    def draw(t):
        fd, fl, plate, plate_s, acc, accl = ERA[era]
        img = base(era)
        width = 10 // cylinders
        for i in range(cylinders):
            x0 = 3 + i * (width + (1 if cylinders < 4 else 0))
            for y in range(3, 10):
                for x in range(x0, x0 + width - 1):
                    px(img, x, y, shade(plate_s, 0.75))
            phase = ((t or 0) + i / cylinders) % 1
            top = 4 + round(2.5 + 2.5 * math.sin(phase * 2 * math.pi)) if t is not None else 6
            for y in range(top, top + 2):
                for x in range(x0, x0 + width - 1):
                    px(img, x, y, accl if t is not None else acc)
            line(img, x0 + (width - 2) / 2, top + 2, x0 + (width - 2) / 2, 11, shade(fl, 0.9))
        # Crankcase and a fire window.
        for x in range(3, 13):
            px(img, x, 11, fd)
            px(img, x, 12, shade(plate_s, 0.6))
        rnd = random.Random(int((t or 0) * 100))
        for x in range(5, 11):
            c = shade(fuel, 0.6 + rnd.random() * 0.5) if t is not None else (50, 30, 20)
            px(img, x, 12, c)
        # Gauge with a moving needle.
        ring(img, 12.5, 4.5, 1.6, (230, 230, 220), fill=(240, 240, 230))
        a = -math.pi * 0.8 + ((t or 0) * 0.4 + (0.9 if t is not None else 0)) * math.pi
        px(img, round(12 + math.cos(a)), round(4 + math.sin(a)), (200, 30, 30))
        return img
    return draw


def fire(era):
    def draw(t):
        fd, fl, plate, plate_s, acc, accl = ERA[era]
        img = base(era)
        for y in range(5, 13):
            for x in range(3, 13):
                px(img, x, y, (20, 14, 12))
        for x in range(3, 13):
            px(img, x, 4, shade(acc, 0.9))
        if t is not None:
            rnd = random.Random(int(t * 1000) + 7)
            for x in range(3, 13):
                h = 2 + rnd.randint(0, 4)
                for k in range(h):
                    y = 12 - k
                    c = (255, 240, 150) if k == 0 else (255, 170, 40) if k < 2 else (220, 80, 20)
                    if k == h - 1:
                        c = (150, 40, 10)
                    px(img, x, y, c)
        else:
            for x in range(3, 13, 2):
                px(img, x, 12, (80, 40, 20))
        for x in range(4, 12, 2):
            px(img, x, 6, fl)
        return img
    return draw


def coils(era):
    def draw(t):
        fd, fl, plate, plate_s, acc, accl = ERA[era]
        img = base(era)
        for i, x0 in enumerate((3, 7, 11)):
            for y in range(3, 13):
                c = (190, 110, 50) if y % 2 == 0 else (150, 80, 36)
                px(img, x0, y, c)
                px(img, x0 + 1, y, shade(c, 0.85))
        if t is not None:
            rnd = random.Random(int(t * 1000) + 3)
            k = int(t * 4) % 3
            x0 = (3, 7, 11)[k]
            for y in range(4, 12, 2):
                px(img, x0 + (1 if rnd.random() < 0.5 else 0), y, (190, 230, 255))
            px(img, x0 + 2 if x0 < 11 else x0 - 1, 3 + rnd.randint(0, 9), (255, 255, 255))
        return img
    return draw


def solar(era):
    def draw(t):
        fd, fl, plate, plate_s, acc, accl = ERA[era]
        img = base(era, rivets=False)
        cell = (30, 50, 110) if era != "1880s" else (60, 50, 40)
        for y in range(2, 14):
            for x in range(2, 14):
                c = cell
                if x % 4 == 1 or y % 4 == 1:
                    c = shade(fl, 0.9)
                px(img, x, y, c)
        if t is not None:
            s = int(t * 20) - 4
            for y in range(2, 14):
                for x in range(2, 14):
                    if 0 <= (x + y) - s < 2 and not (x % 4 == 1 or y % 4 == 1):
                        px(img, x, y, shade(cell, 2.6))
        return img
    return draw


def reactor():
    def draw(t):
        img = base("modern")
        ring(img, 8, 8, 5.5, (80, 86, 94), fill=(20, 30, 50))
        glow = 0.5 if t is None else 0.7 + 0.3 * math.sin(t * 2 * math.pi)
        for y in range(4, 12):
            for x in range(4, 12):
                if math.hypot(x + 0.5 - 8, y + 0.5 - 8) < 3.8:
                    px(img, x, y, shade((60, 150, 255), glow * (1.2 - math.hypot(x + 0.5 - 8, y + 0.5 - 8) / 5)))
        for x in (6, 9):
            for y in range(4, 12):
                px(img, x, y, (140, 146, 156))
        px(img, 13, 3, (60, 220, 255) if t is not None else (40, 60, 70))
        return img
    return draw


def pile():
    def draw(t):
        img = base("1800s", rivets=False)
        for y in range(2, 14):
            c = (200, 120, 70) if y % 3 == 0 else (170, 175, 180) if y % 3 == 1 else (120, 110, 90)
            for x in range(5, 11):
                px(img, x, y, c)
        for y in range(1, 15):
            px(img, 3, y, (110, 76, 44))
            px(img, 12, y, (110, 76, 44))
        return img
    return draw


MACHINES = {
    "hand_crank_generator": (wheel("1800s", spokes=4, crank=True), 4, 2),
    "steam_dynamo": (wheel("1880s", spokes=6), 4, 2),
    "compound_steam_dynamo": (wheel("1880s", spokes=8, rim=(150, 150, 160)), 4, 2),
    "water_wheel_dynamo": (wheel("1800s", spokes=8, water=True), 4, 3),
    "windmill_dynamo": (blades("1880s", count=4), 4, 3),
    "wind_alternator": (blades("1920s", count=3), 4, 3),
    "modern_wind_turbine": (blades("modern", count=3), 6, 3),
    "steam_turbine": (turbine("1920s", (255, 200, 120)), 4, 1),
    "water_turbine": (turbine("1920s", (110, 180, 255)), 4, 1),
    "gas_turbine": (turbine("modern", (255, 150, 60)), 4, 1),
    "combined_cycle_turbine": (turbine("modern", (120, 255, 170)), 4, 1),
    "early_gas_generator": (engine("1880s", cylinders=1, fuel=(120, 170, 255)), 4, 2),
    "gas_engine_generator": (engine("1920s", cylinders=2, fuel=(120, 170, 255)), 4, 2),
    "modern_gas_generator": (engine("modern", cylinders=4, fuel=(120, 170, 255)), 4, 1),
    "early_combustion_generator": (engine("1880s", cylinders=2), 4, 2),
    "diesel_generator": (engine("1920s", cylinders=3), 4, 1),
    "modern_combustion_generator": (engine("modern", cylinders=4), 4, 1),
    "boiler_firebox": (fire("1880s"), 4, 3),
    "alternator": (coils("1920s"), 4, 2),
    "copper_coil_block": (coils("1880s"), 4, 2),
    "selenium_solar_cell": (solar("1880s"), 8, 3),
    "silicon_solar_panel": (solar("1920s"), 8, 3),
    "modern_solar_panel": (solar("modern"), 8, 3),
    "high_efficiency_solar_array": (solar("modern"), 8, 2),
    "nuclear_reactor": (reactor(), 8, 3),
}

STATIC = {"voltaic_pile": pile()}


def main():
    sheet_path = sys.argv[sys.argv.index("--sheet") + 1] if "--sheet" in sys.argv else None
    previews = []
    for name, (draw, frames, frametime) in MACHINES.items():
        idle = draw(None)
        idle.save(TEX / f"{name}_front.png")
        strip = Image.new("RGBA", (N, N * frames))
        for i in range(frames):
            strip.paste(draw(i / frames), (0, N * i))
        strip.save(TEX / f"{name}_front_on.png")
        (TEX / f"{name}_front_on.png.mcmeta").write_text(
            json.dumps({"animation": {"frametime": frametime, "interpolate": False}}, indent=2) + "\n")
        previews.append((name, idle, strip))
    for name, draw in STATIC.items():
        img = draw(None)
        img.save(TEX / f"{name}_front.png")
        previews.append((name, img, img))
    if sheet_path:
        S = 48
        cols = 6
        rows = (len(previews) + cols - 1) // cols
        sheet = Image.new("RGBA", (cols * (S * 2 + 8), rows * (S + 14)), (36, 36, 40, 255))
        d = ImageDraw.Draw(sheet)
        for i, (name, idle, strip) in enumerate(previews):
            x = (i % cols) * (S * 2 + 8)
            y = (i // cols) * (S + 14)
            sheet.paste(idle.resize((S, S), Image.NEAREST), (x, y))
            on = strip.crop((0, N, N, 2 * N)) if strip.height > N else strip
            sheet.paste(on.resize((S, S), Image.NEAREST), (x + S + 2, y))
            d.text((x, y + S + 1), name[:18], fill=(235, 235, 235, 255))
        sheet.save(sheet_path)


if __name__ == "__main__":
    main()
