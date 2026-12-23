#!/usr/bin/env python3
"""Redraw 0.4.0 textures and write the oriented cable models."""

from __future__ import annotations

import json
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "common/src/main/resources/assets/electricity_through_the_ages"
DATA = ROOT / "common/src/main/resources/data"
MOD = "electricity_through_the_ages"

BLOCKS = [
    "voltaite_ore", "deepslate_voltaite_ore", "voltaite_block", "raw_voltaite_block",
    "voltaic_bench", "dynamo_workbench", "alternator_workbench", "converter_workbench", "modern_electrical_station",
    "copper_wire_block", "insulated_copper_wire_block", "rubber_insulated_wire_block", "voltaite_wire_block", "high_voltage_cable",
    "dc_cable", "ac_single_phase_cable", "ac_three_phase_cable",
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
    "steel_machine_casing", "copper_coil_block", "boiler_firebox", "exhaust_stack",
    "radiator_vent", "exhaust_pipe", "engine_block", "steel_tower_post",
]

ITEMS = [
    "raw_voltaite", "voltaite_dust", "voltaite_ingot", "voltaite_plate", "copper_plate", "iron_plate",
    "copper_wire", "voltaite_wire", "insulated_copper_wire", "rubber_insulated_wire",
    "rubber", "lead_ingot", "copper_coil", "magnet", "electromagnet",
    "diode", "transistor", "circuit_board", "engineers_hammer", "wire_cutters",
    "multimeter", "electrician_handbook", "nuclear_control_rod",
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
CABLES = {
    "dc_cable": "dc",
    "copper_wire_block": "dc",
    "insulated_copper_wire_block": "dc",
    "rubber_insulated_wire_block": "dc",
    "voltaite_wire_block": "dc",
    "ac_single_phase_cable": "single",
    "ac_three_phase_cable": "three",
    "high_voltage_cable": "three",
}

INK = (28, 24, 22, 255)
STEEL = [(42, 46, 52, 255), (74, 80, 88, 255), (118, 126, 134, 255), (168, 176, 184, 255), (214, 220, 224, 255)]
COPPER = [(92, 42, 22, 255), (148, 72, 34, 255), (196, 108, 52, 255), (226, 154, 86, 255), (244, 198, 132, 255)]
BRASS = [(96, 68, 22, 255), (156, 112, 36, 255), (206, 160, 62, 255), (236, 204, 112, 255)]
WOOD = [(78, 50, 28, 255), (118, 76, 40, 255), (158, 108, 58, 255), (196, 146, 86, 255)]
CYAN = [(16, 72, 84, 255), (28, 132, 148, 255), (64, 196, 206, 255), (168, 236, 238, 255)]
GREEN = [(28, 78, 42, 255), (46, 128, 62, 255), (86, 176, 84, 255), (156, 214, 112, 255)]
RED = [(112, 24, 24, 255), (176, 40, 36, 255), (214, 72, 56, 255), (236, 132, 96, 255)]
AMBER = [(120, 62, 12, 255), (196, 112, 24, 255), (236, 168, 48, 255), (255, 214, 96, 255)]
BLUE = [(24, 48, 112, 255), (40, 84, 168, 255), (72, 132, 214, 255), (148, 188, 236, 255)]
LEAD = [(72, 76, 84, 255), (112, 118, 128, 255), (156, 162, 172, 255), (198, 204, 212, 255)]


def write_json(path: Path, data) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")


def new(color=(0, 0, 0, 0)) -> Image.Image:
    return Image.new("RGBA", (16, 16), color)


def px(img, x, y, color) -> None:
    if 0 <= x < 16 and 0 <= y < 16:
        img.putpixel((x, y), color if len(color) == 4 else color + (255,))


def fill(img, x0, y0, x1, y1, color) -> None:
    for y in range(y0, y1):
        for x in range(x0, x1):
            px(img, x, y, color)


def rect(img, x0, y0, x1, y1, fill_color, edge=INK) -> None:
    fill(img, x0, y0, x1, y1, fill_color)
    for x in range(x0, x1):
        px(img, x, y0, edge)
        px(img, x, y1 - 1, edge)
    for y in range(y0, y1):
        px(img, x0, y, edge)
        px(img, x1 - 1, y, edge)


def outline_sprite(img) -> None:
    marks = []
    for y in range(16):
        for x in range(16):
            if img.getpixel((x, y))[3] == 0:
                continue
            for dx, dy in ((-1, 0), (1, 0), (0, -1), (0, 1)):
                nx, ny = x + dx, y + dy
                if not (0 <= nx < 16 and 0 <= ny < 16) or img.getpixel((nx, ny))[3] == 0:
                    marks.append((x, y))
                    break
    for x, y in marks:
        px(img, x, y, INK)


def metal_face(base, edge=STEEL[0]) -> Image.Image:
    img = new(base)
    for y in range(16):
        for x in range(16):
            if x in (0, 15) or y in (0, 15):
                px(img, x, y, edge)
            elif y == 1:
                px(img, x, y, STEEL[3])
            elif (x * 3 + y * 5) % 11 == 0:
                px(img, x, y, STEEL[2])
    for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)):
        px(img, x, y, STEEL[4])
    return img


def wood_face() -> Image.Image:
    img = new()
    fill(img, 0, 0, 16, 16, WOOD[1])
    for y in range(16):
        shade = WOOD[2] if y % 3 else WOOD[0]
        for x in range(16):
            px(img, x, y, shade if x % 4 else WOOD[1])
    fill(img, 0, 0, 16, 1, WOOD[0])
    fill(img, 0, 15, 16, 16, WOOD[0])
    return img


