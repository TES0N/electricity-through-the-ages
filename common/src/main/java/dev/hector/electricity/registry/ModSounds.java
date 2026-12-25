package dev.hector.electricity.registry;

import net.minecraft.sounds.SoundEvent;

/**
 * The mod's own sounds, defined in assets/electricity_through_the_ages/sounds.json.
 * They are played by name, so no loader needs a sound registry entry for them.
 */
public final class ModSounds {
    public static final SoundEvent GENERATOR_HUM = event("machine.generator_hum");
    public static final SoundEvent DYNAMO_WHIR = event("machine.dynamo_whir");
    public static final SoundEvent STEAM_ENGINE = event("machine.steam_engine");
    public static final SoundEvent ENGINE_RUNNING = event("machine.engine_running");
    public static final SoundEvent TURBINE_WHINE = event("machine.turbine_whine");
    public static final SoundEvent SPARK = event("machine.spark");
    public static final SoundEvent HAND_CRANK = event("machine.hand_crank");
    public static final SoundEvent ELECTRIC_BELL = event("machine.electric_bell");
    public static final SoundEvent BREAKER_TRIP = event("machine.breaker_trip");

    private ModSounds() {
    }

    private static SoundEvent event(String name) {
        return SoundEvent.createVariableRangeEvent(ModContent.id(name));
    }

    /** The running sound of a generator, or null when it runs silently, like a solar panel or a cell. */
    public static SoundEvent runningSound(String id) {
        if (id.contains("solar") || id.equals("nuclear_reactor")) {
            return id.equals("nuclear_reactor") ? GENERATOR_HUM : null;
        }
        if (id.contains("steam") && !id.contains("turbine")) {
            return STEAM_ENGINE;
        }
        if (id.contains("turbine")) {
            return TURBINE_WHINE;
        }
        if (id.contains("diesel") || id.contains("combustion") || id.contains("gas_engine") || id.contains("gas_generator")) {
            return ENGINE_RUNNING;
        }
        if (id.equals("hand_crank_generator")) {
            return DYNAMO_WHIR;
        }
        if (id.contains("dynamo") || id.contains("windmill") || id.equals("copper_coil_block")) {
            return DYNAMO_WHIR;
        }
        if (id.contains("alternator") || id.contains("converter") || id.contains("transformer")) {
            return GENERATOR_HUM;
        }
        return null;
    }
}
