package dev.hector.electricity.test;

import dev.hector.electricity.block.ElectricalBlockEntity;
import dev.hector.electricity.config.ElectricityConfig;
import dev.hector.electricity.engine.Conductor;
import dev.hector.electricity.engine.Tier;
import dev.hector.electricity.engine.Tuning;
import dev.hector.electricity.engine.WireGauge;
import dev.hector.electricity.engine.WireLanes;
import dev.hector.electricity.registry.ModContent;
import dev.hector.electricity.wire.WireBundleBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;

import java.nio.file.Files;
import java.util.List;

/** In-world checks for 0.7.0 separate wires, missing conductors, and the conversion machines. */
final class WiringProbe {
    private static final Conductor P = Conductor.DC_POSITIVE;
    private static final Conductor M = Conductor.DC_NEGATIVE;
    private static final Conductor L1 = Conductor.LINE_1;
    private static final Conductor L2 = Conductor.LINE_2;
    private static final Conductor L3 = Conductor.LINE_3;
    private static final Conductor N = Conductor.NEUTRAL;

    private WiringProbe() {
    }

    static boolean check(MinecraftServer server, List<String> lines) {
        ServerLevel level = server.overworld();
        boolean ok = true;
        ok &= polarity(level, lines);
        ok &= sharedBlock(level, lines);
        ok &= capacity(level, lines);
        ok &= insulation(level, lines);
        ok &= threePhase(level, lines);
        ok &= singlePhase(level, lines);
        ok &= phaseConverter(level, lines);
        ok &= dcdc(level, lines);
        ok &= taps(level, lines);
        ok &= legacyMix(level, lines);
        ok &= config(lines);
        ok &= ghosts(level, lines);
        ok &= wireGeometry(lines);
        ok &= advancements(server, lines);
        return ok;
    }

