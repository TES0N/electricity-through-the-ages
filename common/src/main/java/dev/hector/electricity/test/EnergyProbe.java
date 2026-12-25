package dev.hector.electricity.test;

import dev.hector.electricity.block.CableBlock;
import dev.hector.electricity.block.ElectricalBlockEntity;
import dev.hector.electricity.registry.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.List;

/** Checks in EndToEndProbe for stored charge, fuel use, and large networks. */
final class EnergyProbe {
    private EnergyProbe() {
    }

    static boolean check(MinecraftServer server, List<String> lines) {
        ServerLevel level = server.overworld();
        boolean ok = checkKeptCharge(level, lines);
        ok &= checkIdleFuel(level, lines);
        ok &= checkLargeNetworks(level, lines);
        return ok;
    }

    /** Breaks each battery, cell, and charging block, and places the drop again. */
    private static boolean checkKeptCharge(ServerLevel level, List<String> lines) {
        ServerPlayer player = EndToEndProbe.mockPlayer(level);
        BlockPos pos = new BlockPos(4, 120, 22);

        ElectricalBlockEntity battery = placeFresh(level, pos, "lead_acid_battery");
        ItemStack portable = new ItemStack(ModContent.ITEMS.get("portable_battery"));
        battery.usePortableBattery(player, portable);
        ItemStack chargedDrop = dropOf(level, pos);
        double battered = placeAgain(level, pos, "lead_acid_battery", chargedDrop).storedWattHours();

        // An arc lamp takes 20 W, so one cycle leaves the pile a little below 40 Wh.
        ElectricalBlockEntity pile = placeFresh(level, pos, "voltaic_pile");
        placeFresh(level, pos.east(), "arc_lamp");
        ElectricalBlockEntity.tick(level, pos, pile);
        double used = pile.storedWattHours();
        ItemStack usedDrop = dropOf(level, pos);
        level.setBlock(pos.east(), Blocks.AIR.defaultBlockState(), 3, 0);
        ElectricalBlockEntity pileAgain = placeAgain(level, pos, "voltaic_pile", usedDrop);
        pileAgain.solveNow(level);
        double usedAgain = pileAgain.storedWattHours();

        ElectricalBlockEntity fullPile = placeFresh(level, pos, "voltaic_pile");
        fullPile.solveNow(level);
        boolean fullStacks = ItemStack.isSameItemSameComponents(dropOf(level, pos), new ItemStack(ModContent.ITEMS.get("voltaic_pile")));

        ElectricalBlockEntity dynamo = placeFresh(level, pos, "steam_dynamo");
        dynamo.addFuel(400);
        ElectricalBlockEntity station = placeFresh(level, pos.east(), "charging_station");
        ElectricalBlockEntity.tick(level, pos.east(), station);
        double ready = station.storedWattHours();
        ItemStack stationDrop = dropOf(level, pos.east());
        double readyAgain = placeAgain(level, pos.east(), "charging_station", stationDrop).storedWattHours();

        boolean ok = battered == 50.0 && used > 0 && used < 40.0 && usedAgain == used && fullStacks && ready > 0 && readyAgain == ready;
        lines.add((ok ? "PASS" : "FAIL") + " kept charge battery=" + battered + " of 50.0 cell=" + usedAgain + " of " + used
                + " fullCellStacks=" + fullStacks + " station=" + readyAgain + " of " + ready);
        return ok;
    }

