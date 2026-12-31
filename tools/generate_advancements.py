#!/usr/bin/env python3
"""Writes the Electricity Through the Ages advancement tree and its English names.

Run from the repo root: python3 tools/generate_advancements.py
"""
import json
from pathlib import Path

NS = "electricity_through_the_ages"
ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "common/src/main/resources/data" / NS / "advancement/progress"
LANG = ROOT / "common/src/main/resources/assets" / NS / "lang/en_us.json"

# id, parent, icon, items (any of), frame, title, description
TREE = [
    ("root", None, "raw_voltaite", None, "task", "Electricity Through the Ages",
     "Look for voltaite ore between Y -32 and Y 48, or deepslate voltaite from Y -59 to Y 0. It needs an iron pickaxe."),
    ("raw_voltaite", "root", "raw_voltaite", ["raw_voltaite"], "task", "A Strange Blue Rock",
     "Mine raw voltaite"),
    ("voltaite_ingot", "raw_voltaite", "voltaite_ingot", ["voltaite_ingot"], "task", "Conductive Metal",
     "Smelt raw voltaite into a voltaite ingot"),
    ("voltaic_bench", "voltaite_ingot", "voltaic_bench", ["voltaic_bench"], "goal", "1800: First Sources",
     "Make a Voltaic Bench, the first station"),
    ("first_wires", "voltaic_bench", "dc_positive_wire_lv", ["dc_positive_wire_lv", "dc_negative_wire_lv"], "task", "Positive and Negative",
     "Make a DC wire. A DC machine needs both the red + and the black - wire"),
    ("voltaic_pile", "voltaic_bench", "voltaic_pile", ["voltaic_pile"], "task", "Stacked Discs",
     "Build a voltaic pile"),
    ("arc_lamp", "voltaic_pile", "arc_lamp", ["arc_lamp"], "task", "Let There Be Light",
     "Make an arc lamp to run from your pile"),
    ("dynamo_workbench", "voltaic_bench", "dynamo_workbench", ["dynamo_workbench"], "goal", "1831: Early DC Power",
     "Make a Dynamo Workbench"),
    ("steam_dynamo", "dynamo_workbench", "steam_dynamo", ["steam_dynamo", "hand_crank_generator", "water_wheel_dynamo"], "task", "Turning Motion into Current",
     "Make a dynamo"),
    ("alternator_workbench", "dynamo_workbench", "alternator_workbench", ["alternator_workbench"], "goal", "1888: AC Power",
     "Make an Alternator Workbench"),
    ("alternator", "alternator_workbench", "alternator", ["alternator"], "task", "Alternating Current",
     "Make an alternator"),
    ("three_phase", "alternator", "ac_line_3_wire_lv", ["ac_line_1_wire_lv", "ac_line_2_wire_lv", "ac_line_3_wire_lv"], "task", "Three Phases",
     "Make line wire. Three-phase needs L1, L2, and L3; single-phase needs a line and the blue neutral"),
    ("step_up", "alternator_workbench", "step_up_transformer", ["step_up_transformer"], "task", "High Tension",
     "Make a step-up transformer. High voltage needs thicker wire"),
    ("thick_wire", "step_up", "ac_line_1_wire_mv", ["ac_line_1_wire_mv", "ac_line_2_wire_mv", "ac_line_3_wire_mv", "ac_neutral_wire_mv",
                                                    "dc_positive_wire_mv", "dc_negative_wire_mv"], "task", "Thicker Insulation",
     "Make medium voltage wire, good up to 5,000 V"),
    ("converter_workbench", "alternator_workbench", "converter_workbench", ["converter_workbench"], "goal", "1902: Conversion",
     "Make a Converter Workbench"),
    ("both_ways", "converter_workbench", "rectifier", ["rectifier", "inverter"], "task", "Both Ways",
     "Make a rectifier or an inverter to turn AC into DC or back"),
    ("phase_converter", "both_ways", "phase_converter", ["phase_converter"], "task", "One Phase to Three",
     "Make a phase converter"),
    ("dc_dc", "both_ways", "dc_dc_converter", ["dc_dc_converter"], "task", "Buck and Boost",
     "Make a DC-DC converter"),
    ("modern_station", "converter_workbench", "modern_electrical_station", ["modern_electrical_station"], "challenge", "1954: Modern Electricity",
     "Make a Modern Electrical Station"),
    ("hv_wire", "modern_station", "ac_line_1_wire_hv", ["ac_line_1_wire_hv", "ac_line_2_wire_hv", "ac_line_3_wire_hv", "ac_neutral_wire_hv",
                                                       "dc_positive_wire_hv", "dc_negative_wire_hv"], "task", "Transmission Line",
     "Make high voltage wire, the thickest kind"),
    ("nuclear", "modern_station", "nuclear_reactor", ["nuclear_reactor"], "challenge", "Splitting Atoms",
     "Make a nuclear reactor"),
]


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    lang = json.loads(LANG.read_text())
    for key, parent, icon, items, frame, title, description in TREE:
        tkey = f"advancements.{NS}.{key}.title"
        dkey = f"advancements.{NS}.{key}.description"
        lang[tkey] = title
        lang[dkey] = description
        display = {
            "icon": {"id": f"{NS}:{icon}"},
            "title": {"translate": tkey},
            "description": {"translate": dkey},
            "frame": frame,
            "show_toast": key != "root",
            "announce_to_chat": frame != "task",
        }
        data = {"display": display}
        if parent is None:
            display["background"] = "minecraft:block/copper_block"
            data["criteria"] = {"joined": {"trigger": "minecraft:tick"}}
        else:
            data["parent"] = f"{NS}:progress/{parent}"
            data["criteria"] = {
                f"has_{item}": {
                    "trigger": "minecraft:inventory_changed",
                    "conditions": {"items": [{"items": f"{NS}:{item}"}]},
                }
                for item in items
            }
            data["requirements"] = [[f"has_{item}" for item in items]]
        (OUT / f"{key}.json").write_text(json.dumps(data, indent=2) + "\n")
    LANG.write_text(json.dumps(lang, indent=2, ensure_ascii=False) + "\n")
    print(f"wrote {len(TREE)} advancements")


if __name__ == "__main__":
    main()
