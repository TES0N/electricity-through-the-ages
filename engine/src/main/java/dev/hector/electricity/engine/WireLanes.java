package dev.hector.electricity.engine;

import java.util.ArrayList;
import java.util.List;

/**
 * The wires inside one block. There are four lanes. A wire sits at its start lane and covers as many lanes as its
 * gauge needs: low voltage any lane, medium voltage lane 0 or 2, high voltage lane 0. A wire only joins the wire
 * in the same lane of the next block, and only when both are the same conductor, so wires that lie side by side
 * never short each other.
 */
public final class WireLanes {
    public static final int LANES = 4;

    public record Wire(Conductor conductor, WireGauge gauge) {
    }

    private final Wire[] wires = new Wire[LANES];

    public WireLanes copy() {
        WireLanes copy = new WireLanes();
        System.arraycopy(wires, 0, copy.wires, 0, LANES);
        return copy;
    }

    /** The wire that starts at this lane, or null. */
    public Wire at(int lane) {
        return lane >= 0 && lane < LANES ? wires[lane] : null;
    }

    /** The start lane of the wire covering this lane, or -1. */
    public int ownerOf(int lane) {
        for (int start = 0; start < LANES; start++) {
            Wire wire = wires[start];
            if (wire != null && lane >= start && lane < start + wire.gauge().lanes()) {
                return start;
            }
        }
        return -1;
    }

    public boolean canPlace(WireGauge gauge, int lane) {
        if (lane < 0 || lane % gauge.lanes() != 0 || lane + gauge.lanes() > LANES) {
            return false;
        }
        for (int i = lane; i < lane + gauge.lanes(); i++) {
            if (ownerOf(i) >= 0) {
                return false;
            }
        }
        return true;
    }

    /** The preferred lane when it is free, otherwise the first free lane for this gauge, or -1 when full. */
    public int choose(WireGauge gauge, int preferred) {
        if (preferred >= 0 && canPlace(gauge, preferred)) {
            return preferred;
        }
        for (int lane = 0; lane < LANES; lane += gauge.lanes()) {
            if (canPlace(gauge, lane)) {
                return lane;
            }
        }
        return -1;
    }

    public boolean place(int lane, Wire wire) {
        if (wire == null || !canPlace(wire.gauge(), lane)) {
            return false;
        }
        wires[lane] = wire;
        return true;
    }

    /** Takes out the wire covering this lane. Returns it, or null. */
    public Wire remove(int lane) {
        int start = ownerOf(lane);
        if (start < 0) {
            return null;
        }
        Wire wire = wires[start];
        wires[start] = null;
        return wire;
    }

    public List<Integer> starts() {
        List<Integer> starts = new ArrayList<>();
        for (int lane = 0; lane < LANES; lane++) {
            if (wires[lane] != null) {
                starts.add(lane);
            }
        }
        return starts;
    }

    public int count() {
        return starts().size();
    }

    public boolean isEmpty() {
        return count() == 0;
    }

    /** Lane of a wire of this conductor, or -1. */
    public int laneOf(Conductor conductor) {
        for (int lane = 0; lane < LANES; lane++) {
            if (wires[lane] != null && wires[lane].conductor() == conductor) {
                return lane;
            }
        }
        return -1;
    }

    /** Five bits a lane: conductor + 1 in the low three bits, gauge in the next two. */
    public int encode() {
        int code = 0;
        for (int lane = 0; lane < LANES; lane++) {
            Wire wire = wires[lane];
            int bits = wire == null ? 0 : (wire.conductor().ordinal() + 1) | (wire.gauge().ordinal() << 3);
            code |= bits << (lane * 5);
        }
        return code;
    }

    public static WireLanes decode(int code) {
        WireLanes lanes = new WireLanes();
        for (int lane = 0; lane < LANES; lane++) {
            int bits = (code >>> (lane * 5)) & 31;
            int conductor = (bits & 7) - 1;
            int gauge = bits >>> 3;
            if (conductor >= 0 && conductor < Conductor.values().length && gauge < WireGauge.values().length) {
                lanes.place(lane, new Wire(Conductor.values()[conductor], WireGauge.values()[gauge]));
            }
        }
        return lanes;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof WireLanes lanes && lanes.encode() == encode();
    }

    @Override
    public int hashCode() {
        return encode();
    }
}
