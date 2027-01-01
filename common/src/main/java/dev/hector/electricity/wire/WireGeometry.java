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
