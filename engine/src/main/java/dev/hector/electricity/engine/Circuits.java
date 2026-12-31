package dev.hector.electricity.engine;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** Which conductors a circuit needs, and what happens when some are missing. */
public final class Circuits {
    private Circuits() {
    }

    public enum Kind {
        DC("DC"),
        SINGLE_PHASE("single-phase AC"),
        THREE_PHASE("three-phase AC");

        private final String title;

        Kind(String title) {
            this.title = title;
        }

        public String title() {
            return title;
        }
    }

    public enum Link {
        /** No shared conductor at all. */
        NONE,
        /** Some conductors are shared, but not enough to close the circuit. Nothing runs. */
        PARTIAL,
        /** A three-phase circuit with one line missing. It runs at reduced power. */
        REDUCED,
        COMPLETE
    }

    /** Share of power left when a three-phase circuit runs on two lines. */
    public static final double REDUCED_SHARE = 2.0 / 3.0;

    public static Set<Conductor> accepted(Kind kind) {
        return switch (kind) {
            case DC -> EnumSet.of(Conductor.DC_POSITIVE, Conductor.DC_NEGATIVE);
            case SINGLE_PHASE, THREE_PHASE -> EnumSet.of(Conductor.LINE_1, Conductor.LINE_2, Conductor.LINE_3, Conductor.NEUTRAL);
        };
    }

    private static int lines(Set<Conductor> shared) {
        int lines = 0;
        for (Conductor conductor : shared) {
            if (conductor.line()) {
                lines++;
            }
        }
        return lines;
    }

    public static Link evaluate(Kind kind, Set<Conductor> shared) {
        Set<Conductor> used = EnumSet.noneOf(Conductor.class);
        for (Conductor conductor : shared) {
            if (accepted(kind).contains(conductor)) {
                used.add(conductor);
            }
        }
        if (used.isEmpty()) {
            return Link.NONE;
        }
        int lines = lines(used);
        return switch (kind) {
            case DC -> used.size() == 2 ? Link.COMPLETE : Link.PARTIAL;
            // A line and the neutral, or two lines (line to line, like split-phase 240 V).
            case SINGLE_PHASE -> (lines >= 1 && used.contains(Conductor.NEUTRAL)) || lines >= 2 ? Link.COMPLETE : Link.PARTIAL;
            case THREE_PHASE -> lines == 3 ? Link.COMPLETE : lines == 2 ? Link.REDUCED : Link.PARTIAL;
        };
    }

    /** The conductors still needed for a complete circuit, in words. Empty when complete. */
    public static String missing(Kind kind, Set<Conductor> shared) {
        Link link = evaluate(kind, shared);
        if (link == Link.COMPLETE) {
            return "";
        }
        List<String> needed = new ArrayList<>();
        switch (kind) {
            case DC -> {
                if (!shared.contains(Conductor.DC_POSITIVE)) {
                    needed.add("the positive (+) wire");
                }
                if (!shared.contains(Conductor.DC_NEGATIVE)) {
                    needed.add("the negative (-) wire");
                }
            }
            case SINGLE_PHASE -> {
                if (lines(shared) == 0) {
                    needed.add("a line wire (L1, L2, or L3)");
                }
                if (!shared.contains(Conductor.NEUTRAL) && lines(shared) < 2) {
                    needed.add("the neutral (N) wire or a second line");
                }
            }
            case THREE_PHASE -> {
                for (Conductor line : List.of(Conductor.LINE_1, Conductor.LINE_2, Conductor.LINE_3)) {
                    if (!shared.contains(line)) {
                        needed.add(line.symbol());
                    }
                }
            }
        }
        return String.join(" and ", needed);
    }

    /** A short warning for a machine whose circuit is not complete, or empty. */
    public static String warning(Kind kind, Set<Conductor> shared) {
        Link link = evaluate(kind, shared);
        return switch (link) {
            case COMPLETE, NONE -> "";
            case REDUCED -> "Missing phase " + missing(kind, shared) + ": running on two phases at reduced power";
            case PARTIAL -> "Missing " + missing(kind, shared) + " for " + kind.title();
        };
    }

    /** Wye (star) when a neutral runs with the three lines, otherwise delta. */
    public static String connection(Set<Conductor> shared) {
        return shared.contains(Conductor.NEUTRAL) ? "wye (star)" : "delta";
    }
}
