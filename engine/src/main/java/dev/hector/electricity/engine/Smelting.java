package dev.hector.electricity.engine;

import java.util.Map;

/** What the electric furnace can smelt. An id without a namespace belongs to this mod. */
public final class Smelting {
    /** Items smelted by one use. */
    public static final int BATCH = 8;
    /** Ticks between uses. */
    public static final int COOLDOWN_TICKS = 40;

    private Smelting() {
    }

    public static final Map<String, String> RESULTS = Map.ofEntries(
            Map.entry("raw_voltaite", "voltaite_ingot"),
            Map.entry("voltaite_dust", "voltaite_ingot"),
            Map.entry("voltaite_ore", "voltaite_ingot"),
            Map.entry("deepslate_voltaite_ore", "voltaite_ingot"),
            Map.entry("minecraft:slime_ball", "rubber"),
            Map.entry("minecraft:raw_iron", "minecraft:iron_ingot"),
            Map.entry("minecraft:iron_ore", "minecraft:iron_ingot"),
            Map.entry("minecraft:deepslate_iron_ore", "minecraft:iron_ingot"),
            Map.entry("minecraft:raw_copper", "minecraft:copper_ingot"),
            Map.entry("minecraft:copper_ore", "minecraft:copper_ingot"),
            Map.entry("minecraft:deepslate_copper_ore", "minecraft:copper_ingot"),
            Map.entry("minecraft:raw_gold", "minecraft:gold_ingot"),
            Map.entry("minecraft:gold_ore", "minecraft:gold_ingot"),
            Map.entry("minecraft:deepslate_gold_ore", "minecraft:gold_ingot"),
            Map.entry("minecraft:nether_gold_ore", "minecraft:gold_ingot"),
            Map.entry("minecraft:ancient_debris", "minecraft:netherite_scrap"),
            Map.entry("minecraft:sand", "minecraft:glass"),
            Map.entry("minecraft:red_sand", "minecraft:glass"),
            Map.entry("minecraft:cobblestone", "minecraft:stone"),
            Map.entry("minecraft:stone", "minecraft:smooth_stone"),
            Map.entry("minecraft:cobbled_deepslate", "minecraft:deepslate"),
            Map.entry("minecraft:clay_ball", "minecraft:brick"),
            Map.entry("minecraft:clay", "minecraft:terracotta"),
            Map.entry("minecraft:netherrack", "minecraft:nether_brick"),
            Map.entry("minecraft:cactus", "minecraft:green_dye"),
            Map.entry("minecraft:kelp", "minecraft:dried_kelp"),
            Map.entry("minecraft:potato", "minecraft:baked_potato"),
            Map.entry("minecraft:beef", "minecraft:cooked_beef"),
            Map.entry("minecraft:porkchop", "minecraft:cooked_porkchop"),
            Map.entry("minecraft:chicken", "minecraft:cooked_chicken"),
            Map.entry("minecraft:mutton", "minecraft:cooked_mutton"),
            Map.entry("minecraft:rabbit", "minecraft:cooked_rabbit"),
            Map.entry("minecraft:cod", "minecraft:cooked_cod"),
            Map.entry("minecraft:salmon", "minecraft:cooked_salmon")
    );
}
