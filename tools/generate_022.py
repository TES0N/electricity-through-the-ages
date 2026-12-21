#!/usr/bin/env python3
"""Generate 0.2.2 textures, loot tables, recipes, advancements, models, and lang."""

from __future__ import annotations

import json
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "common/src/main/resources/assets/electricity_through_the_ages"
DATA = ROOT / "common/src/main/resources/data"
MOD = "electricity_through_the_ages"

BLOCK_IDS = [
    "voltaite_ore", "deepslate_voltaite_ore", "voltaite_block", "raw_voltaite_block",
    "voltaic_bench", "dynamo_workbench", "alternator_workbench", "converter_workbench", "modern_electrical_station",
    "copper_wire_block", "insulated_copper_wire_block", "rubber_insulated_wire_block", "voltaite_wire_block", "high_voltage_cable",
    "voltaic_pile", "galvanic_cell", "daniell_cell", "lead_acid_battery", "nickel_iron_battery", "nickel_cadmium_battery",
    "nickel_metal_hydride_battery", "lithium_ion_battery", "lithium_iron_phosphate_bank",
    "hand_crank_generator", "steam_dynamo", "compound_steam_dynamo", "steam_turbine",
    "water_wheel_dynamo", "water_turbine", "windmill_dynamo", "wind_alternator", "modern_wind_turbine",
    "selenium_solar_cell", "silicon_solar_panel", "modern_solar_panel", "high_efficiency_solar_array",
    "early_gas_generator", "gas_engine_generator", "modern_gas_generator",
    "early_combustion_generator", "diesel_generator", "modern_combustion_generator",
    "gas_turbine", "combined_cycle_turbine", "alternator",
    "arc_lamp", "electric_bell", "knife_switch", "simple_fuse", "early_fuse",
    "dc_motor", "electric_furnace", "ore_crusher", "dc_distribution_box",
    "step_up_transformer", "step_down_transformer", "transmission_pylon", "ac_induction_motor",
    "circuit_breaker", "ac_distribution_panel", "street_light",
    "rectifier", "inverter", "rotary_converter", "universal_motor", "charging_station",
    "voltage_regulator", "surge_protector", "grid_controller", "hvdc_converter", "sensor",
    "wireless_charging_pad", "nuclear_reactor",
]

ITEM_IDS = [
    "raw_voltaite", "voltaite_dust", "voltaite_ingot", "voltaite_plate", "copper_plate", "iron_plate",
    "copper_wire", "voltaite_wire", "insulated_copper_wire", "rubber_insulated_wire",
    "rubber", "lead_ingot", "copper_coil", "magnet", "electromagnet",
    "diode", "transistor", "circuit_board", "engineers_hammer", "wire_cutters",
    "multimeter", "electrician_handbook", "nuclear_control_rod",
]

