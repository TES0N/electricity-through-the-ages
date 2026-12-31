package dev.hector.electricity.wire;

import dev.hector.electricity.block.CableBlock;
import dev.hector.electricity.block.ElectricalBlock;
import dev.hector.electricity.block.ElectricalBlockEntity;
import dev.hector.electricity.cable.CableKind;
import dev.hector.electricity.cable.CablePorts;
import dev.hector.electricity.engine.Circuits;
import dev.hector.electricity.engine.Conductor;
import dev.hector.electricity.engine.WireGauge;
import dev.hector.electricity.engine.WireLanes;
import dev.hector.electricity.engine.WireMaterial;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * How separate wires join machines into circuits.
 *
 * <p>Each conductor forms its own run: a wire joins the wire in the same lane of the next block when both are the
 * same conductor, and touches any machine whose ports use that conductor. Two machines share a circuit only when
 * they share every conductor the circuit needs: positive and negative for DC, a line and the neutral (or two
 * lines) for single-phase, and three lines for three-phase. A machine that shares only some of them gets a
 * warning and no power; a three-phase circuit with one line missing runs at reduced power.
 *
 * <p>Cables placed before 0.7.0 still work as legacy bundled cables that carry all of their circuit's conductors.
 */
public final class Wiring {
    private Wiring() {
    }

    /** Conductors a legacy bundled cable carries. */
    public static Set<Conductor> legacyConductors(CableKind kind) {
        return switch (kind) {
            case DC -> EnumSet.of(Conductor.DC_POSITIVE, Conductor.DC_NEGATIVE);
            case SINGLE_PHASE -> EnumSet.of(Conductor.LINE_1, Conductor.NEUTRAL);
            case THREE_PHASE -> EnumSet.of(Conductor.LINE_1, Conductor.LINE_2, Conductor.LINE_3);
        };
    }

