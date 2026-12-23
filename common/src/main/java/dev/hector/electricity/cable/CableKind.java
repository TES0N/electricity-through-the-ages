package dev.hector.electricity.cable;

/** The three cable systems. A cable carries only its own kind. */
public enum CableKind {
    DC("DC cable", "Two-conductor DC cable, positive and negative. For batteries, dynamos, and DC machines."),
    SINGLE_PHASE("AC single-phase cable", "Household AC cable. Most single-phase machines use this after a transformer or inverter."),
    THREE_PHASE("AC three-phase cable", "Three-conductor AC cable for alternators, industrial generators, and transmission.");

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
}
