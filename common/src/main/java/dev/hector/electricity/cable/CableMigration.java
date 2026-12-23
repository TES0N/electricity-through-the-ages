package dev.hector.electricity.cable;

import dev.hector.electricity.block.CableBlock;
import dev.hector.electricity.registry.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

/**
 * Old worlds used one cable for every circuit. A legacy run becomes DC cable,
 * unless the run only touches AC ports: then it becomes single-phase, or
 * three-phase when it touches a three-phase machine or was high-voltage cable.
 */
public final class CableMigration {
    private CableMigration() {
    }

    public static void migrateIfLegacy(ServerLevel level, BlockPos start) {
        BlockState state = level.getBlockState(start);
        if (!(state.getBlock() instanceof CableBlock cable) || !cable.legacy()) {
            return;
        }
        Set<BlockPos> run = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(start);
        run.add(start);
        boolean highVoltage = cable.machineId().equals("high_voltage_cable");
        boolean sawDc = false;
        boolean sawSingle = false;
        boolean sawThree = false;
        while (!queue.isEmpty() && run.size() < 256) {
            BlockPos current = queue.removeFirst();
            BlockState currentState = level.getBlockState(current);
            if (currentState.getBlock() instanceof CableBlock currentCable && currentCable.machineId().equals("high_voltage_cable")) {
                highVoltage = true;
            }
            for (Direction direction : Direction.values()) {
                BlockPos next = current.relative(direction);
                BlockState neighbor = level.getBlockState(next);
                if (neighbor.getBlock() instanceof CableBlock neighborCable && neighborCable.legacy()) {
                    if (run.add(next)) {
                        queue.add(next);
                    }
                    continue;
                }
                String id = CablePorts.idOf(neighbor);
                if (id == null) {
                    continue;
                }
                Set<CableKind> ports = CablePorts.ports(id);
                sawDc |= ports.contains(CableKind.DC) && ports.size() == 1;
                sawSingle |= ports.contains(CableKind.SINGLE_PHASE) && !ports.contains(CableKind.THREE_PHASE);
                sawThree |= ports.contains(CableKind.THREE_PHASE);
            }
        }
        String target = "dc_cable";
        if (highVoltage || (sawThree && !sawDc)) {
            target = "ac_three_phase_cable";
        } else if (sawSingle && !sawDc && !sawThree) {
            target = "ac_single_phase_cable";
        } else if (sawThree && sawSingle && !sawDc) {
            target = "ac_three_phase_cable";
        }
        Block block = ModContent.BLOCKS.get(target);
        for (BlockPos pos : run) {
            BlockState previous = level.getBlockState(pos);
            Direction.Axis axis = previous.hasProperty(CableBlock.AXIS) ? previous.getValue(CableBlock.AXIS) : Direction.Axis.Z;
            level.setBlock(pos, block.defaultBlockState().setValue(CableBlock.AXIS, axis), 3, 0);
        }
        for (BlockPos pos : run) {
            CableBlock.refreshAround(level, pos);
        }
    }
}
