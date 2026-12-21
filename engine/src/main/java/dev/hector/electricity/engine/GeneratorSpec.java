package dev.hector.electricity.engine;

public record GeneratorSpec(
        String id,
        String name,
        String family,
        int familyTier,
        int year,
        Tier tier,
        String previousId,
        CurrentKind kind,
        double voltage,
        double watts,
        String history
) {
    public String outputLine() {
        return name + " (" + year + "): " + kind + " " + (int) voltage + " V, " + (int) watts + " W"
                + (previousId == null ? "." : ". Requires the previous " + family + " machine.");
    }
}
