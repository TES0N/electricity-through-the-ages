package dev.hector.electricity.engine;

import java.util.ArrayList;
import java.util.List;

/**
 * Crafting recipes for the first playable version. Alternate recipes use common tags
 * and cost about twice as much as the voltaite recipe.
 */
public final class RecipeCatalog {
    private RecipeCatalog() {
    }

    public static final List<RecipeSpec> RECIPES = build();

    private static List<RecipeSpec> build() {
        List<RecipeSpec> recipes = new ArrayList<>();

        recipes.add(recipe("electrician_handbook", "electrician_handbook", 1, "Crafting table", Tier.FIRST_SOURCES,
                List.of(Ingredient.item("minecraft:book", 1), Ingredient.item("minecraft:copper_ingot", 1), Ingredient.item("minecraft:paper", 1)),
                "Craft this on day one. It does not need wire."));
        recipes.add(recipe("engineers_hammer", "engineers_hammer", 1, "Crafting table", Tier.FIRST_SOURCES,
                List.of(Ingredient.item("minecraft:iron_ingot", 1), Ingredient.item("minecraft:stick", 2)),
                "Hammers one ingot into one plate. The hammer wears out."));
        recipes.add(recipe("wire_cutters", "wire_cutters", 1, "Crafting table", Tier.FIRST_SOURCES,
                List.of(Ingredient.item("minecraft:iron_ingot", 2), Ingredient.item("minecraft:stick", 1)),
                "Cuts one plate into two wires. The cutters wear out."));
        recipes.add(recipe("raw_voltaite_block", "raw_voltaite_block", 1, "Crafting table", Tier.FIRST_SOURCES,
                List.of(Ingredient.item("raw_voltaite", 9)), "Nine raw voltaite make one storage block."));
        recipes.add(recipe("voltaite_ingot", "voltaite_ingot", 1, "Furnace", Tier.FIRST_SOURCES,
                List.of(Ingredient.item("raw_voltaite", 1)), "Smelt or blast raw voltaite, voltaite ore, deepslate voltaite ore, or voltaite dust."));
        recipes.add(recipe("voltaite_dust", "voltaite_dust", 2, "Ore Crusher", Tier.FIRST_SOURCES,
                List.of(Ingredient.item("raw_voltaite", 1)), "A powered crusher turns one raw voltaite or one ore into two dust. Each dust smelts into one ingot."));
        recipes.add(recipe("copper_plate_hammer", "copper_plate", 1, "Crafting table", Tier.FIRST_SOURCES,
                List.of(Ingredient.item("engineers_hammer", 1), Ingredient.item("minecraft:copper_ingot", 1)),
                "Early plate. The Voltaic Bench makes two plates from one ingot."));
        recipes.add(recipe("iron_plate_hammer", "iron_plate", 1, "Crafting table", Tier.FIRST_SOURCES,
                List.of(Ingredient.item("engineers_hammer", 1), Ingredient.item("minecraft:iron_ingot", 1)), ""));
        recipes.add(recipe("voltaite_plate_hammer", "voltaite_plate", 1, "Crafting table", Tier.FIRST_SOURCES,
                List.of(Ingredient.item("engineers_hammer", 1), Ingredient.item("voltaite_ingot", 1)), ""));
        recipes.add(recipe("copper_wire_cutters", "copper_wire", 2, "Crafting table", Tier.FIRST_SOURCES,
                List.of(Ingredient.item("wire_cutters", 1), Ingredient.item("copper_plate", 1)),
                "Early wire. The Voltaic Bench makes three wires from one plate."));
        recipes.add(recipe("voltaite_wire_cutters", "voltaite_wire", 2, "Crafting table", Tier.FIRST_SOURCES,
                List.of(Ingredient.item("wire_cutters", 1), Ingredient.item("voltaite_plate", 1)), ""));
        recipes.add(recipe("voltaite_plate", "voltaite_plate", 2, "Voltaic Bench", Tier.FIRST_SOURCES,
                List.of(Ingredient.item("voltaite_ingot", 1)), "Two plates from one ingot."));
        recipes.add(alt("voltaite_plate_alternate", "voltaite_plate", 1, "Voltaic Bench", Tier.FIRST_SOURCES,
                List.of(Ingredient.tag("c:ingots/tin", 1)), "Alternate: one tin, zinc, or aluminum ingot gives one plate instead of two."));
        recipes.add(recipe("copper_plate", "copper_plate", 2, "Voltaic Bench", Tier.FIRST_SOURCES,
                List.of(Ingredient.item("minecraft:copper_ingot", 1)), ""));
        recipes.add(recipe("iron_plate", "iron_plate", 2, "Voltaic Bench", Tier.FIRST_SOURCES,
                List.of(Ingredient.item("minecraft:iron_ingot", 1)), ""));
        recipes.add(recipe("copper_wire", "copper_wire", 3, "Voltaic Bench", Tier.FIRST_SOURCES,
                List.of(Ingredient.item("copper_plate", 1)), "Three wires from one copper plate."));
        recipes.add(recipe("voltaite_wire", "voltaite_wire", 3, "Voltaic Bench", Tier.FIRST_SOURCES,
                List.of(Ingredient.item("voltaite_plate", 1)), "Three wires from one voltaite plate."));
        recipes.add(alt("voltaite_wire_alternate", "voltaite_wire", 3, "Dynamo Workbench", Tier.EARLY_DC,
                List.of(Ingredient.tag("c:ingots/silver", 2)), "Alternate: twice the metal. Tin or silver."));
        recipes.add(recipe("insulated_copper_wire", "insulated_copper_wire", 3, "Voltaic Bench", Tier.FIRST_SOURCES,
                List.of(Ingredient.item("copper_wire", 3), Ingredient.item("minecraft:paper", 1)), "Wool also works in place of paper."));
        recipes.add(recipe("rubber_insulated_wire", "rubber_insulated_wire", 3, "Dynamo Workbench", Tier.EARLY_DC,
                List.of(Ingredient.item("copper_wire", 3), Ingredient.item("rubber", 1)), "Rubber comes from a slimeball in this version."));
        recipes.add(recipe("copper_coil", "copper_coil", 1, "Voltaic Bench", Tier.FIRST_SOURCES,
                List.of(Ingredient.item("copper_wire", 4), Ingredient.item("minecraft:iron_ingot", 1)), ""));
        recipes.add(alt("copper_coil_alternate", "copper_coil", 1, "Voltaic Bench", Tier.FIRST_SOURCES,
                List.of(Ingredient.item("copper_wire", 4), Ingredient.tag("c:ingots/nickel", 2)), "Alternate: an extra ingot of nickel or tin."));
        recipes.add(recipe("magnet", "magnet", 1, "Voltaic Bench", Tier.FIRST_SOURCES,
                List.of(Ingredient.item("minecraft:iron_ingot", 1), Ingredient.item("minecraft:redstone", 2)), ""));
        recipes.add(recipe("electromagnet", "electromagnet", 1, "Dynamo Workbench", Tier.EARLY_DC,
                List.of(Ingredient.item("minecraft:iron_ingot", 1), Ingredient.item("copper_wire", 4), Ingredient.item("minecraft:redstone", 1)), ""));
        recipes.add(recipe("voltaite_block", "voltaite_block", 1, "Crafting table", Tier.FIRST_SOURCES,
                List.of(Ingredient.item("voltaite_ingot", 9)), ""));
        recipes.add(recipe("rubber", "rubber", 1, "Furnace", Tier.EARLY_DC,
                List.of(Ingredient.item("minecraft:slime_ball", 1)), "Smelt a slimeball into rubber."));
        recipes.add(recipe("lead_ingot", "lead_ingot", 1, "Furnace", Tier.EARLY_DC,
                List.of(Ingredient.item("minecraft:iron_ingot", 1), Ingredient.item("minecraft:coal", 1)),
                "Stand-in lead for worlds without a lead ore. Other mods' lead ingots also work through c:ingots/lead."));

        recipes.add(recipe("voltaic_bench", "voltaic_bench", 1, "Crafting table", Tier.FIRST_SOURCES,
                List.of(
                        Ingredient.item("minecraft:copper_ingot", 2),
                        Ingredient.item("voltaite_ingot", 2),
                        Ingredient.item("copper_plate", 1),
                        Ingredient.item("minecraft:oak_planks", 4)
                ), "Tier 1 station. Electricity level 0."));
        recipes.add(recipe("voltaic_pile", "voltaic_pile", 1, "Voltaic Bench", Tier.FIRST_SOURCES,
                List.of(
                        Ingredient.item("copper_plate", 3),
                        Ingredient.item("voltaite_plate", 3),
                        Ingredient.item("minecraft:paper", 2),
                        Ingredient.item("minecraft:water_bucket", 1)
                ), "The water bucket is returned."));
        recipes.add(alt("voltaic_pile_alternate", "voltaic_pile", 1, "Voltaic Bench", Tier.FIRST_SOURCES,
                List.of(
                        Ingredient.item("copper_plate", 3),
                        Ingredient.tag("c:plates/zinc", 5),
                        Ingredient.item("minecraft:paper", 2),
                        Ingredient.item("minecraft:water_bucket", 1)
                ), "Alternate: five zinc plates instead of three voltaite plates."));
        recipes.add(recipe("galvanic_cell", "galvanic_cell", 1, "Voltaic Bench", Tier.FIRST_SOURCES,
                List.of(Ingredient.item("voltaic_pile", 1), Ingredient.item("copper_plate", 1), Ingredient.item("voltaite_plate", 1), Ingredient.item("minecraft:glass", 1)),
                "Requires the previous battery, the voltaic pile."));
        recipes.add(recipe("knife_switch", "knife_switch", 1, "Voltaic Bench", Tier.FIRST_SOURCES,
                List.of(Ingredient.item("minecraft:copper_ingot", 1), Ingredient.item("minecraft:stick", 1), Ingredient.item("minecraft:stone", 1)), ""));
        recipes.add(recipe("arc_lamp", "arc_lamp", 1, "Voltaic Bench", Tier.FIRST_SOURCES,
                List.of(Ingredient.item("minecraft:coal", 2), Ingredient.item("copper_wire", 2), Ingredient.item("minecraft:glass", 1)), ""));
        recipes.add(recipe("electric_bell", "electric_bell", 1, "Voltaic Bench", Tier.FIRST_SOURCES,
                List.of(Ingredient.item("copper_coil", 1), Ingredient.item("minecraft:iron_ingot", 1), Ingredient.item("copper_plate", 1)), ""));
        recipes.add(recipe("multimeter", "multimeter", 1, "Voltaic Bench", Tier.FIRST_SOURCES,
                List.of(Ingredient.item("copper_wire", 1), Ingredient.item("minecraft:redstone", 1), Ingredient.item("minecraft:iron_ingot", 1), Ingredient.item("minecraft:glass_pane", 1)), ""));
        recipes.add(recipe("simple_fuse", "simple_fuse", 1, "Voltaic Bench", Tier.FIRST_SOURCES,
                List.of(Ingredient.item("copper_wire", 1), Ingredient.item("minecraft:glass_pane", 2)), ""));
        recipes.add(recipe("ore_crusher", "ore_crusher", 1, "Voltaic Bench", Tier.FIRST_SOURCES,
                List.of(Ingredient.item("iron_plate", 2), Ingredient.item("copper_coil", 1), Ingredient.item("voltaite_plate", 1)),
                "Needs DC power. One raw voltaite or ore becomes two dust."));

        recipes.add(recipe("dynamo_workbench", "dynamo_workbench", 1, "Voltaic Bench", Tier.EARLY_DC,
                List.of(Ingredient.item("voltaic_bench", 1), Ingredient.item("copper_coil", 2), Ingredient.item("iron_plate", 2), Ingredient.item("voltaite_plate", 1)),
                "Built from the Voltaic Bench. Electricity level 5."));
        recipes.add(recipe("daniell_cell", "daniell_cell", 1, "Dynamo Workbench", Tier.EARLY_DC,
                List.of(Ingredient.item("galvanic_cell", 1), Ingredient.item("copper_plate", 2), Ingredient.item("minecraft:copper_ingot", 1), Ingredient.item("minecraft:glass", 1)),
                "Requires the galvanic cell."));
        recipes.add(recipe("hand_crank_generator", "hand_crank_generator", 1, "Dynamo Workbench", Tier.EARLY_DC,
                List.of(Ingredient.item("copper_coil", 2), Ingredient.item("magnet", 1), Ingredient.item("iron_plate", 1), Ingredient.item("minecraft:stick", 1)), ""));
        recipes.add(recipe("steam_dynamo", "steam_dynamo", 1, "Dynamo Workbench", Tier.EARLY_DC,
                List.of(Ingredient.item("copper_coil", 3), Ingredient.item("magnet", 2), Ingredient.item("iron_plate", 2), Ingredient.item("minecraft:furnace", 1)), ""));
        recipes.add(recipe("water_wheel_dynamo", "water_wheel_dynamo", 1, "Dynamo Workbench", Tier.EARLY_DC,
                List.of(Ingredient.item("copper_coil", 2), Ingredient.item("magnet", 2), Ingredient.item("minecraft:oak_planks", 4), Ingredient.item("minecraft:iron_ingot", 1)), ""));
        recipes.add(recipe("windmill_dynamo", "windmill_dynamo", 1, "Dynamo Workbench", Tier.EARLY_DC,
                List.of(Ingredient.item("copper_coil", 2), Ingredient.item("magnet", 1), Ingredient.item("minecraft:oak_planks", 4), Ingredient.item("iron_plate", 1)), ""));
        recipes.add(recipe("dc_motor", "dc_motor", 1, "Dynamo Workbench", Tier.EARLY_DC,
                List.of(Ingredient.item("copper_coil", 2), Ingredient.item("magnet", 1), Ingredient.item("iron_plate", 2), Ingredient.item("minecraft:redstone", 1)), ""));
        recipes.add(recipe("lead_acid_battery", "lead_acid_battery", 1, "Dynamo Workbench", Tier.EARLY_DC,
                List.of(Ingredient.item("daniell_cell", 1), Ingredient.item("lead_ingot", 2), Ingredient.item("voltaite_plate", 1), Ingredient.item("minecraft:glass", 1), Ingredient.item("minecraft:water_bucket", 1)),
                "Requires the Daniell cell. Iron ingots can stand in for lead at a higher cost in the alternate recipe."));
        recipes.add(alt("lead_acid_battery_alternate", "lead_acid_battery", 1, "Dynamo Workbench", Tier.EARLY_DC,
                List.of(Ingredient.item("daniell_cell", 1), Ingredient.item("minecraft:iron_ingot", 3), Ingredient.item("voltaite_plate", 1), Ingredient.item("minecraft:glass", 1)),
                "Alternate when lead is unavailable: three iron ingots."));
        recipes.add(recipe("electric_furnace", "electric_furnace", 1, "Dynamo Workbench", Tier.EARLY_DC,
                List.of(Ingredient.item("minecraft:furnace", 1), Ingredient.item("copper_coil", 2), Ingredient.item("iron_plate", 2)), ""));
        recipes.add(recipe("portable_battery", "portable_battery", 1, "Dynamo Workbench", Tier.EARLY_DC,
                List.of(Ingredient.item("daniell_cell", 1), Ingredient.item("lead_ingot", 1), Ingredient.item("copper_wire", 2)),
                "Carries 50 Wh. Right-click a battery or cell to empty it there. Refill it at a charging station."));
        recipes.add(recipe("dc_distribution_box", "dc_distribution_box", 1, "Dynamo Workbench", Tier.EARLY_DC,
                List.of(Ingredient.item("insulated_copper_wire", 4), Ingredient.item("copper_plate", 2), Ingredient.item("knife_switch", 1)), ""));
        recipes.add(recipe("early_fuse", "early_fuse", 1, "Dynamo Workbench", Tier.EARLY_DC,
                List.of(Ingredient.item("copper_wire", 1), Ingredient.item("minecraft:glass", 1), Ingredient.item("minecraft:redstone", 1)), ""));

        recipes.add(recipe("alternator_workbench", "alternator_workbench", 1, "Dynamo Workbench", Tier.AC_POWER,
                List.of(Ingredient.item("dynamo_workbench", 1), Ingredient.item("copper_coil", 2), Ingredient.item("electromagnet", 1), Ingredient.item("voltaite_plate", 2)),
                "Built from the Dynamo Workbench. Electricity level 12."));
        recipes.add(recipe("alternator", "alternator", 1, "Alternator Workbench", Tier.AC_POWER,
                List.of(Ingredient.item("copper_coil", 3), Ingredient.item("electromagnet", 2), Ingredient.item("iron_plate", 2), Ingredient.item("voltaite_ingot", 1)), ""));
        recipes.add(alt("alternator_alternate", "alternator", 1, "Alternator Workbench", Tier.AC_POWER,
                List.of(Ingredient.item("copper_coil", 3), Ingredient.item("electromagnet", 2), Ingredient.item("iron_plate", 2), Ingredient.tag("c:ingots/silver", 2)),
                "Alternate: two silver ingots instead of one voltaite ingot."));
        recipes.add(recipe("compound_steam_dynamo", "compound_steam_dynamo", 1, "Alternator Workbench", Tier.AC_POWER,
                List.of(Ingredient.item("steam_dynamo", 1), Ingredient.item("copper_coil", 2), Ingredient.item("iron_plate", 2)),
                "Requires the steam dynamo."));
        recipes.add(recipe("wind_alternator", "wind_alternator", 1, "Alternator Workbench", Tier.AC_POWER,
                List.of(Ingredient.item("windmill_dynamo", 1), Ingredient.item("alternator", 1), Ingredient.item("iron_plate", 2)),
                "Requires the windmill dynamo."));
        recipes.add(recipe("water_turbine", "water_turbine", 1, "Alternator Workbench", Tier.AC_POWER,
                List.of(Ingredient.item("water_wheel_dynamo", 1), Ingredient.item("alternator", 1), Ingredient.item("iron_plate", 2)),
                "Requires the water wheel dynamo."));
        recipes.add(recipe("selenium_solar_cell", "selenium_solar_cell", 1, "Alternator Workbench", Tier.AC_POWER,
                List.of(Ingredient.item("minecraft:glass", 2), Ingredient.item("copper_plate", 2), Ingredient.item("minecraft:redstone", 2)), ""));
        recipes.add(recipe("early_gas_generator", "early_gas_generator", 1, "Alternator Workbench", Tier.AC_POWER,
                List.of(Ingredient.item("steam_dynamo", 1), Ingredient.item("minecraft:iron_ingot", 4), Ingredient.item("copper_coil", 1)),
                "Uses the steam dynamo's generator parts as its starting point."));
        recipes.add(recipe("early_combustion_generator", "early_combustion_generator", 1, "Alternator Workbench", Tier.AC_POWER,
                List.of(Ingredient.item("early_gas_generator", 1), Ingredient.item("iron_plate", 2), Ingredient.item("minecraft:furnace", 1)),
                "Requires the early gas generator."));
        recipes.add(recipe("nickel_iron_battery", "nickel_iron_battery", 1, "Alternator Workbench", Tier.AC_POWER,
                List.of(Ingredient.item("lead_acid_battery", 1), Ingredient.item("minecraft:iron_ingot", 3), Ingredient.tag("c:ingots/nickel", 1), Ingredient.item("voltaite_plate", 1)),
                "Requires the lead-acid battery. If no mod adds nickel, three extra iron ingots are accepted by the station."));
        recipes.add(recipe("step_up_transformer", "step_up_transformer", 1, "Alternator Workbench", Tier.AC_POWER,
                List.of(Ingredient.item("copper_coil", 4), Ingredient.item("iron_plate", 3), Ingredient.item("voltaite_plate", 1)),
                "Right-click it with the engineer's hammer to pick the ratio: 1:2, 1:5, or 1:10."));
        recipes.add(alt("step_up_transformer_alternate", "step_up_transformer", 1, "Alternator Workbench", Tier.AC_POWER,
                List.of(Ingredient.item("copper_coil", 4), Ingredient.item("iron_plate", 3), Ingredient.tag("c:plates/nickel", 2)),
                "Alternate: two nickel plates instead of one voltaite plate."));
        recipes.add(recipe("step_down_transformer", "step_down_transformer", 1, "Alternator Workbench", Tier.AC_POWER,
                List.of(Ingredient.item("copper_coil", 3), Ingredient.item("iron_plate", 3), Ingredient.item("voltaite_plate", 1), Ingredient.item("minecraft:redstone", 1)), ""));
        recipes.add(recipe("transmission_pylon", "transmission_pylon", 2, "Alternator Workbench", Tier.AC_POWER,
                List.of(Ingredient.item("minecraft:iron_ingot", 4), Ingredient.item("minecraft:glass", 2), Ingredient.item("rubber_insulated_wire", 1)), ""));
        recipes.add(recipe("ac_induction_motor", "ac_induction_motor", 1, "Alternator Workbench", Tier.AC_POWER,
                List.of(Ingredient.item("copper_coil", 3), Ingredient.item("electromagnet", 1), Ingredient.item("iron_plate", 2)), ""));
        recipes.add(recipe("circuit_breaker", "circuit_breaker", 1, "Alternator Workbench", Tier.AC_POWER,
                List.of(Ingredient.item("electromagnet", 1), Ingredient.item("copper_plate", 1), Ingredient.item("minecraft:iron_ingot", 1), Ingredient.item("minecraft:redstone", 1)), ""));
        recipes.add(recipe("ac_distribution_panel", "ac_distribution_panel", 1, "Alternator Workbench", Tier.AC_POWER,
                List.of(Ingredient.item("rubber_insulated_wire", 4), Ingredient.item("copper_plate", 2), Ingredient.item("circuit_breaker", 1)), ""));
        recipes.add(recipe("street_light", "street_light", 1, "Alternator Workbench", Tier.AC_POWER,
                List.of(Ingredient.item("minecraft:iron_ingot", 1), Ingredient.item("minecraft:glass", 1), Ingredient.item("minecraft:glowstone_dust", 1), Ingredient.item("copper_wire", 1)), ""));

        recipes.add(recipe("converter_workbench", "converter_workbench", 1, "Alternator Workbench", Tier.CONVERSION,
                List.of(Ingredient.item("alternator_workbench", 1), Ingredient.item("step_down_transformer", 1), Ingredient.item("voltaite_plate", 2), Ingredient.item("minecraft:redstone", 2)),
                "Built from the Alternator Workbench. Electricity level 20."));
        recipes.add(recipe("diode", "diode", 2, "Converter Workbench", Tier.CONVERSION,
                List.of(Ingredient.item("voltaite_plate", 1), Ingredient.item("copper_plate", 1), Ingredient.item("minecraft:redstone", 1)), ""));
        recipes.add(recipe("transistor", "transistor", 2, "Converter Workbench", Tier.CONVERSION,
                List.of(Ingredient.item("diode", 1), Ingredient.item("voltaite_ingot", 1), Ingredient.item("minecraft:gold_nugget", 1)), ""));
        recipes.add(recipe("rectifier", "rectifier", 1, "Converter Workbench", Tier.CONVERSION,
                List.of(Ingredient.item("step_down_transformer", 1), Ingredient.item("diode", 2), Ingredient.item("copper_plate", 1)), "Turns AC into DC."));
        recipes.add(recipe("inverter", "inverter", 1, "Converter Workbench", Tier.CONVERSION,
                List.of(Ingredient.item("step_down_transformer", 1), Ingredient.item("transistor", 2), Ingredient.item("voltaite_plate", 1)), "Turns DC into AC."));
        recipes.add(recipe("rotary_converter", "rotary_converter", 1, "Converter Workbench", Tier.CONVERSION,
                List.of(Ingredient.item("dc_motor", 1), Ingredient.item("ac_induction_motor", 1), Ingredient.item("copper_coil", 2)), "Early converter that can go either way, with more loss."));
        recipes.add(recipe("universal_motor", "universal_motor", 1, "Converter Workbench", Tier.CONVERSION,
                List.of(Ingredient.item("dc_motor", 1), Ingredient.item("ac_induction_motor", 1), Ingredient.item("minecraft:redstone", 1)), ""));
        recipes.add(recipe("nickel_cadmium_battery", "nickel_cadmium_battery", 1, "Converter Workbench", Tier.CONVERSION,
                List.of(Ingredient.item("nickel_iron_battery", 1), Ingredient.item("voltaite_plate", 2), Ingredient.item("minecraft:redstone", 2)),
                "Requires the nickel-iron battery."));
        recipes.add(recipe("nickel_metal_hydride_battery", "nickel_metal_hydride_battery", 1, "Converter Workbench", Tier.CONVERSION,
                List.of(Ingredient.item("nickel_cadmium_battery", 1), Ingredient.item("voltaite_ingot", 1), Ingredient.item("minecraft:redstone", 2)),
                "Requires the nickel-cadmium battery."));
        recipes.add(recipe("silicon_solar_panel", "silicon_solar_panel", 1, "Converter Workbench", Tier.CONVERSION,
                List.of(Ingredient.item("selenium_solar_cell", 1), Ingredient.item("minecraft:glass", 2), Ingredient.item("minecraft:quartz", 2), Ingredient.item("voltaite_plate", 1)),
                "Requires the selenium solar cell."));
        recipes.add(recipe("gas_engine_generator", "gas_engine_generator", 1, "Converter Workbench", Tier.CONVERSION,
                List.of(Ingredient.item("early_gas_generator", 1), Ingredient.item("alternator", 1), Ingredient.item("iron_plate", 2)),
                "Requires the early gas generator."));
        recipes.add(recipe("diesel_generator", "diesel_generator", 1, "Converter Workbench", Tier.CONVERSION,
                List.of(Ingredient.item("early_combustion_generator", 1), Ingredient.item("alternator", 1), Ingredient.item("iron_plate", 2)),
                "Requires the early combustion generator."));
        recipes.add(recipe("gas_turbine", "gas_turbine", 1, "Converter Workbench", Tier.CONVERSION,
                List.of(Ingredient.item("water_turbine", 1), Ingredient.item("alternator", 1), Ingredient.item("iron_plate", 4)),
                "Requires the water turbine."));
        recipes.add(recipe("charging_station", "charging_station", 1, "Converter Workbench", Tier.CONVERSION,
                List.of(Ingredient.item("rectifier", 1), Ingredient.item("lead_acid_battery", 1), Ingredient.item("copper_plate", 2)), ""));
        recipes.add(recipe("voltage_regulator", "voltage_regulator", 1, "Converter Workbench", Tier.CONVERSION,
                List.of(Ingredient.item("transistor", 2), Ingredient.item("copper_coil", 1), Ingredient.item("minecraft:redstone", 1)), ""));
        recipes.add(recipe("surge_protector", "surge_protector", 1, "Converter Workbench", Tier.CONVERSION,
                List.of(Ingredient.item("circuit_breaker", 1), Ingredient.item("diode", 1), Ingredient.item("copper_plate", 1)), ""));

        recipes.add(recipe("modern_electrical_station", "modern_electrical_station", 1, "Converter Workbench", Tier.MODERN,
                List.of(Ingredient.item("converter_workbench", 1), Ingredient.item("rectifier", 1), Ingredient.item("inverter", 1), Ingredient.item("circuit_board", 1)),
                "Built from the Converter Workbench. Electricity level 30. The circuit board is crafted first at the same station once the converter parts exist; the station recipe accepts the board made just before it."));
        recipes.add(recipe("circuit_board", "circuit_board", 1, "Converter Workbench", Tier.MODERN,
                List.of(Ingredient.item("transistor", 2), Ingredient.item("copper_wire", 2), Ingredient.item("minecraft:green_dye", 1), Ingredient.item("minecraft:paper", 1)),
                "Made at the Converter Workbench so the Modern Electrical Station can require it."));
        recipes.add(alt("circuit_board_alternate", "circuit_board", 1, "Converter Workbench", Tier.MODERN,
                List.of(Ingredient.item("transistor", 3), Ingredient.item("copper_wire", 2), Ingredient.item("minecraft:green_dye", 1), Ingredient.tag("c:silicon", 1)),
                "Alternate: one extra transistor plus silicon from another mod."));
        recipes.add(recipe("modern_solar_panel", "modern_solar_panel", 1, "Modern Electrical Station", Tier.MODERN,
                List.of(Ingredient.item("silicon_solar_panel", 1), Ingredient.item("minecraft:glass", 3), Ingredient.item("circuit_board", 2), Ingredient.item("voltaite_plate", 2), Ingredient.item("minecraft:quartz", 1)),
                "Requires the silicon solar panel."));
        recipes.add(recipe("high_efficiency_solar_array", "high_efficiency_solar_array", 1, "Modern Electrical Station", Tier.MODERN,
                List.of(Ingredient.item("modern_solar_panel", 2), Ingredient.item("circuit_board", 1), Ingredient.item("iron_plate", 2)),
                "Requires the modern solar panel."));
        recipes.add(recipe("modern_wind_turbine", "modern_wind_turbine", 1, "Modern Electrical Station", Tier.MODERN,
                List.of(Ingredient.item("wind_alternator", 1), Ingredient.item("iron_plate", 3), Ingredient.item("voltaite_wire", 2), Ingredient.item("circuit_board", 1)),
                "Requires the wind alternator."));
        recipes.add(recipe("steam_turbine", "steam_turbine", 1, "Modern Electrical Station", Tier.MODERN,
                List.of(Ingredient.item("compound_steam_dynamo", 1), Ingredient.item("alternator", 1), Ingredient.item("iron_plate", 4), Ingredient.item("circuit_board", 1)),
                "Requires the compound steam dynamo."));
        recipes.add(recipe("modern_gas_generator", "modern_gas_generator", 1, "Modern Electrical Station", Tier.MODERN,
                List.of(Ingredient.item("gas_engine_generator", 1), Ingredient.item("circuit_board", 1), Ingredient.item("iron_plate", 3)),
                "Requires the gas engine generator."));
        recipes.add(recipe("modern_combustion_generator", "modern_combustion_generator", 1, "Modern Electrical Station", Tier.MODERN,
                List.of(Ingredient.item("diesel_generator", 1), Ingredient.item("circuit_board", 1), Ingredient.item("iron_plate", 3)),
                "Requires the diesel generator."));
        recipes.add(recipe("combined_cycle_turbine", "combined_cycle_turbine", 1, "Modern Electrical Station", Tier.MODERN,
                List.of(Ingredient.item("gas_turbine", 1), Ingredient.item("steam_turbine", 1), Ingredient.item("circuit_board", 2)),
                "Requires the gas turbine."));
        recipes.add(recipe("lithium_ion_battery", "lithium_ion_battery", 1, "Modern Electrical Station", Tier.MODERN,
                List.of(Ingredient.item("nickel_metal_hydride_battery", 1), Ingredient.item("voltaite_ingot", 2), Ingredient.item("circuit_board", 1), Ingredient.item("minecraft:redstone", 1)),
                "Requires the nickel-metal hydride battery."));
        recipes.add(alt("lithium_ion_battery_alternate", "lithium_ion_battery", 1, "Modern Electrical Station", Tier.MODERN,
                List.of(Ingredient.item("nickel_metal_hydride_battery", 1), Ingredient.tag("c:ingots/lithium", 4), Ingredient.item("circuit_board", 1), Ingredient.item("minecraft:redstone", 1)),
                "Alternate: four lithium or lead ingots instead of two voltaite ingots."));
        recipes.add(recipe("lithium_iron_phosphate_bank", "lithium_iron_phosphate_bank", 1, "Modern Electrical Station", Tier.MODERN,
                List.of(Ingredient.item("lithium_ion_battery", 1), Ingredient.item("circuit_board", 2), Ingredient.item("voltaite_plate", 2), Ingredient.item("minecraft:iron_ingot", 2)),
                "Requires the lithium-ion battery."));
        recipes.add(recipe("grid_controller", "grid_controller", 1, "Modern Electrical Station", Tier.MODERN,
                List.of(Ingredient.item("circuit_board", 3), Ingredient.item("voltage_regulator", 1), Ingredient.item("copper_plate", 2), Ingredient.item("minecraft:redstone_block", 1)), ""));
        recipes.add(recipe("hvdc_converter", "hvdc_converter", 1, "Modern Electrical Station", Tier.MODERN,
                List.of(Ingredient.item("rectifier", 1), Ingredient.item("inverter", 1), Ingredient.item("step_up_transformer", 2)), ""));
        recipes.add(recipe("sensor", "sensor", 1, "Modern Electrical Station", Tier.MODERN,
                List.of(Ingredient.item("circuit_board", 1), Ingredient.item("minecraft:daylight_detector", 1), Ingredient.item("minecraft:redstone", 1)), ""));
        recipes.add(recipe("wireless_charging_pad", "wireless_charging_pad", 1, "Modern Electrical Station", Tier.MODERN,
                List.of(Ingredient.item("copper_coil", 2), Ingredient.item("inverter", 1), Ingredient.item("circuit_board", 1)), ""));

        recipes.add(recipe("nuclear_reactor", "nuclear_reactor", 1, "Modern Electrical Station", Tier.MODERN,
                List.of(Ingredient.item("steam_turbine", 1), Ingredient.tag("c:ingots/uranium", 4), Ingredient.item("circuit_board", 2), Ingredient.item("iron_plate", 4)),
                "Only craftable when another mod supplies uranium or other nuclear material. Peaceful steam heat for the steam turbine. No weapons."));
        recipes.add(recipe("nuclear_control_rod", "nuclear_control_rod", 1, "Modern Electrical Station", Tier.MODERN,
                List.of(Ingredient.tag("c:ingots/uranium", 1), Ingredient.item("iron_plate", 2), Ingredient.item("circuit_board", 1)),
                "Fuel for the peaceful nuclear reactor. Needs uranium from another mod."));

        // Since 0.7.0 every conductor is its own wire. Thicker insulation for higher voltage.
        recipes.add(recipe("dc_positive_wire_lv", "dc_positive_wire_lv", 4, "Voltaic Bench", Tier.FIRST_SOURCES,
                List.of(Ingredient.item("copper_wire", 2), Ingredient.item("minecraft:paper", 1), Ingredient.item("minecraft:red_dye", 1)),
                "Thin red positive (+) wire, up to 1,000 V. Four fit in one block. DC needs a positive and a negative wire."));
        recipes.add(recipe("dc_negative_wire_lv", "dc_negative_wire_lv", 4, "Voltaic Bench", Tier.FIRST_SOURCES,
                List.of(Ingredient.item("copper_wire", 2), Ingredient.item("minecraft:paper", 1), Ingredient.item("minecraft:black_dye", 1)),
                "Thin black negative (-) wire, up to 1,000 V. Four fit in one block. DC needs a positive and a negative wire."));
        recipes.add(recipe("ac_line_1_wire_lv", "ac_line_1_wire_lv", 4, "Alternator Workbench", Tier.AC_POWER,
                List.of(Ingredient.item("insulated_copper_wire", 2), Ingredient.item("minecraft:brown_dye", 1)),
                "Thin brown L1 wire, up to 1,000 V. Four fit in one block."));
        recipes.add(recipe("ac_line_2_wire_lv", "ac_line_2_wire_lv", 4, "Alternator Workbench", Tier.AC_POWER,
                List.of(Ingredient.item("insulated_copper_wire", 2), Ingredient.item("minecraft:black_dye", 1), Ingredient.item("minecraft:white_dye", 1)),
                "Thin black L2 with a white tracer wire, up to 1,000 V. Four fit in one block."));
        recipes.add(recipe("ac_line_3_wire_lv", "ac_line_3_wire_lv", 4, "Alternator Workbench", Tier.AC_POWER,
                List.of(Ingredient.item("insulated_copper_wire", 2), Ingredient.item("minecraft:light_gray_dye", 1)),
                "Thin grey L3 wire, up to 1,000 V. Four fit in one block."));
        recipes.add(recipe("ac_neutral_wire_lv", "ac_neutral_wire_lv", 4, "Alternator Workbench", Tier.AC_POWER,
                List.of(Ingredient.item("insulated_copper_wire", 2), Ingredient.item("minecraft:blue_dye", 1)),
                "Thin blue neutral (N) wire, up to 1,000 V. Four fit in one block."));
        recipes.add(recipe("dc_positive_wire_mv", "dc_positive_wire_mv", 2, "Alternator Workbench", Tier.AC_POWER,
                List.of(Ingredient.item("rubber_insulated_wire", 2), Ingredient.item("rubber", 1), Ingredient.item("minecraft:red_dye", 1)),
                "Medium-voltage red positive (+) wire, up to 5,000 V. Two fit in one block."));
        recipes.add(recipe("dc_negative_wire_mv", "dc_negative_wire_mv", 2, "Alternator Workbench", Tier.AC_POWER,
                List.of(Ingredient.item("rubber_insulated_wire", 2), Ingredient.item("rubber", 1), Ingredient.item("minecraft:black_dye", 1)),
                "Medium-voltage black negative (-) wire, up to 5,000 V. Two fit in one block."));
        recipes.add(recipe("ac_line_1_wire_mv", "ac_line_1_wire_mv", 2, "Alternator Workbench", Tier.AC_POWER,
                List.of(Ingredient.item("rubber_insulated_wire", 2), Ingredient.item("rubber", 1), Ingredient.item("minecraft:brown_dye", 1)),
                "Medium-voltage brown L1 wire, up to 5,000 V. Two fit in one block."));
        recipes.add(recipe("ac_line_2_wire_mv", "ac_line_2_wire_mv", 2, "Alternator Workbench", Tier.AC_POWER,
                List.of(Ingredient.item("rubber_insulated_wire", 2), Ingredient.item("rubber", 1), Ingredient.item("minecraft:black_dye", 1), Ingredient.item("minecraft:white_dye", 1)),
                "Medium-voltage black L2 with a white tracer wire, up to 5,000 V. Two fit in one block."));
        recipes.add(recipe("ac_line_3_wire_mv", "ac_line_3_wire_mv", 2, "Alternator Workbench", Tier.AC_POWER,
                List.of(Ingredient.item("rubber_insulated_wire", 2), Ingredient.item("rubber", 1), Ingredient.item("minecraft:light_gray_dye", 1)),
                "Medium-voltage grey L3 wire, up to 5,000 V. Two fit in one block."));
        recipes.add(recipe("ac_neutral_wire_mv", "ac_neutral_wire_mv", 2, "Alternator Workbench", Tier.AC_POWER,
                List.of(Ingredient.item("rubber_insulated_wire", 2), Ingredient.item("rubber", 1), Ingredient.item("minecraft:blue_dye", 1)),
                "Medium-voltage blue neutral (N) wire, up to 5,000 V. Two fit in one block."));
        recipes.add(recipe("dc_positive_wire_hv", "dc_positive_wire_hv", 1, "Converter Workbench", Tier.CONVERSION,
                List.of(Ingredient.item("voltaite_wire", 1), Ingredient.item("rubber", 2), Ingredient.item("iron_plate", 1), Ingredient.item("minecraft:red_dye", 1)),
                "High-voltage red positive (+) conductor for transmission lines over 5,000 V. It fills a whole block."));
        recipes.add(recipe("dc_negative_wire_hv", "dc_negative_wire_hv", 1, "Converter Workbench", Tier.CONVERSION,
                List.of(Ingredient.item("voltaite_wire", 1), Ingredient.item("rubber", 2), Ingredient.item("iron_plate", 1), Ingredient.item("minecraft:black_dye", 1)),
                "High-voltage black negative (-) conductor for transmission lines over 5,000 V. It fills a whole block."));
        recipes.add(recipe("ac_line_1_wire_hv", "ac_line_1_wire_hv", 1, "Converter Workbench", Tier.CONVERSION,
                List.of(Ingredient.item("voltaite_wire", 1), Ingredient.item("rubber", 2), Ingredient.item("iron_plate", 1), Ingredient.item("minecraft:brown_dye", 1)),
                "High-voltage brown L1 conductor for transmission lines over 5,000 V. It fills a whole block."));
        recipes.add(recipe("ac_line_2_wire_hv", "ac_line_2_wire_hv", 1, "Converter Workbench", Tier.CONVERSION,
                List.of(Ingredient.item("voltaite_wire", 1), Ingredient.item("rubber", 2), Ingredient.item("iron_plate", 1), Ingredient.item("minecraft:black_dye", 1), Ingredient.item("minecraft:white_dye", 1)),
                "High-voltage black L2 with a white tracer conductor for transmission lines over 5,000 V. It fills a whole block."));
        recipes.add(recipe("ac_line_3_wire_hv", "ac_line_3_wire_hv", 1, "Converter Workbench", Tier.CONVERSION,
                List.of(Ingredient.item("voltaite_wire", 1), Ingredient.item("rubber", 2), Ingredient.item("iron_plate", 1), Ingredient.item("minecraft:light_gray_dye", 1)),
                "High-voltage grey L3 conductor for transmission lines over 5,000 V. It fills a whole block."));
        recipes.add(recipe("ac_neutral_wire_hv", "ac_neutral_wire_hv", 1, "Converter Workbench", Tier.CONVERSION,
                List.of(Ingredient.item("voltaite_wire", 1), Ingredient.item("rubber", 2), Ingredient.item("iron_plate", 1), Ingredient.item("minecraft:blue_dye", 1)),
                "High-voltage blue neutral (N) conductor for transmission lines over 5,000 V. It fills a whole block."));
        recipes.add(recipe("isolation_transformer", "isolation_transformer", 1, "Alternator Workbench", Tier.AC_POWER,
                List.of(Ingredient.item("copper_coil", 2), Ingredient.item("iron_plate", 2), Ingredient.item("rubber", 1)),
                "A 1:1 single-phase transformer. Feeds single-phase machines from one line and the neutral of a three-phase supply, with a small loss."));
        recipes.add(recipe("phase_converter", "phase_converter", 1, "Converter Workbench", Tier.CONVERSION,
                List.of(Ingredient.item("ac_induction_motor", 1), Ingredient.item("copper_coil", 2), Ingredient.item("circuit_board", 1)),
                "A rotary phase converter. Makes three-phase from single-phase, so three-phase motors run on a single-phase or inverter supply."));
        recipes.add(recipe("dc_dc_converter", "dc_dc_converter", 1, "Modern Electrical Station", Tier.MODERN,
                List.of(Ingredient.item("transistor", 2), Ingredient.item("diode", 1), Ingredient.item("copper_coil", 1), Ingredient.item("circuit_board", 1)),
                "A buck-boost converter. Holds DC at 12, 24, 48, 120, or 240 V. Right-click it with the engineer's hammer to pick the voltage."));
        return List.copyOf(recipes);
    }

    private static RecipeSpec recipe(String id, String result, int count, String station, Tier tier, List<Ingredient> ingredients, String note) {
        return new RecipeSpec(id, result, count, station, tier, ingredients, false, note);
    }

    private static RecipeSpec alt(String id, String result, int count, String station, Tier tier, List<Ingredient> ingredients, String note) {
        return new RecipeSpec(id, result, count, station, tier, ingredients, true, note);
    }

    public static List<RecipeSpec> forStation(String station) {
        return RECIPES.stream().filter(recipe -> recipe.station().equals(station)).toList();
    }
}