NAMES = {
    "voltaite_ore": "Voltaite Ore",
    "deepslate_voltaite_ore": "Deepslate Voltaite Ore",
    "voltaite_block": "Block of Voltaite",
    "raw_voltaite_block": "Block of Raw Voltaite",
    "voltaic_bench": "Voltaic Bench",
    "dynamo_workbench": "Dynamo Workbench",
    "alternator_workbench": "Alternator Workbench",
    "converter_workbench": "Converter Workbench",
    "modern_electrical_station": "Modern Electrical Station",
    "copper_wire_block": "Copper Wire Block",
    "insulated_copper_wire_block": "Insulated Copper Wire Block",
    "rubber_insulated_wire_block": "Rubber Insulated Wire Block",
    "voltaite_wire_block": "Voltaite Wire Block",
    "high_voltage_cable": "High Voltage Cable",
    "voltaic_pile": "Voltaic Pile",
    "galvanic_cell": "Galvanic Cell",
    "daniell_cell": "Daniell Cell",
    "lead_acid_battery": "Lead Acid Battery",
    "nickel_iron_battery": "Nickel Iron Battery",
    "nickel_cadmium_battery": "Nickel Cadmium Battery",
    "nickel_metal_hydride_battery": "Nickel Metal Hydride Battery",
    "lithium_ion_battery": "Lithium Ion Battery",
    "lithium_iron_phosphate_bank": "Lithium Iron Phosphate Bank",
    "hand_crank_generator": "Hand Crank Generator",
    "steam_dynamo": "Steam Dynamo",
    "compound_steam_dynamo": "Compound Steam Dynamo",
    "steam_turbine": "Steam Turbine",
    "water_wheel_dynamo": "Water Wheel Dynamo",
    "water_turbine": "Water Turbine",
    "windmill_dynamo": "Windmill Dynamo",
    "wind_alternator": "Wind Alternator",
    "modern_wind_turbine": "Modern Wind Turbine",
    "selenium_solar_cell": "Selenium Solar Cell",
    "silicon_solar_panel": "Silicon Solar Panel",
    "modern_solar_panel": "Modern Solar Panel",
    "high_efficiency_solar_array": "High Efficiency Solar Array",
    "early_gas_generator": "Early Gas Generator",
    "gas_engine_generator": "Gas Engine Generator",
    "modern_gas_generator": "Modern Gas Generator",
    "early_combustion_generator": "Early Combustion Generator",
    "diesel_generator": "Diesel Generator",
    "modern_combustion_generator": "Modern Combustion Generator",
    "gas_turbine": "Gas Turbine",
    "combined_cycle_turbine": "Combined Cycle Turbine",
    "alternator": "Alternator",
    "arc_lamp": "Arc Lamp",
    "electric_bell": "Electric Bell",
    "knife_switch": "Knife Switch",
    "simple_fuse": "Simple Fuse",
    "early_fuse": "Early Fuse",
    "dc_motor": "DC Motor",
    "electric_furnace": "Electric Furnace",
    "ore_crusher": "Ore Crusher",
    "dc_distribution_box": "DC Distribution Box",
    "step_up_transformer": "Step Up Transformer",
    "step_down_transformer": "Step Down Transformer",
    "transmission_pylon": "Transmission Pylon",
    "ac_induction_motor": "AC Induction Motor",
    "circuit_breaker": "Circuit Breaker",
    "ac_distribution_panel": "AC Distribution Panel",
    "street_light": "Street Light",
    "rectifier": "Rectifier",
    "inverter": "Inverter",
    "rotary_converter": "Rotary Converter",
    "universal_motor": "Universal Motor",
    "charging_station": "Charging Station",
    "voltage_regulator": "Voltage Regulator",
    "surge_protector": "Surge Protector",
    "grid_controller": "Grid Controller",
    "hvdc_converter": "HVDC Converter",
    "sensor": "Sensor",
    "wireless_charging_pad": "Wireless Charging Pad",
    "nuclear_reactor": "Peaceful Nuclear Reactor",
    "raw_voltaite": "Raw Voltaite",
    "voltaite_dust": "Voltaite Dust",
    "voltaite_ingot": "Voltaite Ingot",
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
    "engineers_hammer": "Engineer's Hammer",
    "wire_cutters": "Wire Cutters",
    "multimeter": "Multimeter",
    "electrician_handbook": "Electrician's Handbook",
    "nuclear_control_rod": "Nuclear Control Rod",
}


def write_json(path: Path, data) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")


def px(img: Image.Image, x: int, y: int, color) -> None:
    if 0 <= x < 16 and 0 <= y < 16:
        img.putpixel((x, y), color)


def fill(img: Image.Image, color) -> None:
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), color)


def noise_stone(img: Image.Image, base, dark, light) -> None:
    for y in range(16):
        for x in range(16):
            n = (x * 3 + y * 5 + (x * y) % 7) % 5
            img.putpixel((x, y), dark if n == 0 else light if n == 4 else base)


def save(img: Image.Image, path: Path) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path)