    /**
     * Corners, T-junctions and crossings of full bundles: no two lanes' boxes may run through each other, and every
     * drawn side must still end at the block edge at floor height so it meets the next block.
     */
    private static boolean wireGeometry(List<String> lines) {
        Direction[][] shapes = {
                {Direction.WEST, Direction.EAST}, {Direction.NORTH, Direction.SOUTH},
                {Direction.WEST, Direction.SOUTH}, {Direction.NORTH, Direction.EAST},
                {Direction.WEST, Direction.NORTH}, {Direction.SOUTH, Direction.EAST},
                {Direction.WEST, Direction.EAST, Direction.NORTH}, {Direction.WEST, Direction.EAST, Direction.SOUTH},
                {Direction.NORTH, Direction.SOUTH, Direction.EAST}, {Direction.NORTH, Direction.SOUTH, Direction.WEST}
        };
        Object[][] bundles = {
                {0, Conductor.DC_POSITIVE, WireGauge.LOW, 1, Conductor.DC_NEGATIVE, WireGauge.LOW},
                {0, Conductor.LINE_1, WireGauge.LOW, 1, Conductor.LINE_2, WireGauge.LOW, 2, Conductor.LINE_3, WireGauge.LOW, 3, Conductor.NEUTRAL, WireGauge.LOW},
                {0, Conductor.LINE_1, WireGauge.MEDIUM, 2, Conductor.NEUTRAL, WireGauge.MEDIUM},
                {0, Conductor.LINE_1, WireGauge.LOW, 1, Conductor.NEUTRAL, WireGauge.LOW, 2, Conductor.LINE_2, WireGauge.MEDIUM}
        };
        int cases = 0;
        int clashes = 0;
        int loose = 0;
        String first = "";
        for (Object[] spec : bundles) {
            for (Direction[] sides : shapes) {
                java.util.Map<Integer, WireLanes.Wire> wires = new java.util.TreeMap<>();
                java.util.Map<Integer, boolean[]> drawn = new java.util.TreeMap<>();
                for (int i = 0; i < spec.length; i += 3) {
                    wires.put((Integer) spec[i], new WireLanes.Wire((Conductor) spec[i + 1], (WireGauge) spec[i + 2]));
                    boolean[] d = new boolean[6];
                    for (Direction side : sides) {
                        d[side.ordinal()] = true;
                    }
                    drawn.put((Integer) spec[i], d);
                }
                var boxes = dev.hector.electricity.wire.WireGeometry.bundle(wires, drawn);
                cases++;
                for (int a : boxes.keySet()) {
                    for (int b : boxes.keySet()) {
                        if (a >= b) {
                            continue;
                        }
                        for (double[] x : boxes.get(a)) {
                            for (double[] y : boxes.get(b)) {
                                if (x[0] < y[3] - 0.02 && y[0] < x[3] - 0.02 && x[1] < y[4] - 0.02 && y[1] < x[4] - 0.02
                                        && x[2] < y[5] - 0.02 && y[2] < x[5] - 0.02) {
                                    clashes++;
                                    if (first.isEmpty()) {
                                        first = java.util.Arrays.toString(sides) + " lanes " + a + "/" + b;
                                    }
                                }
                            }
                        }
                    }
                    double[] p = dev.hector.electricity.wire.WireGeometry.point(a, wires.get(a).gauge());
                    double h = dev.hector.electricity.wire.WireGeometry.half(wires.get(a).gauge());
                    for (Direction side : sides) {
                        int axis = side.getAxis().ordinal();
                        boolean positive = side.getAxisDirection() == Direction.AxisDirection.POSITIVE;
                        boolean reaches = false;
                        for (double[] box : boxes.get(a)) {
                            boolean atEdge = positive ? box[axis + 3] >= 16.0 : box[axis] <= 0.0;
                            int other = axis == 0 ? 2 : 0;
                            boolean onLane = Math.abs((box[other] + box[other + 3]) / 2.0 - p[other]) < 0.01;
                            if (atEdge && onLane && Math.abs(box[1] - (p[1] - h)) < 0.01) {
                                reaches = true;
                            }
                        }
                        if (!reaches) {
                            loose++;
                            if (first.isEmpty()) {
                                first = java.util.Arrays.toString(sides) + " lane " + a + " misses " + side;
                            }
                        }
                    }
                }
            }
        }
        boolean ok = cases == 40 && clashes == 0 && loose == 0;
        lines.add((ok ? "PASS" : "FAIL") + " wire geometry: " + cases + " bundle shapes, " + clashes + " wires through each other, "
                + loose + " ends off the block edge" + (first.isEmpty() ? "" : " first=" + first));
        return ok;
    }

    // ---- helpers ----

    /** Puts wires in a block: lane, conductor, gauge, repeated. */
    static WireBundleBlockEntity wire(ServerLevel level, BlockPos pos, Direction.Axis axis, Object... spec) {
        level.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
        if (!(level.getBlockEntity(pos) instanceof WireBundleBlockEntity)) {
            level.setBlock(pos, ModContent.BLOCKS.get("wire_bundle").defaultBlockState(), 3, 0);
        }
        WireBundleBlockEntity bundle = (WireBundleBlockEntity) level.getBlockEntity(pos);
        bundle.setAxis(axis);
        for (int i = 0; i + 2 < spec.length; i += 3) {
            bundle.place((Integer) spec[i], new WireLanes.Wire((Conductor) spec[i + 1], (WireGauge) spec[i + 2]));
        }
        return bundle;
    }

    /** A straight run along +x from start, length blocks, all with the same wires. */
    static void run(ServerLevel level, BlockPos start, int length, Object... spec) {
        for (int i = 0; i < length; i++) {
            wire(level, start.east(i), Direction.Axis.X, spec);
        }
    }

