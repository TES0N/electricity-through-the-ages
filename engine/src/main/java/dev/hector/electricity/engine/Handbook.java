package dev.hector.electricity.engine;

import java.util.ArrayList;
import java.util.List;

/** Text of the Electrician's Handbook: training, minerals, recipes, batteries, and generators. */
public final class Handbook {
    private Handbook() {
    }

    /**
     * One handbook page. {@code widget} names an extra view the screen draws under the text: "progress" for the
     * tier ladder, "depths" for the ore depth chart, "recipes:N" for tier N's recipe cards, and "structure:ID" for
     * a 3D build guide from {@link Structures}. Empty means text only.
     */
    public record Page(String title, List<String> lines, String section, String icon, List<String> diagram, String widget) {
        public Page(String title, List<String> lines, String section, String icon, List<String> diagram) {
            this(title, lines, section, icon, diagram, "");
        }

        public Page(String title, List<String> lines) {
            this(title, lines, sectionOf(title), iconOf(title), List.of(), "");
        }

        public Page withWidget(String widget) {
            return new Page(title, lines, section, icon, diagram, widget);
        }

        /** The build guide id when this page has one, or an empty string. */
        public String structure() {
            return widget.startsWith("structure:") ? widget.substring("structure:".length()) : "";
        }
    }

    public static final List<String> SECTIONS = List.of("Progression", "Ore & Crafting", "Multiblocks", "Generators & Power");