def ore_texture(deepslate: bool) -> Image.Image:
    img = Image.new("RGBA", (16, 16))
    if deepslate:
        noise_stone(img, (54, 54, 58, 255), (36, 36, 40, 255), (74, 74, 80, 255))
        for y in range(16):
            if y % 4 == 0:
                for x in range(16):
                    px(img, x, y, (42, 42, 46, 255))
    else:
        noise_stone(img, (126, 126, 126, 255), (98, 98, 98, 255), (150, 150, 150, 255))
    crystals = [
        (3, 4), (4, 4), (4, 5), (5, 5), (5, 6),
        (9, 2), (10, 2), (10, 3), (11, 3),
        (7, 9), (8, 9), (8, 10), (9, 10), (9, 11),
        (2, 12), (3, 12), (3, 13),
        (12, 8), (13, 8), (13, 9), (12, 9),
        (6, 13), (7, 14),
    ]
    shine = {(4, 4), (10, 2), (8, 9), (3, 12), (13, 8)}
    mid = (46, 168, 158, 255)
    dark = (22, 104, 102, 255)
    bright = (150, 230, 214, 255)
    for x, y in crystals:
        px(img, x, y, bright if (x, y) in shine else mid if (x + y) % 2 == 0 else dark)
    return img


def raw_chunk() -> Image.Image:
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    body = [
        "................",
        "......####......",
        ".....##++##.....",
        "....##+**+#.....",
        "...##+****+#....",
        "...#+**++**#....",
        "..##+*++++*#....",
        "..#+**+##+*#....",
        "..##+*++++##....",
        "...#+****+#.....",
        "....##++##......",
        ".....##+#.......",
        "......##........",
        "................",
        "................",
        "................",
    ]
    colors = {
        "#": (28, 92, 88, 255),
        "+": (52, 156, 142, 255),
        "*": (120, 214, 196, 255),
    }
    for y, row in enumerate(body):
        for x, ch in enumerate(row):
            if ch in colors:
                px(img, x, y, colors[ch])
    return img


def dust() -> Image.Image:
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    grains = [
        (4, 11), (5, 11), (6, 12), (7, 11), (8, 12), (9, 11), (10, 12), (11, 11),
        (5, 10), (6, 10), (7, 9), (8, 10), (9, 9), (10, 10),
        (6, 8), (8, 8), (9, 7), (7, 7),
        (3, 12), (12, 12), (4, 13), (8, 13), (11, 13), (6, 13),
        (7, 6), (8, 5),
    ]
    palette = [(36, 120, 112, 255), (58, 164, 148, 255), (130, 214, 196, 255), (24, 84, 80, 255)]
    for i, (x, y) in enumerate(grains):
        px(img, x, y, palette[i % 4])
        if i % 3 == 0:
            px(img, x + 1, y, palette[(i + 1) % 4])
    return img


def ingot(metal, dark, light) -> Image.Image:
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(6, 11):
        for x in range(2, 14):
            px(img, x, y, metal)
    for x in range(3, 13):
        px(img, x, 5, light)
        px(img, x, 11, dark)
    for y in range(6, 11):
        px(img, 2, y, dark)
        px(img, 13, y, light)
    px(img, 4, 7, light)
    px(img, 5, 7, light)
    return img


def plate(metal, dark, light, rivet) -> Image.Image:
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(3, 13):
        for x in range(2, 14):
            px(img, x, y, metal)
    for x in range(2, 14):
        px(img, x, 3, light)
        px(img, x, 12, dark)
    for y in range(3, 13):
        px(img, 2, y, light)
        px(img, 13, y, dark)
    for x, y in ((4, 5), (11, 5), (4, 10), (11, 10)):
        px(img, x, y, rivet)
        px(img, x + 1, y, dark)
    return img


