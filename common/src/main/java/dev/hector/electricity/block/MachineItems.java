package dev.hector.electricity.block;

import dev.hector.electricity.craft.Metalworking;
import dev.hector.electricity.craft.StationCrafting;
import dev.hector.electricity.engine.FuelTable;
import dev.hector.electricity.engine.Ingredient;
import dev.hector.electricity.engine.Smelting;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * The item slots of one machine. A generator has a fuel slot. The crusher and the electric furnace have an input and
 * an output slot. Hoppers may fill the first slot and empty the output slot from any side.
 */
public final class MachineItems implements WorldlyContainer {
    public static final int INPUT = 0;
    public static final int OUTPUT = 1;

    private final ElectricalBlockEntity owner;
    private final NonNullList<ItemStack> stacks;
    private final int[] slots;

    private MachineItems(ElectricalBlockEntity owner, int size) {
        this.owner = owner;
        this.stacks = NonNullList.withSize(size, ItemStack.EMPTY);
        this.slots = size == 1 ? new int[] {INPUT} : new int[] {INPUT, OUTPUT};
    }

    /** Returns null for a block without item slots, such as a cable or a battery. */
    static @Nullable MachineItems of(ElectricalBlockEntity owner) {
        int size = slotCount(owner.machineId());
        return size == 0 ? null : new MachineItems(owner, size);
    }

    public static int slotCount(String machineId) {
        if (processes(machineId)) {
            return 2;
        }
        return FuelTable.fuelsFor(machineId).isEmpty() ? 0 : 1;
    }

    private static boolean processes(String machineId) {
        return machineId.equals("ore_crusher") || machineId.equals("electric_furnace");
    }

    /** Burn time of one item in this generator, or zero when it is not a fuel there. */
    public static int burnTicks(String machineId, ItemStack stack) {
        for (FuelTable.Fuel fuel : FuelTable.fuelsFor(machineId)) {
            if (StationCrafting.matches(stack, fuel.item())) {
                return fuel.ticks();
            }
        }
        return 0;
    }

    /** What this machine makes from one of the item, or an empty stack when it cannot use it. */
    public static ItemStack product(@Nullable Level level, String machineId, ItemStack stack) {
        if (machineId.equals("ore_crusher")) {
            return Metalworking.isCrushable(stack) ? StationCrafting.stackOf("voltaite_dust", 2) : ItemStack.EMPTY;
        }
        if (machineId.equals("electric_furnace")) {
            // The game's smelting recipes, so items from datapacks and other mods smelt here too.
            if (level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                return dev.hector.electricity.craft.FurnaceRecipes.result(serverLevel, stack);
            }
            for (Map.Entry<String, String> entry : Smelting.RESULTS.entrySet()) {
                if (StationCrafting.matches(stack, Ingredient.item(entry.getKey(), 1))) {
                    return StationCrafting.stackOf(entry.getValue(), 1);
                }
            }
        }
        return ItemStack.EMPTY;
    }

    /** Room left in the output slot for more of this item. */
    int room(ItemStack made) {
        ItemStack output = getItem(OUTPUT);
        if (output.isEmpty()) {
            return made.getMaxStackSize();
        }
        return ItemStack.isSameItemSameComponents(output, made) ? output.getMaxStackSize() - output.getCount() : 0;
    }

    void save(ValueOutput output) {
        ContainerHelper.saveAllItems(output, stacks);
    }

    /** A world saved before machines had slots has no items here, so they start empty. */
    void load(ValueInput input) {
        stacks.clear();
        ContainerHelper.loadAllItems(input, stacks);
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return slots;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot == OUTPUT;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == INPUT && (burnTicks(owner.machineId(), stack) > 0 || !product(owner.getLevel(), owner.machineId(), stack).isEmpty());
    }

    @Override
    public int getContainerSize() {
        return stacks.size();
    }

    @Override
    public boolean isEmpty() {
        return stacks.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getItem(int slot) {
        return stacks.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int count) {
        ItemStack removed = ContainerHelper.removeItem(stacks, slot, count);
        if (!removed.isEmpty()) {
            setChanged();
        }
        return removed;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(stacks, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        stacks.set(slot, stack);
        stack.limitSize(getMaxStackSize(stack));
        setChanged();
    }

    @Override
    public void setChanged() {
        owner.setChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(owner, player);
    }

    @Override
    public void clearContent() {
        stacks.clear();
        setChanged();
    }
}
