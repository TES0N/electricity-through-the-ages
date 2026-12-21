package dev.hector.electricity.engine;

public record BatterySpec(
        String id,
        String name,
        int year,
        Tier tier,
        String previousId,
        int capacityWattHours,
        double voltage,
        boolean rechargeable,
        String history
) {
    public String capacityLine() {
        return name + " (" + year + "): " + capacityWattHours + " Wh at " + (int) voltage + " V DC"
                + (rechargeable ? ", rechargeable" : ", not rechargeable")
                + (previousId == null ? "." : ". Requires the previous battery.");
    }
}
