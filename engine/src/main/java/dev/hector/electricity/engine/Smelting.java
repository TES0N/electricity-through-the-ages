package dev.hector.electricity.engine;

/** How fast the electric furnace works. What it can smelt comes from the game's own smelting recipes. */
public final class Smelting {
    /** Items smelted by one use. */
    public static final int BATCH = 8;
    /** Ticks between uses. */
    public static final int COOLDOWN_TICKS = 40;

    private Smelting() {
    }
}
