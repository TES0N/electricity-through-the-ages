package dev.hector.electricity.cable;

import dev.hector.electricity.block.CableBlock;
import dev.hector.electricity.block.ElectricalBlock;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

import java.util.EnumSet;
import java.util.Set;

/** Which cable a machine port accepts, and whether two neighbors may carry power. */
public final class CablePorts {
    private CablePorts() {
    }

    public static boolean isCable(String id) {
        return kindOfCable(id) != null;
    }

    public static boolean isLegacyCable(String id) {
        return id.equals("copper_wire_block")
                || id.equals("insulated_copper_wire_block")
                || id.equals("rubber_insulated_wire_block")
                || id.equals("voltaite_wire_block")
                || id.equals("high_voltage_cable");
    }

    public static CableKind kindOfCable(String id) {
        return switch (id) {
            case "dc_cable", "copper_wire_block", "insulated_copper_wire_block", "rubber_insulated_wire_block", "voltaite_wire_block" -> CableKind.DC;
            case "ac_single_phase_cable" -> CableKind.SINGLE_PHASE;
            case "ac_three_phase_cable", "high_voltage_cable" -> CableKind.THREE_PHASE;
            default -> null;
        };
    }

    public static String migratedId(String legacyId) {
        return legacyId.equals("high_voltage_cable") ? "ac_three_phase_cable" : "dc_cable";
    }

    public static Set<CableKind> ports(String machineId) {
        if (isCable(machineId)) {
            return EnumSet.of(kindOfCable(machineId));
        }
        return switch (machineId) {
            case "rectifier", "inverter", "rotary_converter", "universal_motor" -> EnumSet.of(CableKind.DC, CableKind.SINGLE_PHASE);
            case "step_down_transformer", "ac_distribution_panel" -> EnumSet.of(CableKind.THREE_PHASE, CableKind.SINGLE_PHASE);
            case "hvdc_converter" -> EnumSet.of(CableKind.THREE_PHASE, CableKind.DC);
            case "street_light", "isolation_transformer" -> EnumSet.of(CableKind.SINGLE_PHASE);
            case "phase_converter" -> EnumSet.of(CableKind.SINGLE_PHASE, CableKind.THREE_PHASE);
            case "alternator", "wind_alternator", "water_turbine", "steam_turbine", "gas_engine_generator",
                    "diesel_generator", "modern_gas_generator", "modern_combustion_generator", "gas_turbine",
                    "combined_cycle_turbine", "modern_wind_turbine", "ac_induction_motor", "step_up_transformer",
                    "transmission_pylon", "circuit_breaker", "voltage_regulator", "surge_protector", "grid_controller" ->
                    EnumSet.of(CableKind.THREE_PHASE);
            case "nuclear_reactor", "steel_machine_casing", "copper_coil_block", "boiler_firebox", "exhaust_stack",
                    "radiator_vent", "exhaust_pipe", "engine_block", "steel_tower_post" -> EnumSet.noneOf(CableKind.class);
            default -> EnumSet.of(CableKind.DC);
        };
    }

    public static boolean compatible(BlockState from, BlockState to) {
        String fromId = idOf(from);
        String toId = idOf(to);
        if (fromId == null || toId == null) {
            return false;
        }
        Set<CableKind> fromPorts = ports(fromId);
        Set<CableKind> toPorts = ports(toId);
        if (fromPorts.isEmpty() || toPorts.isEmpty()) {
            return false;
        }
        for (CableKind kind : fromPorts) {
            if (toPorts.contains(kind)) {
                return true;
            }
        }
        return false;
    }

    public static boolean linked(BlockState from, Direction direction, BlockState to) {
        if (!compatible(from, to)) {
            return false;
        }
        // Open ends on an unconnected run are visual only. Power needs a compatible neighbor.
        if (from.getBlock() instanceof CableBlock && !CableBlock.connected(from, direction)) {
            return false;
        }
        if (to.getBlock() instanceof CableBlock && !CableBlock.connected(to, direction.getOpposite())) {
            return false;
        }
        return true;
    }

    public static String idOf(BlockState state) {
        if (state.getBlock() instanceof CableBlock cable) {
            return cable.machineId();
        }
        if (state.getBlock() instanceof ElectricalBlock electrical) {
            return electrical.machineId();
        }
        return null;
    }

    public static boolean threePhaseSource(String id) {
        return ports(id).contains(CableKind.THREE_PHASE) && !ports(id).contains(CableKind.DC) && !ports(id).contains(CableKind.SINGLE_PHASE)
                && (id.contains("alternator") || id.contains("turbine") || id.contains("generator") || id.equals("modern_wind_turbine"));
    }

    public static boolean singlePhaseLoad(String id) {
        return id.equals("street_light") || id.equals("universal_motor");
    }

    public static boolean threePhaseLoad(String id) {
        return id.equals("ac_induction_motor");
    }
}
