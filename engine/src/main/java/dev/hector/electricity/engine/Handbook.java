package dev.hector.electricity.engine;

import java.util.ArrayList;
import java.util.List;

/** Text of the Electrician's Handbook: training, minerals, recipes, batteries, and generators. */
public final class Handbook {
    private Handbook() {
    }

    public record Page(String title, List<String> lines, String section, String icon, List<String> diagram) {
        public Page(String title, List<String> lines) {
            this(title, lines, sectionOf(title), iconOf(title), List.of());
        }
    }

    public static final List<String> SECTIONS = List.of("Progression", "Ore & Crafting", "Multiblocks", "Generators & Power");

    public static List<Page> pages(int electricityLevel) {
        List<Page> pages = new ArrayList<>();
        pages.add(new Page("Electrician's Handbook", List.of(
                "Electricity level: " + electricityLevel,
                "Next tier: " + nextTierLine(electricityLevel),
                "This book lists what to collect, how electricity works, and where the mod's minerals are found."
        )));
        pages.add(new Page("Direct current", List.of(
                "DC, direct current, flows steadily in one direction.",
                "Piles, batteries, solar panels, and dynamos make DC.",
                "DC is good for short distances and for storage.",
                "Low-voltage DC loses a noticeable share of its power within a few dozen blocks."
        )));
        pages.add(new Page("Alternating current", List.of(
                "AC, alternating current, switches direction many times a second.",
                "Alternators and wind turbines make AC.",
                "This world uses 60 Hz everywhere.",
                "Transformers raise or lower AC voltage. They cannot make DC."
        )));
        pages.add(new Page("Voltage, current, resistance", List.of(
                "Voltage is the push behind the current, measured in volts.",
                "Current is how much electricity flows, measured in amps.",
                "Resistance holds the current back. Longer, thinner, or weaker wire has more resistance.",
                "Power in watts equals voltage times current.",
                "Loss grows with current and distance. Raising voltage lowers the current, so less power is lost."
        )));
        pages.add(new Page("Safe use", List.of(
                "Match the machine to DC or AC. The wrong type makes it stop or run badly.",
                "Too little voltage makes a machine slow. Too much voltage can damage it.",
                "Do not exceed a wire's current rating. Fuses and breakers cut the circuit before it burns.",
                "Use the cable that matches the machine port. DC, single-phase, and three-phase cables never join each other.",
                "A transformer is for AC only. Use a rectifier to turn AC into DC, and an inverter to turn DC into AC.",
                "Conversion loses about 8 percent of the power."
        )));
        pages.add(new Page("Cables and phases", List.of(
                "DC cable has two conductors, positive and negative. Use it for piles, batteries, dynamos, and DC machines.",
                "AC single-phase cable is the household cable. Street lights and most single-phase machines use it.",
                "AC three-phase cable has three conductors. Alternators, industrial generators, and transmission lines use it.",
                "Tesla and Westinghouse made three-phase practical. A step-down transformer or AC distribution panel steps three-phase down to single-phase for homes.",
                "A rectifier turns single-phase AC into DC. An inverter turns DC into single-phase AC. An HVDC converter bridges three-phase and DC.",
                "A newly placed cable is a straight run. It opens another side only when a matching cable or machine port touches that side."
        )));
        pages.add(new Page("Voltage levels", List.of(
                "Low voltage: up to 120 V. Piles, batteries, lamps, motors, household machines.",
                "Medium voltage: about 1,000 V. Local AC distribution and factory lines.",
                "High voltage: about 10,000 V. Long-distance transmission on pylons."
        )));

        List<String> minerals = new ArrayList<>();
        for (Mineral mineral : Catalogs.MINERALS) {
            minerals.add(mineral.depthLine());
        }
        minerals.add("Rubber in this version is smelted from a slimeball. A rubber tree is planned for a later version.");
        pages.add(new Page("Where to find minerals", minerals));
        pages.add(new Page("From ore to usable metal", List.of(
                "Craft the handbook from a book, a copper ingot, and paper.",
                "Mine voltaite, Y -32 to Y 48, or deepslate voltaite, Y -59 to Y 0. Iron pickaxe drops raw voltaite.",
                "Smelt or blast raw voltaite, ore, or dust into one ingot. A powered ore crusher makes two dust, then two ingots.",
                "Use an engineer's hammer: one ingot to one plate. Wire cutters: one plate to two wires.",
                "Voltaic Bench: one ingot to two plates, one plate to three wires.",
                "Wires become coils for stations, batteries, and generators."
        )));

        List<String> batteries = new ArrayList<>();
        for (BatterySpec battery : Catalogs.BATTERIES) {
            batteries.add(battery.capacityLine());
        }
        pages.add(new Page("Batteries and capacity", batteries));

        for (String family : List.of("steam", "wind", "solar", "gas", "combustion", "turbine")) {
            List<String> lines = new ArrayList<>();
            for (GeneratorSpec generator : Catalogs.GENERATORS) {
                if (generator.family().equals(family)) {
                    lines.add(generator.outputLine());
                    lines.add(generator.history());
                }
            }
            pages.add(new Page(familyName(family) + " generators", lines));
        }

        pages.add(new Page("Steam turbine multiblock", List.of(
                "Steam Turbine multiblock, 3 by 2 by 2.",
                "Bottom: firebox, turbine, firebox / casing, coil, casing.",
                "Top: exhaust, coil, exhaust / casing, coil, casing.",
                "F firebox, C turbine, S casing, K coil, E exhaust."
        ), "Multiblocks", "steam_turbine", List.of(
                "FCF",
                "SKS",
                "EKE",
                "SKS"
        )));
        pages.add(new Page("Combustion generator multiblock", List.of(
                "Diesel, gas-engine, modern combustion, and modern gas generators use the same 3 by 2 by 2 frame.",
                "Bottom layer: Radiator Vent, controller, Radiator Vent, then Steel Machine Casing, Engine Block, Steel Machine Casing.",
                "Top layer: Exhaust Pipe, Copper Coil Block, Exhaust Pipe, then Steel Machine Casing, Copper Coil Block, Steel Machine Casing.",
                "The controller burns coal, charcoal, or a coal block only after the frame is assembled.",
                "Right-click or use an Engineer's Hammer to check the structure.",
                "R radiator, D controller, S casing, E engine, P pipe, K coil."
        ), "Multiblocks", "diesel_generator", List.of(
                "RDR",
                "SES",
                "PKP",
                "SKS"
        )));
        pages.add(new Page("Industrial wind turbine", List.of(
                "The Modern Wind Turbine is the hub. Place five Steel Tower Posts directly below it.",
                "The hub needs clear sky. Output rises with altitude.",
                "Right-click the hub, or use an Engineer's Hammer, to see whether the tower is complete.",
                "Early windmill dynamos and wind alternators stay single blocks."
        ), "Multiblocks", "modern_wind_turbine", List.of(
                "H",
                "P",
                "P",
                "P",
                "P",
                "P"
        )));
        pages.add(new Page("Nuclear power", List.of(
                "This mod has no nuclear material of its own.",
                "If another installed mod adds uranium or a known nuclear mod is loaded, a peaceful reactor can be crafted.",
                "The reactor makes heat for a steam turbine. It does not explode and it is not a weapon.",
                "Without that other mod, the reactor recipe stays hidden and the rest of this mod still works."
        )));

        for (Tier tier : Tier.values()) {
            List<String> lines = new ArrayList<>();
            lines.add("Station: " + tier.stationName() + ". Needs Electricity level " + tier.requiredLevel() + ".");
            for (RecipeSpec recipe : RecipeCatalog.RECIPES) {
                if (recipe.tier() == tier) {
                    lines.add(recipe.resultCount() + " " + recipe.resultId() + " at " + recipe.station() + ": " + recipe.materialsLine()
                            + (recipe.alternate() ? " (alternate, costs more)" : ""));
                }
            }
            pages.add(new Page("Tier " + tier.number() + " recipes: " + tier.title(), lines));
        }
        return pages;
    }

