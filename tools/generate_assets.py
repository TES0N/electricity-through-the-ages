#!/usr/bin/env python3
"""Generate blockstates, models, loot, recipes, lang, and simple textures."""

from __future__ import annotations

import json
import struct
import zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "common" / "src" / "main" / "resources"
NS = "electricity_through_the_ages"

BLOCKS = {
    "voltaite_ore": (46, 72, 58),
    "deepslate_voltaite_ore": (32, 48, 44),
    "voltaite_block": (28, 92, 74),
    "voltaic_bench": (120, 78, 42),
    "dynamo_workbench": (150, 96, 48),
    "alternator_workbench": (70, 110, 150),
    "converter_workbench": (90, 80, 140),
    "modern_electrical_station": (40, 140, 150),
    "copper_wire_block": (184, 92, 48),
    "insulated_copper_wire_block": (160, 70, 40),
    "rubber_insulated_wire_block": (40, 40, 40),
    "voltaite_wire_block": (36, 120, 96),
    "high_voltage_cable": (30, 30, 36),
    "voltaic_pile": (150, 120, 60),
    "galvanic_cell": (140, 110, 70),
    "daniell_cell": (130, 100, 80),
    "lead_acid_battery": (70, 70, 78),
    "nickel_iron_battery": (90, 90, 70),
    "nickel_cadmium_battery": (80, 100, 80),
    "nickel_metal_hydride_battery": (70, 110, 90),
    "lithium_ion_battery": (50, 90, 140),
    "lithium_iron_phosphate_bank": (40, 120, 110),
    "hand_crank_generator": (130, 100, 60),
    "steam_dynamo": (110, 80, 50),
    "compound_steam_dynamo": (120, 70, 40),
    "steam_turbine": (90, 90, 100),
    "water_wheel_dynamo": (60, 90, 120),
    "water_turbine": (50, 80, 130),
    "windmill_dynamo": (180, 180, 190),
    "wind_alternator": (160, 170, 190),
    "modern_wind_turbine": (200, 210, 220),
    "selenium_solar_cell": (40, 40, 50),
    "silicon_solar_panel": (30, 40, 80),
    "modern_solar_panel": (20, 40, 110),
    "high_efficiency_solar_array": (16, 50, 130),
    "early_gas_generator": (100, 90, 60),
    "gas_engine_generator": (90, 90, 70),
    "modern_gas_generator": (70, 80, 90),
    "early_combustion_generator": (90, 60, 40),
    "diesel_generator": (70, 60, 50),
    "modern_combustion_generator": (50, 50, 55),
    "gas_turbine": (80, 80, 90),
    "combined_cycle_turbine": (60, 70, 90),
    "alternator": (80, 100, 140),
    "arc_lamp": (220, 200, 120),
    "electric_bell": (180, 150, 60),
    "knife_switch": (140, 100, 50),
    "simple_fuse": (200, 200, 210),
    "early_fuse": (190, 190, 200),
    "dc_motor": (100, 80, 60),
    "electric_furnace": (80, 80, 84),
    "dc_distribution_box": (120, 90, 50),
    "step_up_transformer": (90, 90, 100),
    "step_down_transformer": (80, 80, 96),
    "transmission_pylon": (140, 140, 146),
    "ac_induction_motor": (70, 90, 120),
    "circuit_breaker": (60, 60, 70),
    "ac_distribution_panel": (70, 80, 100),
    "street_light": (210, 200, 140),
    "rectifier": (80, 70, 110),
    "inverter": (70, 80, 120),
    "rotary_converter": (90, 80, 100),
    "universal_motor": (80, 80, 100),
    "charging_station": (60, 100, 90),
    "voltage_regulator": (70, 90, 80),
    "surge_protector": (90, 70, 70),
    "grid_controller": (40, 80, 90),
    "hvdc_converter": (50, 70, 100),
    "sensor": (80, 120, 80),
    "wireless_charging_pad": (50, 70, 90),
    "nuclear_reactor": (70, 110, 70),
}

