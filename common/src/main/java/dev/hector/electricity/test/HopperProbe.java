package dev.hector.electricity.test;

import dev.hector.electricity.block.ElectricalBlockEntity;
import dev.hector.electricity.block.MachineItems;
import dev.hector.electricity.registry.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.TagValueInput;

import java.nio.file.Files;
import java.util.List;

/** Part of the server probe: real hoppers feed and empty the machines over real ticks. */
final class HopperProbe {
    /** Long enough for the dynamo to burn one coal (200 ticks) and light the next. */
    static final int TICKS = 400;

    private static final BlockPos DYNAMO = new BlockPos(200, 92, 200);
    private static final BlockPos FURNACE = DYNAMO.east();
    private static final BlockPos PILE = new BlockPos(200, 92, 204);
    private static final BlockPos CRUSHER = PILE.east();
    private static final BlockPos CABLE = new BlockPos(200, 92, 196);
    private static String previousWorld;

    private HopperProbe() {
    }

    static void build(MinecraftServer server) {
        ServerLevel level = server.overworld();
        previousWorld = previousWorld(server, level);
        level.setChunkForced(DYNAMO.getX() >> 4, DYNAMO.getZ() >> 4, true);
        level.getChunk(DYNAMO.getX() >> 4, DYNAMO.getZ() >> 4);

        place(level, DYNAMO, "steam_dynamo");
        place(level, FURNACE, "electric_furnace");
        place(level, PILE, "voltaic_pile");
        place(level, CRUSHER, "ore_crusher");
        place(level, CABLE, "dc_cable");
        hopper(level, DYNAMO.below());
        hopper(level, FURNACE.below());
        hopper(level, CRUSHER.below());
        // The dirt must stay behind in the hopper.
        hopper(level, DYNAMO.above(), new ItemStack(Items.COAL, 5), new ItemStack(Items.DIRT));
        hopper(level, FURNACE.above(), new ItemStack(Items.RAW_IRON, 16), new ItemStack(Items.DIRT));
        hopper(level, CRUSHER.above(), new ItemStack(ModContent.ITEMS.get("raw_voltaite"), 3));
        hopper(level, CABLE.above(), new ItemStack(Items.COAL));
    }

    static boolean check(MinecraftServer server, List<String> lines) {
        ServerLevel level = server.overworld();
        ElectricalBlockEntity dynamo = (ElectricalBlockEntity) level.getBlockEntity(DYNAMO);
        int coalLeft = count(level, DYNAMO.above(), Items.COAL) + dynamo.items().getItem(MachineItems.INPUT).getCount();
        boolean fueled = coalLeft >= 1 && coalLeft <= 3
                && count(level, DYNAMO.above(), Items.DIRT) == 1
                && ((Container) level.getBlockEntity(DYNAMO.below())).isEmpty();
        boolean ok = report(lines, fueled, "hopper fuels the dynamo, coalLeft=" + coalLeft + " fuelTicks=" + dynamo.fuelTicks()
                + " dirt=" + count(level, DYNAMO.above(), Items.DIRT)
                + " bottomEmpty=" + ((Container) level.getBlockEntity(DYNAMO.below())).isEmpty() + " " + dynamo.statusLine());

        int iron = count(level, FURNACE.below(), Items.IRON_INGOT);
        ok &= report(lines, iron == 16 && count(level, FURNACE.above(), Items.DIRT) == 1,
                "hoppers feed and empty the electric furnace, ingots=" + iron);

        int dust = count(level, CRUSHER.below(), ModContent.ITEMS.get("voltaite_dust"));
        ok &= report(lines, dust == 6, "hoppers feed and empty the crusher, dust=" + dust);
        ok &= report(lines, count(level, CABLE.above(), Items.COAL) == 1, "hopper ignores a cable");
        ok &= saves(server, level, dynamo, lines);
        ok &= drops(level, lines);
        ok &= report(lines, !previousWorld.startsWith("bad"), "previous world " + previousWorld);
        return ok;
    }

    /** Slots survive a save, and a save from before there were slots loads as empty slots with its fuel kept. */
    private static boolean saves(MinecraftServer server, ServerLevel level, ElectricalBlockEntity dynamo, List<String> lines) {
        dynamo.items().setItem(MachineItems.INPUT, new ItemStack(Items.COAL, 7));
        CompoundTag saved = dynamo.saveWithoutMetadata(server.registryAccess());
        ElectricalBlockEntity copy = new ElectricalBlockEntity(DYNAMO, level.getBlockState(DYNAMO));
        copy.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, server.registryAccess(), saved));
        boolean kept = copy.items().getItem(MachineItems.INPUT).getCount() == 7;

        CompoundTag old = new CompoundTag();
        old.putInt("fuel", 120);
        copy.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, server.registryAccess(), old));
        boolean loadsOld = copy.items().isEmpty() && copy.fuelTicks() == 120;
        return report(lines, kept && loadsOld, "slots save and load, kept=" + kept + " oldSave=" + loadsOld);
    }

    private static boolean drops(ServerLevel level, List<String> lines) {
        level.destroyBlock(DYNAMO, false);
        int dropped = level.getEntitiesOfClass(
                net.minecraft.world.entity.item.ItemEntity.class,
                new net.minecraft.world.phys.AABB(DYNAMO).inflate(2)
        ).stream().map(net.minecraft.world.entity.item.ItemEntity::getItem)
                .filter(stack -> stack.getItem() == Items.COAL).mapToInt(ItemStack::getCount).sum();
        return report(lines, dropped == 7, "breaking the dynamo drops its fuel, coal=" + dropped);
    }

    /** With electricity-previous-world.flag, the world was saved by 0.4.0, whose probe left a crusher here. */
    private static String previousWorld(MinecraftServer server, ServerLevel level) {
        if (!Files.exists(server.getServerDirectory().resolve("electricity-previous-world.flag"))) {
            return "skipped";
        }
        BlockEntity crusher = level.getBlockEntity(new BlockPos(5, 92, 4));
        boolean loaded = crusher instanceof ElectricalBlockEntity machine
                && machine.machineId().equals("ore_crusher")
                && machine.items().isEmpty();
        return loaded ? "loaded with an empty crusher" : "bad crusher=" + crusher;
    }

    private static boolean report(List<String> lines, boolean ok, String text) {
        lines.add((ok ? "PASS " : "FAIL ") + text);
        return ok;
    }

    private static void place(ServerLevel level, BlockPos pos, String id) {
        level.setBlock(pos, ModContent.BLOCKS.get(id).defaultBlockState(), 3, 0);
    }

    private static void hopper(ServerLevel level, BlockPos pos, ItemStack... stacks) {
        level.setBlock(pos, Blocks.HOPPER.defaultBlockState(), 3, 0);
        Container hopper = (Container) level.getBlockEntity(pos);
        for (int slot = 0; slot < stacks.length; slot++) {
            hopper.setItem(slot, stacks[slot]);
        }
    }

    private static int count(ServerLevel level, BlockPos pos, Item item) {
        Container container = (Container) level.getBlockEntity(pos);
        int total = 0;
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            if (container.getItem(slot).getItem() == item) {
                total += container.getItem(slot).getCount();
            }
        }
        return total;
    }
}
