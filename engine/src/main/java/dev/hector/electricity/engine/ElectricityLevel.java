package dev.hector.electricity.engine;

public final class ElectricityLevel {
    public static final int POINTS_PER_LEVEL = 20;
    public static final int RUNNING_POINTS_PER_HOUR_CAP = 40;

    private ElectricityLevel() {
    }

    public static int levelForPoints(int points) {
        return Math.max(0, points / POINTS_PER_LEVEL);
    }

    public static boolean canUse(Tier tier, int level) {
        return level >= tier.requiredLevel();
    }

    public static int pointsToNextLevel(int points) {
        int into = points % POINTS_PER_LEVEL;
        return POINTS_PER_LEVEL - into;
    }
}