def coil(wire, dark, light) -> Image.Image:
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    rings = [
        (5, 3, 10, 6),
        (4, 6, 11, 9),
        (5, 9, 10, 12),
    ]
    for x0, y0, x1, y1 in rings:
        for x in range(x0, x1 + 1):
            px(img, x, y0, light)
            px(img, x, y1, dark)
        for y in range(y0, y1 + 1):
            px(img, x0, y, wire)
            px(img, x1, y, dark)
        for x in range(x0 + 1, x1):
            px(img, x, y0 + 1, wire)
    px(img, 11, 12, wire)
    px(img, 12, 13, dark)
    px(img, 13, 13, wire)
    return img


def hammer() -> Image.Image:
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(2, 6):
        for x in range(3, 13):
            px(img, x, y, (150, 154, 160, 255))
    for x in range(3, 13):
        px(img, x, 2, (196, 200, 206, 255))
        px(img, x, 5, (96, 100, 108, 255))
    for y in range(6, 15):
        px(img, 7, y, (122, 82, 42, 255))
        px(img, 8, y, (156, 108, 58, 255))
    return img


def cutters() -> Image.Image:
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    steel = (168, 172, 178, 255)
    dark = (88, 92, 98, 255)
    grip = (176, 64, 48, 255)
    for i in range(7):
        px(img, 4 + i, 2 + i, steel)
        px(img, 11 - i, 2 + i, steel)
        px(img, 5 + i, 2 + i, dark)
    px(img, 7, 8, dark)
    px(img, 8, 8, dark)
    for y in range(9, 15):
        px(img, 5, y, grip)
        px(img, 6, y, grip)
        px(img, 9, y, grip)
        px(img, 10, y, grip)
    return img


def raw_block() -> Image.Image:
    img = Image.new("RGBA", (16, 16))
    fill(img, (34, 110, 104, 255))
    for y in range(16):
        for x in range(16):
            n = (x * 7 + y * 3) % 6
            if n == 0:
                px(img, x, y, (22, 78, 76, 255))
            elif n == 3:
                px(img, x, y, (78, 176, 160, 255))
            elif n == 5:
                px(img, x, y, (140, 220, 204, 255))
    return img


def crusher() -> Image.Image:
    img = Image.new("RGBA", (16, 16))
    fill(img, (72, 76, 82, 255))
    for y in range(16):
        px(img, 0, y, (48, 50, 56, 255))
        px(img, 15, y, (48, 50, 56, 255))
        px(img, y, 0, (110, 114, 120, 255))
        px(img, y, 15, (40, 42, 46, 255))
    for y in range(4, 12):
        for x in range(4, 12):
            px(img, x, y, (36, 38, 42, 255))
    for x, y in ((5, 6), (8, 5), (10, 7), (6, 9), (9, 10)):
        px(img, x, y, (58, 164, 148, 255))
    for x in range(3, 13):
        px(img, x, 13, (196, 148, 48, 255))
    return img


def item_model(name: str) -> None:
    write_json(ASSETS / f"models/item/{name}.json", {
        "parent": "minecraft:item/generated",
        "textures": {"layer0": f"{MOD}:item/{name}"},
    })
    write_json(ASSETS / f"items/{name}.json", {
        "model": {"type": "minecraft:model", "model": f"{MOD}:item/{name}"},
    })


def block_assets(name: str) -> None:
    write_json(ASSETS / f"blockstates/{name}.json", {
        "variants": {"": {"model": f"{MOD}:block/{name}"}},
    })
    write_json(ASSETS / f"models/block/{name}.json", {
        "parent": "minecraft:block/cube_all",
        "textures": {"all": f"{MOD}:block/{name}"},
    })
    write_json(ASSETS / f"items/{name}.json", {
        "model": {"type": "minecraft:model", "model": f"{MOD}:block/{name}"},
    })


