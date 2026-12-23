#!/usr/bin/env python3
"""Generate 0.3.0 industrial textures, models, blockstates, and multiblock data."""

from __future__ import annotations

import json
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "common/src/main/resources/assets/electricity_through_the_ages"
DATA = ROOT / "common/src/main/resources/data"
MOD = "electricity_through_the_ages"

EXISTING_BLOCKS = [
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

NEW_BLOCKS = [
    "steel_machine_casing", "copper_coil_block", "boiler_firebox", "exhaust_stack",
    "radiator_vent", "exhaust_pipe", "engine_block", "steel_tower_post",
]

GENERATORS = {
    "hand_crank_generator", "steam_dynamo", "compound_steam_dynamo", "steam_turbine",
    "water_wheel_dynamo", "water_turbine", "windmill_dynamo", "wind_alternator", "modern_wind_turbine",
    "selenium_solar_cell", "silicon_solar_panel", "modern_solar_panel", "high_efficiency_solar_array",
    "early_gas_generator", "gas_engine_generator", "modern_gas_generator",
    "early_combustion_generator", "diesel_generator", "modern_combustion_generator",
    "gas_turbine", "combined_cycle_turbine", "alternator", "nuclear_reactor",
}

LIT_PARTS = {"boiler_firebox", "exhaust_stack", "radiator_vent", "exhaust_pipe", "copper_coil_block"}
ORE_BLOCKS = {"voltaite_ore", "deepslate_voltaite_ore", "voltaite_block", "raw_voltaite_block"}

ITEM_IDS = [
    "raw_voltaite", "voltaite_dust", "voltaite_ingot", "voltaite_plate", "copper_plate", "iron_plate",
    "copper_wire", "voltaite_wire", "insulated_copper_wire", "rubber_insulated_wire",
    "rubber", "lead_ingot", "copper_coil", "magnet", "electromagnet",
    "diode", "transistor", "circuit_board", "engineers_hammer", "wire_cutters",
    "multimeter", "electrician_handbook", "nuclear_control_rod",
]

NAMES = {
    "steel_machine_casing": "Steel Machine Casing",
    "copper_coil_block": "Copper Coil Block",
    "boiler_firebox": "Boiler Firebox",
    "exhaust_stack": "Exhaust Stack",
    "radiator_vent": "Radiator Vent",
    "exhaust_pipe": "Exhaust Pipe",
    "engine_block": "Engine Block",
    "steel_tower_post": "Steel Tower Post",
}

PALETTE = {
    "steel": [(28, 32, 38), (46, 52, 60), (68, 76, 86), (98, 108, 118), (150, 160, 170)],
    "copper": [(92, 42, 22), (140, 68, 32), (184, 98, 46), (214, 138, 72), (236, 186, 120)],
    "brass": [(110, 82, 28), (158, 118, 42), (196, 154, 62), (222, 186, 96)],
    "cyan": [(12, 48, 58), (18, 92, 108), (36, 168, 184), (120, 230, 236)],
    "amber": [(92, 42, 8), (168, 78, 12), (220, 132, 28), (255, 196, 72)],
}


def write_json(path: Path, data) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")


def px(img: Image.Image, x: int, y: int, color) -> None:
    if 0 <= x < img.width and 0 <= y < img.height:
        img.putpixel((x, y), color + ((255,) if len(color) == 3 else ()))


def fill(img, x0, y0, x1, y1, color) -> None:
    for y in range(y0, y1):
        for x in range(x0, x1):
            px(img, x, y, color)


def rivet(img, x, y, metal) -> None:
    px(img, x, y, metal[-1])
    px(img, x + 1, y, metal[1])
    px(img, x, y + 1, metal[2])


def casing(face: str, accent, glow=False, frame=0) -> Image.Image:
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    steel = PALETTE["steel"]
    base = steel[1] if face != "top" else steel[2]
    fill(img, 0, 0, 16, 16, base)
    for y in range(16):
        shade = steel[2] if (y + frame) % 4 == 0 else base
        for x in range(16):
            if face == "side" and x in (0, 15):
                px(img, x, y, steel[0])
            elif face == "front" and (x + y + frame) % 5 == 0:
                px(img, x, y, steel[2])
            else:
                px(img, x, y, shade if y % 3 else steel[1])
    fill(img, 1, 1, 15, 2, steel[3])
    fill(img, 1, 14, 15, 15, steel[0])
    for x, y in ((1, 1), (13, 1), (1, 13), (13, 13)):
        rivet(img, x, y, steel)
    if face == "front":
        fill(img, 3, 4, 13, 12, steel[0])
        fill(img, 4, 5, 12, 11, accent[1] if not glow else accent[min(2 + frame % 2, len(accent) - 1)])
        fill(img, 5, 6, 11, 8, accent[-1] if glow else accent[2])
        if glow:
            fill(img, 6, 8, 10, 10, (255, 236, 170))
    elif face == "side":
        for y in range(4, 13, 2):
            fill(img, 3, y, 13, y + 1, steel[0])
            fill(img, 4, y, 12, y + 1, steel[3] if not glow else accent[2])
    else:
        fill(img, 4, 4, 12, 12, steel[0])
        fill(img, 5, 5, 11, 11, accent[2] if glow else steel[3])
        px(img, 7, 7, accent[-1] if glow else steel[4])
    return img


def coil_face(glow=False, frame=0) -> Image.Image:
    img = casing("front", PALETTE["copper"], glow, frame)
    copper = PALETTE["copper"]
    for i, y in enumerate(range(3, 14, 2)):
        color = copper[min(3, 1 + ((i + frame) % 3))]
        fill(img, 2, y, 14, y + 1, color)
    return img


def animated_strip(maker) -> Image.Image:
    strip = Image.new("RGBA", (16, 64), (0, 0, 0, 0))
    for frame in range(4):
        strip.paste(maker(frame), (0, frame * 16))
    return strip


def item_icon(kind: str) -> Image.Image:
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    steel = PALETTE["steel"]
    copper = PALETTE["copper"]
    if kind == "ingot":
        fill(img, 2, 6, 14, 11, PALETTE["cyan"][2])
        fill(img, 3, 5, 13, 6, PALETTE["cyan"][3])
        fill(img, 3, 11, 13, 12, PALETTE["cyan"][1])
    elif kind == "plate":
        fill(img, 2, 3, 14, 13, steel[2])
        fill(img, 3, 4, 13, 12, steel[3])
        for x, y in ((3, 4), (11, 4), (3, 10), (11, 10)):
            rivet(img, x, y, steel)
    elif kind == "wire":
        for y in (4, 7, 10):
            fill(img, 3, y, 13, y + 2, copper[2])
            px(img, 2, y + 1, copper[3])
    elif kind == "dust":
        for x, y in ((4, 10), (6, 8), (8, 11), (10, 7), (7, 6), (9, 9), (5, 7)):
            fill(img, x, y, x + 2, y + 2, PALETTE["cyan"][2])
    elif kind == "raw":
        fill(img, 4, 5, 12, 12, PALETTE["cyan"][1])
        fill(img, 5, 4, 10, 7, PALETTE["cyan"][2])
        px(img, 8, 6, PALETTE["cyan"][3])
        px(img, 6, 9, PALETTE["cyan"][3])
    else:
        fill(img, 3, 3, 13, 13, steel[2])
        fill(img, 5, 5, 11, 11, copper[2])
    return img


def cube_model(name: str, front: str, side: str, top: str) -> dict:
    return {
        "parent": "minecraft:block/cube",
        "textures": {
            "particle": f"{MOD}:block/{side}",
            "north": f"{MOD}:block/{front}",
            "south": f"{MOD}:block/{side}",
            "east": f"{MOD}:block/{side}",
            "west": f"{MOD}:block/{side}",
            "up": f"{MOD}:block/{top}",
            "down": f"{MOD}:block/{side}",
        },
    }


def element(frm, to, texture, faces=None) -> dict:
    face_names = faces or ["north", "south", "east", "west", "up", "down"]
    return {
        "from": frm,
        "to": to,
        "faces": {face: {"texture": texture, "uv": [0, 0, 16, 16]} for face in face_names},
    }


def custom_model(elements, particle) -> dict:
    return {"ambientocclusion": False, "textures": {"particle": particle}, "elements": elements}


def model_for(block_id: str, lit: bool) -> dict:
    tex = lambda suffix: f"{MOD}:block/{block_id}{suffix}"
    side = tex("_side")
    top = tex("_top")
    front = tex("_front_on" if lit else "_front")
    if block_id in {"copper_wire_block", "insulated_copper_wire_block", "rubber_insulated_wire_block", "voltaite_wire_block", "high_voltage_cable"}:
        return custom_model([
            element([5, 5, 0], [11, 11, 16], "#side"),
            element([0, 6, 6], [16, 10, 10], "#side"),
            element([6, 0, 6], [10, 16, 10], "#side"),
        ], side) | {"textures": {"particle": side, "side": side}}
    if block_id in {"selenium_solar_cell", "silicon_solar_panel", "modern_solar_panel", "high_efficiency_solar_array"}:
        return custom_model([
            element([6, 0, 6], [10, 6, 10], "#side"),
            element([1, 6, 2], [15, 8, 14], "#top"),
            element([2, 8, 3], [14, 9, 13], "#front"),
        ], side) | {"textures": {"particle": side, "side": side, "top": top, "front": front}}
    if block_id.endswith("bench") or block_id.endswith("station") or block_id.endswith("workbench"):
        return custom_model([
            element([1, 0, 1], [4, 10, 4], "#side"),
            element([12, 0, 1], [15, 10, 4], "#side"),
            element([1, 0, 12], [4, 10, 15], "#side"),
            element([12, 0, 12], [15, 10, 15], "#side"),
            element([0, 10, 0], [16, 13, 16], "#top"),
            element([3, 13, 3], [8, 15, 8], "#front"),
            element([9, 13, 8], [13, 16, 13], "#front"),
        ], side) | {"textures": {"particle": side, "side": side, "top": top, "front": front}}
    if block_id in GENERATORS or block_id in {"ore_crusher", "electric_furnace", "dc_motor", "ac_induction_motor"}:
        elements = [
            element([1, 0, 1], [15, 11, 15], "#side"),
            element([2, 11, 2], [14, 13, 14], "#top"),
            element([3, 2, 0], [13, 9, 1], "#front"),
        ]
        if any(token in block_id for token in ("steam", "gas", "combustion", "diesel", "turbine", "furnace")):
            elements.append(element([11, 13, 11], [14, 16, 14], "#top"))
        if "dynamo" in block_id or "alternator" in block_id or "motor" in block_id:
            elements.append(element([4, 4, 15], [12, 10, 16], "#front"))
        if block_id == "modern_wind_turbine":
            # Idle hubs keep a static rotor. The lit hub drops those blades so the client renderer can spin them.
            elements = [
                element([5, 4, 5], [11, 12, 11], "#side"),
                element([4, 10, 2], [12, 14, 8], "#front"),
            ]
            if not lit:
                elements.extend([
                    element([7, -12, 7], [9, 4, 9], "#top"),
                    element([7, 12, 7], [9, 28, 9], "#top"),
                    element([-12, 7, 7], [4, 9, 9], "#top"),
                    element([12, 7, 7], [28, 9, 9], "#top"),
                ])
        return custom_model(elements, side) | {"textures": {"particle": side, "side": side, "top": top, "front": front}}
    if block_id == "steel_tower_post":
        return custom_model([
            element([5, 0, 5], [11, 16, 11], "#side"),
            element([3, 0, 6], [13, 2, 10], "#top"),
            element([3, 14, 6], [13, 16, 10], "#top"),
        ], side) | {"textures": {"particle": side, "side": side, "top": top}}
    if block_id == "exhaust_stack" or block_id == "exhaust_pipe":
        return custom_model([
            element([4, 0, 4], [12, 16, 12], "#side"),
            element([3, 14, 3], [13, 16, 13], "#top"),
            element([5, 15, 5], [11, 16, 11], "#front"),
        ], side) | {"textures": {"particle": side, "side": side, "top": top, "front": front}}
    if block_id == "copper_coil_block":
        return custom_model([
            element([2, 1, 2], [14, 15, 14], "#front"),
            element([1, 0, 1], [15, 2, 15], "#side"),
            element([1, 14, 1], [15, 16, 15], "#side"),
        ], front) | {"textures": {"particle": front, "side": side, "front": front}}
    return cube_model(block_id, front.split(":")[-1].split("/")[-1], f"{block_id}_side", f"{block_id}_top")


def accent_for(block_id: str):
    if any(token in block_id for token in ("copper", "coil", "wire", "dynamo")):
        return PALETTE["copper"]
    if any(token in block_id for token in ("solar", "battery", "volta")):
        return PALETTE["cyan"]
    if any(token in block_id for token in ("steam", "fire", "combustion", "diesel", "gas", "furnace")):
        return PALETTE["amber"]
    return PALETTE["brass"]


def save_block_textures(block_id: str) -> None:
    folder = ASSETS / "textures/block"
    folder.mkdir(parents=True, exist_ok=True)
    accent = accent_for(block_id)
    if block_id in ORE_BLOCKS:
        # Keep the readable ore and storage art from 0.2.2; only refresh machine casings.
        return
    casing("front", accent).save(folder / f"{block_id}_front.png")
    casing("side", accent).save(folder / f"{block_id}_side.png")
    casing("top", accent).save(folder / f"{block_id}_top.png")
    casing("front", accent).save(folder / f"{block_id}.png")
    if block_id in GENERATORS or block_id in LIT_PARTS:
        animated_strip(lambda frame: casing("front", accent, True, frame)).save(folder / f"{block_id}_front_on.png")
        (folder / f"{block_id}_front_on.png.mcmeta").write_text(
            json.dumps({"animation": {"frametime": 3, "interpolate": True}}, indent=2) + "\n",
            encoding="utf-8",
        )
    if block_id == "copper_coil_block":
        coil_face(False).save(folder / f"{block_id}_front.png")
        animated_strip(lambda frame: coil_face(True, frame)).save(folder / f"{block_id}_front_on.png")
        (folder / f"{block_id}_front_on.png.mcmeta").write_text(
            json.dumps({"animation": {"frametime": 2}}, indent=2) + "\n", encoding="utf-8"
        )


def save_models(block_id: str) -> None:
    if block_id in ORE_BLOCKS:
        write_json(ASSETS / "models/block" / f"{block_id}.json", {
            "parent": "minecraft:block/cube_all",
            "textures": {"all": f"{MOD}:block/{block_id}"},
        })
        write_json(ASSETS / "blockstates" / f"{block_id}.json", {
            "variants": {"": {"model": f"{MOD}:block/{block_id}"}}
        })
        write_json(ASSETS / "items" / f"{block_id}.json", {
            "model": {"type": "minecraft:model", "model": f"{MOD}:block/{block_id}"}
        })
        return
    lit = block_id in GENERATORS or block_id in LIT_PARTS
    write_json(ASSETS / "models/block" / f"{block_id}.json", model_for(block_id, False))
    if lit:
        write_json(ASSETS / "models/block" / f"{block_id}_on.json", model_for(block_id, True))
        write_json(ASSETS / "blockstates" / f"{block_id}.json", {
            "variants": {
                "lit=false": {"model": f"{MOD}:block/{block_id}"},
                "lit=true": {"model": f"{MOD}:block/{block_id}_on"},
            }
        })
    else:
        write_json(ASSETS / "blockstates" / f"{block_id}.json", {
            "variants": {"": {"model": f"{MOD}:block/{block_id}"}}
        })
    write_json(ASSETS / "items" / f"{block_id}.json", {
        "model": {"type": "minecraft:model", "model": f"{MOD}:block/{block_id}"}
    })


def loot(block_id: str) -> None:
    write_json(DATA / MOD / "loot_table/blocks" / f"{block_id}.json", {
        "type": "minecraft:block",
        "pools": [{
            "condition": {"type": "minecraft:survives_explosion"},
            "entries": [{"type": "minecraft:item", "name": f"{MOD}:{block_id}"}],
            "rolls": 1,
        }],
        "random_sequence": f"{MOD}:blocks/{block_id}",
    })


def recipe(name: str, pattern, key, result) -> None:
    write_json(DATA / MOD / "recipe" / f"{name}.json", {
        "type": "minecraft:crafting_shaped",
        "category": "misc",
        "key": key,
        "pattern": pattern,
        "result": {"count": 1, "id": f"{MOD}:{result}"},
    })
    write_json(DATA / MOD / "advancement/recipes" / f"{name}.json", {
        "parent": "minecraft:recipes/root",
        "criteria": {
            "has_iron_plate": {
                "conditions": {"items": [{"items": f"{MOD}:iron_plate"}]},
                "trigger": "minecraft:inventory_changed",
            },
            "has_the_recipe": {
                "conditions": {"recipes": f"{MOD}:{name}"},
                "trigger": "minecraft:recipe_unlocked",
            },
        },
        "requirements": [["has_the_recipe", "has_iron_plate"]],
        "rewards": {"recipes": [f"{MOD}:{name}"]},
    })


def update_lang() -> None:
    path = ASSETS / "lang/en_us.json"
    lang = json.loads(path.read_text(encoding="utf-8"))
    for block_id, name in NAMES.items():
        lang[f"block.{MOD}.{block_id}"] = name
        lang[f"item.{MOD}.{block_id}"] = name
    path.write_text(json.dumps(lang, indent=2) + "\n", encoding="utf-8")


def update_pickaxe() -> None:
    path = DATA / "minecraft/tags/block/mineable/pickaxe.json"
    tag = json.loads(path.read_text(encoding="utf-8"))
    for block_id in NEW_BLOCKS:
        value = f"{MOD}:{block_id}"
        if value not in tag["values"]:
            tag["values"].append(value)
    path.write_text(json.dumps(tag, indent=2) + "\n", encoding="utf-8")


def refresh_items() -> None:
    folder = ASSETS / "textures/item"
    mapping = {
        "voltaite_ingot": "ingot",
        "copper_plate": "plate",
        "iron_plate": "plate",
        "voltaite_plate": "plate",
        "copper_wire": "wire",
        "voltaite_wire": "wire",
        "insulated_copper_wire": "wire",
        "rubber_insulated_wire": "wire",
        "voltaite_dust": "dust",
        "raw_voltaite": "raw",
    }
    for item_id in ITEM_IDS:
        kind = mapping.get(item_id, "part")
        item_icon(kind).save(folder / f"{item_id}.png")


def main() -> None:
    for block_id in EXISTING_BLOCKS + NEW_BLOCKS:
        save_block_textures(block_id)
        save_models(block_id)
    for block_id in NEW_BLOCKS:
        loot(block_id)
    refresh_items()
    update_lang()
    update_pickaxe()
    iron = f"{MOD}:iron_plate"
    copper = f"{MOD}:copper_plate"
    coil = f"{MOD}:copper_coil"
    recipe("steel_machine_casing", ["III", "ICI", "III"], {"I": iron, "C": copper}, "steel_machine_casing")
    recipe("copper_coil_block", ["CCC", "CIC", "CCC"], {"C": coil, "I": iron}, "copper_coil_block")
    recipe("boiler_firebox", ["III", "IFI", "III"], {"I": iron, "F": "minecraft:furnace"}, "boiler_firebox")
    recipe("exhaust_stack", ["I I", "I I", "III"], {"I": iron}, "exhaust_stack")
    recipe("radiator_vent", ["III", "C C", "III"], {"I": iron, "C": copper}, "radiator_vent")
    recipe("exhaust_pipe", [" I ", " I ", " I "], {"I": iron}, "exhaust_pipe")
    recipe("engine_block", ["III", "ICI", "III"], {"I": iron, "C": coil}, "engine_block")
    recipe("steel_tower_post", [" I ", " I ", " I "], {"I": iron}, "steel_tower_post")
    blade = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    fill(blade, 7, 1, 9, 15, PALETTE["steel"][3])
    fill(blade, 6, 2, 10, 6, PALETTE["steel"][4])
    blade.save(ASSETS / "textures/block/turbine_blade.png")
    print("generated 0.3.0 assets")


if __name__ == "__main__":
    main()
