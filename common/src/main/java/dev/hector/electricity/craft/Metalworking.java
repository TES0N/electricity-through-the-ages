package dev.hector.electricity.craft;

import dev.hector.electricity.registry.ModContent;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class Metalworking {
    private static final ThreadLocal<ItemStack> PENDING_TOOL = new ThreadLocal<>();

    private Metalworking() {
    }

    public static void captureFrom(Player player, Container container) {
        PENDING_TOOL.remove();
        if (container != null) {
            for (int slot = 0; slot < container.getContainerSize(); slot++) {
                ItemStack stack = container.getItem(slot);
                if (isTool(stack)) {
                    PENDING_TOOL.set(stack.copy());
                    return;
                }
            }
        }
        captureTool(player);
    }

    public static void captureTool(Player player) {
        PENDING_TOOL.remove();
        if (player == null) {
            return;
        }
        AbstractContainerMenu menu = player.containerMenu;
        if (menu == null) {
            return;
        }
        for (Slot slot : menu.slots) {
            if (slot.container == player.getInventory()) {
                continue;
            }
            ItemStack stack = slot.getItem();
            if (isTool(stack)) {
                PENDING_TOOL.set(stack.copy());
                return;
            }
        }
    }

    /**
     * Forge fires the craft event before the grid is consumed. Damage the tool and
     * add one back so vanilla's ingredient removal leaves the worn tool in place.
     */
    public static void keepToolThroughForgeCraft(Player player, Container container, ItemStack crafted) {
        PENDING_TOOL.remove();
        if (player == null || container == null || crafted.isEmpty() || player.getAbilities().instabuild || player.level().isClientSide()) {
            return;
        }
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            ItemStack stack = container.getItem(slot);
            if (isTool(stack) && toolMatches(stack, crafted)) {
                damage(stack, player);
                if (!stack.isEmpty()) {
                    stack.grow(1);
                    container.setChanged();
                }
                return;
            }
        }
    }

    public static void wearAfterCraft(Player player, ItemStack crafted) {
        ItemStack captured = PENDING_TOOL.get();
        PENDING_TOOL.remove();
        if (player == null || crafted.isEmpty() || player.getAbilities().instabuild || player.level().isClientSide()) {
            return;
        }
        if (captured == null || captured.isEmpty() || !toolMatches(captured, crafted)) {
            return;
        }
        Item tool = captured.getItem();
        if (player.containerMenu != null) {
            for (Slot slot : player.containerMenu.slots) {
                if (slot.container == player.getInventory()) {
                    continue;
                }
                ItemStack stack = slot.getItem();
                if (!stack.isEmpty() && stack.is(holder -> holder.value() == tool)) {
                    damage(stack, player);
                    slot.setChanged();
                    return;
                }
            }
        }
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (!stack.isEmpty() && stack.is(holder -> holder.value() == tool)) {
                damage(stack, player);
                return;
            }
        }
        ItemStack returned = captured.copy();
        returned.setCount(1);
        damage(returned, player);
        if (!returned.isEmpty()) {
            player.getInventory().placeItemBackInInventory(returned, net.minecraft.util.Prediction.SERVER_ONLY);
        }
    }

    public static boolean isCrushable(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        Item item = stack.getItem();
        return item == ModContent.ITEMS.get("raw_voltaite")
                || item == ModContent.ITEMS.get("voltaite_ore")
                || item == ModContent.ITEMS.get("deepslate_voltaite_ore");
    }

    private static boolean isTool(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        Item item = stack.getItem();
        return item == ModContent.ITEMS.get("engineers_hammer") || item == ModContent.ITEMS.get("wire_cutters");
    }

    private static boolean toolMatches(ItemStack tool, ItemStack crafted) {
        Item item = crafted.getItem();
        if (tool.getItem() == ModContent.ITEMS.get("engineers_hammer")) {
            return item == ModContent.ITEMS.get("copper_plate")
                    || item == ModContent.ITEMS.get("iron_plate")
                    || item == ModContent.ITEMS.get("voltaite_plate");
        }
        if (tool.getItem() == ModContent.ITEMS.get("wire_cutters")) {
            return item == ModContent.ITEMS.get("copper_wire") || item == ModContent.ITEMS.get("voltaite_wire");
        }
        return false;
    }

    private static void damage(ItemStack stack, Player player) {
        stack.hurtWithoutBreaking(1, player);
        if (stack.getMaxDamage() > 0 && stack.getDamageValue() >= stack.getMaxDamage()) {
            stack.setCount(0);
        }
    }
}
