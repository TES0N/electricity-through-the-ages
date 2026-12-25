package dev.hector.electricity.engine;

import java.util.ArrayList;
import java.util.List;

/** What each kind of generator burns, and for how many ticks. */
public final class FuelTable {
    private FuelTable() {
    }

    /** The count in the ingredient is always one. */
    public record Fuel(Ingredient item, String name, int ticks) {
    }

    private static final List<Fuel> STEAM = List.of(
            item("minecraft:coal", "Coal", 200),
            item("minecraft:charcoal", "Charcoal", 200),
            item("minecraft:coal_block", "Block of coal", 1600),
            tag("minecraft:logs", "Any log", 60),
            tag("minecraft:planks", "Any planks", 20)
    );

    /** Early gas engines ran on town gas, which was made from coal. */
    private static final List<Fuel> GAS = List.of(
            item("minecraft:coal", "Coal, as town gas", 200),
            item("minecraft:charcoal", "Charcoal, as producer gas", 200),
            item("minecraft:coal_block", "Block of coal, as town gas", 1600),
            item("minecraft:rotten_flesh", "Rotten flesh, as biogas", 60),
            item("minecraft:blaze_powder", "Blaze powder", 600)
    );

    /** Early engines ran on alcohol, and Rudolf Diesel's ran on seed oil. Coal still works, at half value. */
    private static final List<Fuel> COMBUSTION = List.of(
            item("minecraft:sugar", "Sugar, as alcohol", 120),
            item("minecraft:pumpkin_seeds", "Pumpkin seeds, as oil", 60),
            item("minecraft:melon_seeds", "Melon seeds, as oil", 60),
            item("minecraft:beetroot_seeds", "Beetroot seeds, as oil", 60),
            item("minecraft:blaze_powder", "Blaze powder", 600),
            item("minecraft:coal", "Coal, a poor fuel here", 100),
            item("minecraft:charcoal", "Charcoal, a poor fuel here", 100),
            item("minecraft:coal_block", "Block of coal, a poor fuel here", 800)
    );

    public static List<Fuel> fuelsFor(String machineId) {
        if (machineId.contains("steam")) {
            return STEAM;
        }
        if (machineId.contains("diesel") || machineId.contains("combustion")) {
            return COMBUSTION;
        }
        if (machineId.contains("gas") || machineId.equals("combined_cycle_turbine")) {
            return GAS;
        }
        return List.of();
    }

    public static List<String> handbookLines() {
        List<String> lines = new ArrayList<>();
        lines.add("Right-click a generator with fuel in hand. Each family burns something different.");
        lines.add("Or fill its fuel slot: right-click with an empty hand, or point a hopper at it. It lights the next item when the last one burns out.");
        lines.add("Steam: " + describe(STEAM));
        lines.add("Gas engines and gas turbines: " + describe(GAS));
        lines.add("Combustion and diesel: " + describe(COMBUSTION));
        lines.add("A generator saves its fuel while no machine or battery takes its power.");
        return lines;
    }

    private static String describe(List<Fuel> fuels) {
        return String.join("; ", fuels.stream().map(fuel -> fuel.name() + " " + fuel.ticks() / 20 + " s").toList()) + ".";
    }

    private static Fuel item(String id, String name, int ticks) {
        return new Fuel(Ingredient.item(id, 1), name, ticks);
    }

    private static Fuel tag(String id, String name, int ticks) {
        return new Fuel(Ingredient.tag(id, 1), name, ticks);
    }
}