    static void clear(ServerLevel level, BlockPos pos) {
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3, 0);
    }

    static ElectricalBlockEntity machine(ServerLevel level, BlockPos pos, String id) {
        EndToEndProbe.place(level, pos, id);
        ElectricalBlockEntity entity = (ElectricalBlockEntity) level.getBlockEntity(pos);
        if (entity != null) {
            entity.addFuel(4000);
        }
        return entity;
    }

    static String solve(ServerLevel level, ElectricalBlockEntity load) {
        load.solveNow(level);
        return load.statusLine();
    }

    static boolean report(List<String> lines, boolean pass, String label, String detail) {
        lines.add((pass ? "PASS" : "FAIL") + " wires: " + label + " status=" + detail);
        return pass;
    }

    static boolean running(String status) {
        return status.contains("Running");
    }

    // ---- checks ----

    private static boolean polarity(ServerLevel level, List<String> lines) {
        BlockPos base = new BlockPos(0, 84, 120);
        machine(level, base, "voltaic_pile");
        run(level, base.east(), 3, 0, P, WireGauge.LOW, 1, M, WireGauge.LOW);
        ElectricalBlockEntity lamp = machine(level, base.east(4), "arc_lamp");
        String both = solve(level, lamp);
        boolean ok = report(lines, running(both), "DC with + and - runs the lamp", both);

        ((WireBundleBlockEntity) level.getBlockEntity(base.east(2))).remove(1);
        String onlyPlus = solve(level, lamp);
        ok &= report(lines, !running(onlyPlus) && onlyPlus.toLowerCase().contains("negative"),
                "DC with only + does not run and names the missing negative", onlyPlus);

        ((WireBundleBlockEntity) level.getBlockEntity(base.east(2))).place(1, new WireLanes.Wire(P, WireGauge.LOW));
        String twoPlus = solve(level, lamp);
        ok &= report(lines, !running(twoPlus), "a + wire spliced into the - run breaks the circuit", twoPlus);
        return ok;
    }

    private static boolean sharedBlock(ServerLevel level, List<String> lines) {
        BlockPos base = new BlockPos(0, 84, 126);
        machine(level, base, "voltaic_pile");
        run(level, base.east(), 3, 0, P, WireGauge.LOW, 1, M, WireGauge.LOW);
        ElectricalBlockEntity lamp = machine(level, base.east(4), "arc_lamp");
        // A second circuit crosses the middle block on lanes 2 and 3, from an idle hand crank to a second lamp.
        BlockPos middle = base.east(2);
        EndToEndProbe.place(level, middle.above(2), "hand_crank_generator");
        wire(level, middle.above(), Direction.Axis.Y, 2, P, WireGauge.LOW, 3, M, WireGauge.LOW);
        WireBundleBlockEntity shared = wire(level, middle, Direction.Axis.X, 2, P, WireGauge.LOW, 3, M, WireGauge.LOW);
        wire(level, middle.below(), Direction.Axis.Y, 2, P, WireGauge.LOW, 3, M, WireGauge.LOW);
        ElectricalBlockEntity other = machine(level, middle.below(2), "arc_lamp");
        String first = solve(level, lamp);
        String second = solve(level, other);
        boolean four = shared.lanes().starts().size() == 4;
        return report(lines, four && running(first) && !running(second),
                "four wires share one block and the two circuits stay apart (lamp 1 on, lamp 2 off)",
                "wires=" + shared.lanes().starts().size() + " lamp1=" + first + " lamp2=" + second);
    }

    private static boolean capacity(ServerLevel level, List<String> lines) {
        BlockPos pos = new BlockPos(0, 84, 132);
        WireBundleBlockEntity bundle = wire(level, pos, Direction.Axis.X);
        boolean mv1 = bundle.place(0, new WireLanes.Wire(L1, WireGauge.MEDIUM));
        boolean mv2 = bundle.place(2, new WireLanes.Wire(L2, WireGauge.MEDIUM));
        boolean lvBlocked = !bundle.lanes().canPlace(WireGauge.LOW, 1) && !bundle.lanes().canPlace(WireGauge.LOW, 3);
        bundle.remove(0);
        bundle.remove(2);
        boolean hv = bundle.place(0, new WireLanes.Wire(L1, WireGauge.HIGH));
        boolean full = bundle.lanes().choose(WireGauge.LOW, 0) < 0;
        clear(level, pos);
        boolean ok = mv1 && mv2 && lvBlocked && hv && full;
        return report(lines, ok, "capacity: 4 thin, 2 medium, or 1 thick wire per block",
                "mv=" + mv1 + "," + mv2 + " lvBlocked=" + lvBlocked + " hv=" + hv + " hvFull=" + full);
    }

    private static boolean insulation(ServerLevel level, List<String> lines) {
        String thin = stepUpLine(level, new BlockPos(0, 84, 136), WireGauge.LOW);
        boolean ok = report(lines, !running(thin) && thin.toLowerCase().contains("insulation"),
                "thin wire on the 2,400 V step-up line fails its insulation", thin);
        String medium = stepUpLine(level, new BlockPos(0, 84, 139), WireGauge.MEDIUM);
        ok &= report(lines, running(medium) && !medium.contains("Insulation"),
                "medium wire (two blocks wide for three phases) carries the 2,400 V line", medium);
        return ok;
    }

    /** Alternator, step-up 1:10, a three-phase line in the given gauge, step-down, then three thin wires to a motor. */
    private static String stepUpLine(ServerLevel level, BlockPos base, WireGauge gauge) {
        machine(level, base, "alternator");
        machine(level, base.east(), "step_up_transformer");
        if (gauge == WireGauge.LOW) {
            run(level, base.east(2), 3, 0, L1, gauge, 1, L2, gauge, 2, L3, gauge);
        } else {
            run(level, base.east(2), 3, 0, L1, gauge, 2, L2, gauge);
            run(level, base.east().south(), 5, 0, L3, gauge);
        }
        machine(level, base.east(5), "step_down_transformer");
        run(level, base.east(6), 2, 0, L1, WireGauge.LOW, 1, L2, WireGauge.LOW, 2, L3, WireGauge.LOW);
        ElectricalBlockEntity motor = machine(level, base.east(8), "ac_induction_motor");
        return solve(level, motor);
    }

    private static boolean threePhase(ServerLevel level, List<String> lines) {
        BlockPos base = new BlockPos(0, 84, 144);
        machine(level, base, "alternator");
        run(level, base.east(), 2, 0, L1, WireGauge.LOW, 1, L2, WireGauge.LOW, 2, L3, WireGauge.LOW);
        ElectricalBlockEntity motor = machine(level, base.east(3), "ac_induction_motor");
        String all = solve(level, motor);
        boolean ok = report(lines, running(all) && !all.toLowerCase().contains("missing"), "three-phase with L1 L2 L3 runs the motor", all);
        ((WireBundleBlockEntity) level.getBlockEntity(base.east(2))).remove(1);
        String two = solve(level, motor);
        ok &= report(lines, two.toLowerCase().contains("reduced") && two.contains("L2"),
                "three-phase missing L2 warns and runs at reduced power", two);
        ((WireBundleBlockEntity) level.getBlockEntity(base.east(2))).remove(2);
        String one = solve(level, motor);
        ok &= report(lines, !running(one), "three-phase with one line does not run", one);
        return ok;
    }

    private static boolean singlePhase(ServerLevel level, List<String> lines) {
        BlockPos base = new BlockPos(0, 84, 150);
        machine(level, base, "alternator");
        machine(level, base.east(), "step_down_transformer");
        run(level, base.east(2), 2, 0, L1, WireGauge.LOW, 3, N, WireGauge.LOW);
        machine(level, base.east(4), "isolation_transformer");
        run(level, base.east(5), 2, 0, L1, WireGauge.LOW, 3, N, WireGauge.LOW);
        ElectricalBlockEntity light = machine(level, base.east(7), "street_light");
        String ln = solve(level, light);
        boolean ok = report(lines, running(ln), "single-phase L1 + N through an isolation transformer runs the street light", ln);
        ((WireBundleBlockEntity) level.getBlockEntity(base.east(6))).remove(3);
        String noNeutral = solve(level, light);
        ok &= report(lines, !running(noNeutral) && noNeutral.toLowerCase().contains("neutral"),
                "single-phase without the neutral does not run and names it", noNeutral);
        ((WireBundleBlockEntity) level.getBlockEntity(base.east(6))).place(1, new WireLanes.Wire(L2, WireGauge.LOW));
        ((WireBundleBlockEntity) level.getBlockEntity(base.east(5))).remove(3);
        ((WireBundleBlockEntity) level.getBlockEntity(base.east(5))).place(1, new WireLanes.Wire(L2, WireGauge.LOW));
        String lineToLine = solve(level, light);
        ok &= report(lines, running(lineToLine), "single-phase line to line (L1 + L2) runs", lineToLine);
        return ok;
    }

    private static boolean phaseConverter(ServerLevel level, List<String> lines) {
        BlockPos base = new BlockPos(0, 84, 156);
        machine(level, base, "compound_steam_dynamo");
        run(level, base.east(), 1, 0, P, WireGauge.LOW, 1, M, WireGauge.LOW);
        machine(level, base.east(2), "inverter");
        run(level, base.east(3), 1, 0, L1, WireGauge.LOW, 3, N, WireGauge.LOW);
        machine(level, base.east(4), "phase_converter");
        run(level, base.east(5), 1, 0, L1, WireGauge.LOW, 1, L2, WireGauge.LOW, 2, L3, WireGauge.LOW);
        ElectricalBlockEntity motor = machine(level, base.east(6), "ac_induction_motor");
        String converted = solve(level, motor);
        boolean ok = report(lines, running(converted), "DC dynamo, inverter, phase converter runs a three-phase motor", converted);
        clear(level, base.east(4));
        String without = solve(level, motor);
        ok &= report(lines, !running(without), "without the phase converter the motor gets no three-phase", without);
        return ok;
    }

    private static boolean dcdc(ServerLevel level, List<String> lines) {
        BlockPos base = new BlockPos(0, 84, 162);
        machine(level, base, "compound_steam_dynamo");
        run(level, base.east(), 1, 0, P, WireGauge.LOW, 1, M, WireGauge.LOW);
        ElectricalBlockEntity converter = machine(level, base.east(2), "dc_dc_converter");
        run(level, base.east(3), 1, 0, P, WireGauge.LOW, 1, M, WireGauge.LOW);
        ElectricalBlockEntity furnace = machine(level, base.east(4), "electric_furnace");
        String at120 = solve(level, furnace);
        boolean ok = report(lines, running(at120) && converter.tap() == 3, "DC-DC converter set to 120 V runs a 120 V furnace from a 240 V dynamo", at120);
        String setting = converter.cycleTap();
        String at240 = solve(level, furnace);
        ok &= report(lines, setting.contains("240") && !running(at240), "set to 240 V the furnace is overvolted", setting + " / " + at240);
        return ok;
    }

    private static boolean taps(ServerLevel level, List<String> lines) {
        BlockPos base = new BlockPos(0, 84, 168);
        ElectricalBlockEntity stepUp = machine(level, base, "step_up_transformer");
        String first = stepUp.cycleTap();
        String second = stepUp.cycleTap();
        String third = stepUp.cycleTap();
        boolean ok = first.contains("1:2") && second.contains("1:5") && third.contains("1:10") && stepUp.tap() == 2;
        return report(lines, ok, "step-up taps cycle 1:2, 1:5, 1:10", first + " | " + second + " | " + third);
    }

    private static boolean legacyMix(ServerLevel level, List<String> lines) {
        BlockPos base = new BlockPos(0, 84, 172);
        machine(level, base, "voltaic_pile");
        EndToEndProbe.place(level, base.east(), "dc_cable");
        run(level, base.east(2), 2, 0, P, WireGauge.LOW, 1, M, WireGauge.LOW);
        ElectricalBlockEntity lamp = machine(level, base.east(4), "arc_lamp");
        String mixed = solve(level, lamp);
        return report(lines, running(mixed), "a legacy 0.6 DC cable joins new + and - wires", mixed);
    }


    private static net.minecraft.world.level.block.state.BlockState ghostBlock(net.minecraft.world.entity.Display.BlockDisplay display) {
        try {
            var method = net.minecraft.world.entity.Display.BlockDisplay.class.getDeclaredMethod("getBlockState");
            method.setAccessible(true);
            return (net.minecraft.world.level.block.state.BlockState) method.invoke(display);
        } catch (ReflectiveOperationException error) {
            return net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
        }
    }

    private static boolean ghosts(ServerLevel level, List<String> lines) {
        BlockPos controller = new BlockPos(8, 84, 180);
        // Ghosts live in entity-ticking chunks, which is where a player is anyway.
        level.setChunkForced(controller.getX() >> 4, controller.getZ() >> 4, true);
        EndToEndProbe.place(level, controller, "steam_turbine");
        dev.hector.electricity.engine.Structures.Part first = dev.hector.electricity.engine.Structures.layout("steam_turbine").get(0);
        BlockPos wrongPos = controller.offset(first.dx(), first.dy(), first.dz());
        level.setBlock(wrongPos, Blocks.STONE.defaultBlockState(), 3, 0);
        String message = dev.hector.electricity.multiblock.Multiblocks.inspect(level, controller, "steam_turbine");
        int parts = dev.hector.electricity.engine.Structures.layout("steam_turbine").size();
        int shown = dev.hector.electricity.multiblock.GhostOutline.lastSummoned;
        int solid = 0;
        int ghostsSeen = 0;
        for (net.minecraft.world.entity.Display.BlockDisplay display : level.getEntitiesOfClass(
                net.minecraft.world.entity.Display.BlockDisplay.class,
                new net.minecraft.world.phys.AABB(controller).inflate(16))) {
            if (display.isAlive() && display.entityTags().contains(dev.hector.electricity.multiblock.GhostOutline.TAG)) {
                ghostsSeen++;
                if (!ghostBlock(display).isAir()) {
                    solid++;
                }
            }
        }
        int commanded = countGhosts(level);
        int stored = 0;
        int storedSolid = 0;
        int blue = 0;
        int red = 0;
        for (var display : dev.hector.electricity.multiblock.GhostOutline.spawnedGhosts(level)) {
            stored++;
            if (!ghostBlock(display).isAir()) {
                storedSolid++;
            }
            int glow = glowColor(display);
            if (glow == 0x40E0FF) {
                blue++;
            }
            if (glow == 0xFF3030) {
                red++;
            }
        }
        boolean ok = message.contains("Outlines show") && message.contains("1 wrong") && shown == parts
                && dev.hector.electricity.multiblock.GhostOutline.active() > 0
                && stored == parts && storedSolid == parts
                && blue > 0 && red > 0
                && blue == parts - 1 && red == 1
                && dev.hector.electricity.multiblock.GhostOutline.lastShells == parts - 1;
        int shells = dev.hector.electricity.multiblock.GhostOutline.lastShells;
        // Asking again replaces the outlines instead of stacking more.
        dev.hector.electricity.multiblock.Multiblocks.inspect(level, controller, "steam_turbine");
        int again = dev.hector.electricity.multiblock.GhostOutline.lastSummoned;
        ok &= again == parts;
        lines.add((ok ? "PASS" : "FAIL") + " ghost outlines: " + shown + " of " + parts + " parts summoned, solid=" + solid + "/" + ghostsSeen + " stored=" + storedSolid + "/" + stored + " blue=" + blue + " red=" + red + " shells=" + shells + " commanded=" + commanded + " tagged=" + ghostCount(level) + " displays=" + displays(level) + ", again=" + again + " message=" + message
                + (dev.hector.electricity.multiblock.GhostOutline.lastError.isEmpty() ? "" : " error=" + dev.hector.electricity.multiblock.GhostOutline.lastError));
        return ok;
    }

    private static String displays(ServerLevel level) {
        int all = 0;
        int display = 0;
        for (net.minecraft.world.entity.Entity entity : level.getAllEntities()) {
            all++;
            if (entity instanceof net.minecraft.world.entity.Display) {
                display++;
            }
        }
        return display + "/" + all;
    }

    private static int ghostCount(ServerLevel level) {
        int count = 0;
        for (net.minecraft.world.entity.Entity entity : level.getAllEntities()) {
            if (entity.isAlive() && entity.entityTags().contains(dev.hector.electricity.multiblock.GhostOutline.TAG)) {
                count++;
            }
        }
        return count;
    }

    private static boolean advancements(MinecraftServer server, List<String> lines) {
        String[] ids = {"root", "raw_voltaite", "voltaite_ingot", "voltaic_bench", "first_wires", "dynamo_workbench",
                "alternator_workbench", "three_phase", "thick_wire", "converter_workbench", "both_ways", "phase_converter",
                "modern_station", "hv_wire"};
        int found = 0;
        StringBuilder missing = new StringBuilder();
        for (String id : ids) {
            if (server.getAdvancements().get(ModContent.id("progress/" + id)) != null) {
                found++;
            } else {
                missing.append(' ').append(id);
            }
        }
        boolean ok = found == ids.length;
        lines.add((ok ? "PASS" : "FAIL") + " advancement tree loaded " + found + "/" + ids.length + missing);
        return ok;
    }

    private static boolean config(List<String> lines) {
        boolean file = Files.exists(ElectricityConfig.path());
        String text = "";
        try {
            text = file ? Files.readString(ElectricityConfig.path()) : "";
        } catch (Exception ignored) {
        }
        boolean keys = text.contains("level_gate.ac_power=" + Tuning.defaultGate(Tier.AC_POWER)) && text.contains("cable_loss_multiplier=1.0")
                && text.contains("conversion_loss_multiplier=1.0") && text.contains("point_gain_multiplier=1.0");
        boolean defaults = Tier.AC_POWER.requiredLevel() == Tuning.defaultGate(Tier.AC_POWER) && Tuning.wireLoss() == 1.0;
        lines.add((file && keys && defaults ? "PASS" : "FAIL") + " config file " + ElectricityConfig.path()
                + " written with the 0.6.0 defaults");
        return file && keys && defaults;
    }

    private static int countGhosts(ServerLevel level) {
        int[] count = {0};
        var source = level.getServer().createCommandSourceStack().withLevel(level).withSuppressedOutput();
        level.getServer().getCommands().performPrefixedCommand(source, "execute if entity @e[type=minecraft:block_display,tag=etta_ghost]");
        // The command result is not returned by performPrefixedCommand, so count through the entity manager if visible,
        // and otherwise trust the selector by scanning loaded chunks.
        for (net.minecraft.world.entity.Entity entity : level.getAllEntities()) {
            if (entity instanceof net.minecraft.world.entity.Display.BlockDisplay display
                    && display.entityTags().contains(dev.hector.electricity.multiblock.GhostOutline.TAG)) {
                count[0]++;
            }
        }
        return count[0] == 0 ? lastCommandCount(level) : count[0];
    }

    private static int lastCommandCount(ServerLevel level) {
        int[] found = {0};
        net.minecraft.commands.CommandSource sink = new net.minecraft.commands.CommandSource() {
            @Override public void sendSystemMessage(net.minecraft.network.chat.Component message) {
                String text = message.getString();
                java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("([0-9]+)").matcher(text);
                if (matcher.find()) {
                    found[0] = Integer.parseInt(matcher.group(1));
                }
            }
            @Override public boolean acceptsSuccess() { return true; }
            @Override public boolean acceptsFailure() { return true; }
            @Override public boolean shouldInformAdmins() { return false; }
        };
        var source = level.getServer().createCommandSourceStack().withSource(sink).withLevel(level);
        level.getServer().getCommands().performPrefixedCommand(source, "execute if entity @e[type=minecraft:block_display,tag=etta_ghost]");
        return found[0];
    }

    private static int glowColor(net.minecraft.world.entity.Display display) {
        try {
            var method = net.minecraft.world.entity.Display.class.getDeclaredMethod("getGlowColorOverride");
            method.setAccessible(true);
            return (Integer) method.invoke(display);
        } catch (ReflectiveOperationException error) {
            return -1;
        }
    }
}
