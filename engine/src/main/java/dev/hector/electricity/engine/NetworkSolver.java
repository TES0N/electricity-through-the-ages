package dev.hector.electricity.engine;

import java.util.ArrayList;
import java.util.List;

/**
 * Solves one connected run of wire between sources and loads.
 * Distance is counted in blocks along the wire.
 * AC transformers raise voltage for the wire, then lower it again for the load.
 */
public final class NetworkSolver {
    /** A machine that gets less than half of its rated power draws it but cannot work. */
    public static final double MINIMUM_SHARE = 0.5;

    private NetworkSolver() {
    }

    public record Source(CurrentKind kind, double voltage, double maxWatts, double frequencyHz) {
    }

    public record Load(String name, CurrentKind kind, double ratedVoltage, double ratedWatts, double ratedFrequencyHz) {
    }

    public record LoadResult(String name, LoadStatus status, double deliveredVoltage, double deliveredWatts, double speed) {
    }

    /** Ratio is the step-up transformer's tap, such as 10 for 1:10. */
    public record Transformers(boolean stepUp, boolean stepDown, int ratio) {
        public static final Transformers NONE = new Transformers(false, false);

        public Transformers(boolean stepUp, boolean stepDown) {
            this(stepUp, stepDown, 10);
        }
    }

    public record Solution(
            CurrentKind kind,
            double sourceVoltage,
            double currentAmps,
            double wireResistanceOhms,
            double lossWatts,
            double deliveredVoltage,
            boolean overloaded,
            List<LoadResult> loads,
            double transmissionVoltage
    ) {
    }

    public static Solution solve(List<Source> sources, List<Load> loads, WireMaterial wire, int distanceBlocks) {
        return solve(sources, loads, wire, distanceBlocks, Transformers.NONE);
    }

    public static Solution solve(List<Source> sources, List<Load> loads, WireMaterial wire, int distanceBlocks, Transformers transformers) {
        return solve(sources, loads, wire, distanceBlocks, transformers, false);
    }

    /**
     * How many loads from the start of the list can run together. The rest have to be switched off so that
     * the network is neither overloaded nor short of power. Returns 0 when not even the first one can run.
     */
    public static int loadsToKeep(List<Source> sources, List<Load> loads, WireMaterial wire, int distanceBlocks, Transformers transformers, boolean regulated) {
        int fits = 0;
        int tooMany = loads.size() + 1;
        while (tooMany - fits > 1) {
            int middle = (fits + tooMany) >>> 1;
            boolean strained = solve(sources, loads.subList(0, middle), wire, distanceBlocks, transformers, regulated).loads().stream()
                    .anyMatch(result -> result.status() == LoadStatus.OVERLOAD || result.status() == LoadStatus.SHORT_SUPPLY);
            if (strained) {
                tooMany = middle;
            } else {
                fits = middle;
            }
        }
        return fits;
    }