ITEMS = [
    "raw_voltaite",
    "voltaite_ingot",
    "voltaite_plate",
    "copper_plate",
    "iron_plate",
    "copper_wire",
    "voltaite_wire",
    "insulated_copper_wire",
    "rubber_insulated_wire",
    "rubber",
    "lead_ingot",
    "copper_coil",
    "magnet",
    "electromagnet",
    "diode",
    "transistor",
    "circuit_board",
    "multimeter",
    "electrician_handbook",
    "nuclear_control_rod",
]

NAMES = {
    "voltaite_ore": "Voltaite Ore",
    "deepslate_voltaite_ore": "Deepslate Voltaite Ore",
    "raw_voltaite": "Raw Voltaite",
    "voltaite_ingot": "Voltaite Ingot",
    "voltaite_block": "Block of Voltaite",
    "voltaite_plate": "Voltaite Plate",
    "copper_plate": "Copper Plate",
    "iron_plate": "Iron Plate",
    "copper_wire": "Copper Wire",
    "voltaite_wire": "Voltaite Wire",
    "insulated_copper_wire": "Insulated Copper Wire",
    "rubber_insulated_wire": "Rubber-Insulated Wire",
    "rubber": "Rubber",
    "lead_ingot": "Lead Ingot",
    "copper_coil": "Copper Coil",
    "magnet": "Magnet",
    "electromagnet": "Electromagnet",
    "diode": "Diode",
    "transistor": "Transistor",
    "circuit_board": "Circuit Board",
    "multimeter": "Multimeter",
    "electrician_handbook": "Electrician's Handbook",
    "nuclear_control_rod": "Nuclear Control Rod",
    "nuclear_reactor": "Peaceful Nuclear Reactor",
}


def title(item_id: str) -> str:
    return NAMES.get(item_id, item_id.replace("_", " ").title())


def write_json(path: Path, data) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")


def shade(rgb: tuple[int, int, int], delta: int) -> tuple[int, int, int]:
    return tuple(max(0, min(255, channel + delta)) for channel in rgb)