    public static String nextTierLine(int level) {
        for (Tier tier : Tier.values()) {
            if (level < tier.requiredLevel()) {
                return tier.stationName() + " at level " + tier.requiredLevel();
            }
        }
        return "All tiers unlocked";
    }

    private static String sectionOf(String title) {
        if (title.contains("multiblock") || title.contains("Industrial wind") || title.contains("Multiblock")) {
            return "Multiblocks";
        }
        if (title.contains("mineral") || title.contains("ore") || title.contains("recipes") || title.contains("Ore")) {
            return "Ore & Crafting";
        }
        if (title.contains("Batter") || title.contains("generator") || title.contains("Nuclear") || title.contains("nuclear")
                || title.contains("Cables") || title.contains("phases")) {
            return "Generators & Power";
        }
        return "Progression";
    }

    private static String iconOf(String title) {
        if (title.contains("Steam turbine")) {
            return "steam_turbine";
        }
        if (title.contains("Combustion")) {
            return "diesel_generator";
        }
        if (title.contains("wind")) {
            return "modern_wind_turbine";
        }
        if (title.contains("ore") || title.contains("mineral")) {
            return "raw_voltaite";
        }
        if (title.contains("Cables") || title.contains("phases")) {
            return "dc_cable";
        }
        if (title.contains("Batter")) {
            return "lead_acid_battery";
        }
        if (title.contains("Steam")) {
            return "steam_dynamo";
        }
        if (title.contains("Solar")) {
            return "silicon_solar_panel";
        }
        return "electrician_handbook";
    }

    private static String familyName(String family) {
        return switch (family) {
            case "steam" -> "Steam";
            case "wind" -> "Wind";
            case "solar" -> "Solar";
            case "gas" -> "Gas";
            case "combustion" -> "Combustion";
            case "turbine" -> "Turbine";
            default -> family;
        };
    }
}
