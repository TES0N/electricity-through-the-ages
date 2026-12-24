package dev.hector.electricity.engine;

public enum LoadStatus {
    RUNNING("Running"),
    LOW_VOLTAGE("Voltage too low"),
    NO_POWER("No power"),
    WRONG_CURRENT("Wrong current type"),
    WRONG_FREQUENCY("Wrong frequency"),
    OVERVOLTAGE("Voltage too high"),
    OVERLOAD("Overloaded"),
    SHORT_SUPPLY("Not enough power");

    private final String message;

    LoadStatus(String message) {
        this.message = message;
    }

    public String message() {
        return message;
    }

    public double speedFactor(double deliveredVoltage, double ratedVoltage) {
        return switch (this) {
            case RUNNING -> 1.0;
            case LOW_VOLTAGE -> Math.max(0.15, deliveredVoltage / ratedVoltage);
            default -> 0.0;
        };
    }
}
