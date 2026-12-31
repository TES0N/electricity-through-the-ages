#!/usr/bin/env python3
"""0.7.0 assets: separate wires, the wire space block, and the new conversion machines.

Draws in the same style as the 0.5/0.6 machines: a riveted steel frame with a dark inner panel and a few bright
parts. Wire items are a coil of insulated wire in the conductor's color, thicker for higher voltage.

    python3 tools/generate_070.py            # writes textures, models, blockstates, loot tables, and lang
    python3 tools/generate_070.py --sheet X  # also writes a preview sheet to X
"""

from __future__ import annotations

import json
import sys
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "common/src/main/resources"
NS = "electricity_through_the_ages"
ASSETS = RES / "assets" / NS
DATA = RES / "data" / NS
TEX_BLOCK = ASSETS / "textures/block"
TEX_ITEM = ASSETS / "textures/item"

CONDUCTORS = [
    ("dc_positive", "DC Positive (+)", (198, 47, 43), None),
    ("dc_negative", "DC Negative (-)", (27, 27, 31), None),
    ("ac_line_1", "AC Line L1", (123, 74, 34), None),
    ("ac_line_2", "AC Line L2", (35, 35, 38), (232, 232, 232)),
    ("ac_line_3", "AC Line L3", (140, 144, 149), None),
    ("ac_neutral", "AC Neutral (N)", (44, 103, 201), None),
]
GAUGES = [("lv", "Low Voltage", 1), ("mv", "Medium Voltage", 2), ("hv", "High Voltage", 3)]

MACHINES = {
    "phase_converter": "Phase Converter",
    "isolation_transformer": "Isolation Transformer",
    "dc_dc_converter": "DC-DC Converter",
}


def write_json(path: Path, value) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=2) + "\n")


def shade(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c[:3]) + (255,)


def put(img, x, y, c):
    if 0 <= x < img.width and 0 <= y < img.height:
        img.putpixel((x, y), c if len(c) == 4 else c + (255,))


def rect(img, x0, y0, x1, y1, c):
    for x in range(x0, x1 + 1):
        for y in range(y0, y1 + 1):
            put(img, x, y, c)


# ---------------------------------------------------------------- wire items

GLYPHS = {
    "dc_positive": ["010", "111", "010"],
    "dc_negative": ["000", "111", "000"],
    "ac_line_1": ["010", "010", "010"],
    "ac_line_2": ["101", "101", "101"],
    "ac_line_3": ["101", "000", "101"],
    "ac_neutral": ["101", "111", "101"],
}


def glyph(img, cid):
    """A tiny mark in the top corner so look-alike colors still read apart: +, -, I, II, III, N."""
    rect(img, 12, 0, 15, 3, (16, 16, 18, 255))
    for y, row in enumerate(GLYPHS[cid]):
        for x, bit in enumerate(row):
            if bit == "1":
                put(img, 12 + x, y, (240, 240, 240, 255))