def lamp(img, x, y, on) -> None:
    px(img, x, y, AMBER[3] if on else STEEL[1])
    px(img, x + 1, y, AMBER[2] if on else STEEL[2])


def battery_face(block_id: str, on: bool) -> Image.Image:
    cases = {
        "voltaic_pile": ((92, 64, 36, 255), COPPER[2], 4),
        "galvanic_cell": ((48, 72, 88, 255), CYAN[2], 1),
        "daniell_cell": ((56, 84, 72, 255), GREEN[2], 1),
        "lead_acid_battery": ((36, 40, 48, 255), AMBER[2], 3),
        "nickel_iron_battery": ((52, 56, 48, 255), STEEL[3], 3),
        "nickel_cadmium_battery": ((44, 52, 64, 255), BLUE[2], 4),
        "nickel_metal_hydride_battery": ((40, 56, 52, 255), GREEN[2], 4),
        "lithium_ion_battery": ((32, 40, 56, 255), CYAN[2], 5),
        "lithium_iron_phosphate_bank": ((28, 48, 44, 255), GREEN[3], 6),
    }
    case, accent, cells = cases.get(block_id, ((36, 40, 48, 255), CYAN[2], 3))
    img = metal_face(STEEL[1])
    rect(img, 2, 3, 14, 14, case, STEEL[0])
    fill(img, 4, 1, 7, 4, RED[2])
    fill(img, 9, 1, 12, 4, STEEL[3])
    px(img, 5, 2, RED[3])
    width = max(1, 10 // cells)
    for i in range(cells):
        x = 3 + i * width
        fill(img, x, 6, min(13, x + width - 1), 12, accent if i % 2 == 0 else COPPER[2])
    if on:
        fill(img, 4, 12, 12, 13, AMBER[3])
    return img


def dynamo_face(block_id: str, on: bool) -> Image.Image:
    img = metal_face(STEEL[1])
    housing = COPPER[2] if "steam" in block_id or "crank" in block_id or "compound" in block_id else STEEL[2]
    if "wind" in block_id:
        housing = (86, 108, 92, 255)
    if "water" in block_id:
        housing = BLUE[1]
    if "gas" in block_id or "combustion" in block_id or "diesel" in block_id:
        housing = (72, 68, 60, 255)
    if block_id == "alternator" or "alternator" in block_id:
        housing = COPPER[1]
    rect(img, 2, 4, 10, 13, housing, INK)
    fill(img, 4, 6, 8, 11, COPPER[3] if on else COPPER[2])
    px(img, 5, 7, COPPER[4])
    rect(img, 10, 5, 15, 12, STEEL[2], STEEL[0])
    fill(img, 11, 7, 14, 10, STEEL[4] if on else STEEL[3])
    if "steam" in block_id or block_id == "compound_steam_dynamo":
        fill(img, 3, 1, 6, 4, STEEL[2])
        px(img, 4, 1, STEEL[4])
    if "wind" in block_id:
        fill(img, 6, 1, 8, 4, WOOD[2])
        fill(img, 3, 2, 11, 3, WOOD[3])
    if "water" in block_id:
        fill(img, 2, 12, 9, 14, BLUE[2])
    if "diesel" in block_id or "combustion" in block_id:
        fill(img, 2, 2, 8, 4, AMBER[1])
    if block_id == "alternator":
        fill(img, 3, 2, 9, 4, BLUE[2])
        px(img, 4, 2, RED[2])
        px(img, 6, 2, AMBER[2])
        px(img, 8, 2, BLUE[3])
    lamp(img, 12, 2, on)
    fill(img, 2, 13, 14, 15, STEEL[0])
    return img


def turbine_face(block_id: str, on: bool) -> Image.Image:
    img = metal_face(STEEL[1])
    rect(img, 2, 3, 14, 13, STEEL[2], STEEL[0])
    blade = CYAN[2] if on else STEEL[3]
    if "wind" in block_id:
        fill(img, 7, 4, 9, 12, STEEL[4])
        fill(img, 4, 7, 12, 9, blade)
    elif "gas" in block_id or "combined" in block_id:
        for y in range(5, 12):
            fill(img, 4, y, 12, y + 1, AMBER[2] if on and y % 2 == 0 else STEEL[3])
    else:
        for i, y in enumerate(range(5, 12)):
            fill(img, 4, y, 12, y + 1, blade if i % 2 == 0 else STEEL[4])
    lamp(img, 7, 1, on)
    return img


def solar_face(block_id: str, on: bool) -> Image.Image:
    img = new(STEEL[0])
    cell = CYAN[3] if on else BLUE[2]
    edge = BLUE[3] if on else BLUE[1]
    step = 4 if "selenium" in block_id else 3
    for y in range(1, 15, step):
        for x in range(1, 15, step):
            fill(img, x, y, min(15, x + step - 1), min(15, y + step - 1), cell)
            px(img, x, y, edge)
    if "high_efficiency" in block_id:
        fill(img, 0, 0, 16, 1, GREEN[2])
    elif "modern" in block_id:
        fill(img, 0, 15, 16, 16, STEEL[3])
    return img


def machine_front(block_id: str, on: bool) -> Image.Image:
    kind = kind_of(block_id)
    if kind == "battery":
        return battery_face(block_id, on)
    if kind == "dynamo":
        return dynamo_face(block_id, on)
    if kind == "turbine":
        return turbine_face(block_id, on)
    if kind == "solar":
        return solar_face(block_id, on)
    if kind == "motor":
        img = metal_face(STEEL[1])
        rect(img, 3, 3, 13, 13, STEEL[2], STEEL[0])
        fill(img, 6, 6, 10, 10, COPPER[3] if on else COPPER[2])
        px(img, 7, 7, COPPER[4])
        if block_id == "ac_induction_motor":
            px(img, 4, 4, RED[2])
            px(img, 6, 4, AMBER[2])
            px(img, 8, 4, BLUE[2])
        elif block_id == "universal_motor":
            px(img, 4, 4, RED[2])
            px(img, 11, 4, BLUE[2])
        else:
            px(img, 4, 4, RED[2])
            px(img, 11, 4, STEEL[4])
        lamp(img, 12, 2, on)
        return img
    if kind == "furnace":
        img = metal_face(STEEL[1])
        rect(img, 2, 3, 14, 14, STEEL[0], INK)
        fill(img, 4, 6, 12, 12, AMBER[1] if on else (48, 28, 20, 255))
        fill(img, 5, 7, 11, 11, AMBER[3] if on else (72, 36, 24, 255))
        fill(img, 3, 3, 13, 5, STEEL[2])
        if block_id == "ore_crusher":
            fill(img, 5, 8, 11, 10, STEEL[3])
            px(img, 7, 9, STEEL[4])
        return img
    if kind == "transformer":
        img = metal_face(STEEL[1])
        rect(img, 2, 4, 7, 13, COPPER[2], COPPER[0])
        rect(img, 9, 4, 14, 13, COPPER[3], COPPER[0])
        fill(img, 7, 7, 9, 10, STEEL[3])
        if block_id == "step_down_transformer":
            fill(img, 3, 2, 6, 3, BLUE[2])
            fill(img, 10, 2, 13, 3, GREEN[2])
        else:
            fill(img, 3, 2, 13, 3, AMBER[2])
        lamp(img, 7, 1, on)
        return img
    if kind == "converter":
        img = metal_face(STEEL[1])
        rect(img, 2, 3, 14, 13, STEEL[2], STEEL[0])
        left = RED[2] if block_id != "inverter" else BLUE[2]
        right = BLUE[2] if block_id != "inverter" else RED[2]
        if block_id == "hvdc_converter":
            left, right = BLUE[2], RED[2]
        if block_id == "charging_station":
            left, right = GREEN[2], CYAN[2]
        fill(img, 4, 5, 7, 11, left)
        fill(img, 9, 5, 12, 11, right)
        px(img, 8, 7, AMBER[3] if on else STEEL[4])
        px(img, 8, 8, AMBER[2] if on else STEEL[3])
        return img
    if kind == "lamp":
        img = metal_face(STEEL[1])
        rect(img, 6, 9, 10, 16, STEEL[2], STEEL[0])
        glow = AMBER[3] if on or block_id == "street_light" else AMBER[1]
        rect(img, 3, 2, 13, 10, glow, STEEL[0])
        fill(img, 5, 4, 11, 8, AMBER[2] if block_id == "arc_lamp" else CYAN[2])
        if block_id == "street_light":
            fill(img, 4, 3, 12, 5, STEEL[3])
        return img
    if kind == "bell":
        img = metal_face(STEEL[1])
        rect(img, 4, 3, 12, 10, BRASS[2], BRASS[0])
        fill(img, 5, 4, 11, 8, BRASS[3])
        fill(img, 7, 10, 9, 14, STEEL[2])
        fill(img, 5, 14, 11, 16, STEEL[1])
        return img
    if kind == "switch":
        img = wood_face()
        fill(img, 7, 3, 9, 12, COPPER[2])
        fill(img, 5, 4, 11, 6, COPPER[3])
        px(img, 8, 12, STEEL[3])
        return img
    if kind == "fuse":
        img = metal_face(STEEL[2])
        rect(img, 5, 3, 11, 13, (220, 230, 232, 255), STEEL[0])
        fill(img, 7, 5, 9, 11, COPPER[3] if block_id == "simple_fuse" else AMBER[2])
        return img
    if kind == "panel":
        img = metal_face(STEEL[1])
        for y in (4, 7, 10):
            fill(img, 3, y, 13, y + 2, STEEL[0])
            px(img, 4, y, RED[2])
            px(img, 7, y, AMBER[2])
            px(img, 10, y, GREEN[2])
        if block_id == "circuit_breaker":
            fill(img, 6, 3, 10, 13, RED[1])
            fill(img, 7, 4, 9, 8, STEEL[4])
        elif block_id == "grid_controller":
            fill(img, 4, 5, 12, 11, CYAN[1])
        elif block_id == "sensor":
            rect(img, 5, 5, 11, 11, CYAN[2], STEEL[0])
        elif block_id == "wireless_charging_pad":
            rect(img, 3, 3, 13, 13, STEEL[2], STEEL[0])
            fill(img, 6, 6, 10, 10, CYAN[2])
        return img
    if kind == "coil":
        img = metal_face(COPPER[1])
        for y in range(3, 13, 2):
            fill(img, 3, y, 13, y + 1, COPPER[3] if on else COPPER[2])
        return img
    if kind == "fire":
        img = metal_face(STEEL[1])
        rect(img, 3, 5, 13, 14, (40, 24, 18, 255), INK)
        fill(img, 5, 8, 11, 13, AMBER[2] if on else (64, 32, 20, 255))
        fill(img, 6, 9, 10, 12, AMBER[3] if on else (88, 40, 22, 255))
        return img
    if kind == "vent":
        img = metal_face(STEEL[2])
        for y in range(3, 14, 2):
            fill(img, 3, y, 13, y + 1, CYAN[2] if on else STEEL[0])
        return img
    if kind == "engine":
        img = metal_face(STEEL[1])
        rect(img, 3, 4, 13, 12, STEEL[2], STEEL[0])
        fill(img, 5, 6, 8, 10, COPPER[2])
        fill(img, 9, 6, 12, 10, STEEL[3])
        return img
    if kind == "post":
        img = new(STEEL[1])
        fill(img, 5, 0, 11, 16, STEEL[2])
        fill(img, 6, 0, 8, 16, STEEL[3])
        for y in range(1, 16, 3):
            fill(img, 4, y, 12, y + 1, STEEL[0])
        return img
    if kind == "casing":
        img = metal_face(STEEL[2])
        rect(img, 3, 3, 13, 13, STEEL[1], STEEL[0])
        return img
    if kind == "bench":
        img = wood_face()
        fill(img, 1, 10, 15, 15, WOOD[0])
        rect(img, 3, 3, 8, 8, COPPER[2], COPPER[0])
        rect(img, 9, 4, 13, 8, STEEL[2], STEEL[0])
        if "dynamo" in block_id:
            fill(img, 4, 4, 7, 7, COPPER[3])
        elif "alternator" in block_id:
            px(img, 10, 5, BLUE[2])
            px(img, 11, 5, AMBER[2])
        elif "converter" in block_id:
            px(img, 4, 5, RED[2])
            px(img, 11, 5, BLUE[2])
        elif "modern" in block_id:
            fill(img, 3, 3, 13, 5, CYAN[1])
        return img
    if kind == "ore":
        img = new()
        stone = (48, 48, 54, 255) if "deep" in block_id else (92, 92, 96, 255)
        fill(img, 0, 0, 16, 16, stone)
        for x, y in ((3, 4), (8, 3), (11, 7), (5, 10), (9, 12), (2, 8)):
            fill(img, x, y, x + 3, y + 2, GREEN[2])
            px(img, x + 1, y, GREEN[3])
        return img
    if kind == "crystal":
        img = new()
        fill(img, 0, 0, 16, 16, GREEN[1])
        for y in range(16):
            for x in range(16):
                if (x * 3 + y * 5) % 6 == 0:
                    px(img, x, y, GREEN[2])
                if x in (0, 15) or y in (0, 15):
                    px(img, x, y, GREEN[0])
        fill(img, 4, 4, 8, 8, GREEN[3])
        return img
    if kind == "raw":
        img = new()
        fill(img, 0, 0, 16, 16, (78, 70, 62, 255))
        for x, y in ((2, 3), (7, 2), (11, 6), (4, 9), (9, 11)):
            fill(img, x, y, x + 4, y + 3, GREEN[1])
            px(img, x + 1, y + 1, GREEN[3])
        return img
    if kind == "pylon":
        img = metal_face(STEEL[2])
        fill(img, 6, 0, 10, 16, STEEL[3])
        fill(img, 2, 4, 14, 6, STEEL[1])
        fill(img, 3, 9, 13, 11, STEEL[1])
        px(img, 3, 4, RED[2])
        px(img, 12, 4, AMBER[2])
        px(img, 4, 9, BLUE[2])
        return img
    if kind == "reactor":
        img = metal_face((36, 52, 48, 255))
        rect(img, 4, 4, 12, 12, GREEN[1] if on else STEEL[0], GREEN[0])
        fill(img, 6, 6, 10, 10, GREEN[3] if on else GREEN[1])
        return img
    img = metal_face(STEEL[1])
    rect(img, 4, 4, 12, 12, COPPER[2], COPPER[0])
    lamp(img, 12, 2, on)
    return img


def side_face(block_id: str, on: bool) -> Image.Image:
    kind = kind_of(block_id)
    if kind in {"solar"}:
        img = metal_face(STEEL[1])
        fill(img, 2, 6, 14, 10, BLUE[1])
        return img
    if kind in {"ore", "crystal", "raw", "bench", "pylon", "lamp", "bell"}:
        return machine_front(block_id, on)
    img = metal_face(STEEL[1])
    stripe = COPPER[2] if kind in {"dynamo", "motor", "coil", "transformer", "battery"} else STEEL[2]
    if kind == "converter":
        stripe = BLUE[1]
    fill(img, 2, 5, 14, 7, stripe)
    fill(img, 2, 9, 14, 11, STEEL[0])
    if kind == "battery":
        fill(img, 3, 3, 5, 5, RED[2])
    if on:
        fill(img, 6, 12, 10, 14, AMBER[2])
    return img


def top_face(block_id: str, on: bool) -> Image.Image:
    kind = kind_of(block_id)
    if kind == "solar":
        return solar_face(block_id, on)
    if kind in {"ore", "crystal", "raw"}:
        return machine_front(block_id, on)
    if kind == "bench":
        img = wood_face()
        rect(img, 2, 2, 14, 14, WOOD[2], WOOD[0])
        fill(img, 4, 4, 7, 7, COPPER[2])
        return img
    if kind == "battery":
        img = metal_face(STEEL[2])
        fill(img, 3, 6, 6, 10, RED[2])
        fill(img, 10, 6, 13, 10, STEEL[4])
        return img
    if kind == "pylon":
        return machine_front(block_id, on)
    img = metal_face(STEEL[2])
    fill(img, 4, 4, 12, 12, STEEL[1])
    if kind == "dynamo":
        fill(img, 5, 5, 11, 11, COPPER[2])
    if on:
        fill(img, 6, 6, 10, 10, AMBER[2])
    return img


def kind_of(block_id: str) -> str:
    if "ore" in block_id:
        return "ore"
    if block_id == "voltaite_block":
        return "crystal"
    if block_id == "raw_voltaite_block":
        return "raw"
    if block_id.endswith("bench") or block_id.endswith("station"):
        return "bench"
    if "battery" in block_id or block_id.endswith("cell") or block_id == "voltaic_pile":
        return "battery"
    if "solar" in block_id:
        return "solar"
    if "turbine" in block_id or block_id == "modern_wind_turbine":
        return "turbine"
    if "motor" in block_id:
        return "motor"
    if "furnace" in block_id or block_id == "ore_crusher":
        return "furnace"
    if "transformer" in block_id:
        return "transformer"
    if block_id in {"rectifier", "inverter", "rotary_converter", "hvdc_converter", "charging_station"}:
        return "converter"
    if block_id in {"arc_lamp", "street_light"}:
        return "lamp"
    if block_id == "electric_bell":
        return "bell"
    if block_id == "knife_switch":
        return "switch"
    if "fuse" in block_id:
        return "fuse"
    if "distribution" in block_id or block_id in {
        "circuit_breaker", "grid_controller", "voltage_regulator", "surge_protector", "sensor", "wireless_charging_pad"
    }:
        return "panel"
    if "coil" in block_id:
        return "coil"
    if block_id == "boiler_firebox":
        return "fire"
    if block_id in {"exhaust_stack", "exhaust_pipe", "radiator_vent"}:
        return "vent"
    if block_id == "engine_block":
        return "engine"
    if block_id == "steel_tower_post":
        return "post"
    if block_id == "steel_machine_casing":
        return "casing"
    if block_id == "transmission_pylon":
        return "pylon"
    if block_id == "nuclear_reactor":
        return "reactor"
    if "dynamo" in block_id or "generator" in block_id or block_id in {
        "alternator", "hand_crank_generator", "windmill_dynamo", "wind_alternator"
    }:
        return "dynamo"
    return "machine"


def cable_side(style: str) -> Image.Image:
    img = new()
    if style == "dc":
        fill(img, 0, 0, 16, 16, (56, 32, 28, 255))
        fill(img, 0, 2, 16, 7, RED[2])
        fill(img, 0, 3, 16, 5, RED[3])
        fill(img, 0, 9, 16, 14, (24, 24, 28, 255))
        fill(img, 0, 10, 16, 12, STEEL[3])
    elif style == "single":
        fill(img, 0, 0, 16, 16, (92, 64, 36, 255))
        fill(img, 0, 1, 16, 5, (140, 96, 52, 255))
        fill(img, 0, 6, 16, 10, BLUE[2])
        fill(img, 0, 7, 16, 9, BLUE[3])
        fill(img, 0, 11, 16, 15, GREEN[2])
        fill(img, 0, 12, 16, 14, GREEN[3])
    else:
        fill(img, 0, 0, 16, 16, (36, 40, 48, 255))
        fill(img, 0, 1, 16, 5, RED[2])
        fill(img, 0, 2, 16, 4, RED[3])
        fill(img, 0, 6, 16, 10, AMBER[2])
        fill(img, 0, 7, 16, 9, AMBER[3])
        fill(img, 0, 11, 16, 15, BLUE[2])
        fill(img, 0, 12, 16, 14, BLUE[3])
    return img


def cable_end(style: str) -> Image.Image:
    img = new()
    if style == "dc":
        fill(img, 0, 0, 16, 16, (56, 32, 28, 255))
        rect(img, 2, 3, 7, 13, RED[2], INK)
        rect(img, 9, 3, 14, 13, (24, 24, 28, 255), INK)
        px(img, 4, 6, RED[3])
        px(img, 11, 6, STEEL[3])
    elif style == "single":
        fill(img, 0, 0, 16, 16, (92, 64, 36, 255))
        rect(img, 2, 2, 7, 7, (140, 96, 52, 255), INK)
        rect(img, 9, 2, 14, 7, BLUE[2], INK)
        rect(img, 5, 9, 11, 14, GREEN[2], INK)
    else:
        fill(img, 0, 0, 16, 16, (36, 40, 48, 255))
        rect(img, 1, 5, 6, 11, RED[2], INK)
        rect(img, 6, 5, 10, 11, AMBER[2], INK)
        rect(img, 10, 5, 15, 11, BLUE[2], INK)
    return img


def item_image(item_id: str) -> Image.Image:
    img = new()
    if item_id.endswith("ingot") or item_id == "lead_ingot":
        if "voltaite" in item_id:
            body, hi, shade = GREEN[2], GREEN[3], GREEN[0]
        elif item_id == "lead_ingot":
            body, hi, shade = LEAD[2], LEAD[3], LEAD[0]
        else:
            body, hi, shade = COPPER[2], COPPER[4], COPPER[0]
        fill(img, 5, 4, 11, 5, hi)
        fill(img, 3, 5, 13, 7, body)
        fill(img, 2, 7, 14, 10, body)
        fill(img, 3, 10, 13, 12, shade)
        fill(img, 4, 6, 8, 7, hi)
        px(img, 3, 7, hi)
    elif item_id.endswith("plate"):
        color = GREEN[2] if "voltaite" in item_id else COPPER[2] if "copper" in item_id else STEEL[3]
        hi = GREEN[3] if "voltaite" in item_id else COPPER[4] if "copper" in item_id else STEEL[4]
        rect(img, 2, 3, 14, 13, color, INK)
        fill(img, 3, 4, 13, 5, hi)
        for x, y in ((4, 6), (11, 6), (4, 10), (11, 10)):
            px(img, x, y, INK)
    elif item_id == "wire_cutters":
        fill(img, 3, 9, 6, 14, RED[2])
        fill(img, 10, 9, 13, 14, RED[2])
        fill(img, 5, 3, 7, 10, STEEL[3])
        fill(img, 9, 3, 11, 10, STEEL[3])
        fill(img, 7, 2, 9, 5, STEEL[4])
        px(img, 4, 12, RED[3])
        px(img, 11, 12, RED[3])
    elif "wire" in item_id:
        color = GREEN[2] if "voltaite" in item_id else COPPER[3]
        jacket = (48, 36, 28, 255) if "rubber" in item_id else (220, 214, 196, 255) if "insulated" in item_id else None
        ring = jacket or color
        for y, x0, x1 in ((3, 5, 11), (4, 4, 12), (5, 3, 5), (5, 11, 13), (6, 3, 5), (6, 11, 13),
                          (7, 3, 5), (7, 11, 13), (8, 4, 12), (9, 5, 11)):
            fill(img, x0, y, x1, y + 1, ring)
        fill(img, 6, 5, 10, 6, color)
        fill(img, 6, 7, 10, 8, color)
        fill(img, 12, 10, 14, 12, ring)
        px(img, 5, 4, COPPER[4] if "copper" in item_id else GREEN[3])
    elif item_id == "raw_voltaite":
        fill(img, 4, 5, 12, 13, GREEN[1])
        fill(img, 5, 3, 11, 7, GREEN[2])
        fill(img, 3, 7, 6, 11, GREEN[2])
        px(img, 7, 5, GREEN[3])
        px(img, 9, 8, GREEN[3])
    elif item_id == "voltaite_dust":
        for x, y in ((3, 8), (5, 6), (7, 9), (9, 5), (11, 8), (6, 11), (10, 11), (4, 10), (8, 12)):
            px(img, x, y, GREEN[2])
            px(img, x + 1, y, GREEN[3])
    elif item_id == "rubber":
        rect(img, 3, 4, 13, 13, (48, 36, 30, 255), INK)
        fill(img, 5, 6, 11, 11, (72, 52, 40, 255))
        px(img, 6, 6, (110, 82, 60, 255))
    elif item_id == "copper_coil":
        for y in range(3, 13, 2):
            fill(img, 3, y, 13, y + 1, COPPER[3] if y % 4 else COPPER[2])
        fill(img, 7, 2, 9, 14, COPPER[0])
        px(img, 4, 3, COPPER[4])
    elif item_id == "magnet":
        fill(img, 3, 4, 7, 13, RED[2])
        fill(img, 9, 4, 13, 13, BLUE[2])
        fill(img, 3, 3, 13, 6, STEEL[3])
        px(img, 4, 4, RED[3])
        px(img, 11, 4, BLUE[3])
    elif item_id == "electromagnet":
        fill(img, 4, 2, 12, 6, STEEL[2])
        fill(img, 5, 3, 11, 4, STEEL[4])
        for y in range(6, 13, 2):
            fill(img, 3, y, 13, y + 1, COPPER[3])
    elif item_id == "diode":
        fill(img, 1, 7, 15, 9, STEEL[3])
        rect(img, 4, 4, 12, 12, (32, 32, 36, 255), INK)
        fill(img, 9, 5, 11, 11, STEEL[4])
        fill(img, 5, 6, 8, 10, (56, 56, 62, 255))
    elif item_id == "transistor":
        rect(img, 4, 3, 12, 10, (32, 32, 36, 255), INK)
        fill(img, 5, 10, 7, 14, STEEL[3])
        fill(img, 7, 10, 9, 14, STEEL[3])
        fill(img, 9, 10, 11, 14, STEEL[3])
        px(img, 6, 5, STEEL[4])
    elif item_id == "circuit_board":
        rect(img, 2, 3, 14, 13, GREEN[1], GREEN[0])
        fill(img, 4, 5, 7, 8, STEEL[2])
        fill(img, 9, 6, 12, 10, COPPER[2])
        px(img, 3, 11, AMBER[2])
        px(img, 12, 4, COPPER[3])
    elif item_id == "engineers_hammer":
        fill(img, 7, 6, 9, 15, WOOD[2])
        fill(img, 8, 7, 9, 14, WOOD[3])
        rect(img, 2, 2, 14, 7, STEEL[2], STEEL[0])
        fill(img, 3, 3, 13, 4, STEEL[4])
        fill(img, 2, 5, 4, 7, STEEL[1])
    elif item_id == "multimeter":
        rect(img, 3, 2, 13, 14, (36, 40, 48, 255), INK)
        rect(img, 5, 4, 11, 8, CYAN[1], STEEL[0])
        fill(img, 6, 5, 10, 7, CYAN[3])
        px(img, 6, 10, RED[2])
        px(img, 9, 10, STEEL[3])
        fill(img, 7, 11, 9, 13, STEEL[2])
    elif item_id == "electrician_handbook":
        rect(img, 3, 2, 13, 14, (92, 48, 28, 255), INK)
        fill(img, 5, 4, 12, 12, (232, 220, 190, 255))
        fill(img, 6, 6, 11, 7, COPPER[2])
        fill(img, 6, 9, 10, 10, STEEL[1])
        fill(img, 3, 2, 5, 14, (64, 32, 18, 255))
    elif item_id == "nuclear_control_rod":
        fill(img, 6, 1, 10, 15, STEEL[2])
        fill(img, 7, 2, 9, 14, GREEN[2])
        fill(img, 5, 1, 11, 3, STEEL[3])
        px(img, 7, 4, GREEN[3])
    else:
        rect(img, 3, 3, 13, 13, COPPER[2], INK)
    if item_id not in {"voltaite_dust"}:
        outline_sprite(img)
    return img


def cube_model(block_id: str, on: bool = False) -> dict:
    front = f"{MOD}:block/{block_id}_front" + ("_on" if on else "")
    return {
        "parent": "minecraft:block/cube",
        "textures": {
            "particle": f"{MOD}:block/{block_id}_side",
            "north": front,
            "south": f"{MOD}:block/{block_id}_side",
            "east": f"{MOD}:block/{block_id}_side",
            "west": f"{MOD}:block/{block_id}_side",
            "up": f"{MOD}:block/{block_id}_top",
            "down": f"{MOD}:block/{block_id}_side",
        },
    }


def face(texture: str, rotation: int = 0) -> dict:
    data = {"texture": texture, "uv": [0, 0, 16, 16]}
    if rotation:
        data["rotation"] = rotation
    return data


def cable_element(frm, to, faces: dict) -> dict:
    return {"from": frm, "to": to, "faces": faces}


def cable_model(name: str, arms: list[str]) -> dict:
    side = "#side"
    end = "#end"
    elements = [cable_element([5, 5, 5], [11, 11, 11], {
        "north": face(end), "south": face(end), "east": face(side),
        "west": face(side), "up": face(side, 90), "down": face(side, 90),
    })]
    boxes = {
        "north": ([5, 5, 0], [11, 11, 5]),
        "south": ([5, 5, 11], [11, 11, 16]),
        "west": ([0, 5, 5], [5, 11, 11]),
        "east": ([11, 5, 5], [16, 11, 11]),
        "down": ([5, 0, 5], [11, 5, 11]),
        "up": ([5, 11, 5], [11, 16, 11]),
    }
    # Horizontal stripes follow the arm. End faces show the conductor count.
    rotations = {
        "north": {"north": (end, 0), "south": (side, 0), "east": (side, 0), "west": (side, 0), "up": (side, 90), "down": (side, 90)},
        "south": {"south": (end, 0), "north": (side, 0), "east": (side, 0), "west": (side, 0), "up": (side, 90), "down": (side, 90)},
        "west": {"west": (end, 0), "east": (side, 0), "north": (side, 0), "south": (side, 0), "up": (side, 0), "down": (side, 0)},
        "east": {"east": (end, 0), "west": (side, 0), "north": (side, 0), "south": (side, 0), "up": (side, 0), "down": (side, 0)},
        "up": {"up": (end, 0), "down": (side, 0), "north": (side, 90), "south": (side, 90), "east": (side, 90), "west": (side, 90)},
        "down": {"down": (end, 0), "up": (side, 0), "north": (side, 90), "south": (side, 90), "east": (side, 90), "west": (side, 90)},
    }
    for arm in arms:
        frm, to = boxes[arm]
        faces = {direction: face(texture, rotation) for direction, (texture, rotation) in rotations[arm].items()}
        elements.append(cable_element(frm, to, faces))
    return {
        "ambientocclusion": False,
        "textures": {
            "particle": f"{MOD}:block/{name}",
            "side": f"{MOD}:block/{name}",
            "end": f"{MOD}:block/{name}_end",
        },
        "elements": elements,
    }


CABLE_ARMS = ("down", "east", "north", "south", "up", "west")


def cable_model_name(block_id: str, opened: tuple[str, ...]) -> str:
    flags = "".join("1" if arm in opened else "0" for arm in CABLE_ARMS)
    return f"{block_id}_{flags}"


def cable_blockstate(block_id: str) -> dict:
    """One model per connection set. Multipart definitions rendered these cables as full cubes."""
    variants = {}
    for axis in ("x", "y", "z"):
        for mask in range(64):
            opened = tuple(arm for index, arm in enumerate(CABLE_ARMS) if mask & (1 << index))
            key = ",".join(
                [f"axis={axis}"]
                + [f"{arm}={'true' if arm in opened else 'false'}" for arm in CABLE_ARMS]
            )
            variants[key] = {"model": f"{MOD}:block/{cable_model_name(block_id, opened)}"}
    return {"variants": variants}


def loot(name: str, drop: str | None = None) -> dict:
    return {
        "type": "minecraft:block",
        "pools": [{
            "condition": {"type": "minecraft:survives_explosion"},
            "entries": [{"type": "minecraft:item", "name": f"{MOD}:{drop or name}"}],
            "rolls": 1,
        }],
        "random_sequence": f"{MOD}:blocks/{name}",
    }


def save(img: Image.Image, path: Path) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path)