    public static List<Page> pages(int electricityLevel) {
        List<Page> pages = new ArrayList<>();
        pages.add(new Page("Electrician's Handbook", List.of(
                "Electricity level: " + electricityLevel,
                "Next tier: " + nextTierLine(electricityLevel),
                "This book lists what to collect, how electricity works, and where the mod's minerals are found.",
                "You earn electricity points by crafting at stations, placing new machines for the first time, and keeping machines running. Points raise your level, and each level unlocks the next station.",
                "Use the chapters on the left, the arrow keys, or the search box to move around. Multiblock pages have a 3D guide that builds the machine layer by layer."
        )).withWidget("progress"));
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
                "Do not exceed a wire's current rating. An overloaded network stops until you remove some load.",
                "Run every wire a machine needs: positive and negative for DC, a line and the neutral for single-phase, three lines for three-phase.",
                "A transformer is for AC only. Use a rectifier to turn AC into DC, and an inverter to turn DC into AC.",
                "Conversion loses about 8 percent of the power."
        )));
        pages.add(new Page("Wires and polarity", List.of(
                "Every conductor is its own wire. A circuit only closes when all of its wires reach the machine.",
                "DC needs two wires: red positive (+) and black negative (-). A DC machine with only one of them gets no power.",
                "Single-phase AC needs a line (brown L1, black L2, or grey L3) and the blue neutral (N). Two lines without the neutral also work, line to line.",
                "Three-phase AC needs L1, L2, and L3. With the neutral it runs as wye (star), without it as delta. With one line missing it runs on two phases at reduced power.",
                "Several wires share one block. Each wire joins only the same wire in the same lane of the next block, so wires side by side never short.",
                "Right-click with a wire to add it. Wire cutters, or sneaking with an empty hand, take one wire back out. Breaking the block drops them all.",
                "Old cables from 0.6 still work as legacy bundled cables. Breaking one gives back the separate wires."
        )).withWidget("wires"));
        pages.add(new Page("Wire thickness", List.of(
                "Thicker insulation stands more voltage, so thicker wire takes more room.",
                "Low voltage, up to 1,000 V: thin. Four wires fit in one block. From the first sources and DC age.",
                "Medium voltage, up to 5,000 V: thicker. Two fit in one block. From the AC age, for generator and factory lines.",
                "High voltage, over 5,000 V: the thickest. One fills a block. From the conversion age, for step-up transmission and HVDC.",
                "A wire on a line above its rating fails, and its network stops until you swap in thicker wire.",
                "Thicker wire also carries more current and loses less power over distance."
        )).withWidget("wires"));
        pages.add(new Page("Power conversion", List.of(
                "Step-up transformer, three-phase: raises the line voltage. The engineer's hammer picks 1:2, 1:5, or 1:10. Higher ratios lose less over distance but need thicker wire.",
                "Step-down transformer and AC distribution panel: three-phase down to single-phase for homes.",
                "Isolation transformer, single-phase: a 1:1 transformer that feeds single-phase machines from one line and the neutral.",
                "Phase converter: makes three-phase from single-phase, so three-phase motors run on an inverter or single-phase supply.",
                "Rectifier: single-phase AC to DC. Inverter: DC to single-phase AC. Rotary converter: either way, less efficiently.",
                "DC-DC converter: holds DC at 12, 24, 48, 120, or 240 V. The engineer's hammer picks the voltage.",
                "HVDC converter: bridges a three-phase line and DC. Each conversion loses about 8 percent."
        ), "Generators & Power", "step_up_transformer", List.of()).withWidget("generators"));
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
        minerals.add("Deepslate starts at Y 0. Voltaite is most common from Y 0 to Y 16, so a branch mine at Y 8 finds both forms.");
        pages.add(new Page("Where to find minerals", minerals).withWidget("depths"));
        pages.add(new Page("From ore to usable metal", List.of(
                "Craft the handbook from a book, a copper ingot, and paper.",
                "Mine voltaite, Y -32 to Y 48, or deepslate voltaite, Y -59 to Y 0. Iron pickaxe drops raw voltaite.",
                "Smelt or blast raw voltaite, ore, or dust into one ingot. A powered ore crusher makes two dust, then two ingots.",
                "Use an engineer's hammer: one ingot to one plate. Wire cutters: one plate to two wires.",
                "Voltaic Bench: one ingot to two plates, one plate to three wires.",
                "Wires become coils for stations, batteries, and generators."
        )));

        pages.add(new Page("Machines that do work", List.of(
                "Right-click a powered ore crusher with ore. It crushes one at a time.",
                "Put a running motor against the crusher to crush more at once: 8 with a DC motor, 16 with a universal motor, 32 with an AC induction motor.",
                "Right-click a powered electric furnace with anything a normal furnace can smelt, including items from other mods. It smelts up to " + Smelting.BATCH + " at a time.",
                "Hoppers can feed the crusher and the furnace from any side. A hopper underneath takes the result out. Right-click with an empty hand to see the slots.",
                "Arc lamps and street lights shine while they have power.",
                "A DC distribution box anywhere on a DC network holds it at 120 V and gives each DC machine the voltage it needs. Use one to run machines from 24 V and 48 V batteries.",
                "An electric bell rings for as long as it has 12 V DC. Put a knife switch in line to ring it by hand.",
                "Machines share the power. If each one gets less than half of what it needs, they all stop with Not enough power."
        ), "Generators & Power", "electric_furnace", List.of()));
        pages.add(new Page("Switches, fuses, and breakers", List.of(
                "Put these in line with the wires, so that all the power passes through them.",
                "Knife switch, DC: right-click to open or close it.",
                "Simple fuse, DC: blows above " + (int) Protection.ratedAmps("simple_fuse") + " A. Early fuse, DC: blows above " + (int) Protection.ratedAmps("early_fuse") + " A.",
                "Repair a blown fuse by right-clicking it with copper wire.",
                "Circuit breaker, three-phase: trips above " + (int) Protection.ratedAmps("circuit_breaker") + " A. Right-click to reset it.",
                "Surge protector, three-phase: trips when a machine on its network gets too much voltage.",
                "An open device cuts off only its own branch. The rest of the network keeps running."
        ), "Generators & Power", "simple_fuse", List.of()));
        pages.add(new Page("Regulators, controllers, and sensors", List.of(
                "One of each is enough for a whole network. They use no power.",
                "Voltage regulator, three-phase: holds AC machines at their rated voltage when the supply is between half and one and a half times that. Use it at the end of a long line. A larger difference needs a transformer.",
                "Grid controller, three-phase: when there is too little power or too much current, it switches off the biggest machines first, so the others keep running. They come back when there is enough power.",
                "Sensor, DC: gives a redstone signal for the charge of all cells and batteries on its network, from 0 when empty to 15 when full.",
                "Without a cell or battery, the sensor gives 15 while its network has DC power."
        ), "Generators & Power", "sensor", List.of()));
        pages.add(new Page("Portable power", List.of(
                "A portable battery carries 50 Wh. Right-click a battery or cell with it to move the energy across.",
                "A charging station stores energy from a 120 V DC supply. Right-click it with a portable battery to refill.",
                "A wireless charging pad refills a portable battery carried by the nearest player within 4 blocks.",
                "Voltaic piles, galvanic cells, and Daniell cells run down as they are used. Right-click one with a voltaite plate to renew it."
        ), "Generators & Power", "portable_battery", List.of()));
        pages.add(new Page("Generator fuel", FuelTable.handbookLines(), "Generators & Power", "steam_dynamo", List.of()));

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
            pages.add(new Page(familyName(family) + " generators", lines).withWidget("generators"));
        }

        pages.add(new Page("Building multiblocks", List.of(
                "Large generators are built from several blocks around one controller block.",
                "Open a machine's page and press Show me how to build. The guide drops the blocks in one layer at a time. Drag to turn it, scroll to zoom, and hover a block to see what it is.",
                "In your inventory, hover a controller or frame block and press G to open its guide.",
                "Directions matter: the front row faces north and the back row goes on the south side. The compass in the guide shows north.",
                "When the last block is in place, sparks fly and the controller says it is assembled. Right-click the controller, or use an Engineer's Hammer, to see what is missing."
        ), "Multiblocks", "engineers_hammer", List.of(), ""));
        pages.add(structurePage("Steam turbine multiblock", Structures.guide("steam_turbine"), List.of(
                "Steam Turbine multiblock, 3 by 2 by 2.",
                "Bottom: firebox, turbine, firebox / casing, coil, casing.",
                "Top: exhaust, coil, exhaust / casing, coil, casing."
        )));
        pages.add(structurePage("Combustion generator multiblock", Structures.guide("combustion_generator"), List.of(
                "Diesel, gas-engine, modern combustion, and modern gas generators use the same 3 by 2 by 2 frame.",
                "Bottom layer: Radiator Vent, controller, Radiator Vent, then Steel Machine Casing, Engine Block, Steel Machine Casing.",
                "Top layer: Exhaust Pipe, Copper Coil Block, Exhaust Pipe, then Steel Machine Casing, Copper Coil Block, Steel Machine Casing.",
                "The controller burns fuel only after the frame is assembled. See Generator fuel."
        )));
        pages.add(structurePage("Industrial wind turbine", Structures.guide("modern_wind_turbine"), List.of(
                "The Modern Wind Turbine is the hub. Place five Steel Tower Posts directly below it.",
                "The hub needs clear sky. Output rises with altitude.",
                "Early windmill dynamos and wind alternators stay single blocks."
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
            pages.add(new Page("Tier " + tier.number() + " recipes: " + tier.title(), lines).withWidget("recipes:" + tier.number()));
        }
        return pages;
    }

    private static Page structurePage(String title, Structures.Guide guide, List<String> intro) {
        List<String> lines = new ArrayList<>(intro);
        lines.add("Size: " + guide.width() + " wide, " + guide.height() + " tall, " + guide.depth() + " deep. " + guide.parts().size() + " blocks.");
        StringBuilder bill = new StringBuilder("You need: ");
        int n = 0;
        for (var entry : guide.billOfMaterials().entrySet()) {
            bill.append(n++ > 0 ? ", " : "").append(entry.getValue()).append(' ').append(Structures.plural(Structures.pretty(entry.getKey()), entry.getValue()));
        }
        lines.add(bill + ".");
        lines.addAll(guide.notes());
        if (!guide.requirement().isEmpty()) {
            lines.add(guide.requirement());
        }
        lines.add("Right-click or use an Engineer's Hammer to check the structure.");
        return new Page(title, List.copyOf(lines), "Multiblocks", guide.controllers().getFirst(), Structures.diagram(guide), "structure:" + guide.id());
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
                || title.contains("Wires") || title.contains("Wire thickness")) {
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
        if (title.contains("Wire thickness")) {
            return "ac_line_1_wire_hv";
        }
        if (title.contains("Wires")) {
            return "dc_positive_wire_lv";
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
