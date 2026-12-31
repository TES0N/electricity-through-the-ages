package dev.hector.electricity.engine;

/** Settings an engineer's hammer cycles through on transformers and converters. */
public final class Taps {
    private Taps() {
    }

    /** Step-up transformer ratios. The last one is the 0.6.0 behavior and the default. */
    public static final int[] STEP_UP_RATIOS = {2, 5, 10};
    public static final int DEFAULT_STEP_UP = 2;

    /** DC-DC converter output voltages. 120 V is the default. */
    public static final double[] DC_DC_VOLTS = {12, 24, 48, 120, 240};
    public static final int DEFAULT_DC_DC = 3;

    public static boolean hasTaps(String id) {
        return id.equals("step_up_transformer") || id.equals("dc_dc_converter");
    }

    public static int defaultTap(String id) {
        return id.equals("dc_dc_converter") ? DEFAULT_DC_DC : DEFAULT_STEP_UP;
    }

    public static int count(String id) {
        return id.equals("dc_dc_converter") ? DC_DC_VOLTS.length : id.equals("step_up_transformer") ? STEP_UP_RATIOS.length : 1;
    }

    public static int next(String id, int tap) {
        return Math.floorMod(tap + 1, count(id));
    }

    public static int ratio(int tap) {
        return STEP_UP_RATIOS[Math.floorMod(tap, STEP_UP_RATIOS.length)];
    }

    public static double dcVolts(int tap) {
        return DC_DC_VOLTS[Math.floorMod(tap, DC_DC_VOLTS.length)];
    }

    public static String describe(String id, int tap) {
        if (id.equals("dc_dc_converter")) {
            return String.format("output %.0f V DC", dcVolts(tap));
        }
        if (id.equals("step_up_transformer")) {
            return "ratio 1:" + ratio(tap);
        }
        return "";
    }
}
