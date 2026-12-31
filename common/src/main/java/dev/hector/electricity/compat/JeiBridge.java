package dev.hector.electricity.compat;

/** Lets code that must not touch JEI classes ask JEI to show something. Set by the JEI plugin when JEI runs. */
public final class JeiBridge {
    /** Opens JEI on the Voltaic Bench recipes, or null when JEI is not running. */
    public static volatile Runnable showStationRecipes;

    private JeiBridge() {
    }
}
