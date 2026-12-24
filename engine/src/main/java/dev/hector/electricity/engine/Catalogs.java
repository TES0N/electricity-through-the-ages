package dev.hector.electricity.engine;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class Catalogs {
    private Catalogs() {
    }

    public static final List<Mineral> MINERALS = List.of(
            new Mineral(
                    "voltaite_ore",
                    "Voltaite ore",
                    -32,
                    48,
                    0,
                    16,
                    "Medium veins of 4 to 8 blocks in Overworld stone. Needs an iron pickaxe or better."
            ),
            new Mineral(
                    "deepslate_voltaite_ore",
                    "Deepslate voltaite ore",
                    -59,
                    0,
                    -32,
                    0,
                    "The deepslate form of the same ore. It drops the same raw voltaite."
            )
    );

    /**
     * Historical batteries. Capacity is in watt-hours of game storage.
     * Each entry after the first names the battery that must be crafted first.
     */
    public static final List<BatterySpec> BATTERIES = List.of(
            new BatterySpec("voltaic_pile", "Voltaic pile", 1800, Tier.FIRST_SOURCES, null, 40, 12, false,
                    "Volta's stack of copper and zinc discs. The first steady DC source. It slowly wears out."),
            new BatterySpec("galvanic_cell", "Galvanic cell", 1800, Tier.FIRST_SOURCES, "voltaic_pile", 120, 12, false,
                    "A single longer-lasting cell made from a voltaic pile."),
            new BatterySpec("daniell_cell", "Daniell cell", 1836, Tier.EARLY_DC, "galvanic_cell", 400, 12, false,
                    "John Frederic Daniell's steadier cell, used by early telegraphs."),
            new BatterySpec("lead_acid_battery", "Lead-acid battery", 1859, Tier.EARLY_DC, "daniell_cell", 2000, 24, true,
                    "Gaston Planté's rechargeable battery. The first practical way to store DC."),
            new BatterySpec("nickel_iron_battery", "Nickel-iron battery", 1901, Tier.AC_POWER, "lead_acid_battery", 4500, 24, true,
                    "Edison's rugged alkaline battery."),
            new BatterySpec("nickel_cadmium_battery", "Nickel-cadmium battery", 1899, Tier.CONVERSION, "nickel_iron_battery", 8000, 24, true,
                    "A sealed rechargeable cell used through the twentieth century."),
            new BatterySpec("nickel_metal_hydride_battery", "Nickel-metal hydride battery", 1967, Tier.CONVERSION, "nickel_cadmium_battery", 12000, 48, true,
                    "Higher capacity than nickel-cadmium, without cadmium."),
            new BatterySpec("lithium_ion_battery", "Lithium-ion battery", 1991, Tier.MODERN, "nickel_metal_hydride_battery", 25000, 48, true,
                    "The modern rechargeable cell used in electronics and vehicles."),
            new BatterySpec("lithium_iron_phosphate_bank", "Lithium iron phosphate bank", 1996, Tier.MODERN, "lithium_ion_battery", 60000, 48, true,
                    "A safer lithium bank for storing grid power.")
    );

    public static final List<GeneratorSpec> GENERATORS = List.of(
            // Steam
            gen("steam_dynamo", "Steam dynamo", "steam", 1, 1882, Tier.EARLY_DC, null, CurrentKind.DC, 120, 800,
                    "Coal or wood boils water and turns a DC dynamo."),
            gen("compound_steam_dynamo", "Compound steam dynamo", "steam", 2, 1890, Tier.AC_POWER, "steam_dynamo", CurrentKind.DC, 240, 2500,
                    "A larger steam engine driving a stronger DC dynamo."),
            gen("steam_turbine", "Steam turbine", "steam", 3, 1884, Tier.MODERN, "compound_steam_dynamo", CurrentKind.AC, 1000, 8000,
                    "High-speed steam drives an AC turbine generator."),

            // Wind
            gen("windmill_dynamo", "Windmill dynamo", "wind", 1, 1887, Tier.EARLY_DC, null, CurrentKind.DC, 48, 200,
                    "An early windmill turning a small DC dynamo. Output follows the wind."),
            gen("wind_alternator", "Wind alternator", "wind", 2, 1891, Tier.AC_POWER, "windmill_dynamo", CurrentKind.AC, 240, 1200,
                    "A taller windmill driving an alternator."),
            gen("modern_wind_turbine", "Modern wind turbine", "wind", 3, 1980, Tier.MODERN, "wind_alternator", CurrentKind.AC, 1000, 4000,
                    "A modern AC wind turbine. It needs open sky."),

            // Solar
            gen("selenium_solar_cell", "Selenium solar cell", "solar", 1, 1883, Tier.AC_POWER, null, CurrentKind.DC, 12, 40,
                    "Charles Fritts's early selenium cell. Weak DC, only in daylight."),
            gen("silicon_solar_panel", "Silicon solar panel", "solar", 2, 1954, Tier.CONVERSION, "selenium_solar_cell", CurrentKind.DC, 48, 200,
                    "The first practical silicon photovoltaic panel."),
            gen("modern_solar_panel", "Modern solar panel", "solar", 3, 2000, Tier.MODERN, "silicon_solar_panel", CurrentKind.DC, 120, 600,
                    "A modern DC panel. Pair it with an inverter for AC grids."),
            gen("high_efficiency_solar_array", "High-efficiency solar array", "solar", 4, 2015, Tier.MODERN, "modern_solar_panel", CurrentKind.DC, 120, 1500,
                    "Several modern panels on one frame."),

            // Gas
            gen("early_gas_generator", "Early gas generator", "gas", 1, 1860, Tier.AC_POWER, null, CurrentKind.DC, 120, 600,
                    "A gas engine from the Lenoir era turning a dynamo."),
            gen("gas_engine_generator", "Gas engine generator", "gas", 2, 1920, Tier.CONVERSION, "early_gas_generator", CurrentKind.AC, 240, 2200,
                    "A steadier gas engine driving an alternator."),
            gen("modern_gas_generator", "Modern gas generator", "gas", 3, 1990, Tier.MODERN, "gas_engine_generator", CurrentKind.AC, 1000, 6000,
                    "A modern natural-gas generator set."),

            // Combustion
            gen("early_combustion_generator", "Early combustion generator", "combustion", 1, 1890, Tier.AC_POWER, null, CurrentKind.DC, 120, 700,
                    "An early gasoline engine turning a DC dynamo."),
            gen("diesel_generator", "Diesel generator", "combustion", 2, 1925, Tier.CONVERSION, "early_combustion_generator", CurrentKind.AC, 240, 2800,
                    "A diesel engine driving an alternator."),
            gen("modern_combustion_generator", "Modern combustion generator", "combustion", 3, 2000, Tier.MODERN, "diesel_generator", CurrentKind.AC, 1000, 7000,
                    "A modern enclosed combustion generator."),

            // Turbines
            gen("water_wheel_dynamo", "Water wheel dynamo", "turbine", 1, 1882, Tier.EARLY_DC, null, CurrentKind.DC, 120, 500,
                    "Flowing water turns a wheel and a DC dynamo."),
            gen("water_turbine", "Water turbine", "turbine", 2, 1895, Tier.AC_POWER, "water_wheel_dynamo", CurrentKind.AC, 1000, 3500,
                    "A water turbine driving an alternator, in the spirit of Niagara."),
            gen("gas_turbine", "Gas turbine", "turbine", 3, 1939, Tier.CONVERSION, "water_turbine", CurrentKind.AC, 1000, 6500,
                    "Burned gas spins a turbine and an alternator."),
            gen("combined_cycle_turbine", "Combined-cycle turbine", "turbine", 4, 1960, Tier.MODERN, "gas_turbine", CurrentKind.AC, 10000, 12000,
                    "A gas turbine whose waste heat raises steam for a second turbine."),

            // Other early sources named in the design
            gen("hand_crank_generator", "Hand-crank generator", "hand", 1, 1832, Tier.EARLY_DC, null, CurrentKind.DC, 24, 40,
                    "A hand crank for early experiments. It only produces while cranked."),
            gen("alternator", "Alternator", "alternator", 1, 1886, Tier.AC_POWER, null, CurrentKind.AC, 240, 2000,
                    "The Tier 3 AC source, driven by steam, water, or a windmill.")
    );

    public static final List<String> NUCLEAR_MOD_IDS = List.of(
            "mekanism",
            "mekanismgenerators",
            "biggerreactors",
            "nuclearcraft",
            "nuclearcraft_neoteric",
            "createnuclear",
            "create_new_age",
            "oritech",
            "techreborn",
            "modern_industrialization",
            "powah",
            "reactorcraft"
    );

    private static GeneratorSpec gen(
            String id, String name, String family, int familyTier, int year, Tier tier, String previous,
            CurrentKind kind, double voltage, double watts, String history
    ) {
        return new GeneratorSpec(id, name, family, familyTier, year, tier, previous, kind, voltage, watts, history);
    }

    private static final Map<String, GeneratorSpec> GENERATOR_BY_ID =
            GENERATORS.stream().collect(Collectors.toMap(GeneratorSpec::id, Function.identity()));
    private static final Map<String, BatterySpec> BATTERY_BY_ID =
            BATTERIES.stream().collect(Collectors.toMap(BatterySpec::id, Function.identity()));

    /** The generator with this id, or null. */
    public static GeneratorSpec findGenerator(String id) {
        return GENERATOR_BY_ID.get(id);
    }

    /** The battery or cell with this id, or null. */
    public static BatterySpec findBattery(String id) {
        return BATTERY_BY_ID.get(id);
    }

    public static BatterySpec battery(String id) {
        return BATTERIES.stream().filter(b -> b.id().equals(id)).findFirst().orElseThrow();
    }

    public static GeneratorSpec generator(String id) {
        return GENERATORS.stream().filter(g -> g.id().equals(id)).findFirst().orElseThrow();
    }
}
