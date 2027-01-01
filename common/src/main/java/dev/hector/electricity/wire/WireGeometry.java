package dev.hector.electricity.wire;

import dev.hector.electricity.engine.WireGauge;
import dev.hector.electricity.engine.WireLanes;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Where each lane's wire runs inside the block, in pixels (0 to 16). The four lane points sit at alternate
 * corners of a cube around the center, so wires running side by side never overlap whichever way they run.
 * The renderer, the outline, and the click test all use these boxes.
 */
public final class WireGeometry {
    private WireGeometry() {
    }

    /** Floor positions in the XZ plane. Each lane keeps its own spot, so corners do not cross. */
    private static final double[][] LANE_POINTS = {
            {3.0, 0, 3.0},
            {6.4, 0, 6.4},
            {9.6, 0, 9.6},
            {13.0, 0, 13.0}
    };

    public static double[] point(int lane, WireGauge gauge) {
        double h = half(gauge);
        if (gauge == WireGauge.HIGH) {
            return new double[] {8, h, 8};
        }
        double[] p = LANE_POINTS[Math.floorMod(lane, LANE_POINTS.length)].clone();
        p[1] = h;
        return p;
    }

    /** Half the wire's thickness in pixels. Thicker insulation for higher voltage. */
    public static double half(WireGauge gauge) {
        return switch (gauge) {
            case LOW -> 0.8;
            case MEDIUM -> 1.55;
            case HIGH -> 2.6;
        };
    }

    /**
     * The sides a wire draws toward: its real connections, plus the opposite end when there is only one, or both
     * ends along the bundle's axis when there are none, so a lone run still reads as a line.
     */
    public static boolean[] drawnSides(boolean[] linked, Direction.Axis axis) {
        int links = 0;
        Direction only = null;
        for (Direction direction : Direction.values()) {
            if (linked[direction.ordinal()]) {
                links++;
                only = direction;
            }
        }
        boolean[] drawn = new boolean[6];
        for (Direction direction : Direction.values()) {
            drawn[direction.ordinal()] = links == 0 ? direction.getAxis() == axis
                    : links == 1 ? linked[direction.ordinal()] || direction == only.getOpposite()
                    : linked[direction.ordinal()];
        }
        return drawn;
    }

    /** Boxes in pixels: a knot at the lane point and one arm to each drawn side. */
    public static List<double[]> boxes(int lane, WireLanes.Wire wire, boolean[] drawn) {
        double[] p = point(lane, wire.gauge());
        double h = half(wire.gauge());
        List<double[]> boxes = new ArrayList<>();
        boxes.add(new double[] {p[0] - h, p[1] - h, p[2] - h, p[0] + h, p[1] + h, p[2] + h});
        for (Direction direction : Direction.values()) {
            if (!drawn[direction.ordinal()]) {
                continue;
            }
            double[] box = {p[0] - h, p[1] - h, p[2] - h, p[0] + h, p[1] + h, p[2] + h};
            int axis = direction.getAxis().ordinal();
            if (direction.getAxisDirection() == Direction.AxisDirection.POSITIVE) {
                box[axis + 3] = 16.04;
            } else {
                box[axis] = -0.04;
            }
            boxes.add(box);
        }
        return boxes;
    }