def lamp_model(block_id: str) -> dict:
    tall = block_id == "street_light"
    post_top = 10 if tall else 8
    head_bottom = 9 if tall else 8
    return {
        "ambientocclusion": False,
        "textures": {
            "particle": f"{MOD}:block/{block_id}_front",
            "face": f"{MOD}:block/{block_id}_front",
            "side": f"{MOD}:block/{block_id}_side",
        },
        "elements": [
            cable_element([6, 0, 6], [10, post_top, 10], {
                "north": face("#side"), "south": face("#side"), "east": face("#side"),
                "west": face("#side"), "up": face("#side"), "down": face("#side"),
            }),
            cable_element([3, head_bottom, 3], [13, 16, 13], {
                "north": face("#face"), "south": face("#face"), "east": face("#face"),
                "west": face("#face"), "up": face("#face"), "down": face("#face"),
            }),
        ],
    }


def main() -> None:
    block_tex = ASSETS / "textures/block"
    item_tex = ASSETS / "textures/item"
    for item_id in ITEMS:
        save(item_image(item_id), item_tex / f"{item_id}.png")

    for block_id in BLOCKS:
        if block_id in CABLES:
            style = CABLES[block_id]
            side = cable_side(style)
            end = cable_end(style)
            save(side, block_tex / f"{block_id}.png")
            save(side, block_tex / f"{block_id}_side.png")
            save(end, block_tex / f"{block_id}_front.png")
            save(side, block_tex / f"{block_id}_top.png")
            save(end, block_tex / f"{block_id}_end.png")
            write_json(ASSETS / "models/block" / f"{block_id}_core.json", cable_model(block_id, []))
            for arm in ("north", "south", "east", "west", "up", "down"):
                write_json(ASSETS / "models/block" / f"{block_id}_{arm}.json", cable_model(block_id, [arm]))
            for mask in range(64):
                opened = tuple(arm for index, arm in enumerate(CABLE_ARMS) if mask & (1 << index))
                write_json(
                    ASSETS / "models/block" / f"{cable_model_name(block_id, opened)}.json",
                    cable_model(block_id, list(opened)),
                )
            write_json(ASSETS / "blockstates" / f"{block_id}.json", cable_blockstate(block_id))
            write_json(ASSETS / "models/item" / f"{block_id}.json", cable_model(block_id, ["north", "south"]))
            write_json(ASSETS / "items" / f"{block_id}.json", {"model": {"type": "minecraft:model", "model": f"{MOD}:item/{block_id}"}})
            drop = block_id
            if block_id in {"copper_wire_block", "insulated_copper_wire_block", "rubber_insulated_wire_block", "voltaite_wire_block"}:
                drop = "dc_cable"
            if block_id == "high_voltage_cable":
                drop = "ac_three_phase_cable"
            write_json(DATA / MOD / "loot_table/blocks" / f"{block_id}.json", loot(block_id, drop))
            continue

        save(machine_front(block_id, False), block_tex / f"{block_id}_front.png")
        save(side_face(block_id, False), block_tex / f"{block_id}_side.png")
        save(top_face(block_id, False), block_tex / f"{block_id}_top.png")
        save(machine_front(block_id, False), block_tex / f"{block_id}.png")
        on = block_id in GENERATORS or block_id in LIT_PARTS
        if on:
            save(machine_front(block_id, True), block_tex / f"{block_id}_front_on.png")
            save(side_face(block_id, True), block_tex / f"{block_id}_side_on.png")
            save(top_face(block_id, True), block_tex / f"{block_id}_top_on.png")
        model_path = ASSETS / "models/block" / f"{block_id}.json"
        if block_id in {"voltaite_ore", "deepslate_voltaite_ore", "voltaite_block", "raw_voltaite_block"}:
            write_json(model_path, {
                "parent": "minecraft:block/cube_all",
                "textures": {"all": f"{MOD}:block/{block_id}"},
            })
        elif block_id == "transmission_pylon":
            write_json(model_path, {
                "ambientocclusion": False,
                "textures": {
                    "particle": f"{MOD}:block/{block_id}_side",
                    "pylon": f"{MOD}:block/{block_id}_front",
                },
                "elements": [
                    cable_element([6, 0, 6], [10, 16, 10], {face_name: face("#pylon") for face_name in ("north", "south", "east", "west", "up", "down")}),
                    cable_element([1, 12, 7], [15, 14, 9], {face_name: face("#pylon") for face_name in ("north", "south", "east", "west", "up", "down")}),
                    cable_element([2, 8, 7], [14, 10, 9], {face_name: face("#pylon") for face_name in ("north", "south", "east", "west", "up", "down")}),
                ],
            })
        elif block_id in {"arc_lamp", "street_light"}:
            write_json(model_path, lamp_model(block_id))
            if on:
                on_model = lamp_model(block_id)
                on_model["textures"]["face"] = f"{MOD}:block/{block_id}_front_on"
                write_json(ASSETS / "models/block" / f"{block_id}_on.json", on_model)
        elif block_id == "electric_bell":
            write_json(model_path, {
                "ambientocclusion": False,
                "textures": {
                    "particle": f"{MOD}:block/{block_id}_front",
                    "face": f"{MOD}:block/{block_id}_front",
                },
                "elements": [
                    cable_element([6, 0, 6], [10, 6, 10], {face_name: face("#face") for face_name in ("north", "south", "east", "west", "up", "down")}),
                    cable_element([4, 6, 4], [12, 13, 12], {face_name: face("#face") for face_name in ("north", "south", "east", "west", "up", "down")}),
                ],
            })
        elif not model_path.exists():
            write_json(model_path, cube_model(block_id, False))
            if on:
                write_json(ASSETS / "models/block" / f"{block_id}_on.json", cube_model(block_id, True))
        if block_id in {"arc_lamp", "street_light"} and on:
            write_json(ASSETS / "blockstates" / f"{block_id}.json", {
                "variants": {
                    "lit=false": {"model": f"{MOD}:block/{block_id}"},
                    "lit=true": {"model": f"{MOD}:block/{block_id}_on"},
                }
            })
        elif (ASSETS / "blockstates" / f"{block_id}.json").exists() and on and block_id not in {"arc_lamp", "street_light"}:
            # Keep existing lit variants. Do not replace a facing blockstate.
            current = json.loads((ASSETS / "blockstates" / f"{block_id}.json").read_text(encoding="utf-8"))
            if "variants" in current and set(current["variants"]) <= {"lit=false", "lit=true", ""}:
                write_json(ASSETS / "blockstates" / f"{block_id}.json", {
                    "variants": {
                        "lit=false": {"model": f"{MOD}:block/{block_id}"},
                        "lit=true": {"model": f"{MOD}:block/{block_id}_on"},
                    }
                })
        elif not (ASSETS / "blockstates" / f"{block_id}.json").exists():
            write_json(ASSETS / "blockstates" / f"{block_id}.json", {"variants": {"": {"model": f"{MOD}:block/{block_id}"}}})
        if not (ASSETS / "items" / f"{block_id}.json").exists():
            write_json(ASSETS / "items" / f"{block_id}.json", {"model": {"type": "minecraft:model", "model": f"{MOD}:block/{block_id}"}})
        if not (DATA / MOD / "loot_table/blocks" / f"{block_id}.json").exists() and "ore" not in block_id:
            write_json(DATA / MOD / "loot_table/blocks" / f"{block_id}.json", loot(block_id))

    print("generated", len(BLOCKS), "blocks and", len(ITEMS), "items")


if __name__ == "__main__":
    main()
