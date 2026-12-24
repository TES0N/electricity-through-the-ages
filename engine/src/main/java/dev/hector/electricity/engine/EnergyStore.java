package dev.hector.electricity.engine;

import java.util.List;

/** Energy accounting for the cells and batteries on one network. Stored energy is in watt-seconds. */
public final class EnergyStore {
    /** The most one battery can supply. */
    public static final double BATTERY_WATTS = 200.0;
    /** The most one single-use cell can supply. */
    public static final double CELL_WATTS = 40.0;

    private EnergyStore() {
    }

    public record Store(double stored, double capacity, double maxWatts, boolean rechargeable) {
    }

    /**
     * New stored energy for each store after some seconds. Only generators can charge a battery.
     * When generators fall short, batteries empty before single-use cells.
     *
     * @param generatorWatts what the generators make, without any battery or cell
     * @param chargeWatts    the part of the generator output that can reach a battery as DC
     */
    public static double[] settle(List<Store> stores, double generatorWatts, double chargeWatts, double usedWatts, double seconds) {
        double[] result = new double[stores.size()];
        for (int i = 0; i < result.length; i++) {
            result[i] = stores.get(i).stored();
        }
        double shortfall = Math.max(0.0, usedWatts - generatorWatts) * seconds;
        for (boolean rechargeable : new boolean[]{true, false}) {
            for (int i = 0; i < result.length; i++) {
                Store store = stores.get(i);
                if (store.rechargeable() == rechargeable) {
                    double moved = Math.min(shortfall, Math.min(result[i], store.maxWatts() * seconds));
                    result[i] -= moved;
                    shortfall -= moved;
                }
            }
        }
        double surplus = Math.min(chargeWatts, Math.max(0.0, generatorWatts - usedWatts)) * seconds;
        for (int i = 0; i < result.length; i++) {
            Store store = stores.get(i);
            if (store.rechargeable()) {
                double moved = Math.min(surplus, Math.max(0.0, store.capacity() - result[i]));
                result[i] += moved;
                surplus -= moved;
            }
        }
        return result;
    }
}