def png(path: Path, rgb: tuple[int, int, int], accent: tuple[int, int, int], item_id: str = "") -> None:
    """Original 16x16 pixel art. Patterns follow the block or item, not a flat fill."""
    width = height = 16
    pixels = [[rgb for _ in range(width)] for _ in range(height)]
    dark = shade(rgb, -36)
    light = shade(rgb, 34)
    metal = (168, 172, 176)
    copper = (184, 102, 58)
    glow = (236, 214, 120)

    def put(x: int, y: int, color: tuple[int, int, int]) -> None:
        if 0 <= x < width and 0 <= y < height:
            pixels[y][x] = color

    for y in range(height):
        for x in range(width):
            if x in (0, 15) or y in (0, 15):
                pixels[y][x] = dark
            elif (x + y) % 5 == 0:
                pixels[y][x] = light

    name = item_id
    if "ore" in name:
        stone = (92, 92, 96) if "deepslate" not in name else (48, 48, 54)
        for y in range(16):
            for x in range(16):
                pixels[y][x] = shade(stone, ((x * 3 + y * 5) % 7) - 3)
        for x, y in ((3, 4), (4, 5), (8, 3), (11, 7), (6, 10), (12, 12), (2, 13), (9, 8)):
            put(x, y, accent)
            put(x + 1, y, rgb)
            put(x, y + 1, light)
    elif "wire" in name or "cable" in name:
        for y in range(16):
            for x in range(16):
                pixels[y][x] = dark if y in (0, 15) else shade(rgb, -10)
        for x in range(1, 15):
            put(x, 7, copper if "copper" in name or name == "" else accent)
            put(x, 8, light)
        if "insulated" in name or "rubber" in name or "cable" in name:
            for x in range(1, 15):
                put(x, 6, dark)
                put(x, 9, dark)
    elif "battery" in name or "cell" in name or "pile" in name:
        for y in range(3, 14):
            for x in range(4, 12):
                pixels[y][x] = rgb if x not in (4, 11) else dark
        for y in range(5, 12):
            put(7, y, accent)
            put(8, y, light)
        put(7, 2, metal)
        put(8, 2, metal)
        put(6, 13, copper)
        put(9, 13, copper)
    elif "solar" in name:
        for y in range(2, 14):
            for x in range(2, 14):
                pixels[y][x] = (18, 36, 84) if (x // 3 + y // 3) % 2 == 0 else (28, 58, 120)
        for i in range(2, 14):
            put(i, 8, metal)
            put(8, i, metal)
    elif "wind" in name:
        for y in range(16):
            for x in range(16):
                pixels[y][x] = (126, 168, 196) if y < 10 else (70, 110, 62)
        put(8, 8, metal)
        for i in range(1, 7):
            put(8, 8 - i, light)
            put(8 + i, 8, light)
            put(8 - i, 8 + (i // 2), light)
    elif "transformer" in name:
        for y in range(3, 14):
            for x in range(3, 13):
                pixels[y][x] = metal if x in (3, 12) else rgb
        for y in range(5, 12):
            put(6, y, copper)
            put(9, y, accent)
        put(4, 2, copper)
        put(11, 2, copper)
    elif "bench" in name or "station" in name or "workbench" in name:
        for y in range(16):
            for x in range(16):
                pixels[y][x] = (112, 74, 40) if y > 9 else shade(rgb, 8)
        for x in range(2, 14):
            put(x, 9, dark)
        put(4, 5, copper)
        put(8, 4, metal)
        put(11, 6, accent)
    elif any(word in name for word in ("dynamo", "generator", "turbine", "alternator", "motor")):
        for y in range(4, 13):
            for x in range(3, 13):
                pixels[y][x] = rgb
        for y in range(6, 11):
            for x in range(6, 11):
                pixels[y][x] = metal
        put(8, 8, dark)
        put(2, 8, copper)
        put(13, 8, copper)
    elif "lamp" in name or "light" in name:
        for y in range(16):
            for x in range(16):
                pixels[y][x] = dark
        for y in range(3, 10):
            for x in range(5, 11):
                pixels[y][x] = glow
        put(7, 11, metal)
        put(8, 11, metal)
        put(7, 12, metal)
        put(8, 13, metal)
    elif name in {"raw_voltaite", "voltaite_ingot", "voltaite_plate", "copper_plate", "iron_plate", "lead_ingot"}:
        for y in range(16):
            for x in range(16):
                pixels[y][x] = (0, 0, 0)
        for y in range(5, 12):
            for x in range(3, 13):
                pixels[y][x] = rgb if y not in (5, 11) else light
        put(4, 6, light)
    elif "handbook" in name:
        for y in range(2, 14):
            for x in range(3, 13):
                pixels[y][x] = (126, 78, 42)
        for y in range(4, 12):
            put(5, y, (232, 220, 190))
            put(8, y, (232, 220, 190))
            put(10, y, (232, 220, 190))
    elif "multimeter" in name:
        for y in range(3, 14):
            for x in range(4, 12):
                pixels[y][x] = (46, 50, 58)
        for x in range(5, 11):
            put(x, 5, (80, 180, 120))
        put(6, 9, copper)
        put(9, 9, accent)
    elif name:
        for y in range(4, 12):
            for x in range(4, 12):
                pixels[y][x] = accent if (x + y) % 2 == 0 else rgb

    item_texture = path.parent.name == "item"
    rows = []
    for y in range(height):
        row = bytearray([0])
        for x in range(width):
            color = pixels[y][x]
            if item_texture:
                alpha = 0 if color == (0, 0, 0) else 255
                row.extend((*color, alpha))
            else:
                row.extend(color)
        rows.append(bytes(row))
    raw = b"".join(rows)

    def chunk(tag: bytes, data: bytes) -> bytes:
        return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)

    ihdr = struct.pack(">IIBBBBB", width, height, 8, 6 if item_texture else 2, 0, 0, 0)
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr) + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))


