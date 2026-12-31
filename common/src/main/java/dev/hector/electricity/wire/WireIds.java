package dev.hector.electricity.wire;

import dev.hector.electricity.engine.Conductor;
import dev.hector.electricity.engine.WireGauge;
import dev.hector.electricity.engine.WireLanes;

import java.util.ArrayList;
import java.util.List;

/** Item ids for the separate wires, such as {@code dc_positive_wire_lv}. */
public final class WireIds {
    private WireIds() {
    }

    public static final String BUNDLE = "wire_bundle";
    public static final List<String> ALL = build();

    private static List<String> build() {
        List<String> ids = new ArrayList<>();
        for (WireGauge gauge : WireGauge.values()) {
            for (Conductor conductor : Conductor.values()) {
                ids.add(id(conductor, gauge));
            }
        }
        return List.copyOf(ids);
    }

    public static String id(Conductor conductor, WireGauge gauge) {
        return conductor.id() + "_wire_" + gauge.id();
    }

    public static String id(WireLanes.Wire wire) {
        return id(wire.conductor(), wire.gauge());
    }

    /** The wire an item id names, or null. */
    public static WireLanes.Wire parse(String id) {
        int cut = id.lastIndexOf("_wire_");
        if (cut < 0) {
            return null;
        }
        Conductor conductor = Conductor.byId(id.substring(0, cut));
        WireGauge gauge = WireGauge.byId(id.substring(cut + 6));
        return conductor == null || gauge == null ? null : new WireLanes.Wire(conductor, gauge);
    }

    public static String title(Conductor conductor, WireGauge gauge) {
        return conductor.title() + " Wire, " + gauge.title();
    }
}