    /** A regulated network holds its AC machines at their rated voltage, within the regulator's range. */
    public static Solution solve(List<Source> sources, List<Load> loads, WireMaterial wire, int distanceBlocks, Transformers transformers, boolean regulated) {
        if (sources.isEmpty()) {
            List<LoadResult> dark = new ArrayList<>();
            for (Load load : loads) {
                dark.add(new LoadResult(load.name(), LoadStatus.NO_POWER, 0.0, 0.0, 0.0));
            }
            return new Solution(CurrentKind.DC, 0.0, 0.0, 0.0, 0.0, 0.0, false, dark, 0.0);
        }

        Source primary = sources.getFirst();
        double availableWatts = 0.0;
        for (CurrentKind kind : CurrentKind.values()) {
            double kindWatts = 0.0;
            for (Source source : sources) {
                if (source.kind() == kind) {
                    kindWatts += source.maxWatts();
                }
            }
            availableWatts = Math.max(availableWatts, kindWatts);
        }

        boolean ac = primary.kind() == CurrentKind.AC;
        boolean stepUp = ac && transformers.stepUp();
        boolean stepDown = ac && transformers.stepDown();
        if (stepUp) {
            availableWatts = ElectricityMath.afterLoss(availableWatts, ElectricityMath.TRANSFORMER_LOSS * Tuning.conversionLoss());
        }
        if (stepDown) {
            availableWatts = ElectricityMath.afterLoss(availableWatts, ElectricityMath.TRANSFORMER_LOSS * Tuning.conversionLoss());
        }

        double demandWatts = 0.0;
        for (Load load : loads) {
            demandWatts += load.ratedWatts();
        }
        double suppliedWatts = Math.min(availableWatts, demandWatts);
        double sourceVoltage = primary.voltage();
        double transmissionVoltage = stepUp ? steppedUpVoltage(sourceVoltage, transformers.ratio()) : sourceVoltage;
        double current = ElectricityMath.currentForPower(suppliedWatts, transmissionVoltage);
        double resistance = ElectricityMath.resistanceOhms(wire.ohmsPerBlock() * Tuning.wireLoss(), distanceBlocks);
        double loss = ElectricityMath.wireLossWatts(current, resistance);
        double arrivedTransmission = ElectricityMath.deliveredVoltage(transmissionVoltage, current, resistance);
        boolean overloaded = current > wire.maxAmps();

        List<LoadResult> results = new ArrayList<>();
        double remaining = Math.max(0.0, suppliedWatts - loss);
        // Every load gets the same share when the sources cannot carry them all.
        double share = demandWatts <= 0.0 ? 1.0 : Math.min(1.0, remaining / demandWatts);
        double delivered = arrivedTransmission;
        for (Load load : loads) {
            Source supply = supplyFor(sources, load);
            double loadSideVoltage = loadSideVoltage(supply, load, stepUp, stepDown, transmissionVoltage);
            double loadVoltage = transmissionVoltage <= 0.0
                    ? 0.0
                    : arrivedTransmission * (loadSideVoltage / transmissionVoltage);
            if (regulated && supply.kind() == CurrentKind.AC) {
                loadVoltage = ElectricityMath.regulatedVoltage(loadVoltage, load.ratedVoltage());
            }
            LoadStatus status = overloaded
                    ? LoadStatus.OVERLOAD
                    : ElectricityMath.evaluateLoad(
                            load.kind(),
                            supply.kind(),
                            load.ratedVoltage(),
                            loadVoltage,
                            load.ratedFrequencyHz(),
                            supply.frequencyHz()
                    );
            delivered = loadVoltage;
            double speed = status.speedFactor(loadVoltage, load.ratedVoltage());
            double watts = load.ratedWatts() * share * speed;
            if (speed > 0.0 && share < MINIMUM_SHARE) {
                status = LoadStatus.SHORT_SUPPLY;
                speed = 0.0;
            }
            results.add(new LoadResult(load.name(), status, loadVoltage, watts, speed));
        }

        return new Solution(primary.kind(), sourceVoltage, current, resistance, loss, delivered, overloaded, results, transmissionVoltage);
    }

    /** Step-up sends AC out at ten times the source voltage, at least 1,000 V and at most 10,000 V. */
    public static double steppedUpVoltage(double sourceVoltage) {
        return steppedUpVoltage(sourceVoltage, 10);
    }

    /** A lower tap raises by its own ratio. Only the 1:10 tap lifts a small source to 1,000 V. */
    public static double steppedUpVoltage(double sourceVoltage, int ratio) {
        if (sourceVoltage <= 0.0) {
            return 0.0;
        }
        double raised = sourceVoltage * ratio;
        if (ratio >= 10) {
            raised = Math.max(raised, 1000.0);
        }
        if (sourceVoltage < 10000.0) {
            raised = Math.min(raised, 10000.0);
        }
        return Math.max(raised, sourceVoltage);
    }

    private static double loadSideVoltage(Source supply, Load load, boolean stepUp, boolean stepDown, double transmissionVoltage) {
        if (supply.kind() != CurrentKind.AC) {
            return supply.voltage();
        }
        if (stepDown && stepUp) {
            return supply.voltage();
        }
        if (stepDown) {
            return Math.max(1.0, Math.min(120.0, supply.voltage() / 2.0));
        }
        if (stepUp) {
            return transmissionVoltage;
        }
        return supply.voltage();
    }

    private static Source supplyFor(List<Source> sources, Load load) {
        for (Source source : sources) {
            if (load.kind() == CurrentKind.EITHER || source.kind() == CurrentKind.EITHER || source.kind() == load.kind()) {
                return source;
            }
        }
        return sources.getFirst();
    }
}