def self_drop(name: str) -> dict:
    return {
        "type": "minecraft:block",
        "pools": [{
            "condition": {"type": "minecraft:survives_explosion"},
            "entries": [{"type": "minecraft:item", "name": f"{MOD}:{name}"}],
            "rolls": 1,
        }],
        "random_sequence": f"{MOD}:blocks/{name}",
    }


def ore_drop(block: str) -> dict:
    return {
        "type": "minecraft:block",
        "pools": [{
            "entries": [{
                "type": "minecraft:alternatives",
                "children": [
                    {
                        "type": "minecraft:item",
                        "condition": "minecraft:tool/can_silk_touch",
                        "name": f"{MOD}:{block}",
                    },
                    {
                        "type": "minecraft:item",
                        "modifier": [
                            {
                                "type": "minecraft:apply_bonus",
                                "enchantment": "minecraft:fortune",
                                "formula": "minecraft:ore_drops",
                            },
                            {"type": "minecraft:explosion_decay"},
                        ],
                        "name": f"{MOD}:raw_voltaite",
                    },
                ],
            }],
            "rolls": 1,
        }],
        "random_sequence": f"{MOD}:blocks/{block}",
    }


def cooking(kind: str, ingredient: str, result: str, recipe_id: str) -> None:
    write_json(DATA / MOD / f"recipe/{recipe_id}.json", {
        "type": f"minecraft:{kind}",
        "cookingtime": 200,
        "experience": 0.7,
        "group": "voltaite_ingot",
        "ingredient": ingredient,
        "result": {"id": result},
    })


def shapeless(recipe_id: str, ingredients: list[str], result: str, count: int = 1) -> None:
    write_json(DATA / MOD / f"recipe/{recipe_id}.json", {
        "type": "minecraft:crafting_shapeless",
        "category": "misc",
        "ingredients": ingredients,
        "result": {"count": count, "id": result},
    })


def shaped(recipe_id: str, pattern: list[str], key: dict, result: str, count: int = 1) -> None:
    write_json(DATA / MOD / f"recipe/{recipe_id}.json", {
        "type": "minecraft:crafting_shaped",
        "category": "misc",
        "key": key,
        "pattern": pattern,
        "result": {"count": count, "id": result},
    })


def advancement(recipe_id: str, item: str) -> None:
    criterion = "has_" + item.split(":")[-1]
    write_json(DATA / MOD / f"advancement/recipes/{recipe_id}.json", {
        "parent": "minecraft:recipes/root",
        "criteria": {
            criterion: {
                "conditions": {"items": [{"items": item}]},
                "trigger": "minecraft:inventory_changed",
            },
            "has_the_recipe": {
                "conditions": {"recipes": f"{MOD}:{recipe_id}"},
                "trigger": "minecraft:recipe_unlocked",
            },
        },
        "requirements": [["has_the_recipe", criterion]],
        "rewards": {"recipes": [f"{MOD}:{recipe_id}"]},
    })


