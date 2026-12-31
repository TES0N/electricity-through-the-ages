package dev.hector.electricity.engine;

public enum Tier {
    FIRST_SOURCES(1, "First sources", 1800, CurrentKind.DC, "Voltaic Bench", 0),
    EARLY_DC(2, "Early DC power", 1831, CurrentKind.DC, "Dynamo Workbench", 5),
    AC_POWER(3, "AC power", 1888, CurrentKind.AC, "Alternator Workbench", 12),
    CONVERSION(4, "Conversion", 1902, CurrentKind.EITHER, "Converter Workbench", 20),
    MODERN(5, "Modern electricity", 1954, CurrentKind.EITHER, "Modern Electrical Station", 30);

    private final int number;
    private final String title;
    private final int year;
    private final CurrentKind current;
    private final String stationName;
    private final int requiredLevel;

    Tier(int number, String title, int year, CurrentKind current, String stationName, int requiredLevel) {
        this.number = number;
        this.title = title;
        this.year = year;
        this.current = current;
        this.stationName = stationName;
        this.requiredLevel = requiredLevel;
    }

    public int number() {
        return number;
    }

    public String title() {
        return title;
    }

    public int year() {
        return year;
    }

    public CurrentKind current() {
        return current;
    }

    public String stationName() {
        return stationName;
    }

    public int requiredLevel() {
        return Tuning.gate(this);
    }

    public Tier previous() {
        return number == 1 ? null : values()[ordinal() - 1];
    }
}
