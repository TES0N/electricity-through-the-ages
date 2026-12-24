package dev.hector.electricity.engine;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Electricity points for every player. It saves as a flat map of names to numbers. A bare player id
 * is that player's points, which is the only kind of entry that worlds saved by 0.4.0 contain.
 */
public final class ProgressLedger {
    public static final int MILESTONE_BONUS = 8;
    public static final long TICKS_PER_HOUR = 72000L;

    private static final String MILESTONE = "milestone/";
    private static final String HOUR = "hour/";
    private static final String HOUR_POINTS = "hour_points/";

    private final Map<UUID, Integer> points = new HashMap<>();
    private final Map<UUID, Set<String>> milestones = new HashMap<>();
    private final Map<UUID, Integer> hours = new HashMap<>();
    private final Map<UUID, Integer> hourPoints = new HashMap<>();

    public int points(UUID id) {
        return points.getOrDefault(id, 0);
    }

    /** Adds points every time, with a bonus the first time a milestone is reached. */
    public void add(UUID id, int amount, String milestone) {
        int bonus = milestone != null && reach(id, milestone) ? MILESTONE_BONUS : 0;
        points.merge(id, amount + bonus, Integer::sum);
    }

    /** Adds points and the bonus only the first time, so placing the same block again earns nothing. */
    public boolean addOnce(UUID id, int amount, String milestone) {
        if (!reach(id, milestone)) {
            return false;
        }
        points.merge(id, amount + MILESTONE_BONUS, Integer::sum);
        return true;
    }

    /** One point for a running machine, up to the hourly cap. Returns false once the cap is reached. */
    public boolean addRunning(UUID id, long gameTime) {
        int hour = (int) (gameTime / TICKS_PER_HOUR);
        if (hours.getOrDefault(id, -1) != hour) {
            hours.put(id, hour);
            hourPoints.put(id, 0);
        }
        int earned = hourPoints.getOrDefault(id, 0);
        if (earned >= ElectricityLevel.RUNNING_POINTS_PER_HOUR_CAP) {
            return false;
        }
        hourPoints.put(id, earned + 1);
        points.merge(id, 1, Integer::sum);
        return true;
    }

    private boolean reach(UUID id, String milestone) {
        return milestones.computeIfAbsent(id, key -> new HashSet<>()).add(milestone);
    }

    public Map<String, Integer> toMap() {
        Map<String, Integer> map = new HashMap<>();
        points.forEach((id, value) -> map.put(id.toString(), value));
        milestones.forEach((id, names) -> names.forEach(name -> map.put(MILESTONE + id + "/" + name, 1)));
        hours.forEach((id, value) -> map.put(HOUR + id, value));
        hourPoints.forEach((id, value) -> map.put(HOUR_POINTS + id, value));
        return map;
    }

    public static ProgressLedger fromMap(Map<String, Integer> map) {
        ProgressLedger ledger = new ProgressLedger();
        map.forEach((key, value) -> {
            if (key.startsWith(MILESTONE)) {
                String rest = key.substring(MILESTONE.length());
                int split = rest.indexOf('/');
                ledger.reach(UUID.fromString(rest.substring(0, split)), rest.substring(split + 1));
            } else if (key.startsWith(HOUR_POINTS)) {
                ledger.hourPoints.put(UUID.fromString(key.substring(HOUR_POINTS.length())), value);
            } else if (key.startsWith(HOUR)) {
                ledger.hours.put(UUID.fromString(key.substring(HOUR.length())), value);
            } else {
                ledger.points.put(UUID.fromString(key), value);
            }
        });
        return ledger;
    }
}