def wire_item(color, tracer, weight):
    """A coil of insulated wire with a short free end, outlined like the other item icons."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    dark = shade(color, 0.55) if sum(color) > 120 else (8, 8, 10, 255)
    light = shade(color, 1.35) if sum(color) > 120 else (78, 78, 86, 255)
    base = color + (255,)
    cx, cy = 7.5, 7.0
    rings = {1: [(5.6, 4.4)], 2: [(6.0, 4.0), (5.0, 3.4)], 3: [(6.2, 3.6), (5.1, 2.9), (4.0, 2.2)]}[weight]
    thick = {1: 1.15, 2: 1.6, 3: 2.1}[weight]
    for rx, ry in rings:
        for y in range(16):
            for x in range(16):
                dx = (x - cx) / rx
                dy = (y - cy) / ry
                d = (dx * dx + dy * dy) ** 0.5
                edge = abs(d - 1.0) * min(rx, ry)
                if edge <= thick:
                    c = light if y < cy - 1 else base if y < cy + 2 else shade(color, 0.8)
                    if edge > thick - 0.6:
                        c = dark
                    put(img, x, y, c)
    # free end with bare copper tip
    for i in range(4):
        put(img, 11 + i, 11 + i // 2, base)
        put(img, 11 + i, 12 + i // 2, dark)
    put(img, 15, 13, (226, 160, 92, 255))
    put(img, 14, 13, (190, 120, 62, 255))
    if tracer:
        for x in range(2, 14, 3):
            for y in range(16):
                if img.getpixel((x, y))[3] and img.getpixel((x, y))[:3] in (base[:3], light[:3]):
                    put(img, x, y, tracer + (255,))
                    break
    if weight == 3:
        # a yellow high-voltage tag
        rect(img, 1, 11, 4, 14, (24, 24, 24, 255))
        rect(img, 2, 12, 3, 13, (240, 196, 40, 255))
    return img


def insulation_texture():
    img = Image.new("RGBA", (16, 16), (255, 255, 255, 255))
    for y in range(16):
        for x in range(16):
            v = 236 + (8 if (x + y) % 5 == 0 else 0) - (14 if y in (0, 15) else 0) - (6 if x % 4 == 0 else 0)
            put(img, x, y, (v, v, v, 255))
    return img


# ---------------------------------------------------------------- machines

def frame_from(name):
    return Image.open(TEX_BLOCK / (name + ".png")).convert("RGBA")


def panel(img):
    rect(img, 3, 3, 12, 12, (52, 58, 64, 255))
    rect(img, 4, 4, 11, 11, (34, 38, 44, 255))


def coil(img, x0, y0, h, color):
    hi = shade(color, 1.3)
    lo = shade(color, 0.7)
    for y in range(y0, y0 + h):
        put(img, x0, y, lo)
        put(img, x0 + 1, y, hi if y % 2 == 0 else color + (255,))
        put(img, x0 + 2, y, lo)


def phase_converter_front():
    img = frame_from("rectifier_front")
    panel(img)
    coil(img, 4, 5, 6, (123, 74, 34))
    put(img, 7, 7, (200, 200, 200, 255))
    put(img, 7, 8, (200, 200, 200, 255))
    for i, c in enumerate([(123, 74, 34), (60, 60, 64), (140, 144, 149)]):
        rect(img, 8 + i * 1, 5, 8 + i * 1, 10, shade(c, 1.2))
    rect(img, 11, 5, 11, 10, (90, 96, 104, 255))
    return img


def isolation_front():
    img = frame_from("step_up_transformer_front")
    panel(img)
    coil(img, 4, 5, 6, (196, 120, 60))
    coil(img, 9, 5, 6, (196, 120, 60))
    rect(img, 7, 4, 8, 11, (24, 26, 30, 255))
    rect(img, 7, 6, 8, 6, (84, 180, 96, 255))
    rect(img, 7, 9, 8, 9, (84, 180, 96, 255))
    return img


def dcdc_front():
    img = frame_from("inverter_front")
    panel(img)
    rect(img, 4, 5, 5, 6, (198, 47, 43, 255))
    rect(img, 4, 9, 5, 10, (20, 20, 24, 255))
    rect(img, 7, 5, 11, 7, (16, 40, 24, 255))
    for x in (8, 10):
        put(img, x, 6, (110, 236, 130, 255))
    put(img, 9, 6, (110, 236, 130, 255))
    rect(img, 7, 9, 11, 10, (70, 76, 84, 255))
    put(img, 8, 9, (220, 200, 90, 255))
    put(img, 10, 10, (220, 200, 90, 255))
    return img


def machine_textures():
    fronts = {"phase_converter": phase_converter_front(), "isolation_transformer": isolation_front(), "dc_dc_converter": dcdc_front()}
    sides = {"phase_converter": "rotary_converter", "isolation_transformer": "step_down_transformer", "dc_dc_converter": "inverter"}
    out = {}
    for machine, front in fronts.items():
        front.save(TEX_BLOCK / f"{machine}_front.png")
        frame_from(sides[machine] + "_side").save(TEX_BLOCK / f"{machine}_side.png")
        frame_from(sides[machine] + "_top").save(TEX_BLOCK / f"{machine}_top.png")
        front.save(TEX_BLOCK / f"{machine}.png")
        out[machine] = front
        write_json(ASSETS / f"models/block/{machine}.json", {
            "parent": "minecraft:block/cube",
            "textures": {
                "particle": f"{NS}:block/{machine}_side",
                "north": f"{NS}:block/{machine}_front",
                "south": f"{NS}:block/{machine}_side",
                "east": f"{NS}:block/{machine}_side",
                "west": f"{NS}:block/{machine}_side",
                "up": f"{NS}:block/{machine}_top",
                "down": f"{NS}:block/{machine}_side",
            },
        })
        write_json(ASSETS / f"blockstates/{machine}.json", {"variants": {"": {"model": f"{NS}:block/{machine}"}}})
        write_json(ASSETS / f"items/{machine}.json", {"model": {"type": "minecraft:model", "model": f"{NS}:block/{machine}"}})
        loot(machine, [machine])
    return out


def loot(block, items):
    write_json(DATA / f"loot_table/blocks/{block}.json", {
        "type": "minecraft:block",
        "pools": [{
            "condition": {"type": "minecraft:survives_explosion"},
            "entries": [{"type": "minecraft:item", "name": f"{NS}:{item}"}],
            "rolls": 1,
        } for item in items],
        "random_sequence": f"{NS}:blocks/{block}",
    })


def main() -> None:
    lang_path = ASSETS / "lang/en_us.json"
    lang = json.loads(lang_path.read_text())
    TEX_ITEM.mkdir(parents=True, exist_ok=True)
    icons = []
    for gid, gname, weight in GAUGES:
        for cid, cname, color, tracer in CONDUCTORS:
            item = f"{cid}_wire_{gid}"
            img = wire_item(color, tracer, weight)
            glyph(img, cid)
            img.save(TEX_ITEM / f"{item}.png")
            icons.append(img)
            write_json(ASSETS / f"models/item/{item}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/{item}"}})
            write_json(ASSETS / f"items/{item}.json", {"model": {"type": "minecraft:model", "model": f"{NS}:item/{item}"}})
            lang[f"item.{NS}.{item}"] = f"{cname} Wire, {gname}"
    insulation_texture().save(TEX_BLOCK / "wire_insulation.png")
    write_json(ASSETS / "models/block/wire_bundle.json", {"textures": {"particle": f"{NS}:block/wire_insulation"}})
    write_json(ASSETS / "blockstates/wire_bundle.json", {"variants": {"": {"model": f"{NS}:block/wire_bundle"}}})
    lang[f"block.{NS}.wire_bundle"] = "Wires"
    # Wires drop from the block entity, one item each.
    write_json(DATA / "loot_table/blocks/wire_bundle.json", {"type": "minecraft:block", "pools": [], "random_sequence": f"{NS}:blocks/wire_bundle"})
    machines = machine_textures()
    for machine, name in MACHINES.items():
        lang[f"block.{NS}.{machine}"] = name
        lang[f"item.{NS}.{machine}"] = name
    # Legacy cables give back the separate wires they bundled.
    loot("dc_cable", ["dc_positive_wire_lv", "dc_negative_wire_lv"])
    loot("ac_single_phase_cable", ["ac_line_1_wire_lv", "ac_neutral_wire_lv"])
    loot("ac_three_phase_cable", ["ac_line_1_wire_lv", "ac_line_2_wire_lv", "ac_line_3_wire_lv"])
    for legacy, name in [("dc_cable", "Legacy DC Cable"), ("ac_single_phase_cable", "Legacy AC Single-Phase Cable"), ("ac_three_phase_cable", "Legacy AC Three-Phase Cable")]:
        lang[f"block.{NS}.{legacy}"] = name
        lang[f"item.{NS}.{legacy}"] = name
    lang_path.write_text(json.dumps(lang, indent=2, ensure_ascii=False) + "\n")

    if "--sheet" in sys.argv:
        target = Path(sys.argv[sys.argv.index("--sheet") + 1])
        scale = 6
        tiles = icons + list(machines.values()) + [insulation_texture()]
        cols = 6
        rows = (len(tiles) + cols - 1) // cols
        sheet = Image.new("RGBA", (cols * (16 * scale + 8), rows * (16 * scale + 8)), (46, 50, 56, 255))
        for i, tile in enumerate(tiles):
            big = tile.resize((16 * scale, 16 * scale), Image.NEAREST)
            sheet.paste(big, ((i % cols) * (16 * scale + 8) + 4, (i // cols) * (16 * scale + 8) + 4), big)
        sheet.save(target)


if __name__ == "__main__":
    main()
