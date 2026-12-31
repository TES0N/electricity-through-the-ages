package dev.hector.electricity.cable;

/** The three cable systems. A cable carries only its own kind. */
public enum CableKind {
    DC("Legacy DC cable", "Bundled positive and negative from 0.6. Still works. Replace it with separate + and - wires."),
    SINGLE_PHASE("Legacy AC single-phase cable", "Bundled line and neutral from 0.6. Still works. Replace it with separate L and N wires."),
    THREE_PHASE("Legacy AC three-phase cable", "Bundled L1, L2, and L3 from 0.6. Still works. Replace it with separate phase wires.");

    private final String title;
    private final String tooltip;

    CableKind(String title, String tooltip) {
        this.title = title;
        this.tooltip = tooltip;
    }

    public String title() {
        return title;
    }

    public String tooltip() {
        return tooltip;
    }

    public dev.hector.electricity.engine.Circuits.Kind circuit() {
        return switch (this) {
            case DC -> dev.hector.electricity.engine.Circuits.Kind.DC;
            case SINGLE_PHASE -> dev.hector.electricity.engine.Circuits.Kind.SINGLE_PHASE;
            case THREE_PHASE -> dev.hector.electricity.engine.Circuits.Kind.THREE_PHASE;
        };
    }
}
