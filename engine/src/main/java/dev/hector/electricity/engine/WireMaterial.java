package dev.hector.electricity.engine;

public enum WireMaterial {
    BARE_COPPER("Bare copper wire", 0.080, 8.0, false),
    INSULATED_COPPER("Insulated copper wire", 0.055, 12.0, true),
    RUBBER_COPPER("Rubber-insulated wire", 0.040, 18.0, true),
    TIN("Tin wire", 0.070, 10.0, true),
    VOLTAITE("Voltaite wire", 0.018, 28.0, true),
    HIGH_VOLTAGE("High-voltage cable", 0.012, 40.0, true),
    THREE_PHASE("Three-phase cable", 0.030, 36.0, true);

    private final String displayName;
    private final double ohmsPerBlock;
    private final double maxAmps;
    private final boolean insulated;

    WireMaterial(String displayName, double ohmsPerBlock, double maxAmps, boolean insulated) {
        this.displayName = displayName;
        this.ohmsPerBlock = ohmsPerBlock;
        this.maxAmps = maxAmps;
        this.insulated = insulated;
    }

    public String displayName() {
        return displayName;
    }

    public double ohmsPerBlock() {
        return ohmsPerBlock;
    }

    public double maxAmps() {
        return maxAmps;
    }

    public boolean insulated() {
        return insulated;
    }
}
