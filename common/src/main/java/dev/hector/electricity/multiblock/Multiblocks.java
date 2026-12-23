package dev.hector.electricity.multiblock;

import dev.hector.electricity.block.ElectricalBlock;
import dev.hector.electricity.block.MultiblockPartBlock;
import dev.hector.electricity.registry.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.ArrayList;
import java.util.List;

/** Structure checks for the steam, combustion, and industrial wind machines. */
public final class Multiblocks {
    private Multiblocks() {
    }

    public record Part(int dx, int dy, int dz, String blockId) {
    }

    public static boolean isController(String id) {
        return id.equals("steam_turbine")
                || id.equals("diesel_generator")
                || id.equals("gas_engine_generator")
                || id.equals("modern_combustion_generator")
                || id.equals("modern_gas_generator")
                || id.equals("modern_wind_turbine");
    }

    public static boolean isGenerator(String id) {
        return dev.hector.electricity.engine.Catalogs.GENERATORS.stream().anyMatch(spec -> spec.id().equals(id))
                || id.equals("nuclear_reactor");
    }

    public static List<Part> layout(String controllerId) {
        if (controllerId.equals("steam_turbine")) {
            return steamLayout();
        }
        if (controllerId.equals("modern_wind_turbine")) {
            return windLayout();
        }
        if (isController(controllerId)) {
            return combustionLayout();
        }
        return List.of();
    }

    public static String missing(Level level, BlockPos controller, String controllerId) {
        for (Part part : layout(controllerId)) {
            BlockPos pos = controller.offset(part.dx(), part.dy(), part.dz());
            if (!matches(level.getBlockState(pos), part.blockId())) {
                return pretty(part.blockId()) + " at " + pos.getX() + " " + pos.getY() + " " + pos.getZ();
            }
        }
        if (controllerId.equals("modern_wind_turbine") && !level.canSeeSky(controller.above())) {
            return "clear sky above the turbine hub";
        }
        return "";
    }

    public static boolean isFormed(Level level, BlockPos controller, String controllerId) {
        return isController(controllerId) && missing(level, controller, controllerId).isEmpty();
    }

    public static void assemble(Level level, BlockPos controller, String controllerId) {
        Block block = ModContent.BLOCKS.get(controllerId);
        if (block != null) {
            level.setBlock(controller, block.defaultBlockState(), 3, 0);
        }
        for (Part part : layout(controllerId)) {
            Block partBlock = ModContent.BLOCKS.get(part.blockId());
            if (partBlock != null) {
                level.setBlock(controller.offset(part.dx(), part.dy(), part.dz()), partBlock.defaultBlockState(), 3, 0);
            }
        }
        refresh(level, controller, controllerId, null);
    }