    /**
     * Boxes for every lane of one bundle block. Lanes keep their own spot, so a turn or a branch toward one side
     * has to pass the lanes beside it. Where two wires would run through each other, one of them hops over the
     * other: it rises at its lane point, runs above, and drops back down at the block edge, where it meets the
     * next block at floor height again.
     */
    public static java.util.Map<Integer, List<double[]>> bundle(java.util.Map<Integer, WireLanes.Wire> wires,
                                                                java.util.Map<Integer, boolean[]> drawn) {
        double widest = 0;
        for (WireLanes.Wire wire : wires.values()) {
            widest = Math.max(widest, half(wire.gauge()));
        }
        java.util.Map<Integer, java.util.EnumSet<Direction>> raised = new java.util.TreeMap<>();
        for (int lane : wires.keySet()) {
            raised.put(lane, java.util.EnumSet.noneOf(Direction.class));
        }
        List<Integer> lanes = new ArrayList<>(new java.util.TreeSet<>(wires.keySet()));
        for (int round = 0; round < 8; round++) {
            boolean changed = false;
            for (int i = 0; i < lanes.size(); i++) {
                for (int j = i + 1; j < lanes.size(); j++) {
                    int a = lanes.get(i);
                    int b = lanes.get(j);
                    for (Direction da : Direction.Plane.HORIZONTAL) {
                        for (Direction db : Direction.Plane.HORIZONTAL) {
                            if (!drawn.get(a)[da.ordinal()] || !drawn.get(b)[db.ordinal()]
                                    || raised.get(a).contains(da) || raised.get(b).contains(db)) {
                                continue;
                            }
                            if (!overlapXZ(arm(a, wires.get(a), da), arm(b, wires.get(b), db))) {
                                continue;
                            }
                            int[] order = hopOrder(a, da, drawn.get(a), b, db, drawn.get(b));
                            for (int pick = 0; pick < 2; pick++) {
                                int lane = order[pick] == 0 ? a : b;
                                Direction direction = order[pick] == 0 ? da : db;
                                if (edgeClear(lane, direction, wires, drawn, raised)) {
                                    raised.get(lane).add(direction);
                                    changed = true;
                                    break;
                                }
                            }
                        }
                    }
                }
            }
            if (!changed) {
                break;
            }
        }
        // Hops along one axis run at one height and hops along the other run one wire higher, so two hops never
        // meet. Either axis may take the upper level; keep the layout where nothing runs through anything else.
        var zUpper = lay(lanes, wires, drawn, raised, widest, Direction.Axis.Z);
        if (clashes(zUpper) == 0) {
            return zUpper;
        }
        var xUpper = lay(lanes, wires, drawn, raised, widest, Direction.Axis.X);
        return clashes(xUpper) < clashes(zUpper) ? xUpper : zUpper;
    }

    private static java.util.Map<Integer, List<double[]>> lay(List<Integer> lanes, java.util.Map<Integer, WireLanes.Wire> wires,
                                                              java.util.Map<Integer, boolean[]> drawn,
                                                              java.util.Map<Integer, java.util.EnumSet<Direction>> raised,
                                                              double widest, Direction.Axis upper) {
        // A hop clears the thickest wire on the floor below it.
        double base = 2 * widest + 0.3;
        boolean other = false;
        for (var set : raised.values()) {
            for (Direction direction : set) {
                other |= direction.getAxis() != upper;
            }
        }
        final boolean split = other;
        java.util.function.ToDoubleFunction<Direction> level = d -> split && d.getAxis() == upper ? 2 * base : base;
        java.util.Map<Integer, List<double[]>> result = new java.util.TreeMap<>();
        for (int lane : lanes) {
            WireLanes.Wire wire = wires.get(lane);
            boolean[] sides = drawn.get(lane);
            List<double[]> boxes = new ArrayList<>();
            double[] p = point(lane, wire.gauge());
            double h = half(wire.gauge());
            boxes.add(new double[] {p[0] - h, p[1] - h, p[2] - h, p[0] + h, p[1] + h, p[2] + h});
            double top = 0;
            for (Direction direction : raised.get(lane)) {
                if (sides[direction.ordinal()]) {
                    top = Math.max(top, level.applyAsDouble(direction));
                }
            }
            if (top > 0) {
                boxes.add(new double[] {p[0] - h, p[1] - h, p[2] - h, p[0] + h, p[1] + h + top, p[2] + h});
            }
            for (Direction direction : Direction.values()) {
                if (!sides[direction.ordinal()]) {
                    continue;
                }
                if (!raised.get(lane).contains(direction)) {
                    boxes.add(arm(lane, wire, direction));
                    continue;
                }
                double lift = level.applyAsDouble(direction);
                int axis = direction.getAxis().ordinal();
                boolean positive = direction.getAxisDirection() == Direction.AxisDirection.POSITIVE;
                double[] run = {p[0] - h, p[1] - h + lift, p[2] - h, p[0] + h, p[1] + h + lift, p[2] + h};
                if (positive) {
                    run[axis] = p[axis];
                    run[axis + 3] = 16.0 - h;
                } else {
                    run[axis] = h;
                    run[axis + 3] = p[axis];
                }
                boxes.add(run);
                boxes.add(edgeRiser(p, h, lift, direction));
            }
            result.put(lane, boxes);
        }
        return result;
    }

    private static int clashes(java.util.Map<Integer, List<double[]>> layout) {
        int count = 0;
        for (int a : layout.keySet()) {
            for (int b : layout.keySet()) {
                if (a >= b) {
                    continue;
                }
                for (double[] x : layout.get(a)) {
                    for (double[] y : layout.get(b)) {
                        if (x[0] < y[3] - 0.02 && y[0] < x[3] - 0.02 && x[1] < y[4] - 0.02 && y[1] < x[4] - 0.02
                                && x[2] < y[5] - 0.02 && y[2] < x[5] - 0.02) {
                            count++;
                        }
                    }
                }
            }
        }
        return count;
    }

