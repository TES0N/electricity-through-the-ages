package dev.hector.electricity.block;

import dev.hector.electricity.craft.Metalworking;
import dev.hector.electricity.engine.BatterySpec;
import dev.hector.electricity.engine.Catalogs;
import dev.hector.electricity.engine.CurrentKind;
import dev.hector.electricity.engine.GeneratorSpec;
import dev.hector.electricity.engine.NetworkSolver;
import dev.hector.electricity.engine.WireMaterial;
import dev.hector.electricity.progress.ElectricProgress;
import dev.hector.electricity.registry.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ElectricalBlockEntity extends BlockEntity {
    private int fuelTicks;
    private double storedWattSeconds;
    private boolean rodInserted;
    private String status = "Idle";

    public ElectricalBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.ELECTRICAL_ENTITY, pos, state);
    }

    public String machineId() {
        if (getBlockState().getBlock() instanceof ElectricalBlock electrical) {
            return electrical.machineId();
        }
        return "unknown";
    }

    public void addFuel(int ticks) {
        fuelTicks += ticks;
        setChanged();
    }

    public boolean acceptFuel(ItemStack stack) {
        String id = machineId();
        boolean burns = id.contains("steam") || id.contains("gas") || id.contains("combustion") || id.contains("diesel") || id.equals("combined_cycle_turbine");
        if (!burns) {
            return false;
        }
        if (stack.is(holder -> holder.value() == Items.COAL || holder.value() == Items.CHARCOAL || holder.value() == Items.COAL_BLOCK)) {
            fuelTicks += stack.is(holder -> holder.value() == Items.COAL_BLOCK) ? 1600 : 200;
            setChanged();
            return true;
        }
        return false;
    }

    public void insertRod() {
        rodInserted = true;
        setChanged();
    }

    public boolean crush(Player player, ItemStack stack) {
        if (!(level instanceof ServerLevel serverLevel) || !Metalworking.isCrushable(stack)) {
            return false;
        }
        solve(serverLevel);
        if (status == null || !status.contains("Running")) {
            if (player instanceof ServerPlayer serverPlayer) {
                serverPlayer.sendSystemMessage(Component.literal("The ore crusher needs DC power. Place it beside a voltaic pile or another DC source."));
            }
            return false;
        }
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        ItemStack dust = new ItemStack(ModContent.ITEMS.get("voltaite_dust"), 2);
        player.getInventory().placeItemBackInInventory(dust, net.minecraft.util.Prediction.SERVER_ONLY);
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.sendSystemMessage(Component.literal("Crushed ore into 2 voltaite dust."));
        }
        return true;
    }

    public String statusLine() {
        return machineId().replace('_', ' ') + ": " + status;
    }

    public String status() {
        return status;
    }

    public double storedWattHours() {
        return storedWattSeconds / 3600.0;
    }

    public void solveNow(ServerLevel level) {
        solve(level);
    }

    public static void tick(Level level, BlockPos pos, ElectricalBlockEntity entity) {
        if (!(level instanceof ServerLevel serverLevel) || serverLevel.getGameTime() % 10 != 0) {
            return;
        }
        if (!entity.isNetworkLeader(serverLevel)) {
            return;
        }
        entity.solve(serverLevel);
    }

    private boolean isNetworkLeader(ServerLevel level) {
        for (BlockPos other : connected(level)) {
            if (other.compareTo(worldPosition) < 0) {
                return false;
            }
        }
        return true;
    }

    private List<BlockPos> connected(ServerLevel level) {
        List<BlockPos> found = new ArrayList<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> seen = new HashSet<>();
        queue.add(worldPosition);
        seen.add(worldPosition);
        while (!queue.isEmpty() && found.size() < 256) {
            BlockPos current = queue.removeFirst();
            if (!(level.getBlockEntity(current) instanceof ElectricalBlockEntity)) {
                continue;
            }
            found.add(current);
            for (Direction direction : Direction.values()) {
                BlockPos next = current.relative(direction);
                if (seen.add(next) && level.getBlockEntity(next) instanceof ElectricalBlockEntity) {
                    queue.add(next);
                }
            }
        }
        return found;
    }

    private void solve(ServerLevel level) {
        List<BlockPos> network = connected(level);
        List<NetworkSolver.Source> sources = new ArrayList<>();
        List<NetworkSolver.Load> loads = new ArrayList<>();
        List<ElectricalBlockEntity> batteries = new ArrayList<>();
        WireMaterial wire = WireMaterial.BARE_COPPER;
        int wires = 0;
        boolean running = false;
        boolean rectifier = false;
        boolean inverter = false;
        boolean rotary = false;
        boolean stepUp = false;
        boolean stepDown = false;

        for (BlockPos pos : network) {
            if (level.getBlockEntity(pos) instanceof ElectricalBlockEntity node) {
                String id = node.machineId();
                rectifier |= id.equals("rectifier");
                inverter |= id.equals("inverter");
                rotary |= id.equals("rotary_converter");
                stepUp |= id.equals("step_up_transformer");
                stepDown |= id.equals("step_down_transformer");
            }
        }

        for (BlockPos pos : network) {
            if (!(level.getBlockEntity(pos) instanceof ElectricalBlockEntity node)) {
                continue;
            }
            String id = node.machineId();
            wire = betterWire(wire, id);
            if (id.endsWith("wire_block") || id.equals("high_voltage_cable") || id.equals("transmission_pylon")) {
                wires++;
            }
            double output = node.currentOutput(level, pos);
            GeneratorSpec generator = Catalogs.GENERATORS.stream().filter(spec -> spec.id().equals(id)).findFirst().orElse(null);
            if (generator != null && output > 0) {
                sources.add(new NetworkSolver.Source(generator.kind(), generator.voltage(), output, 60));
                running = true;
                if (node.fuelTicks > 0) {
                    node.fuelTicks = Math.max(0, node.fuelTicks - 10);
                    node.setChanged();
                }
            }
            if (id.equals("voltaic_pile") || id.equals("galvanic_cell") || id.equals("daniell_cell")) {
                BatterySpec battery = Catalogs.battery(id);
                if (node.storedWattSeconds <= 0 && node.fuelTicks == 0) {
                    node.storedWattSeconds = battery.capacityWattHours() * 3600.0;
                }
                if (node.storedWattSeconds > 0) {
                    sources.add(new NetworkSolver.Source(CurrentKind.DC, battery.voltage(), 40, 60));
                    node.storedWattSeconds = Math.max(0, node.storedWattSeconds - 40 * 0.5);
                    running = true;
                }
            }
            BatterySpec storedBattery = Catalogs.BATTERIES.stream().filter(spec -> spec.id().equals(id)).findFirst().orElse(null);
            if (storedBattery != null && node.storedWattSeconds <= 0 && !storedBattery.rechargeable() && node.fuelTicks == 0
                    && (id.equals("voltaic_pile") || id.equals("galvanic_cell") || id.equals("daniell_cell"))) {
                node.storedWattSeconds = storedBattery.capacityWattHours() * 3600.0;
            }
            BatterySpec battery = Catalogs.BATTERIES.stream().filter(spec -> spec.id().equals(id) && spec.rechargeable()).findFirst().orElse(null);
            if (battery != null) {
                batteries.add(node);
                if (node.storedWattSeconds > 0) {
                    sources.add(new NetworkSolver.Source(CurrentKind.DC, battery.voltage(), Math.min(200, battery.capacityWattHours()), 60));
                }
            }
            if (id.equals("nuclear_reactor") && node.rodInserted && dev.hector.electricity.nuclear.NuclearState.enabled(level)) {
                node.status = "Peaceful reactor heating a nearby steam turbine";
                node.setChanged();
            }
            LoadSpec load = loadOf(id);
            if (load != null) {
                loads.add(new NetworkSolver.Load(id, load.kind, load.voltage, load.watts, 60));
            }
        }

        List<NetworkSolver.Source> converted = new ArrayList<>(sources);
        for (NetworkSolver.Source source : sources) {
            if ((rectifier || rotary) && source.kind() == CurrentKind.AC) {
                double kept = rotary && !rectifier ? 0.85 : 1.0 - dev.hector.electricity.engine.ElectricityMath.CONVERTER_LOSS;
                converted.add(new NetworkSolver.Source(CurrentKind.DC, source.voltage(), source.maxWatts() * kept, 60));
            }
            if ((inverter || rotary) && source.kind() == CurrentKind.DC) {
                double kept = rotary && !inverter ? 0.85 : 1.0 - dev.hector.electricity.engine.ElectricityMath.CONVERTER_LOSS;
                converted.add(new NetworkSolver.Source(CurrentKind.AC, source.voltage(), source.maxWatts() * kept, 60));
            }
        }
        NetworkSolver.Solution solution = NetworkSolver.solve(
                converted,
                loads,
                wire,
                Math.max(1, wires),
                new NetworkSolver.Transformers(stepUp, stepDown)
        );
        double used = solution.loads().stream().mapToDouble(NetworkSolver.LoadResult::deliveredWatts).sum();
        double produced = sources.stream().mapToDouble(NetworkSolver.Source::maxWatts).sum();
        if (produced > used) {
            double surplus = (produced - used) * 0.5;
            for (ElectricalBlockEntity battery : batteries) {
                BatterySpec spec = Catalogs.battery(battery.machineId());
                double capacity = spec.capacityWattHours() * 3600.0;
                double room = capacity - battery.storedWattSeconds;
                double moved = Math.min(room, surplus);
                battery.storedWattSeconds += moved;
                surplus -= moved;
                battery.setChanged();
            }
        } else if (used > produced) {
            double deficit = (used - produced) * 0.5;
            for (ElectricalBlockEntity battery : batteries) {
                double moved = Math.min(battery.storedWattSeconds, deficit);
                battery.storedWattSeconds -= moved;
                deficit -= moved;
                battery.setChanged();
            }
        }

        for (BlockPos pos : network) {
            if (level.getBlockEntity(pos) instanceof ElectricalBlockEntity node) {
                String reading = solution.loads().stream()
                        .filter(result -> result.name().equals(node.machineId()))
                        .findFirst()
                        .map(result -> result.status().message() + String.format(" (%.0f V, %.0f W)", result.deliveredVoltage(), result.deliveredWatts()))
                        .orElse(String.format(
                                "%s %.0f V, line %.0f V, %.1f A, loss %.0f W",
                                solution.kind(),
                                solution.deliveredVoltage(),
                                solution.transmissionVoltage(),
                                solution.currentAmps(),
                                solution.lossWatts()
                        ));
                BatterySpec shown = Catalogs.BATTERIES.stream().filter(spec -> spec.id().equals(node.machineId())).findFirst().orElse(null);
                if (shown != null) {
                    reading = reading + String.format(" | %d Wh capacity, %.0f Wh stored", shown.capacityWattHours(), node.storedWattSeconds / 3600.0);
                }
                if ((stepUp || stepDown) && solution.kind() == CurrentKind.DC) {
                    reading = reading + " | transformers change AC only";
                }
                node.status = reading;
                node.setChanged();
            }
        }

        if (running) {
            ServerPlayer nearest = level.getNearestPlayer(worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), 16, false) instanceof ServerPlayer player ? player : null;
            if (nearest != null) {
                ElectricProgress.addRunning(level, nearest);
            }
        }
    }

    private double currentOutput(ServerLevel level, BlockPos pos) {
        String id = machineId();
        GeneratorSpec generator = Catalogs.GENERATORS.stream().filter(spec -> spec.id().equals(id)).findFirst().orElse(null);
        if (generator == null) {
            return 0;
        }
        if (id.contains("solar")) {
            boolean sky = level.canSeeSky(pos.above()) && level.isBrightOutside() && !level.isRaining();
            return sky ? generator.watts() : 0;
        }
        if (id.contains("wind")) {
            return level.canSeeSky(pos.above()) ? generator.watts() : generator.watts() * 0.15;
        }
        if (id.contains("water")) {
            return nearWater(level, pos) ? generator.watts() : 0;
        }
        if (id.equals("hand_crank_generator")) {
            return fuelTicks > 0 ? generator.watts() : 0;
        }
        if (id.equals("alternator")) {
            return fuelTicks > 0 || drivenByNeighbor(level, pos) ? generator.watts() : 0;
        }
        if (id.equals("steam_turbine") && reactorHeatNearby(level, pos)) {
            return generator.watts();
        }
        return fuelTicks > 0 ? generator.watts() : 0;
    }

    private boolean drivenByNeighbor(ServerLevel level, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            if (level.getBlockEntity(pos.relative(direction)) instanceof ElectricalBlockEntity neighbor) {
                String other = neighbor.machineId();
                if ((other.contains("steam") || other.contains("water") || other.contains("wind")) && neighbor.currentOutput(level, neighbor.worldPosition) > 0) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean reactorHeatNearby(ServerLevel level, BlockPos pos) {
        if (!dev.hector.electricity.nuclear.NuclearState.enabled(level)) {
            return false;
        }
        for (Direction direction : Direction.values()) {
            if (level.getBlockEntity(pos.relative(direction)) instanceof ElectricalBlockEntity neighbor
                    && neighbor.machineId().equals("nuclear_reactor")
                    && neighbor.rodInserted) {
                return true;
            }
        }
        return false;
    }

    private static boolean nearWater(ServerLevel level, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            if (!level.getFluidState(pos.relative(direction)).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private static WireMaterial betterWire(WireMaterial current, String id) {
        WireMaterial candidate = switch (id) {
            case "copper_wire_block" -> WireMaterial.BARE_COPPER;
            case "insulated_copper_wire_block" -> WireMaterial.INSULATED_COPPER;
            case "rubber_insulated_wire_block" -> WireMaterial.RUBBER_COPPER;
            case "voltaite_wire_block" -> WireMaterial.VOLTAITE;
            case "high_voltage_cable", "transmission_pylon" -> WireMaterial.HIGH_VOLTAGE;
            default -> current;
        };
        return candidate.ohmsPerBlock() < current.ohmsPerBlock() ? candidate : current;
    }

    private record LoadSpec(CurrentKind kind, double voltage, double watts) {
    }

    private static LoadSpec loadOf(String id) {
        return switch (id) {
            case "arc_lamp" -> new LoadSpec(CurrentKind.DC, 12, 20);
            case "electric_bell" -> new LoadSpec(CurrentKind.DC, 12, 8);
            case "dc_motor" -> new LoadSpec(CurrentKind.DC, 120, 200);
            case "electric_furnace" -> new LoadSpec(CurrentKind.DC, 120, 300);
            case "ore_crusher" -> new LoadSpec(CurrentKind.DC, 12, 24);
            case "street_light" -> new LoadSpec(CurrentKind.AC, 120, 40);
            case "ac_induction_motor" -> new LoadSpec(CurrentKind.AC, 240, 400);
            case "universal_motor" -> new LoadSpec(CurrentKind.EITHER, 120, 250);
            case "electric_furnace_unused" -> null;
            default -> null;
        };
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("fuel", fuelTicks);
        output.putDouble("stored", storedWattSeconds);
        output.putBoolean("rod", rodInserted);
        output.putString("status", status);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        fuelTicks = input.getIntOr("fuel", 0);
        storedWattSeconds = input.getDoubleOr("stored", 0);
        rodInserted = input.getBooleanOr("rod", false);
        status = input.getString("status").orElse("Idle");
    }

    public static String itemId(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }
}