    /** One cycle each: a generator burns fuel only while something takes its power. */
    private static boolean checkIdleFuel(ServerLevel level, List<String> lines) {
        ServerPlayer player = EndToEndProbe.mockPlayer(level);
        BlockPos pos = new BlockPos(4, 120, 26);

        int alone = fuelAfterCycle(level, pos, "steam_dynamo", null);
        int working = fuelAfterCycle(level, pos, "steam_dynamo", "dc_motor");
        int charging = fuelAfterCycle(level, pos, "steam_dynamo", "lead_acid_battery");
        int wrongLoad = fuelAfterCycle(level, pos, "steam_dynamo", "dc_distribution_box");
        int crank = fuelAfterCycle(level, pos, "hand_crank_generator", null);

        ElectricalBlockEntity dynamo = placeFresh(level, pos, "steam_dynamo");
        dynamo.addFuel(400);
        ElectricalBlockEntity battery = placeFresh(level, pos.east(), "lead_acid_battery");
        for (int i = 0; i < 40; i++) {
            battery.usePortableBattery(player, new ItemStack(ModContent.ITEMS.get("portable_battery")));
        }
        ElectricalBlockEntity.tick(level, pos, dynamo);
        int fullBattery = dynamo.fuelTicks();

        // An alternator turned by a steam dynamo uses the dynamo's fuel, although no cable joins them.
        dynamo = placeFresh(level, pos, "steam_dynamo");
        dynamo.addFuel(400);
        ElectricalBlockEntity alternator = placeFresh(level, pos.east(), "alternator");
        placeFresh(level, pos.east(2), "ac_induction_motor");
        ElectricalBlockEntity.tick(level, pos, dynamo);
        ElectricalBlockEntity.tick(level, pos.east(), alternator);
        int driving = dynamo.fuelTicks();
        level.setBlock(pos.east(2), Blocks.AIR.defaultBlockState(), 3, 0);

        boolean ok = alone == 400 && working == 390 && charging == 390 && wrongLoad == 400 && crank == 390 && fullBattery == 400 && driving == 390;
        lines.add((ok ? "PASS" : "FAIL") + " idle fuel from 400: alone=" + alone + " motor=" + working + " charging=" + charging
                + " boxOnly=" + wrongLoad + " crank=" + crank + " fullBattery=" + fullBattery + " drivingAlternator=" + driving);
        return ok;
    }

    /** Hand cranks lose ten ticks in each cycle, so they count how often a large network is processed. */
    private static boolean checkLargeNetworks(ServerLevel level, List<String> lines) {
        boolean ok = true;
        // The second sheet is larger than the most blocks that are solved together.
        for (int side : new int[]{40, 130}) {
            BlockPos corner = new BlockPos(320, 200, side == 40 ? 320 : 400);
            for (int x = 0; x < side; x++) {
                for (int z = 0; z < side; z++) {
                    EndToEndProbe.place(level, corner.offset(x, 0, z), "dc_cable");
                }
            }
            List<BlockPos> cranks = List.of(corner.above(), corner.offset(side - 1, 1, 0), corner.offset(0, 1, side - 1), corner.offset(side - 1, 1, side - 1));
            for (BlockPos crank : cranks) {
                placeFresh(level, crank, "hand_crank_generator").addFuel(80);
                CableBlock.refreshAround(level, crank);
            }
            for (BlockPos crank : cranks) {
                ElectricalBlockEntity.tick(level, crank, (ElectricalBlockEntity) level.getBlockEntity(crank));
            }
            for (int x = 0; x < side; x++) {
                for (int z = 0; z < side; z++) {
                    BlockPos cable = corner.offset(x, 0, z);
                    ElectricalBlockEntity.tick(level, cable, (ElectricalBlockEntity) level.getBlockEntity(cable));
                }
            }
            List<Integer> left = cranks.stream().map(crank -> ((ElectricalBlockEntity) level.getBlockEntity(crank)).fuelTicks()).toList();
            boolean once = left.stream().allMatch(fuel -> fuel == 70);
            lines.add((once ? "PASS" : "FAIL") + " network of " + (side * side + 4) + " blocks processed once, cranks from 80 to 70: " + left);
            ok &= once;
        }
        return ok;
    }

    private static int fuelAfterCycle(ServerLevel level, BlockPos pos, String generatorId, String neighborId) {
        ElectricalBlockEntity generator = placeFresh(level, pos, generatorId);
        generator.addFuel(400);
        if (neighborId == null) {
            level.setBlock(pos.east(), Blocks.AIR.defaultBlockState(), 3, 0);
        } else {
            placeFresh(level, pos.east(), neighborId);
        }
        ElectricalBlockEntity.tick(level, pos, generator);
        return generator.fuelTicks();
    }

    private static ElectricalBlockEntity placeFresh(ServerLevel level, BlockPos pos, String id) {
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3, 0);
        EndToEndProbe.place(level, pos, id);
        return (ElectricalBlockEntity) level.getBlockEntity(pos);
    }

    private static ElectricalBlockEntity placeAgain(ServerLevel level, BlockPos pos, String id, ItemStack drop) {
        ElectricalBlockEntity entity = placeFresh(level, pos, id);
        entity.applyComponentsFromItemStack(drop);
        return entity;
    }

    private static ItemStack dropOf(ServerLevel level, BlockPos pos) {
        return Block.getDrops(level.getBlockState(pos), level, pos, level.getBlockEntity(pos), null, EndToEndProbe.enchantedPick(false)).getFirst();
    }
}