def main() -> None:
    lang = {
        f"itemGroup.{NS}": "Electricity Through the Ages",
        f"message.{NS}.level_required": "Requires Electricity level %s",
        f"message.{NS}.crafted": "Crafted %s",
        f"message.{NS}.missing": "Missing materials for %s",
        f"message.{NS}.selected": "Selected recipe: %s",
        f"message.{NS}.nuclear_hidden": "Nuclear recipes need uranium or a nuclear mod.",
    }

    for block_id, color in BLOCKS.items():
        write_json(RES / "assets" / NS / "blockstates" / f"{block_id}.json", {
            "variants": {"": {"model": f"{NS}:block/{block_id}"}}
        })
        write_json(RES / "assets" / NS / "models" / "block" / f"{block_id}.json", {
            "parent": "minecraft:block/cube_all",
            "textures": {"all": f"{NS}:block/{block_id}"},
        })
        write_json(RES / "assets" / NS / "items" / f"{block_id}.json", {
            "model": {"type": "minecraft:model", "model": f"{NS}:block/{block_id}"}
        })
        accent = tuple(min(255, c + 40) for c in color)
        png(RES / "assets" / NS / "textures" / "block" / f"{block_id}.png", color, accent, block_id)
        lang[f"block.{NS}.{block_id}"] = title(block_id)
        drop = "raw_voltaite" if block_id in ("voltaite_ore", "deepslate_voltaite_ore") else block_id
        if block_id in ("voltaite_ore", "deepslate_voltaite_ore"):
            loot = {
                "type": "minecraft:block",
                "pools": [{
                    "rolls": 1,
                    "entries": [{
                        "type": "minecraft:alternatives",
                        "children": [
                            {
                                "type": "minecraft:item",
                                "name": f"{NS}:{block_id}",
                                "condition": "minecraft:tool/can_silk_touch",
                            },
                            {
                                "type": "minecraft:item",
                                "name": f"{NS}:raw_voltaite",
                                "modifier": [
                                    {"type": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:ore_drops"},
                                    {"type": "minecraft:explosion_decay"},
                                ],
                            },
                        ],
                    }],
                }],
            }
        else:
            loot = {
                "type": "minecraft:block",
                "pools": [{
                    "rolls": 1,
                    "entries": [{
                        "type": "minecraft:item",
                        "name": f"{NS}:{drop}",
                        "condition": {"type": "minecraft:survives_explosion"},
                    }],
                }],
            }
        write_json(RES / "data" / NS / "loot_table" / "blocks" / f"{block_id}.json", loot)

    item_colors = {
        "raw_voltaite": (40, 80, 64),
        "voltaite_ingot": (36, 120, 96),
        "electrician_handbook": (120, 70, 40),
        "multimeter": (50, 50, 60),
    }
    for item_id in ITEMS:
        write_json(RES / "assets" / NS / "models" / "item" / f"{item_id}.json", {
            "parent": "minecraft:item/generated",
            "textures": {"layer0": f"{NS}:item/{item_id}"},
        })
        write_json(RES / "assets" / NS / "items" / f"{item_id}.json", {
            "model": {"type": "minecraft:model", "model": f"{NS}:item/{item_id}"}
        })
        color = item_colors.get(item_id, (90, 110, 100))
        png(RES / "assets" / NS / "textures" / "item" / f"{item_id}.png", color, (220, 210, 160), item_id)
        lang[f"item.{NS}.{item_id}"] = title(item_id)

    write_json(RES / "assets" / NS / "lang" / "en_us.json", lang)

    write_json(RES / "data" / "minecraft" / "tags" / "block" / "mineable" / "pickaxe.json", {
        "replace": False,
        "values": [f"{NS}:{block_id}" for block_id in BLOCKS],
    })
    write_json(RES / "data" / "minecraft" / "tags" / "block" / "needs_iron_tool.json", {
        "replace": False,
        "values": [f"{NS}:voltaite_ore", f"{NS}:deepslate_voltaite_ore"],
    })

    write_json(RES / "data" / NS / "worldgen" / "feature" / "voltaite_ore.json", {
        "type": "minecraft:ore",
        "size": 6,
        "discard_chance_on_air_exposure": 0.0,
        "targets": [
            {
                "target": {"predicate_type": "minecraft:tag_match", "tag": "minecraft:stone_ore_replaceables"},
                "state": f"{NS}:voltaite_ore",
            },
            {
                "target": {"predicate_type": "minecraft:tag_match", "tag": "minecraft:deepslate_ore_replaceables"},
                "state": f"{NS}:deepslate_voltaite_ore",
            },
        ],
    })
    write_json(RES / "data" / NS / "worldgen" / "placed_feature" / "voltaite_ore.json", {
        "feature": f"{NS}:voltaite_ore",
        "placement": [
            {"type": "minecraft:count", "count": 6},
            {"type": "minecraft:in_square"},
            {
                "type": "minecraft:height_range",
                "height": {
                    "type": "minecraft:trapezoid",
                    "min_inclusive": {"absolute": -32},
                    "max_inclusive": {"absolute": 48},
                },
            },
            {"type": "minecraft:biome"},
        ],
    })
    write_json(RES / "data" / NS / "worldgen" / "placed_feature" / "deepslate_voltaite_ore.json", {
        "feature": f"{NS}:voltaite_ore",
        "placement": [
            {"type": "minecraft:count", "count": 4},
            {"type": "minecraft:in_square"},
            {
                "type": "minecraft:height_range",
                "height": {
                    "type": "minecraft:uniform",
                    "min_inclusive": {"absolute": -59},
                    "max_inclusive": {"absolute": 0},
                },
            },
            {"type": "minecraft:biome"},
        ],
    })

    modifier = {
        "biomes": "#minecraft:is_overworld",
        "features": [f"{NS}:voltaite_ore", f"{NS}:deepslate_voltaite_ore"],
        "step": "underground_ores",
    }
    write_json(RES / "data" / NS / "neoforge" / "biome_modifier" / "voltaite_ore.json", {
        "type": "neoforge:add_features",
        **modifier,
    })
    write_json(RES / "data" / NS / "forge" / "biome_modifier" / "voltaite_ore.json", {
        "type": "forge:add_features",
        **modifier,
    })

    def shapeless(name, result, count, ingredients):
        write_json(RES / "data" / NS / "recipe" / f"{name}.json", {
            "type": "minecraft:crafting_shapeless",
            "category": "misc",
            "ingredients": ingredients,
            "result": {"id": f"{NS}:{result}", "count": count},
        })

    def shaped(name, result, count, pattern, key):
        write_json(RES / "data" / NS / "recipe" / f"{name}.json", {
            "type": "minecraft:crafting_shaped",
            "category": "misc",
            "pattern": pattern,
            "key": key,
            "result": {"id": f"{NS}:{result}", "count": count},
        })

    def smelt(name, ingredient, result):
        write_json(RES / "data" / NS / "recipe" / f"{name}.json", {
            "type": "minecraft:smelting",
            "ingredient": ingredient,
            "result": {"id": f"{NS}:{result}"},
            "experience": 0.7,
            "cookingtime": 200,
        })

    smelt("voltaite_ingot_from_smelting", f"{NS}:raw_voltaite", "voltaite_ingot")
    smelt("voltaite_ingot_from_ore", f"{NS}:voltaite_ore", "voltaite_ingot")
    smelt("rubber_from_slime", "minecraft:slime_ball", "rubber")
    shaped("voltaite_block", "voltaite_block", 1, ["III", "III", "III"], {"I": f"{NS}:voltaite_ingot"})
    shapeless("voltaite_ingot_from_block", "voltaite_ingot", 9, [f"{NS}:voltaite_block"])
    shaped("voltaic_bench", "voltaic_bench", 1, ["CVC", "PWP", "WWW"], {
        "C": "minecraft:copper_ingot",
        "V": f"{NS}:voltaite_ingot",
        "P": f"{NS}:copper_plate",
        "W": "#minecraft:planks",
    })
    shapeless("electrician_handbook", "electrician_handbook", 1, [
        "minecraft:book", f"{NS}:copper_wire", "minecraft:paper"
    ])
    # Copper plate is needed before the bench, so it can also be made at a crafting table.
    shapeless("copper_plate_table", "copper_plate", 2, ["minecraft:copper_ingot"])
    shapeless("iron_plate_table", "iron_plate", 2, ["minecraft:iron_ingot"])

    print(f"generated assets for {len(BLOCKS)} blocks and {len(ITEMS)} items")


if __name__ == "__main__":
    main()
