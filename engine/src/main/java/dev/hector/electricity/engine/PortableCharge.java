package dev.hector.electricity.engine;

/** The portable battery and the stations that fill it. Charge is counted in whole units. */
public final class PortableCharge {
    public static final int UNITS = 100;
    /** One unit is half a watt-hour, so a full battery carries 50 Wh. */
    public static final double WATT_SECONDS_PER_UNIT = 1800.0;
    /** A charging station or pad holds enough for two portable batteries. */
    public static final double STATION_CAPACITY = 2 * UNITS * WATT_SECONDS_PER_UNIT;

    private PortableCharge() {
    }

    public static boolean isStation(String id) {
        return id.equals("charging_station") || id.equals("wireless_charging_pad");
    }

    /** Whole units that can move from a holder of energy into free space. */
    public static int unitsToMove(double available, double room, int unitLimit) {
        double units = Math.floor(Math.min(available, room) / WATT_SECONDS_PER_UNIT);
        return (int) Math.max(0, Math.min(unitLimit, units));
    }
}
