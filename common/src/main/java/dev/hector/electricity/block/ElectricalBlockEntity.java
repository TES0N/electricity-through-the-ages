package dev.hector.electricity.block;

import dev.hector.electricity.cable.CableMigration;
import dev.hector.electricity.cable.CablePorts;
import dev.hector.electricity.craft.FurnaceRecipes;
import dev.hector.electricity.craft.Metalworking;
import dev.hector.electricity.craft.StationCrafting;
import dev.hector.electricity.engine.BatterySpec;
import dev.hector.electricity.engine.Catalogs;
import dev.hector.electricity.engine.CurrentKind;
import dev.hector.electricity.engine.EnergyStore;
import dev.hector.electricity.engine.GeneratorSpec;
import dev.hector.electricity.engine.Ingredient;
import dev.hector.electricity.engine.MachineWork;
import dev.hector.electricity.engine.NetworkSolver;
import dev.hector.electricity.engine.PortableCharge;
import dev.hector.electricity.engine.Protection;
import dev.hector.electricity.engine.Sensing;
import dev.hector.electricity.engine.Smelting;
import dev.hector.electricity.engine.WireMaterial;
import dev.hector.electricity.multiblock.Multiblocks;
import dev.hector.electricity.progress.ElectricProgress;
import dev.hector.electricity.registry.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class ElectricalBlockEntity extends BlockEntity {
    /** A network is solved once in this many ticks. */
    private static final int SOLVE_TICKS = 10;
    /** Blocks solved together. A larger network is solved in pieces that share no block. */
    private static final int MAX_NETWORK = 16_384;
    /** Where a dropped battery or cell keeps its charge, inside the item's custom data. */
    private static final String CHARGE_KEY = "electricity_charge";
    /** What a DC distribution box holds its network at. */
    private static final double REGULATED_VOLTS = 120.0;
    /** A powered bell rings once in this many ticks. */
    private static final int RING_TICKS = 20;

    private int fuelTicks;
    private double storedWattSeconds;
    private boolean rodInserted;
    private String status = "Idle";
    /** The transformer ratio or converter voltage setting, or -1 for the default. */
    private int tap = -1;
    /** A new cell starts full once. Without this, an empty cell would look like a new one. */
    private boolean cellStarted;
    /** A switch, fuse, or breaker that is open, so no power passes. */
    private boolean open;
    private long lastSolved = -1;
    private long lastBurned = -1;
    private long nextWork;
    private final @Nullable MachineItems items;
    /** The redstone signal a sensor gives. */
    private int signal;
    private long lastRing = -1;

    public ElectricalBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.ELECTRICAL_ENTITY, pos, state);
        items = MachineItems.of(this);
    }

    public String machineId() {
        if (getBlockState().getBlock() instanceof ElectricalBlock electrical) {
            return electrical.machineId();
        }
        return "unknown";
    }

    public int fuelTicks() {
        return fuelTicks;
    }

    public void addFuel(int ticks) {
        fuelTicks += ticks;
        sync();
    }

    public boolean acceptFuel(ItemStack stack) {
        int burn = MachineItems.burnTicks(machineId(), stack);
        if (burn > 0) {
            addFuel(burn);
        }
        return burn > 0;
    }

    /** The item slots, or null when this block has none. */
    public @Nullable MachineItems items() {
        return items;
    }

    /** Lights the next item from the fuel slot once the last one has burned out. */
    private void refuel(ServerLevel level) {
        if (items == null || fuelTicks > 0) {
            return;
        }
        String id = machineId();
        ItemStack fuel = items.getItem(MachineItems.INPUT);
        int burn = MachineItems.burnTicks(id, fuel);
        if (burn <= 0
                || Multiblocks.isController(id) && !Multiblocks.isFormed(level, worldPosition, id)
                || id.equals("steam_turbine") && reactorHeatNearby(level, worldPosition)) {
            return;
        }
        fuel.shrink(1);
        addFuel(burn);
    }

    /** Turns a batch from the input slot into the output slot, while the machine has power. */
    private void work(ServerLevel level) {
        if (items == null || !isRunning() || level.getGameTime() < nextWork) {
            return;
        }
        ItemStack input = items.getItem(MachineItems.INPUT);
        ItemStack made = MachineItems.product(level, machineId(), input);
        if (made.isEmpty()) {
            return;
        }
        int each = made.getCount();
        int batch = machineId().equals("ore_crusher") ? crusherBatch(level) : Smelting.BATCH;
        int amount = MachineWork.amount(input.getCount(), batch, items.room(made), each);
        if (amount <= 0) {
            return;
        }
        made.setCount(items.getItem(MachineItems.OUTPUT).getCount() + amount * each);
        input.shrink(amount);
        items.setItem(MachineItems.OUTPUT, made);
        nextWork = level.getGameTime() + MachineWork.TICKS;
    }

    public void insertRod() {
        rodInserted = true;
        sync();
    }

    public boolean crush(Player player, ItemStack stack) {
        if (!(level instanceof ServerLevel serverLevel) || !Metalworking.isCrushable(stack)) {
            return false;
        }
        solve(serverLevel, 0);
        if (!isRunning()) {
            tell(player, "The ore crusher needs DC power. " + statusLine());
            return false;
        }
        int amount = Math.min(stack.getCount(), crusherBatch(serverLevel));
        if (!player.getAbilities().instabuild) {
            stack.shrink(amount);
        }
        ItemStack dust = new ItemStack(ModContent.ITEMS.get("voltaite_dust"), amount * 2);
        player.getInventory().placeItemBackInInventory(dust, net.minecraft.util.Prediction.SERVER_ONLY);
        tell(player, "Crushed ore into " + amount * 2 + " voltaite dust.");
        return true;
    }

    /** A running motor against the crusher drives it harder. */
    private int crusherBatch(ServerLevel level) {
        int batch = 1;
        for (Direction direction : Direction.values()) {
            if (level.getBlockEntity(worldPosition.relative(direction)) instanceof ElectricalBlockEntity neighbor && neighbor.isRunning()) {
                batch = Math.max(batch, switch (neighbor.machineId()) {
                    case "dc_motor" -> 8;
                    case "universal_motor" -> 16;
                    case "ac_induction_motor" -> 32;
                    default -> 1;
                });
            }
        }
        return batch;
    }

    /** Smelts a batch from the player's hand. Returns false when this item cannot be smelted here. */
    public boolean smelt(Player player, ItemStack stack) {
        if (!(level instanceof ServerLevel serverLevel) || stack.isEmpty()) {
            return false;
        }
        ItemStack result = FurnaceRecipes.result(serverLevel, stack);
        if (result.isEmpty()) {
            return false;
        }
        solve(serverLevel, 0);
        if (!isRunning()) {
            tell(player, "The electric furnace needs 120 V DC. " + statusLine());
            return true;
        }
        if (serverLevel.getGameTime() < nextWork) {
            tell(player, "The electric furnace is still busy.");
            return true;
        }
        nextWork = serverLevel.getGameTime() + Smelting.COOLDOWN_TICKS;
        int amount = Math.min(stack.getCount(), Smelting.BATCH);
        if (!player.getAbilities().instabuild) {
            stack.shrink(amount);
        }
        // A recipe from another mod can make several items from one, which may not fit in one stack.
        for (int left = result.getCount() * amount; left > 0; left -= result.getMaxStackSize()) {
            player.getInventory().placeItemBackInInventory(
                    result.copyWithCount(Math.min(left, result.getMaxStackSize())),
                    net.minecraft.util.Prediction.SERVER_ONLY
            );
        }
        tell(player, "Smelted " + amount + " items.");
        return true;
    }

    /** Moves energy between a portable battery and this block. Returns false when this block stores none. */
    public boolean usePortableBattery(Player player, ItemStack stack) {
        if (PortableCharge.isStation(machineId())) {
            int moved = fillPortable(stack);
            tell(player, moved > 0
                    ? "Portable battery at " + portableUnits(stack) + "%."
                    : portableUnits(stack) >= PortableCharge.UNITS ? "The portable battery is full." : "Nothing stored yet. " + statusLine());
            return true;
        }
        BatterySpec spec = Catalogs.findBattery(machineId());
        if (spec == null) {
            return false;
        }
        startCell(spec);
        double carried = portableUnits(stack) * PortableCharge.WATT_SECONDS_PER_UNIT;
        double room = spec.capacityWattHours() * 3600.0 - storedWattSeconds;
        int units = PortableCharge.unitsToMove(carried, room, PortableCharge.UNITS);
        stack.setDamageValue(stack.getDamageValue() + units);
        storedWattSeconds += units * PortableCharge.WATT_SECONDS_PER_UNIT;
        sync();
        tell(player, units > 0
                ? "Moved " + units / 2.0 + " Wh. Portable battery at " + portableUnits(stack) + "%."
                : portableUnits(stack) == 0 ? "The portable battery is empty." : "This battery is already full.");
        return true;
    }

    private int fillPortable(ItemStack stack) {
        int units = PortableCharge.unitsToMove(
                storedWattSeconds,
                stack.getDamageValue() * PortableCharge.WATT_SECONDS_PER_UNIT,
                PortableCharge.UNITS
        );
        if (units > 0) {
            stack.setDamageValue(stack.getDamageValue() - units);
            storedWattSeconds -= units * PortableCharge.WATT_SECONDS_PER_UNIT;
            setChanged();
        }
        return units;
    }

    private static int portableUnits(ItemStack stack) {
        return PortableCharge.UNITS - stack.getDamageValue();
    }

    /** New metal renews a single-use cell. Returns false when this block is not one, or is still full. */
    public boolean renewCell(Player player) {
        BatterySpec spec = Catalogs.findBattery(machineId());
        if (spec == null || spec.rechargeable()) {
            return false;
        }
        startCell(spec);
        double capacity = spec.capacityWattHours() * 3600.0;
        if (storedWattSeconds >= capacity) {
            tell(player, "This cell is still full.");
            return false;
        }
        storedWattSeconds = capacity;
        sync();
        tell(player, "Renewed the " + spec.name() + ".");
        return true;
    }

    private void startCell(BatterySpec spec) {
        if (!cellStarted) {
            cellStarted = true;
            if (!spec.rechargeable() && storedWattSeconds <= 0) {
                storedWattSeconds = spec.capacityWattHours() * 3600.0;
            }
            setChanged();
        }
    }

    public boolean isOpen() {
        return open;
    }

    /** Opens or closes a switch, fuse, or breaker. */
    public void setOpen(boolean nowOpen) {
        open = nowOpen;
        status = open ? Protection.openStatus(machineId()) : "Closed";
        sync();
    }

    /** The redstone signal this block gives. Only a sensor gives one. */
    public int signal() {
        return signal;
    }

    /** The game time of the last ring, or -1 when this bell has never rung. */
    public long lastRing() {
        return lastRing;
    }

    private void setSignal(ServerLevel level, int strength) {
        if (signal != strength) {
            signal = strength;
            setChanged();
            level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
        }
    }

    private void ring(ServerLevel level) {
        if (lastRing < 0 || level.getGameTime() - lastRing >= RING_TICKS) {
            lastRing = level.getGameTime();
            level.playSound(null, worldPosition, dev.hector.electricity.registry.ModSounds.ELECTRIC_BELL, net.minecraft.sounds.SoundSource.BLOCKS, 1.0f, 1.0f);
        }
    }

    private boolean isRunning() {
        return status != null && status.startsWith("Running");
    }

    private static void tell(Player player, String message) {
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.sendSystemMessage(Component.literal(message));
        }
    }

    public String statusLine() {
        String setting = dev.hector.electricity.engine.Taps.describe(machineId(), tap());
        return machineId().replace('_', ' ') + ": " + status + (setting.isEmpty() ? "" : " | " + setting);
    }

    public int tap() {
        return tap < 0 ? dev.hector.electricity.engine.Taps.defaultTap(machineId()) : tap;
    }

    /** Moves a transformer or converter to its next setting. Returns the new setting in words. */
    public String cycleTap() {
        tap = dev.hector.electricity.engine.Taps.next(machineId(), tap());
        sync();
        return dev.hector.electricity.engine.Taps.describe(machineId(), tap);
    }

    public String status() {
        return status;
    }

    public double storedWattHours() {
        return storedWattSeconds / 3600.0;
    }

    /** Refreshes the readings without using up any fuel or stored energy. */
    public void solveNow(ServerLevel level) {
        solve(level, 0);
    }

    /** Runs one full cycle now, with its use of fuel and energy. */
    public void solveCycle(ServerLevel level) {
        solve(level, SOLVE_TICKS);
    }

    public static void tick(Level level, BlockPos pos, ElectricalBlockEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (entity.getBlockState().getBlock() instanceof CableBlock cable) {
            if (cable.legacy()) {
                CableMigration.migrateIfLegacy(serverLevel, pos);
                return;
            }
            if (serverLevel.getGameTime() % SOLVE_TICKS == 0) {
                CableBlock.refreshAt(serverLevel, pos);
                if (!entity.status.startsWith("Legacy")) {
                    entity.setStatus("Legacy bundled cable from 0.6. It still carries power. Replace it with separate wires");
                }
            }
            // Since 0.7.0 machines solve the network. A legacy cable only carries it.
            return;
        }
        if (serverLevel.getGameTime() % SOLVE_TICKS != 0) {
            return;
        }
        // The first block of a network to tick solves it for all the others.
        if (entity.lastSolved != serverLevel.getGameTime()) {
            entity.solveCycle(serverLevel);
        }
        entity.work(serverLevel);
    }

    /**
     * Every block that shares power with this one, in walking order, with the links between them.
     * The first solve of a tick leaves out blocks that another piece of the same network already solved.
     */
    private Map<BlockPos, List<BlockPos>> connected(ServerLevel level, boolean skipSolved) {
        Map<BlockPos, List<BlockPos>> links = new LinkedHashMap<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> seen = new HashSet<>();
        queue.add(worldPosition);
        seen.add(worldPosition);
        while (!queue.isEmpty() && links.size() < MAX_NETWORK) {
            BlockPos current = queue.removeFirst();
            List<BlockPos> neighbors = new ArrayList<>();
            links.put(current, neighbors);
            if (open) {
                break;
            }
            for (Direction direction : Direction.values()) {
                BlockPos next = current.relative(direction);
                if (!level.isLoaded(next)
                        || !(level.getBlockEntity(next) instanceof ElectricalBlockEntity neighbor)
                        || neighbor.open
                        || (skipSolved && neighbor.lastSolved == level.getGameTime())
                        || !CablePorts.linked(level.getBlockState(current), direction, level.getBlockState(next))) {
                    continue;
                }
                neighbors.add(next);
                if (seen.add(next)) {
                    queue.add(next);
                }
            }
        }
        return links;
    }

    /** One generator, cell, or battery that can supply the network now. */
    private record Supply(NetworkSolver.Source source, int order) {
    }

    /** One machine that wants power. */
    private record Demand(ElectricalBlockEntity node, NetworkSolver.Load load) {
    }

    /** Solves the whole network. With zero ticks it only refreshes the readings. */
    private void solve(ServerLevel level, int ticks) {
        double seconds = ticks / 20.0;
        boolean skipSolved = ticks > 0 && lastSolved != level.getGameTime();
        long now = level.getGameTime();
        dev.hector.electricity.wire.Wiring.Network network = dev.hector.electricity.wire.Wiring.walk(
                level, worldPosition, node -> skipSolved && node.lastSolved == now, MAX_NETWORK);
        Map<BlockPos, List<BlockPos>> links = network.links;
        List<ElectricalBlockEntity> nodes = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        for (BlockPos pos : links.keySet()) {
            if (level.getBlockEntity(pos) instanceof ElectricalBlockEntity node) {
                nodes.add(node);
                ids.add(node.machineId());
                if (ticks > 0) {
                    node.lastSolved = level.getGameTime();
                }
            }
        }
        if (open) {
            setStatus(Protection.openStatus(machineId()));
            return;
        }

        boolean rectifier = ids.contains("rectifier");
        boolean inverter = ids.contains("inverter");
        boolean rotary = ids.contains("rotary_converter");
        boolean stepUp = ids.contains("step_up_transformer");
        boolean stepDown = ids.contains("step_down_transformer");
        boolean hvdc = ids.contains("hvdc_converter");
        boolean isolation = ids.contains("isolation_transformer");
        boolean phaseConverter = ids.contains("phase_converter");
        boolean bridgeToSingle = stepDown || ids.contains("ac_distribution_panel") || isolation;
        // The step-up tap sets the line voltage. A DC-DC converter holds DC sources at its set voltage.
        int ratio = nodes.stream().filter(node -> node.machineId().equals("step_up_transformer"))
                .mapToInt(node -> dev.hector.electricity.engine.Taps.ratio(node.tap())).max().orElse(10);
        ElectricalBlockEntity dcdcNode = nodes.stream().filter(node -> node.machineId().equals("dc_dc_converter")).findFirst().orElse(null);
        double dcSet = dcdcNode == null ? -1 : dev.hector.electricity.engine.Taps.dcVolts(dcdcNode.tap());
        double conversionKept = 1.0 - dev.hector.electricity.engine.ElectricityMath.CONVERTER_LOSS * dev.hector.electricity.engine.Tuning.conversionLoss();
        // A DC distribution box carries every DC source at 120 V and gives each DC machine the voltage it needs.
        boolean regulated = ids.contains("dc_distribution_box");
        // A voltage regulator does the same job for AC machines, but only within its range.
        boolean acRegulated = ids.contains("voltage_regulator");

        List<Supply> supplies = new ArrayList<>();
        List<Demand> loads = new ArrayList<>();
        List<ElectricalBlockEntity> stores = new ArrayList<>();
        List<EnergyStore.Store> storeStates = new ArrayList<>();
        Map<ElectricalBlockEntity, Double> supplyWatts = new HashMap<>();
        Map<ElectricalBlockEntity, Double> demandWatts = new HashMap<>();
        WireMaterial wire = WireMaterial.BARE_COPPER;
        int wires = 0;
        double dcWatts = 0;
        double acWatts = 0;
        boolean running = false;
        // Each generator that uses fuel, with the block that holds the fuel.
        Map<ElectricalBlockEntity, ElectricalBlockEntity> fueled = new LinkedHashMap<>();

        for (ElectricalBlockEntity node : nodes) {
            String id = node.machineId();
            wire = betterWire(wire, id);
            if (CablePorts.isCable(id)) {
                continue;
            }
            if (CablePorts.isCable(id) || id.equals("transmission_pylon")) {
                wires++;
            }
            GeneratorSpec generator = Catalogs.findGenerator(id);
            if (generator != null) {
                if (ticks > 0) {
                    node.refuel(level);
                }
                double output = node.currentOutput(level, node.worldPosition);
                if (network.reduced.contains(node.worldPosition)) {
                    output *= dev.hector.electricity.engine.Circuits.REDUCED_SHARE;
                }
                if (dcdcNode != null && generator.kind() == CurrentKind.DC) {
                    output *= conversionKept;
                }
                node.setRunning(level, node.worldPosition, output > 0);
                if (output > 0) {
                    supplies.add(new Supply(new NetworkSolver.Source(generator.kind(), voltageOn(dcSet, generator.kind(), generator.voltage(), regulated), output, 60), 0));
                    supplyWatts.put(node, output);
                    if (generator.kind() == CurrentKind.AC) {
                        acWatts += output;
                    } else {
                        dcWatts += output;
                    }
                    ElectricalBlockEntity burner = node.fuelTicks > 0 ? node : id.equals("alternator") ? node.driver(level) : null;
                    if (burner != null && burner.fuelTicks > 0) {
                        fueled.put(node, burner);
                    } else {
                        running = true;
                    }
                }
            }
            BatterySpec battery = Catalogs.findBattery(id);
            if (battery != null) {
                node.startCell(battery);
                double most = battery.rechargeable() ? EnergyStore.BATTERY_WATTS : EnergyStore.CELL_WATTS;
                stores.add(node);
                storeStates.add(new EnergyStore.Store(node.storedWattSeconds, battery.capacityWattHours() * 3600.0, most, battery.rechargeable()));
                if (node.storedWattSeconds > 0) {
                    supplies.add(new Supply(new NetworkSolver.Source(CurrentKind.DC, voltageOn(dcSet, CurrentKind.DC, battery.voltage(), regulated), most, 60), battery.rechargeable() ? 2 : 1));
                    supplyWatts.put(node, most);
                }
            }
            if (id.equals("nuclear_reactor") && node.rodInserted && dev.hector.electricity.nuclear.NuclearState.enabled(level)) {
                node.setStatus("Peaceful reactor heating a nearby steam turbine");
            }
            LoadSpec load = loadOf(id);
            if (load != null && !(PortableCharge.isStation(id) && node.storedWattSeconds >= PortableCharge.STATION_CAPACITY)) {
                loads.add(new Demand(node, new NetworkSolver.Load(id, load.kind, voltageOn(-1, load.kind, load.voltage, regulated), load.watts, 60)));
                demandWatts.put(node, load.watts);
            }
        }

        for (String legacyId : network.legacyIds) {
            wire = betterWire(wire, legacyId);
        }
        wire = network.material(wire);
        wires += network.wireBlocks.size();

        // Generators set the network voltage. Cells and batteries only do so when no generator runs.
        supplies.sort(Comparator.comparingInt(Supply::order).thenComparing(supply -> -supply.source().maxWatts()));
        List<NetworkSolver.Source> sources = new ArrayList<>(supplies.stream().map(Supply::source).toList());

        List<NetworkSolver.Source> converted = new ArrayList<>(sources);
        double converterKept = conversionKept;
        double toDcKept = rotary && !rectifier && !hvdc ? 0.85 : converterKept;
        double toAcKept = rotary && !inverter ? 0.85 : converterKept;
        for (NetworkSolver.Source source : sources) {
            if ((rectifier || rotary || hvdc) && source.kind() == CurrentKind.AC) {
                double dcVoltage = bridgeToSingle && !stepUp ? Math.min(120.0, source.voltage() / 2.0) : source.voltage();
                converted.add(new NetworkSolver.Source(CurrentKind.DC, voltageOn(dcSet, CurrentKind.DC, dcVoltage, regulated), source.maxWatts() * toDcKept, 60));
            }
            if ((inverter || rotary) && source.kind() == CurrentKind.DC) {
                converted.add(new NetworkSolver.Source(CurrentKind.AC, source.voltage(), source.maxWatts() * toAcKept, 60));
            }
        }
        boolean acSource = sources.stream().anyMatch(source -> source.kind() == CurrentKind.AC);
        boolean threePhaseSource = acSource;
        boolean dcSource = sources.stream().anyMatch(source -> source.kind() == CurrentKind.DC);
        boolean singlePhaseSupply = (threePhaseSource && bridgeToSingle) || (dcSource && (inverter || rotary));
        boolean dcSupply = dcSource || (singlePhaseSupply && (rectifier || rotary)) || (threePhaseSource && hvdc);
        // A phase converter makes three-phase from a single-phase supply, with a conversion loss.
        boolean threePhaseSupply = threePhaseSource || (phaseConverter && singlePhaseSupply);
        if (phaseConverter && !threePhaseSource && singlePhaseSupply) {
            converted.replaceAll(source -> source.kind() == CurrentKind.AC
                    ? new NetworkSolver.Source(CurrentKind.AC, source.voltage(), source.maxWatts() * converterKept, source.frequencyHz())
                    : source);
        }
        List<Demand> served = new ArrayList<>();
        Set<String> blocked = new HashSet<>();
        for (Demand demand : loads) {
            if (phaseAllows(demand.load().name(), dcSupply, singlePhaseSupply, threePhaseSupply)) {
                served.add(demand);
            } else {
                blocked.add(demand.load().name());
            }
        }
        demandWatts.keySet().removeIf(node -> blocked.contains(node.machineId()));
        String insulationFault = insulationFault(level, network, converted, stepUp, ratio);
        if (insulationFault != null) {
            served.clear();
            demandWatts.clear();
        }
        NetworkSolver.Transformers transformers = new NetworkSolver.Transformers(stepUp, bridgeToSingle, ratio);
        int distance = Math.max(1, wires);
        Set<ElectricalBlockEntity> shed = new HashSet<>();
        if (ids.contains("grid_controller")) {
            // Smallest first, so the biggest machines go off. The position keeps the choice steady between solves.
            served.sort(Comparator.<Demand>comparingDouble(demand -> demand.load().ratedWatts())
                    .thenComparingLong(demand -> demand.node().worldPosition.asLong()));
            int kept = NetworkSolver.loadsToKeep(converted, served.stream().map(Demand::load).toList(), wire, distance, transformers, acRegulated);
            // When nothing can run, the machines show the real reason instead.
            if (kept > 0) {
                served.subList(kept, served.size()).forEach(demand -> shed.add(demand.node()));
                served = served.subList(0, kept);
                demandWatts.keySet().removeAll(shed);
            }
        }
        NetworkSolver.Solution solution = NetworkSolver.solve(
                converted,
                served.stream().map(Demand::load).toList(),
                wire,
                distance,
                transformers,
                acRegulated
        );
        Map<String, NetworkSolver.LoadResult> results = new HashMap<>();
        solution.loads().forEach(result -> results.putIfAbsent(result.name(), result));

        double delivered = solution.loads().stream().mapToDouble(NetworkSolver.LoadResult::deliveredWatts).sum();
        double used = delivered <= 0 ? 0 : delivered + solution.lossWatts();
        boolean acCharges = dcSupply && (rectifier || rotary || hvdc);
        Set<ElectricalBlockEntity> saving = new HashSet<>();
        for (Map.Entry<ElectricalBlockEntity, ElectricalBlockEntity> entry : fueled.entrySet()) {
            ElectricalBlockEntity node = entry.getKey();
            boolean charges = acCharges || Catalogs.findGenerator(node.machineId()).kind() == CurrentKind.DC;
            // Nothing can hold a crank still, so it winds down either way.
            if (!node.machineId().equals("hand_crank_generator") && !EnergyStore.takesPower(storeStates, charges, used)) {
                saving.add(node);
                continue;
            }
            running = true;
            if (ticks > 0) {
                entry.getValue().burnFuel(level, ticks);
            }
        }

        if (ticks > 0) {
            double chargeWatts = dcWatts + (acCharges ? acWatts * toDcKept : 0);
            double[] settled = EnergyStore.settle(storeStates, dcWatts + acWatts, chargeWatts, used, seconds);
            for (int i = 0; i < settled.length; i++) {
                if (stores.get(i).storedWattSeconds != settled[i]) {
                    stores.get(i).storedWattSeconds = settled[i];
                    stores.get(i).setChanged();
                }
            }
            for (ElectricalBlockEntity node : nodes) {
                if (PortableCharge.isStation(node.machineId())) {
                    node.chargeStation(level, shed.contains(node) ? null : results.get(node.machineId()), seconds);
                }
            }
        }

        for (ElectricalBlockEntity node : nodes) {
            String id = node.machineId();
            NetworkSolver.LoadResult result = demandWatts.containsKey(node) ? results.get(id) : null;
            String reading;
            if (result != null) {
                reading = result.status().message() + String.format(" (%.0f V, %.0f W)", result.deliveredVoltage(), result.deliveredWatts());
            } else if (shed.contains(node)) {
                reading = "Switched off by the grid controller to save power";
            } else if (blocked.contains(id)) {
                reading = sources.isEmpty() ? "No power" : "No power: this machine needs its own cable type";
            } else {
                reading = String.format(
                        "%s %.0f V, line %.0f V, %.1f A, loss %.0f W",
                        solution.kind(),
                        solution.deliveredVoltage(),
                        solution.transmissionVoltage(),
                        solution.currentAmps(),
                        solution.lossWatts()
                );
            }
            BatterySpec shown = Catalogs.findBattery(id);
            if (shown != null) {
                reading = reading + String.format(" | %d Wh capacity, %.0f Wh stored", shown.capacityWattHours(), node.storedWattSeconds / 3600.0);
                if (node.storedWattSeconds <= 0 && !shown.rechargeable()) {
                    reading = reading + ". Empty: renew it with a voltaite plate";
                }
            }
            if (PortableCharge.isStation(id)) {
                reading = reading + String.format(" | %.0f of %.0f Wh ready", node.storedWattSeconds / 3600.0, PortableCharge.STATION_CAPACITY / 3600.0);
            }
            if (saving.contains(node)) {
                reading = reading + " | nothing needs power, saving fuel";
            }
            if ((id.equals("step_up_transformer") || id.equals("step_down_transformer")) && solution.kind() == CurrentKind.DC) {
                reading = reading + " | transformers change AC only";
            }
            if (id.equals("grid_controller")) {
                reading = reading + " | " + shed.size() + " machines switched off";
            }
            if (id.equals("sensor")) {
                double stored = stores.stream().mapToDouble(store -> store.storedWattSeconds).sum();
                double capacity = storeStates.stream().mapToDouble(EnergyStore.Store::capacity).sum();
                node.setSignal(level, Sensing.signal(stored, capacity, dcSupply));
                reading = reading + " | redstone signal " + node.signal;
            }
            String warning = network.warnings.get(node.worldPosition);
            if (insulationFault != null) {
                reading = insulationFault;
            } else if (warning != null) {
                boolean alone = links.getOrDefault(node.worldPosition, List.of()).isEmpty() && !network.reduced.contains(node.worldPosition);
                reading = alone ? warning : reading + " | " + warning;
            }
            if (!id.equals("nuclear_reactor") || !node.rodInserted) {
                node.setStatus(reading);
            }
            if (ticks > 0 && id.equals("electric_bell") && node.isRunning()) {
                node.ring(level);
            }
            if (isLamp(id)) {
                Multiblocks.setLit(level, node.worldPosition, node.isRunning());
            }
        }

        if (ticks > 0) {
            tripDevices(level, links, nodes, supplyWatts, demandWatts, solution);
            if (running) {
                ServerPlayer nearest = level.getNearestPlayer(worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), 16, false) instanceof ServerPlayer player ? player : null;
                if (nearest != null) {
                    ElectricProgress.addRunning(level, nearest);
                }
            }
        }
    }

    /** Stores what the network delivered. A wireless pad then fills the nearest player's portable battery. */
    private void chargeStation(ServerLevel level, NetworkSolver.LoadResult result, double seconds) {
        if (result != null && result.speed() > 0 && storedWattSeconds < PortableCharge.STATION_CAPACITY) {
            storedWattSeconds = Math.min(PortableCharge.STATION_CAPACITY, storedWattSeconds + result.deliveredWatts() * seconds);
            setChanged();
        }
        if (!machineId().equals("wireless_charging_pad")
                || !(level.getNearestPlayer(worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), 4, false) instanceof ServerPlayer player)) {
            return;
        }
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (!stack.isEmpty() && stack.getItem() == ModContent.ITEMS.get("portable_battery")) {
                fillPortable(stack);
            }
        }
    }

    /** Opens each fuse, breaker, or surge protector that this solution pushed past its limit. */
    private static void tripDevices(
            ServerLevel level,
            Map<BlockPos, List<BlockPos>> links,
            List<ElectricalBlockEntity> nodes,
            Map<ElectricalBlockEntity, Double> supplyWatts,
            Map<ElectricalBlockEntity, Double> demandWatts,
            NetworkSolver.Solution solution
    ) {
        if (nodes.stream().noneMatch(node -> Protection.canOpen(node.machineId())) || solution.transmissionVoltage() <= 0) {
            return;
        }
        boolean surge = solution.loads().stream().anyMatch(result -> result.status() == dev.hector.electricity.engine.LoadStatus.OVERVOLTAGE);
        Map<BlockPos, Integer> index = new HashMap<>();
        for (ElectricalBlockEntity node : nodes) {
            index.put(node.worldPosition, index.size());
        }
        List<List<Integer>> graph = new ArrayList<>();
        double[] supply = new double[nodes.size()];
        double[] demand = new double[nodes.size()];
        for (int i = 0; i < nodes.size(); i++) {
            graph.add(links.get(nodes.get(i).worldPosition).stream().map(index::get).filter(java.util.Objects::nonNull).toList());
            supply[i] = supplyWatts.getOrDefault(nodes.get(i), 0.0);
            demand[i] = demandWatts.getOrDefault(nodes.get(i), 0.0);
        }
        List<ElectricalBlockEntity> tripped = new ArrayList<>();
        for (int i = 0; i < nodes.size(); i++) {
            String id = nodes.get(i).machineId();
            double rated = Protection.ratedAmps(id);
            boolean trips = id.equals("surge_protector") ? surge
                    : rated > 0 && Protection.wattsThrough(graph, supply, demand, i) / solution.transmissionVoltage() > rated;
            if (trips) {
                tripped.add(nodes.get(i));
            }
        }
        for (ElectricalBlockEntity node : tripped) {
            node.setOpen(true);
            level.playSound(null, node.worldPosition,
                    Protection.isFuse(node.machineId()) ? dev.hector.electricity.registry.ModSounds.SPARK : dev.hector.electricity.registry.ModSounds.BREAKER_TRIP,
                    net.minecraft.sounds.SoundSource.BLOCKS, 1.0f, 1.0f);
            if (level.getNearestPlayer(node.worldPosition.getX(), node.worldPosition.getY(), node.worldPosition.getZ(), 16, false) instanceof ServerPlayer player) {
                tell(player, node.statusLine());
            }
        }
    }

    /**
     * A wire run must be insulated for the highest voltage it carries. Returns the failure message, or null.
     * A run beside a step-up transformer, pylon, or HVDC converter carries the line voltage; otherwise the run
     * carries the voltage of the generators, batteries, and machines it touches.
     */
    private static String insulationFault(ServerLevel level, dev.hector.electricity.wire.Wiring.Network network,
                                          List<NetworkSolver.Source> sources, boolean stepUp, int ratio) {
        if (!network.anyNewWire || sources.isEmpty()) {
            return null;
        }
        double sourceVolts = sources.getFirst().voltage();
        double lineVolts = stepUp && sources.getFirst().kind() == CurrentKind.AC ? NetworkSolver.steppedUpVoltage(sourceVolts, ratio) : sourceVolts;
        for (dev.hector.electricity.wire.Wiring.Run run : network.runs) {
            if (run.thinnest == null) {
                continue;
            }
            double volts = 0;
            for (BlockPos pos : run.machines) {
                if (!(level.getBlockEntity(pos) instanceof ElectricalBlockEntity machine)) {
                    continue;
                }
                String id = machine.machineId();
                GeneratorSpec generator = Catalogs.findGenerator(id);
                BatterySpec battery = Catalogs.findBattery(id);
                LoadSpec load = loadOf(id);
                if (id.equals("step_up_transformer") || id.equals("transmission_pylon") || id.equals("hvdc_converter")) {
                    volts = Math.max(volts, lineVolts);
                } else if (generator != null) {
                    volts = Math.max(volts, generator.voltage());
                } else if (battery != null) {
                    volts = Math.max(volts, battery.voltage());
                } else if (load != null) {
                    volts = Math.max(volts, load.voltage);
                }
            }
            if (!run.thinnest.stands(volts)) {
                return String.format("Insulation failure: %s %s wire on a %,.0f V line. Use %s wire",
                        run.thinnest.title().toLowerCase(), run.conductor.symbol(), volts,
                        dev.hector.electricity.engine.WireGauge.forVoltage(volts).title().toLowerCase());
            }
        }
        return null;
    }

    private static double voltageOn(double dcSet, CurrentKind kind, double voltage, boolean regulated) {
        if (dcSet > 0 && kind == CurrentKind.DC) {
            return dcSet;
        }
        return regulated && kind == CurrentKind.DC ? REGULATED_VOLTS : voltage;
    }

    private static boolean isLamp(String id) {
        return id.equals("arc_lamp") || id.equals("street_light");
    }

    /** Sends the reading to clients only when it changed. */
    private void setStatus(String reading) {
        if (!reading.equals(status)) {
            status = reading;
            sync();
        }
    }

    private double currentOutput(ServerLevel level, BlockPos pos) {
        String id = machineId();
        GeneratorSpec generator = Catalogs.findGenerator(id);
        if (generator == null) {
            return 0;
        }
        if (id.contains("solar")) {
            boolean sky = level.canSeeSky(pos.above()) && level.isBrightOutside() && !level.isRaining();
            return sky ? generator.watts() : 0;
        }
        if (Multiblocks.isController(id) && !Multiblocks.isFormed(level, pos, id)) {
            return 0;
        }
        if (id.equals("modern_wind_turbine")) {
            return generator.watts() * Multiblocks.windScale(pos);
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
            return fuelTicks > 0 || driver(level) != null ? generator.watts() : 0;
        }
        if (id.equals("steam_turbine") && reactorHeatNearby(level, pos)) {
            return generator.watts();
        }
        return fuelTicks > 0 ? generator.watts() : 0;
    }

    private void setRunning(ServerLevel level, BlockPos pos, boolean runningNow) {
        Multiblocks.setLit(level, pos, runningNow);
        if (Multiblocks.isController(machineId())) {
            Multiblocks.setPartsLit(level, pos, machineId(), runningNow);
        }
    }

    private void sync() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    /** Uses fuel at most once in a tick, also when a generator powers its own network and turns an alternator. */
    private void burnFuel(ServerLevel level, int ticks) {
        if (lastBurned == level.getGameTime()) {
            return;
        }
        lastBurned = level.getGameTime();
        fuelTicks = Math.max(0, fuelTicks - ticks);
        sync();
    }

    /** The running machine that turns this alternator, or null. One that needs no fuel comes first. */
    private ElectricalBlockEntity driver(ServerLevel level) {
        ElectricalBlockEntity found = null;
        for (Direction direction : Direction.values()) {
            if (level.getBlockEntity(worldPosition.relative(direction)) instanceof ElectricalBlockEntity neighbor) {
                String other = neighbor.machineId();
                if ((other.contains("steam") || other.contains("water") || other.contains("wind")) && neighbor.currentOutput(level, neighbor.worldPosition) > 0) {
                    if (neighbor.fuelTicks <= 0) {
                        return neighbor;
                    }
                    found = found == null ? neighbor : found;
                }
            }
        }
        return found;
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
            case "copper_wire_block", "dc_cable" -> WireMaterial.RUBBER_COPPER;
            case "insulated_copper_wire_block" -> WireMaterial.INSULATED_COPPER;
            case "rubber_insulated_wire_block", "ac_single_phase_cable" -> WireMaterial.RUBBER_COPPER;
            case "voltaite_wire_block" -> WireMaterial.VOLTAITE;
            case "high_voltage_cable", "ac_three_phase_cable", "transmission_pylon" -> WireMaterial.THREE_PHASE;
            default -> current;
        };
        return candidate.ohmsPerBlock() < current.ohmsPerBlock() ? candidate : current;
    }

    private record LoadSpec(CurrentKind kind, double voltage, double watts) {
    }

    private static boolean phaseAllows(String id, boolean dcSupply, boolean singlePhaseSupply, boolean threePhaseSource) {
        if (CablePorts.threePhaseLoad(id)) {
            return threePhaseSource;
        }
        if (id.equals("street_light")) {
            return singlePhaseSupply;
        }
        if (id.equals("universal_motor")) {
            return dcSupply || singlePhaseSupply;
        }
        return dcSupply;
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
            case "charging_station" -> new LoadSpec(CurrentKind.DC, 120, 500);
            case "wireless_charging_pad" -> new LoadSpec(CurrentKind.DC, 120, 250);
            default -> null;
        };
    }

    /** The charge that differs from a newly made block goes onto the dropped item. The loot table copies it. */
    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        BatterySpec battery = Catalogs.findBattery(machineId());
        boolean keeps = battery == null
                ? PortableCharge.isStation(machineId()) && storedWattSeconds > 0
                : EnergyStore.differsFromNew(storedWattSeconds, battery.capacityWattHours() * 3600.0, battery.rechargeable())
                        && (battery.rechargeable() || cellStarted);
        if (keeps) {
            CompoundTag tag = new CompoundTag();
            tag.putDouble(CHARGE_KEY, storedWattSeconds);
            components.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        }
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        double carried = carriedWattSeconds(components);
        if (carried >= 0) {
            storedWattSeconds = carried;
            cellStarted = true;
        }
    }

    /** The charge kept on a dropped battery, cell, or station, or -1 when it is like a new one. */
    public static double carriedWattSeconds(DataComponentGetter components) {
        CustomData data = components.get(DataComponents.CUSTOM_DATA);
        return data == null ? -1 : data.copyTag().getDoubleOr(CHARGE_KEY, -1);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("fuel", fuelTicks);
        output.putDouble("stored", storedWattSeconds);
        output.putBoolean("rod", rodInserted);
        output.putString("status", status);
        output.putBoolean("cell_started", cellStarted);
        output.putBoolean("open", open);
        if (items != null) {
            items.save(output);
        }
        output.putInt("signal", signal);
        output.putInt("tap", tap);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        fuelTicks = input.getIntOr("fuel", 0);
        storedWattSeconds = input.getDoubleOr("stored", 0);
        rodInserted = input.getBooleanOr("rod", false);
        status = input.getString("status").orElse("Idle");
        cellStarted = input.getBooleanOr("cell_started", false);
        open = input.getBooleanOr("open", false);
        if (items != null) {
            items.load(input);
        }
        signal = input.getIntOr("signal", 0);
        tap = input.getIntOr("tap", -1);
    }

    /** Drops what is in the slots when the block is broken. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (items != null && level != null) {
            Containers.dropContents(level, pos, items);
        }
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public net.minecraft.nbt.CompoundTag getUpdateTag(net.minecraft.core.HolderGetter.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    public static String itemId(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }
}
