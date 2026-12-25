package dev.hector.electricity.menu;

import dev.hector.electricity.block.MachineItems;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The slots of one machine: fuel only, or an input and an output. */
public class MachineMenu extends AbstractContainerMenu {
    private final Container items;

    public MachineMenu(MenuType<MachineMenu> type, int containerId, Inventory inventory, Container items) {
        super(type, containerId);
        this.items = items;
        int size = items.getContainerSize();
        addSlot(new MachineSlot(items, MachineItems.INPUT, size == 1 ? 116 : 86, 88));
        if (size > 1) {
            addSlot(new MachineSlot(items, MachineItems.OUTPUT, 146, 88));
        }
        addStandardInventorySlots(inventory, 43, 146);
    }

    public int machineSlots() {
        return items.getContainerSize();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        Slot slot = slots.get(slotIndex);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        int machine = machineSlots();
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (slotIndex < machine) {
            if (!moveItemStackTo(stack, machine, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!moveItemStackTo(stack, 0, machine, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        return items.stillValid(player);
    }

    private static final class MachineSlot extends Slot {
        private MachineSlot(Container container, int index, int x, int y) {
            super(container, index, x, y, index == MachineItems.INPUT ? Slot.Section.INPUT : Slot.Section.CONTAINER);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return getContainerSlot() == MachineItems.INPUT && container.canPlaceItem(getContainerSlot(), stack);
        }
    }
}
