package dev.hector.electricity.engine;

public enum CurrentKind {
    DC,
    AC,
    /** Runs on either current, such as a universal motor. */
    EITHER
}
