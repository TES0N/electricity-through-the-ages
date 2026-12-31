package dev.hector.electricity.config;

import dev.hector.electricity.Constants;
import dev.hector.electricity.engine.Tier;
import dev.hector.electricity.engine.Tuning;
import dev.hector.electricity.platform.Services;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Properties;

/**
 * The common config file, config/electricity_through_the_ages.properties. It is written with the defaults on
 * first start. The defaults match 0.6.0, so a world plays the same until someone changes a value. On a server the
 * server's file decides; clients only use their own copy to show the level gates in the handbook.
 */
public final class ElectricityConfig {
    public static final String FILE = "electricity_through_the_ages.properties";

    private ElectricityConfig() {
    }

    public static Path path() {
        return Services.PLATFORM.configDir().resolve(FILE);
    }

    public static void load() {
        load(path());
    }

    public static void load(Path file) {
        Properties properties = new Properties();
        try {
            if (Files.exists(file)) {
                try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                    properties.load(reader);
                }
            }
        } catch (IOException | IllegalArgumentException error) {
            Constants.LOG.warn("Could not read {}: {}. Using the defaults.", file, error.getMessage());
        }
        int[] gates = new int[Tier.values().length];
        for (Tier tier : Tier.values()) {
            gates[tier.ordinal()] = intValue(properties, "level_gate." + key(tier), Tuning.defaultGate(tier));
        }
        Tuning.set(gates,
                doubleValue(properties, "cable_loss_multiplier", 1.0),
                doubleValue(properties, "conversion_loss_multiplier", 1.0),
                doubleValue(properties, "point_gain_multiplier", 1.0));
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, render(), StandardCharsets.UTF_8);
        } catch (IOException error) {
            Constants.LOG.warn("Could not write {}: {}", file, error.getMessage());
        }
        Constants.LOG.info("Electricity config: gates {}, cable loss x{}, conversion loss x{}, points x{}",
                java.util.Arrays.toString(gates), Tuning.wireLoss(), Tuning.conversionLoss(), Tuning.pointGain());
    }

    private static String key(Tier tier) {
        return tier.name().toLowerCase(Locale.ROOT);
    }

    /** The file as written back, with the values in use and a comment for each. */
    public static String render() {
        StringBuilder text = new StringBuilder();
        text.append("# Electricity Through the Ages settings. The defaults match version 0.6.0.\n");
        text.append("# Restart the game or server after a change.\n\n");
        text.append("# Electricity level needed for each tier's station, machines, and wires.\n");
        text.append("# A tier never needs less than the tier before it.\n");
        for (Tier tier : Tier.values()) {
            text.append("# ").append(tier.title()).append(" (default ").append(Tuning.defaultGate(tier)).append(")\n");
            text.append("level_gate.").append(key(tier)).append('=').append(Tuning.gate(tier)).append("\n");
        }
        text.append("\n# Multiplies wire resistance, so power lost along wires. 1.0 is the default, 0 means no loss.\n");
        text.append("cable_loss_multiplier=").append(Tuning.wireLoss()).append("\n");
        text.append("\n# Multiplies the loss in transformers, rectifiers, inverters, and other converters. 1.0 is the default.\n");
        text.append("conversion_loss_multiplier=").append(Tuning.conversionLoss()).append("\n");
        text.append("\n# Multiplies the Electricity points earned for crafting and for placing new kinds of blocks. 1.0 is the default.\n");
        text.append("point_gain_multiplier=").append(Tuning.pointGain()).append("\n");
        return text.toString();
    }

    private static int intValue(Properties properties, String key, int fallback) {
        try {
            return Integer.parseInt(properties.getProperty(key, String.valueOf(fallback)).trim());
        } catch (NumberFormatException error) {
            Constants.LOG.warn("Config {} is not a whole number. Using {}.", key, fallback);
            return fallback;
        }
    }

    private static double doubleValue(Properties properties, String key, double fallback) {
        try {
            return Double.parseDouble(properties.getProperty(key, String.valueOf(fallback)).trim());
        } catch (NumberFormatException error) {
            Constants.LOG.warn("Config {} is not a number. Using {}.", key, fallback);
            return fallback;
        }
    }
}