    /** The floor-level arm of a lane toward one side. */
    private static double[] arm(int lane, WireLanes.Wire wire, Direction direction) {
        double[] p = point(lane, wire.gauge());
        double h = half(wire.gauge());
        double[] box = {p[0] - h, p[1] - h, p[2] - h, p[0] + h, p[1] + h, p[2] + h};
        int axis = direction.getAxis().ordinal();
        if (direction.getAxisDirection() == Direction.AxisDirection.POSITIVE) {
            box[axis + 3] = 16.04;
        } else {
            box[axis] = -0.04;
        }
        return box;
    }

    private static double[] edgeRiser(double[] p, double h, double lift, Direction direction) {
        double[] box = {p[0] - h, p[1] - h, p[2] - h, p[0] + h, p[1] + h + lift, p[2] + h};
        int axis = direction.getAxis().ordinal();
        if (direction.getAxisDirection() == Direction.AxisDirection.POSITIVE) {
            box[axis] = 16.0 - 2 * h;
            box[axis + 3] = 16.04;
        } else {
            box[axis] = -0.04;
            box[axis + 3] = 2 * h;
        }
        return box;
    }

    /** Which of two crossing arms should hop: a branch before a straight run, then the arm toward +X or +Z. */
    private static int[] hopOrder(int a, Direction da, boolean[] drawnA, int b, Direction db, boolean[] drawnB) {
        boolean straightA = drawnA[da.getOpposite().ordinal()];
        boolean straightB = drawnB[db.getOpposite().ordinal()];
        if (straightA != straightB) {
            return straightA ? new int[] {1, 0} : new int[] {0, 1};
        }
        boolean positiveA = da.getAxisDirection() == Direction.AxisDirection.POSITIVE;
        boolean positiveB = db.getAxisDirection() == Direction.AxisDirection.POSITIVE;
        if (positiveA != positiveB) {
            return positiveA ? new int[] {0, 1} : new int[] {1, 0};
        }
        return da.getAxis() == Direction.Axis.Z ? new int[] {0, 1} : new int[] {1, 0};
    }

    /** True when a hop's drop at the block edge stays clear of every other lane still on the floor. */
    private static boolean edgeClear(int lane, Direction direction, java.util.Map<Integer, WireLanes.Wire> wires,
                                     java.util.Map<Integer, boolean[]> drawn,
                                     java.util.Map<Integer, java.util.EnumSet<Direction>> raised) {
        WireLanes.Wire wire = wires.get(lane);
        double[] drop = edgeRiser(point(lane, wire.gauge()), half(wire.gauge()), 0, direction);
        for (var entry : wires.entrySet()) {
            int other = entry.getKey();
            if (other == lane) {
                continue;
            }
            double[] p = point(other, entry.getValue().gauge());
            double h = half(entry.getValue().gauge());
            if (overlapXZ(drop, new double[] {p[0] - h, 0, p[2] - h, p[0] + h, 0, p[2] + h})) {
                return false;
            }
            for (Direction side : Direction.Plane.HORIZONTAL) {
                if (drawn.get(other)[side.ordinal()] && !raised.get(other).contains(side)
                        && overlapXZ(drop, arm(other, entry.getValue(), side))) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean overlapXZ(double[] a, double[] b) {
        return a[0] < b[3] - 0.02 && b[0] < a[3] - 0.02 && a[2] < b[5] - 0.02 && b[2] < a[5] - 0.02;
    }

    public static AABB toAabb(double[] box) {
        return new AABB(box[0] / 16.0, box[1] / 16.0, box[2] / 16.0, box[3] / 16.0, box[4] / 16.0, box[5] / 16.0);
    }

    /** The lane whose wire is nearest a point inside the block (0 to 1), or -1. */
    public static int laneAt(Vec3 local, List<Integer> lanes, java.util.function.IntFunction<List<double[]>> boxesOf) {
        double best = Double.MAX_VALUE;
        int bestLane = -1;
        double x = local.x * 16.0;
        double y = local.y * 16.0;
        double z = local.z * 16.0;
        for (int lane : lanes) {
            for (double[] box : boxesOf.apply(lane)) {
                double dx = Math.max(0, Math.max(box[0] - x, x - box[3]));
                double dy = Math.max(0, Math.max(box[1] - y, y - box[4]));
                double dz = Math.max(0, Math.max(box[2] - z, z - box[5]));
                double distance = dx * dx + dy * dy + dz * dz;
                if (distance < best) {
                    best = distance;
                    bestLane = lane;
                }
            }
        }
        return bestLane;
    }
}
