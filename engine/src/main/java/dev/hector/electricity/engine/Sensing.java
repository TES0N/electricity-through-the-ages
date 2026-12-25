package dev.hector.electricity.engine;

/** What a sensor reads from its DC network, as a redstone signal from 0 to 15. */
public final class Sensing {
    public static final int MAX_SIGNAL = 15;

    private Sensing() {
    }

    /**
     * With cells or batteries on the network, the signal is their combined charge: 0 when empty,
     * 1 to 14 in between, and 15 when full. Without any, it is 15 while the network has DC power.
     */
    public static int signal(double stored, double capacity, boolean powered) {
        if (capacity <= 0.0) {
            return powered ? MAX_SIGNAL : 0;
        }
        if (stored <= 0.0) {
            return 0;
        }
        // Rounding in the energy math must not keep a full battery at 14.
        if (stored >= capacity * 0.999) {
            return MAX_SIGNAL;
        }
        return 1 + (int) (stored / capacity * (MAX_SIGNAL - 1));
    }
}
