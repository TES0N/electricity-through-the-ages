package dev.hector.electricity.engine;

/**
 * One insulated conductor. Since 0.7.0 a circuit is no longer one bundled cable: DC needs a positive and a
 * negative wire, single-phase AC a line and a neutral (or two lines), and three-phase AC three lines, with an
 * optional neutral for a wye (star) connection. Colors: red and black for DC, IEC colors for AC
 * (L1 brown, L2 black with a white tracer, L3 grey, neutral blue).
 */
public enum Conductor {
    DC_POSITIVE("dc_positive", "DC positive (+)", "+", 0xFFC62F2B, 0),
    DC_NEGATIVE("dc_negative", "DC negative (-)", "-", 0xFF1B1B1F, 0),
    LINE_1("ac_line_1", "AC line L1", "L1", 0xFF7B4A22, 0),
    LINE_2("ac_line_2", "AC line L2", "L2", 0xFF232326, 0xFFE8E8E8),
    LINE_3("ac_line_3", "AC line L3", "L3", 0xFFC5C9CE, 0),
    NEUTRAL("ac_neutral", "AC neutral (N)", "N", 0xFF2C67C9, 0);

    private final String id;
    private final String title;
    private final String symbol;
    private final int color;
    private final int tracer;

    Conductor(String id, String title, String symbol, int color, int tracer) {
        this.id = id;
        this.title = title;
        this.symbol = symbol;
        this.color = color;
        this.tracer = tracer;
    }

    /** The part of an item id that names this conductor, such as {@code dc_positive}. */
    public String id() {
        return id;
    }

    public String title() {
        return title;
    }

    public String symbol() {
        return symbol;
    }

    /** Insulation color as ARGB. */
    public int color() {
        return color;
    }

    /** A thin stripe color as ARGB, or 0 when the wire has none. */
    public int tracer() {
        return tracer;
    }

    public boolean dc() {
        return this == DC_POSITIVE || this == DC_NEGATIVE;
    }

    public boolean line() {
        return this == LINE_1 || this == LINE_2 || this == LINE_3;
    }

    public static Conductor byId(String id) {
        for (Conductor conductor : values()) {
            if (conductor.id.equals(id)) {
                return conductor;
            }
        }
        return null;
    }
}