    public static void refreshNearby(Level level, BlockPos origin) {
        for (int dy = -6; dy <= 2; dy++) {
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    BlockPos pos = origin.offset(dx, dy, dz);
                    if (level.getBlockState(pos).getBlock() instanceof ElectricalBlock electrical && isController(electrical.machineId())) {
                        refresh(level, pos, electrical.machineId(), null);
                    }
                }
            }
        }
    }

    public static void refresh(Level level, BlockPos controller, String controllerId, ServerPlayer player) {
        boolean formed = isFormed(level, controller, controllerId);
        boolean lit = formed && isLit(level.getBlockState(controller));
        setPartsLit(level, controller, controllerId, lit);
        if (formed && level instanceof ServerLevel serverLevel) {
            String key = controller.getX() + "," + controller.getY() + "," + controller.getZ();
            if (FORMED_NOW.add(key)) {
                serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, controller.getX() + 0.5, controller.getY() + 1.0, controller.getZ() + 0.5, 24, 0.8, 0.6, 0.8, 0.02);
                serverLevel.sendParticles(ParticleTypes.CLOUD, controller.getX() + 0.5, controller.getY() + 1.2, controller.getZ() + 0.5, 12, 0.5, 0.3, 0.5, 0.01);
                ServerPlayer target = player;
                if (target == null && serverLevel.getNearestPlayer(controller.getX(), controller.getY(), controller.getZ(), 12, false) instanceof ServerPlayer nearest) {
                    target = nearest;
                }
                if (target != null) {
                    target.sendSystemMessage(Component.literal(pretty(controllerId) + " assembled."));
                }
            }
        } else {
            FORMED_NOW.remove(controller.getX() + "," + controller.getY() + "," + controller.getZ());
        }
    }

    private static final java.util.Set<String> FORMED_NOW = java.util.concurrent.ConcurrentHashMap.newKeySet();

    public static String inspect(Level level, BlockPos controller, String controllerId) {
        String missing = missing(level, controller, controllerId);
        if (missing.isEmpty()) {
            return pretty(controllerId) + " is assembled.";
        }
        return pretty(controllerId) + " is incomplete. Missing " + missing + ".";
    }

    public static String inspectClicked(Level level, BlockPos pos) {
        if (level.getBlockState(pos).getBlock() instanceof ElectricalBlock electrical && isController(electrical.machineId())) {
            return inspect(level, pos, electrical.machineId());
        }
        for (int dy = -6; dy <= 2; dy++) {
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    BlockPos controller = pos.offset(dx, dy, dz);
                    if (level.getBlockState(controller).getBlock() instanceof ElectricalBlock electrical && isController(electrical.machineId())) {
                        for (Part part : layout(electrical.machineId())) {
                            if (controller.offset(part.dx(), part.dy(), part.dz()).equals(pos)) {
                                return inspect(level, controller, electrical.machineId());
                            }
                        }
                    }
                }
            }
        }
        return "This block is not part of an assembled machine.";
    }

    public static void setLit(Level level, BlockPos pos, boolean lit) {
        BlockState state = level.getBlockState(pos);
        if (state.hasProperty(BlockStateProperties.LIT) && state.getValue(BlockStateProperties.LIT) != lit) {
            level.setBlock(pos, state.setValue(BlockStateProperties.LIT, lit), 3, 0);
        }
    }

    public static void setPartsLit(Level level, BlockPos controller, String controllerId, boolean lit) {
        for (Part part : layout(controllerId)) {
            BlockPos pos = controller.offset(part.dx(), part.dy(), part.dz());
            if (level.getBlockState(pos).getBlock() instanceof MultiblockPartBlock) {
                setLit(level, pos, lit);
            }
        }
    }

    public static double windScale(BlockPos hub) {
        return 0.75 + Math.min(0.75, Math.max(0, hub.getY() - 64) * 0.012);
    }

    private static boolean isLit(BlockState state) {
        return state.hasProperty(BlockStateProperties.LIT) && state.getValue(BlockStateProperties.LIT);
    }

    private static boolean matches(BlockState state, String blockId) {
        Block block = ModContent.BLOCKS.get(blockId);
        return block != null && state.is(block);
    }

    private static List<Part> steamLayout() {
        List<Part> parts = new ArrayList<>();
        parts.add(new Part(-1, 0, 0, "boiler_firebox"));
        parts.add(new Part(1, 0, 0, "boiler_firebox"));
        parts.add(new Part(-1, 0, 1, "steel_machine_casing"));
        parts.add(new Part(0, 0, 1, "copper_coil_block"));
        parts.add(new Part(1, 0, 1, "steel_machine_casing"));
        parts.add(new Part(-1, 1, 0, "exhaust_stack"));
        parts.add(new Part(0, 1, 0, "copper_coil_block"));
        parts.add(new Part(1, 1, 0, "exhaust_stack"));
        parts.add(new Part(-1, 1, 1, "steel_machine_casing"));
        parts.add(new Part(0, 1, 1, "copper_coil_block"));
        parts.add(new Part(1, 1, 1, "steel_machine_casing"));
        return parts;
    }

    private static List<Part> combustionLayout() {
        List<Part> parts = new ArrayList<>();
        parts.add(new Part(-1, 0, 0, "radiator_vent"));
        parts.add(new Part(1, 0, 0, "radiator_vent"));
        parts.add(new Part(-1, 0, 1, "steel_machine_casing"));
        parts.add(new Part(0, 0, 1, "engine_block"));
        parts.add(new Part(1, 0, 1, "steel_machine_casing"));
        parts.add(new Part(-1, 1, 0, "exhaust_pipe"));
        parts.add(new Part(0, 1, 0, "copper_coil_block"));
        parts.add(new Part(1, 1, 0, "exhaust_pipe"));
        parts.add(new Part(-1, 1, 1, "steel_machine_casing"));
        parts.add(new Part(0, 1, 1, "copper_coil_block"));
        parts.add(new Part(1, 1, 1, "steel_machine_casing"));
        return parts;
    }

    private static List<Part> windLayout() {
        List<Part> parts = new ArrayList<>();
        for (int i = 1; i <= 5; i++) {
            parts.add(new Part(0, -i, 0, "steel_tower_post"));
        }
        return parts;
    }

    public static String pretty(String id) {
        String[] bits = id.split("_");
        StringBuilder text = new StringBuilder();
        for (String bit : bits) {
            if (!text.isEmpty()) {
                text.append(' ');
            }
            text.append(Character.toUpperCase(bit.charAt(0))).append(bit.substring(1));
        }
        return text.toString();
    }
}
