package dev.hector.electricity.client;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import dev.hector.electricity.registry.ModSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;

/** Client-side exhaust, steam, flame, and spark effects for running generators. */
public final class GeneratorEffects {
    private GeneratorEffects() {
    }

    public static void animate(Level level, BlockPos pos, String id, RandomSource random) {
        animate(level, pos, id, random, false);
    }

    /**
     * Particles for a running machine. The controller block also plays its running sound. A client calls this a
     * few times a second per block, so the short running loops overlap into a steady sound.
     */
    public static void animate(Level level, BlockPos pos, String id, RandomSource random, boolean withSound) {
        if (withSound) {
            SoundEvent running = ModSounds.runningSound(id);
            if (running != null) {
                level.playLocalSound(pos, running, SoundSource.BLOCKS, 0.45f, 0.95f + random.nextFloat() * 0.1f, false);
            }
            if (sparks(id) && random.nextInt(8) == 0) {
                level.playLocalSound(pos, ModSounds.SPARK, SoundSource.BLOCKS, 0.3f, 0.9f + random.nextFloat() * 0.3f, false);
            }
        }
        double x = pos.getX() + 0.5;
        double y = pos.getY() + 1.05;
        double z = pos.getZ() + 0.5;
        if (steam(id)) {
            level.addParticle(ParticleTypes.CLOUD, x, y, z, 0.0, 0.04, 0.0);
            level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, x, y, z, 0.0, 0.03, 0.0);
            if (random.nextInt(3) == 0) {
                level.addParticle(ParticleTypes.POOF, x, y + 0.1, z, 0.0, 0.02, 0.0);
            }
        } else if (burns(id)) {
            level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, x, y, z, 0.0, 0.05, 0.0);
            level.addParticle(ParticleTypes.SMOKE, x, y, z, 0.0, 0.04, 0.0);
            if (random.nextInt(4) == 0) {
                level.addParticle(ParticleTypes.LARGE_SMOKE, x, y + 0.15, z, 0.0, 0.03, 0.0);
            }
            if (firebox(id)) {
                level.addParticle(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 0.45, pos.getZ() + 0.15, 0.0, 0.01, 0.0);
                if (random.nextInt(3) == 0) {
                    level.addParticle(ParticleTypes.SMALL_FLAME, pos.getX() + 0.35, pos.getY() + 0.4, pos.getZ() + 0.2, 0.0, 0.01, 0.0);
                }
            }
        }
        if (sparks(id) && random.nextInt(2) == 0) {
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, x, pos.getY() + 0.7, z, 0.0, 0.02, 0.0);
        }
        if (random.nextInt(12) == 0) {
            if (steam(id)) {
                level.playLocalSound(pos, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 0.25f, 1.3f, false);
            } else if (burns(id)) {
                level.playLocalSound(pos, SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 0.35f, 0.9f, false);
            }
        }
    }

    private static boolean steam(String id) {
        return id.contains("steam") || id.equals("exhaust_stack") || id.equals("boiler_firebox");
    }

    private static boolean burns(String id) {
        return id.contains("gas") || id.contains("combustion") || id.contains("diesel") || id.contains("coal")
                || id.equals("exhaust_pipe") || id.equals("radiator_vent") || id.equals("combined_cycle_turbine")
                || id.equals("early_combustion_generator") || id.equals("early_gas_generator");
    }

    private static boolean firebox(String id) {
        return id.equals("boiler_firebox") || id.equals("radiator_vent") || id.contains("combustion")
                || id.contains("diesel") || id.contains("gas") || id.contains("steam");
    }

    private static boolean sparks(String id) {
        return id.contains("coil") || id.contains("converter") || id.contains("turbine") || id.contains("alternator")
                || id.equals("rectifier") || id.equals("inverter") || id.equals("hvdc_converter")
                || id.equals("modern_wind_turbine") || id.equals("steam_turbine");
    }
}