    /** True when a machine's ports use this conductor. */
    public static boolean accepts(String machineId, Conductor conductor) {
        for (CableKind kind : CablePorts.ports(machineId)) {
            if (Circuits.accepted(kind.circuit()).contains(conductor)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isMachine(BlockState state) {
        return state.getBlock() instanceof ElectricalBlock && !(state.getBlock() instanceof CableBlock);
    }

    /** Whether the wire in this lane joins something on that side. Used by the renderer and the network walk. */
    public static boolean connects(BlockGetter level, BlockPos pos, int lane, Conductor conductor, Direction direction) {
        BlockPos next = pos.relative(direction);
        BlockState state = level.getBlockState(next);
        if (state.getBlock() instanceof WireBundleBlock) {
            return level.getBlockEntity(next) instanceof WireBundleBlockEntity bundle
                    && bundle.wireAt(lane) != null && bundle.wireAt(lane).conductor() == conductor;
        }
        if (state.getBlock() instanceof CableBlock cable) {
            return legacyConductors(cable.kind()).contains(conductor);
        }
        if (state.getBlock() instanceof ElectricalBlock electrical) {
            return accepts(electrical.machineId(), conductor);
        }
        return false;
    }

    public static boolean[] linkedSides(BlockGetter level, BlockPos pos, int lane, Conductor conductor) {
        boolean[] linked = new boolean[6];
        for (Direction direction : Direction.values()) {
            linked[direction.ordinal()] = connects(level, pos, lane, conductor, direction);
        }
        return linked;
    }

    /**
     * The lane a new wire should take: the lane of the same conductor in a neighboring block, so that a run keeps
     * its lane, trying the side the player clicked first. Otherwise the first free lane. -1 when the block is full.
     */
    public static int preferredLane(BlockGetter level, BlockPos pos, WireLanes here, WireLanes.Wire wire, Direction first) {
        List<Direction> order = new ArrayList<>();
        if (first != null) {
            order.add(first);
        }
        for (Direction direction : Direction.values()) {
            if (direction != first) {
                order.add(direction);
            }
        }
        for (Direction direction : order) {
            if (level.getBlockEntity(pos.relative(direction)) instanceof WireBundleBlockEntity neighbor) {
                WireLanes lanes = neighbor.lanes();
                for (int lane : lanes.starts()) {
                    if (lanes.at(lane).conductor() == wire.conductor() && here.canPlace(wire.gauge(), lane)) {
                        return lane;
                    }
                }
            }
        }
        return here.choose(wire.gauge(), -1);
    }

    /** One run of a single conductor: the wire blocks it passes and the machines it touches. */
    public static final class Run {
        public final Conductor conductor;
        public final Set<BlockPos> blocks = new HashSet<>();
        public final Set<BlockPos> machines = new HashSet<>();
        /** The thinnest new wire in the run, or null when it is all legacy cable. */
        public WireGauge thinnest;
        public boolean legacy;

        Run(Conductor conductor) {
            this.conductor = conductor;
        }
    }

    /** A wire node: a lane of a bundle, or lane -1 for a legacy cable. */
    private record Node(BlockPos pos, int lane, Conductor conductor) {
    }

    /** What one walk found. */
    public static final class Network {
        /** Machines in walking order, each with the machines it shares a circuit with. */
        public final LinkedHashMap<BlockPos, List<BlockPos>> links = new LinkedHashMap<>();
        public final Map<BlockPos, String> warnings = new HashMap<>();
        public final Set<BlockPos> reduced = new HashSet<>();
        public final List<Run> runs = new ArrayList<>();
        public final Set<BlockPos> wireBlocks = new HashSet<>();
        public boolean anyNewWire;
        public WireGauge thinnest;
        /** Legacy cable ids in the network, for the 0.6.0 wire rule. */
        public final Set<String> legacyIds = new HashSet<>();

        /** The weakest wire in use: new wires by gauge, legacy cable by its old material. */
        public WireMaterial material(WireMaterial legacyBest) {
            if (!anyNewWire) {
                return legacyBest;
            }
            WireMaterial weakest = thinnest.material();
            if (!legacyIds.isEmpty() && legacyBest.maxAmps() < weakest.maxAmps()) {
                weakest = legacyBest;
            }
            return weakest;
        }
    }

    private static final class Walker {
        final ServerLevel level;
        final int max;
        final Map<Node, Run> runOf = new HashMap<>();
        int nodes;

        Walker(ServerLevel level, int max) {
            this.level = level;
            this.max = max;
        }

        Run run(Node start) {
            Run known = runOf.get(start);
            if (known != null) {
                return known;
            }
            Run run = new Run(start.conductor());
            ArrayDeque<Node> queue = new ArrayDeque<>();
            queue.add(start);
            runOf.put(start, run);
            while (!queue.isEmpty() && nodes < max) {
                Node node = queue.removeFirst();
                nodes++;
                run.blocks.add(node.pos());
                BlockState here = level.getBlockState(node.pos());
                if (node.lane() >= 0) {
                    if (level.getBlockEntity(node.pos()) instanceof WireBundleBlockEntity bundle && bundle.wireAt(node.lane()) != null) {
                        WireGauge gauge = bundle.wireAt(node.lane()).gauge();
                        if (run.thinnest == null || gauge.ordinal() < run.thinnest.ordinal()) {
                            run.thinnest = gauge;
                        }
                    }
                } else {
                    run.legacy = true;
                }
                for (Direction direction : Direction.values()) {
                    BlockPos next = node.pos().relative(direction);
                    if (!level.isLoaded(next)) {
                        continue;
                    }
                    BlockState there = level.getBlockState(next);
                    if (there.getBlock() instanceof WireBundleBlock) {
                        if (!(level.getBlockEntity(next) instanceof WireBundleBlockEntity bundle)) {
                            continue;
                        }
                        if (node.lane() >= 0) {
                            WireLanes.Wire wire = bundle.wireAt(node.lane());
                            if (wire != null && wire.conductor() == node.conductor()) {
                                visit(queue, run, new Node(next, node.lane(), node.conductor()));
                            }
                        } else {
                            WireLanes lanes = bundle.lanes();
                            for (int lane : lanes.starts()) {
                                if (lanes.at(lane).conductor() == node.conductor()) {
                                    visit(queue, run, new Node(next, lane, node.conductor()));
                                }
                            }
                        }
                    } else if (there.getBlock() instanceof CableBlock cable) {
                        if (!legacyConductors(cable.kind()).contains(node.conductor())) {
                            continue;
                        }
                        if (node.lane() >= 0 || CablePorts.linked(here, direction, there)) {
                            visit(queue, run, new Node(next, -1, node.conductor()));
                        }
                    } else if (isMachine(there) && accepts(((ElectricalBlock) there.getBlock()).machineId(), node.conductor())) {
                        if (node.lane() >= 0 || CablePorts.linked(here, direction, there)) {
                            run.machines.add(next);
                        }
                    }
                }
            }
            return run;
        }

        private void visit(ArrayDeque<Node> queue, Run run, Node next) {
            if (!runOf.containsKey(next)) {
                runOf.put(next, run);
                queue.add(next);
            }
        }

        /** Runs that start next to a machine and touch it. */
        List<Run> runsAt(BlockPos machine, String machineId) {
            List<Run> runs = new ArrayList<>();
            BlockState self = level.getBlockState(machine);
            for (Direction direction : Direction.values()) {
                BlockPos next = machine.relative(direction);
                if (!level.isLoaded(next)) {
                    continue;
                }
                BlockState there = level.getBlockState(next);
                if (there.getBlock() instanceof WireBundleBlock && level.getBlockEntity(next) instanceof WireBundleBlockEntity bundle) {
                    WireLanes lanes = bundle.lanes();
                    for (int lane : lanes.starts()) {
                        Conductor conductor = lanes.at(lane).conductor();
                        if (accepts(machineId, conductor)) {
                            runs.add(run(new Node(next, lane, conductor)));
                        }
                    }
                } else if (there.getBlock() instanceof CableBlock cable && CablePorts.linked(self, direction, there)) {
                    for (Conductor conductor : legacyConductors(cable.kind())) {
                        if (accepts(machineId, conductor)) {
                            runs.add(run(new Node(next, -1, conductor)));
                        }
                    }
                }
            }
            return runs;
        }
    }

    /** How two machines that share these conductors are joined. */
    public static Circuits.Link link(String a, String b, Set<Conductor> shared) {
        Circuits.Link best = Circuits.Link.NONE;
        for (Circuits.Kind kind : sharedKinds(a, b)) {
            Circuits.Link link = Circuits.evaluate(kind, shared);
            if (link.ordinal() > best.ordinal()) {
                best = link;
            }
        }
        return best;
    }

    /** The warning for a machine pair that does not close a circuit, or empty. */
    public static String warning(String a, String b, Set<Conductor> shared) {
        List<Circuits.Kind> kinds = sharedKinds(a, b);
        for (Circuits.Kind kind : kinds) {
            String warning = Circuits.warning(kind, shared);
            if (!warning.isEmpty() && Circuits.evaluate(kind, shared) != Circuits.Link.NONE) {
                return warning;
            }
        }
        return "";
    }

    /**
     * Circuit kinds two machines can share. Besides the kinds both have, a three-phase supply also offers
     * single-phase between a line and the neutral, but a three-phase motor never runs on that.
     */
    public static List<Circuits.Kind> sharedKinds(String a, String b) {
        Set<Circuits.Kind> left = kinds(a);
        Set<Circuits.Kind> right = kinds(b);
        List<Circuits.Kind> shared = new ArrayList<>();
        for (Circuits.Kind kind : Circuits.Kind.values()) {
            if (left.contains(kind) && right.contains(kind)) {
                shared.add(kind);
            }
        }
        boolean tap = (left.contains(Circuits.Kind.SINGLE_PHASE) && right.contains(Circuits.Kind.THREE_PHASE) && !CablePorts.threePhaseLoad(b))
                || (right.contains(Circuits.Kind.SINGLE_PHASE) && left.contains(Circuits.Kind.THREE_PHASE) && !CablePorts.threePhaseLoad(a));
        if (tap && !shared.contains(Circuits.Kind.SINGLE_PHASE)) {
            shared.add(Circuits.Kind.SINGLE_PHASE);
        }
        return shared;
    }

    private static Set<Circuits.Kind> kinds(String id) {
        Set<Circuits.Kind> kinds = EnumSet.noneOf(Circuits.Kind.class);
        for (CableKind kind : CablePorts.ports(id)) {
            kinds.add(kind.circuit());
        }
        return kinds;
    }

    /**
     * Every machine that shares a circuit with the start, through wires or by touching it directly.
     * Machines the filter rejects are left out, so a big network can be solved in pieces.
     */
    public static Network walk(ServerLevel level, BlockPos start, Predicate<ElectricalBlockEntity> skip, int max) {
        Network network = new Network();
        Walker walker = new Walker(level, max);
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> seen = new HashSet<>();
        Set<Run> used = new HashSet<>();
        BlockState startState = level.getBlockState(start);
        if (!isMachine(startState)) {
            return network;
        }
        queue.add(start);
        seen.add(start);
        while (!queue.isEmpty() && network.links.size() < max) {
            BlockPos current = queue.removeFirst();
            List<BlockPos> neighbors = new ArrayList<>();
            network.links.put(current, neighbors);
            if (!(level.getBlockEntity(current) instanceof ElectricalBlockEntity node) || node.isOpen()) {
                continue;
            }
            String id = node.machineId();
            Map<BlockPos, Set<Conductor>> touched = new LinkedHashMap<>();
            Map<BlockPos, List<Run>> through = new HashMap<>();
            for (Run run : walker.runsAt(current, id)) {
                for (BlockPos machine : run.machines) {
                    if (machine.equals(current)) {
                        continue;
                    }
                    touched.computeIfAbsent(machine, key -> EnumSet.noneOf(Conductor.class)).add(run.conductor);
                    through.computeIfAbsent(machine, key -> new ArrayList<>()).add(run);
                }
            }
            for (Map.Entry<BlockPos, Set<Conductor>> entry : touched.entrySet()) {
                BlockPos other = entry.getKey();
                if (!(level.getBlockEntity(other) instanceof ElectricalBlockEntity otherNode) || otherNode.isOpen() || skip.test(otherNode)) {
                    continue;
                }
                Circuits.Link link = link(id, otherNode.machineId(), entry.getValue());
                if (link == Circuits.Link.COMPLETE || link == Circuits.Link.REDUCED) {
                    if (!neighbors.contains(other)) {
                        neighbors.add(other);
                    }
                    used.addAll(through.get(other));
                    if (link == Circuits.Link.REDUCED) {
                        String warning = warning(id, otherNode.machineId(), entry.getValue());
                        network.reduced.add(current);
                        network.reduced.add(other);
                        network.warnings.putIfAbsent(current, warning);
                        network.warnings.putIfAbsent(other, warning);
                    }
                    if (seen.add(other)) {
                        queue.add(other);
                    }
                } else if (link == Circuits.Link.PARTIAL) {
                    String warning = warning(id, otherNode.machineId(), entry.getValue());
                    if (!warning.isEmpty()) {
                        network.warnings.putIfAbsent(current, warning);
                        network.warnings.putIfAbsent(other, warning);
                    }
                }
            }
            // Machines that touch each other join directly, as before 0.7.0.
            for (Direction direction : Direction.values()) {
                BlockPos next = current.relative(direction);
                if (!level.isLoaded(next)
                        || !(level.getBlockEntity(next) instanceof ElectricalBlockEntity neighbor)
                        || !isMachine(neighbor.getBlockState())
                        || neighbor.isOpen()
                        || skip.test(neighbor)
                        || !CablePorts.compatible(level.getBlockState(current), level.getBlockState(next))) {
                    continue;
                }
                if (!neighbors.contains(next)) {
                    neighbors.add(next);
                }
                if (seen.add(next)) {
                    queue.add(next);
                }
            }
        }
        for (Run run : used) {
            network.runs.add(run);
            network.wireBlocks.addAll(run.blocks);
            if (run.thinnest != null) {
                network.anyNewWire = true;
                if (network.thinnest == null || run.thinnest.ordinal() < network.thinnest.ordinal()) {
                    network.thinnest = run.thinnest;
                }
            }
            if (run.legacy) {
                for (BlockPos pos : run.blocks) {
                    if (level.getBlockState(pos).getBlock() instanceof CableBlock cable) {
                        network.legacyIds.add(cable.machineId());
                    }
                }
            }
        }
        // A machine with a complete circuit somewhere does not need the warning of a half-wired neighbor.
        return network;
    }
}
