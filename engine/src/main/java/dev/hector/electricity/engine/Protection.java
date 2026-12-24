package dev.hector.electricity.engine;

import java.util.ArrayDeque;
import java.util.List;

/** Switches, fuses, and breakers: which blocks can open a circuit, and when they do. */
public final class Protection {
    private Protection() {
    }

    /** Blocks that can be open. Power does not pass an open one. */
    public static boolean canOpen(String id) {
        return id.equals("knife_switch") || id.equals("surge_protector") || ratedAmps(id) > 0.0;
    }

    /** A blown fuse needs new wire. A switch, breaker, or surge protector resets by hand. */
    public static boolean isFuse(String id) {
        return id.equals("simple_fuse") || id.equals("early_fuse");
    }

    /** Current that opens the device, or 0 when it does not react to current. */
    public static double ratedAmps(String id) {
        return switch (id) {
            case "simple_fuse" -> 5.0;
            case "early_fuse" -> 10.0;
            case "circuit_breaker" -> 15.0;
            default -> 0.0;
        };
    }

    public static String openStatus(String id) {
        if (id.equals("knife_switch")) {
            return "Open. Right-click to close";
        }
        return isFuse(id) ? "Blown. Right-click with copper wire to repair" : "Tripped. Right-click to reset";
    }

    /**
     * Watts that flow through one node: the total shortfall of the parts of the network
     * that the node separates. A node with another path around it separates nothing.
     */
    public static double wattsThrough(List<List<Integer>> links, double[] supply, double[] demand, int node) {
        boolean[] seen = new boolean[links.size()];
        seen[node] = true;
        double through = 0.0;
        int parts = 0;
        for (int start : links.get(node)) {
            if (seen[start]) {
                continue;
            }
            parts++;
            double balance = 0.0;
            ArrayDeque<Integer> queue = new ArrayDeque<>();
            queue.add(start);
            seen[start] = true;
            while (!queue.isEmpty()) {
                int current = queue.removeFirst();
                balance += demand[current] - supply[current];
                for (int next : links.get(current)) {
                    if (!seen[next]) {
                        seen[next] = true;
                        queue.add(next);
                    }
                }
            }
            through += Math.max(0.0, balance);
        }
        return parts < 2 ? 0.0 : through;
    }
}
