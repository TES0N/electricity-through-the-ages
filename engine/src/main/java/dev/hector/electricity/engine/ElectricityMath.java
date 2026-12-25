package dev.hector.electricity.engine;

/**
 * Simplified electricity rules used by the game. Units are volts, amps, ohms, watts, and hertz.
 */
public final class ElectricityMath {
    public static final double DEFAULT_FREQUENCY_HZ = 60.0;
    public static final double CONVERTER_LOSS = 0.08;
    public static final double TRANSFORMER_LOSS = 0.05;
    public static final double TIE_IN_LOSS = 0.15;

    private ElectricityMath() {
    }

    public static double powerWatts(double voltage, double currentAmps) {
        return voltage * currentAmps;
    }

    public static double currentAmps(double voltage, double resistanceOhms) {
        if (resistanceOhms <= 0.0) {
            return Double.POSITIVE_INFINITY;
        }
        return voltage / resistanceOhms;
    }

    public static double resistanceOhms(double resistivityPerBlock, int lengthBlocks) {
        return resistivityPerBlock * Math.max(0, lengthBlocks);
    }

    /** Heat lost in a wire: I squared times R. */
    public static double wireLossWatts(double currentAmps, double resistanceOhms) {
        return currentAmps * currentAmps * resistanceOhms;
    }

    public static double voltageDrop(double currentAmps, double resistanceOhms) {
        return currentAmps * resistanceOhms;
    }

    /**
     * Voltage that arrives at a load after a wire. The load is modeled as drawing its rated
     * current at the source voltage, which is the usual game approximation.
     */
    public static double deliveredVoltage(double sourceVoltage, double loadCurrentAmps, double wireResistanceOhms) {
        return Math.max(0.0, sourceVoltage - voltageDrop(loadCurrentAmps, wireResistanceOhms));
    }

    public static double afterLoss(double watts, double lossFraction) {
        return watts * (1.0 - lossFraction);
    }

    /** Raising voltage for the same power lowers current, which lowers I²R loss. */
    public static double currentForPower(double watts, double voltage) {
        if (voltage <= 0.0) {
            return 0.0;
        }
        return watts / voltage;
    }

    public static double transformedCurrent(double inputCurrent, double inputVoltage, double outputVoltage) {
        if (outputVoltage <= 0.0) {
            return 0.0;
        }
        return inputCurrent * (inputVoltage / outputVoltage);
    }

    /**
     * A voltage regulator corrects a voltage between half and one and a half times the rating.
     * Anything further off needs a transformer.
     */
    public static double regulatedVoltage(double voltage, double ratedVoltage) {
        return voltage >= ratedVoltage * 0.5 && voltage <= ratedVoltage * 1.5 ? ratedVoltage : voltage;
    }

    public static boolean frequencyMatches(double suppliedHz, double ratedHz) {
        return Math.abs(suppliedHz - ratedHz) < 0.5;
    }

    public static LoadStatus evaluateLoad(
            CurrentKind required,
            CurrentKind supplied,
            double ratedVoltage,
            double deliveredVoltage,
            double ratedFrequencyHz,
            double suppliedFrequencyHz
    ) {
        if (required != CurrentKind.EITHER && supplied != CurrentKind.EITHER && required != supplied) {
            return LoadStatus.WRONG_CURRENT;
        }
        if (required == CurrentKind.AC && supplied == CurrentKind.AC && !frequencyMatches(suppliedFrequencyHz, ratedFrequencyHz)) {
            return LoadStatus.WRONG_FREQUENCY;
        }
        if (deliveredVoltage > ratedVoltage * 1.25) {
            return LoadStatus.OVERVOLTAGE;
        }
        if (deliveredVoltage < ratedVoltage * 0.5) {
            return LoadStatus.NO_POWER;
        }
        if (deliveredVoltage < ratedVoltage * 0.85) {
            return LoadStatus.LOW_VOLTAGE;
        }
        return LoadStatus.RUNNING;
    }
}
