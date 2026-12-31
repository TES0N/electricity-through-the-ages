package dev.hector.electricity.engine;

/**
 * Values the config file can change. The defaults match 0.6.0, and the engine reads them where the
 * matching constant used to be.
 */
public final class Tuning {
    private Tuning() {
    }

    private static final int[] DEFAULT_GATES = {0, 5, 12, 20, 30};
    private static final int[] gates = DEFAULT_GATES.clone();
    private static volatile double wireLoss = 1.0;
    private static volatile double conversionLoss = 1.0;
    private static volatile double pointGain = 1.0;

    public static int defaultGate(Tier tier) {
        return DEFAULT_GATES[tier.ordinal()];
    }

    public static int gate(Tier tier) {
        return gates[tier.ordinal()];
    }

    public static double wireLoss() {
        return wireLoss;
    }

    public static double conversionLoss() {
        return conversionLoss;
    }

    public static double pointGain() {
        return pointGain;
    }

    /** Sets the values, clamped to sane ranges. Gates must not drop below the previous tier's gate. */
    public static void set(int[] newGates, double newWireLoss, double newConversionLoss, double newPointGain) {
        int previous = 0;
        for (int i = 0; i < gates.length; i++) {
            int value = newGates != null && i < newGates.length ? newGates[i] : DEFAULT_GATES[i];
            value = Math.max(previous, Math.min(1000, Math.max(0, value)));
            gates[i] = value;
            previous = value;
        }
        wireLoss = clamp(newWireLoss, 0.0, 10.0);
        conversionLoss = clamp(newConversionLoss, 0.0, 5.0);
        pointGain = clamp(newPointGain, 0.0, 100.0);
    }

    public static void reset() {
        set(DEFAULT_GATES, 1.0, 1.0, 1.0);
    }

    /** Points for an action after the config multiplier. A positive amount never rounds down to nothing. */
    public static int points(int base) {
        if (base <= 0 || pointGain <= 0) {
            return 0;
        }
        return Math.max(1, (int) Math.round(base * pointGain));
    }

    private static double clamp(double value, double low, double high) {
        if (Double.isNaN(value)) {
            return 1.0;
        }
        return Math.max(low, Math.min(high, value));
    }
}
