package dev.hector.electricity.engine;

/**
 * How thick a wire is, which follows the voltage it is insulated for. A block holds four lanes:
 * four thin low-voltage wires, two medium-voltage wires, or one high-voltage conductor.
 */
public enum WireGauge {
    LOW("lv", "Low voltage", 1000.0, 1, WireMaterial.RUBBER_COPPER, Tier.FIRST_SOURCES),
    MEDIUM("mv", "Medium voltage", 5000.0, 2, WireMaterial.THREE_PHASE, Tier.AC_POWER),
    HIGH("hv", "High voltage", Double.POSITIVE_INFINITY, 4, WireMaterial.HIGH_VOLTAGE, Tier.CONVERSION);

    private final String id;
    private final String title;
    private final double ratedVolts;
    private final int lanes;
    private final WireMaterial material;
    private final Tier tier;

    WireGauge(String id, String title, double ratedVolts, int lanes, WireMaterial material, Tier tier) {
        this.id = id;
        this.title = title;
        this.ratedVolts = ratedVolts;
        this.lanes = lanes;
        this.material = material;
        this.tier = tier;
    }

    public String id() {
        return id;
    }

    public String title() {
        return title;
    }

    /** The highest voltage this insulation stands. */
    public double ratedVolts() {
        return ratedVolts;
    }

    public String ratingText() {
        return Double.isInfinite(ratedVolts) ? "over 5,000 V" : String.format("up to %,.0f V", ratedVolts);
    }

    /** Lanes of the block's four that one wire of this gauge takes. */
    public int lanes() {
        return lanes;
    }

    /** How many of these fit in one block. */
    public int perBlock() {
        return WireLanes.LANES / lanes;
    }

    public WireMaterial material() {
        return material;
    }

    /** The first tier that can make this gauge. */
    public Tier tier() {
        return tier;
    }

    public boolean stands(double volts) {
        return volts <= ratedVolts + 1e-6;
    }

    /** The thinnest gauge that stands this voltage. */
    public static WireGauge forVoltage(double volts) {
        for (WireGauge gauge : values()) {
            if (gauge.stands(volts)) {
                return gauge;
            }
        }
        return HIGH;
    }

    public static WireGauge byId(String id) {
        for (WireGauge gauge : values()) {
            if (gauge.id.equals(id)) {
                return gauge;
            }
        }
        return null;
    }
}