def main() -> None:
    save(ore_texture(False), ASSETS / "textures/block/voltaite_ore.png")
    save(ore_texture(True), ASSETS / "textures/block/deepslate_voltaite_ore.png")
    save(raw_block(), ASSETS / "textures/block/raw_voltaite_block.png")
    save(crusher(), ASSETS / "textures/block/ore_crusher.png")
    save(raw_chunk(), ASSETS / "textures/item/raw_voltaite.png")
    save(dust(), ASSETS / "textures/item/voltaite_dust.png")
    save(ingot((62, 168, 154, 255), (28, 96, 92, 255), (150, 226, 210, 255)), ASSETS / "textures/item/voltaite_ingot.png")
    save(plate((58, 156, 146, 255), (28, 92, 88, 255), (140, 214, 198, 255), (210, 236, 228, 255)), ASSETS / "textures/item/voltaite_plate.png")
    save(plate((184, 104, 62, 255), (112, 58, 32, 255), (226, 156, 96, 255), (244, 206, 150, 255)), ASSETS / "textures/item/copper_plate.png")
    save(plate((168, 168, 172, 255), (96, 96, 102, 255), (214, 214, 218, 255), (236, 236, 240, 255)), ASSETS / "textures/item/iron_plate.png")
    save(coil((196, 112, 64, 255), (120, 62, 32, 255), (232, 164, 104, 255)), ASSETS / "textures/item/copper_wire.png")
    save(coil((62, 168, 154, 255), (28, 96, 92, 255), (150, 226, 210, 255)), ASSETS / "textures/item/voltaite_wire.png")
    save(coil((92, 78, 58, 255), (48, 40, 30, 255), (196, 112, 64, 255)), ASSETS / "textures/item/insulated_copper_wire.png")
    save(coil((42, 42, 46, 255), (22, 22, 24, 255), (196, 112, 64, 255)), ASSETS / "textures/item/rubber_insulated_wire.png")
    save(hammer(), ASSETS / "textures/item/engineers_hammer.png")
    save(cutters(), ASSETS / "textures/item/wire_cutters.png")

    for name in ("raw_voltaite_block", "ore_crusher"):
        block_assets(name)
    for name in ("voltaite_dust", "engineers_hammer", "wire_cutters"):
        item_model(name)

    loot_dir = DATA / MOD / "loot_table/blocks"
    for block in BLOCK_IDS:
        if block in ("voltaite_ore", "deepslate_voltaite_ore"):
            write_json(loot_dir / f"{block}.json", ore_drop(block))
        else:
            write_json(loot_dir / f"{block}.json", self_drop(block))

    pickaxe = json.loads((DATA / "minecraft/tags/block/mineable/pickaxe.json").read_text())
    for block in ("raw_voltaite_block", "ore_crusher"):
        value = f"{MOD}:{block}"
        if value not in pickaxe["values"]:
            pickaxe["values"].append(value)
    write_json(DATA / "minecraft/tags/block/mineable/pickaxe.json", pickaxe)
    write_json(DATA / "minecraft/tags/block/needs_iron_tool.json", {
        "replace": False,
        "values": [f"{MOD}:voltaite_ore", f"{MOD}:deepslate_voltaite_ore"],
    })

    # Remove the old no-tool plate recipes. Hammer and bench replace them.
    for stale in ("copper_plate_table.json", "iron_plate_table.json"):
        path = DATA / MOD / "recipe" / stale
        if path.exists():
            path.unlink()

    cooking_inputs = {
        "raw_voltaite": f"{MOD}:raw_voltaite",
        "voltaite_ore": f"{MOD}:voltaite_ore",
        "deepslate_voltaite_ore": f"{MOD}:deepslate_voltaite_ore",
        "voltaite_dust": f"{MOD}:voltaite_dust",
    }
    unlocks = []
    for source, ingredient in cooking_inputs.items():
        smelt_id = f"voltaite_ingot_from_smelting_{source}"
        blast_id = f"voltaite_ingot_from_blasting_{source}"
        cooking("smelting", ingredient, f"{MOD}:voltaite_ingot", smelt_id)
        cooking("blasting", ingredient, f"{MOD}:voltaite_ingot", blast_id)
        unlocks.append((smelt_id, ingredient))
        unlocks.append((blast_id, ingredient))

    # Keep the original smelting file names as aliases so older notes still match a loaded recipe.
    cooking("smelting", f"{MOD}:raw_voltaite", f"{MOD}:voltaite_ingot", "voltaite_ingot_from_smelting")
    cooking("smelting", f"{MOD}:voltaite_ore", f"{MOD}:voltaite_ingot", "voltaite_ingot_from_ore")
    unlocks.append(("voltaite_ingot_from_smelting", f"{MOD}:raw_voltaite"))
    unlocks.append(("voltaite_ingot_from_ore", f"{MOD}:voltaite_ore"))

    shapeless("electrician_handbook", ["minecraft:book", "minecraft:copper_ingot", "minecraft:paper"], f"{MOD}:electrician_handbook")
    unlocks.append(("electrician_handbook", "minecraft:copper_ingot"))

    shaped("engineers_hammer", ["I", "S", "S"], {"I": "minecraft:iron_ingot", "S": "minecraft:stick"}, f"{MOD}:engineers_hammer")
    unlocks.append(("engineers_hammer", "minecraft:iron_ingot"))
    shaped("wire_cutters", ["I I", " S "], {"I": "minecraft:iron_ingot", "S": "minecraft:stick"}, f"{MOD}:wire_cutters")
    unlocks.append(("wire_cutters", "minecraft:iron_ingot"))

    shapeless("copper_plate_hammer", [f"{MOD}:engineers_hammer", "minecraft:copper_ingot"], f"{MOD}:copper_plate")
    shapeless("iron_plate_hammer", [f"{MOD}:engineers_hammer", "minecraft:iron_ingot"], f"{MOD}:iron_plate")
    shapeless("voltaite_plate_hammer", [f"{MOD}:engineers_hammer", f"{MOD}:voltaite_ingot"], f"{MOD}:voltaite_plate")
    unlocks.append(("copper_plate_hammer", "minecraft:copper_ingot"))
    unlocks.append(("iron_plate_hammer", "minecraft:iron_ingot"))
    unlocks.append(("voltaite_plate_hammer", f"{MOD}:voltaite_ingot"))

    shapeless("copper_wire_cutters", [f"{MOD}:wire_cutters", f"{MOD}:copper_plate"], f"{MOD}:copper_wire", 2)
    shapeless("voltaite_wire_cutters", [f"{MOD}:wire_cutters", f"{MOD}:voltaite_plate"], f"{MOD}:voltaite_wire", 2)
    unlocks.append(("copper_wire_cutters", f"{MOD}:copper_plate"))
    unlocks.append(("voltaite_wire_cutters", f"{MOD}:voltaite_plate"))

    shaped("raw_voltaite_block", ["###", "###", "###"], {"#": f"{MOD}:raw_voltaite"}, f"{MOD}:raw_voltaite_block")
    shapeless("raw_voltaite_from_block", [f"{MOD}:raw_voltaite_block"], f"{MOD}:raw_voltaite", 9)
    unlocks.append(("raw_voltaite_block", f"{MOD}:raw_voltaite"))
    unlocks.append(("raw_voltaite_from_block", f"{MOD}:raw_voltaite_block"))
    unlocks.append(("voltaite_block", f"{MOD}:voltaite_ingot"))
    unlocks.append(("voltaite_ingot_from_block", f"{MOD}:voltaite_block"))
    unlocks.append(("voltaic_bench", f"{MOD}:copper_plate"))
    unlocks.append(("rubber_from_slime", "minecraft:slime_ball"))

    for recipe_id, item in unlocks:
        advancement(recipe_id, item)

    lang = {
        "itemGroup.electricity_through_the_ages": "Electricity Through the Ages",
        "message.electricity_through_the_ages.level_required": "Requires Electricity level %s",
        "message.electricity_through_the_ages.crafted": "Crafted %s",
        "message.electricity_through_the_ages.missing": "Missing materials for %s",
        "message.electricity_through_the_ages.selected": "Selected recipe: %s",
        "message.electricity_through_the_ages.nuclear_hidden": "Nuclear recipes need uranium or a nuclear mod.",
    }
    for block in BLOCK_IDS:
        lang[f"block.{MOD}.{block}"] = NAMES[block]
        lang[f"item.{MOD}.{block}"] = NAMES[block]
    for item in ITEM_IDS:
        lang[f"item.{MOD}.{item}"] = NAMES[item]
    write_json(ASSETS / "lang/en_us.json", lang)
    print(f"generated {len(BLOCK_IDS)} blocks, {len(ITEM_IDS)} items, {len(unlocks)} advancements")


if __name__ == "__main__":
    main()
