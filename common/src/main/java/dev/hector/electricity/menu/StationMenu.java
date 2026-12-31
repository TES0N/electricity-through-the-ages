package dev.hector.electricity.menu;

import dev.hector.electricity.craft.StationCrafting;
import dev.hector.electricity.engine.RecipeSpec;
import dev.hector.electricity.engine.Tier;
import dev.hector.electricity.progress.ElectricProgress;
import dev.hector.electricity.registry.ModContent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class StationMenu extends AbstractContainerMenu {
    public static final int BUTTON_PREVIOUS = 0;
    public static final int BUTTON_NEXT = 1;
    public static final int BUTTON_CRAFT = 2;
    /** Button ids from here on select a recipe: BUTTON_SELECT + index. */
    public static final int BUTTON_SELECT = 100;

    private final String station;
    private final Tier tier;
    private final String blockId;
    private final ContainerLevelAccess access;
    private final Player owner;
    private int selected;
    private int recipeCount;
    private int electricityLevel;

    public StationMenu(MenuType<StationMenu> type, int containerId, Inventory inventory, String station, Tier tier, String blockId, ContainerLevelAccess access) {
        super(type, containerId);
        this.station = station;
        this.tier = tier;
        this.blockId = blockId;
        this.access = access;
        this.owner = inventory.player;
        this.recipeCount = StationCrafting.visible(inventory.player.level(), station).size();
        this.electricityLevel = inventory.player instanceof ServerPlayer serverPlayer ? ElectricProgress.level(serverPlayer) : 0;
        addStandardInventorySlots(inventory, 43, 146);
        addDataSlot(new net.minecraft.world.inventory.DataSlot() {
            @Override
            public int get() {
                return selected;
            }

            @Override
            public void set(int value) {
                selected = value;
            }
        });
        addDataSlot(new net.minecraft.world.inventory.DataSlot() {
            @Override
            public int get() {
                return recipeCount;
            }

            @Override
            public void set(int value) {
                recipeCount = value;
            }
        });
        addDataSlot(new net.minecraft.world.inventory.DataSlot() {
            @Override
            public int get() {
                return electricityLevel;
            }

            @Override
            public void set(int value) {
                electricityLevel = value;
            }
        });
    }

    public String station() {
        return station;
    }

    public Tier tier() {
        return tier;
    }

    public int selected() {
        return selected;
    }

    public int recipeCount() {
        return recipeCount;
    }

    public int electricityLevel() {
        return electricityLevel;
    }

    public List<RecipeSpec> recipes() {
        return StationCrafting.visible(owner.level(), station);
    }

    public RecipeSpec selectedRecipe() {
        List<RecipeSpec> recipes = recipes();
        if (recipes.isEmpty()) {
            return null;
        }
        return recipes.get(Math.floorMod(selected, recipes.size()));
    }

    @Override
    public boolean clickMenuButton(Player player, int buttonId) {
        List<RecipeSpec> recipes = StationCrafting.visible(player.level(), station);
        recipeCount = recipes.size();
        if (recipes.isEmpty()) {
            return false;
        }
        if (buttonId >= BUTTON_SELECT) {
            int index = buttonId - BUTTON_SELECT;
            if (index >= recipes.size()) {
                return false;
            }
            selected = index;
            return true;
        }
        if (buttonId == BUTTON_PREVIOUS) {
            selected = Math.floorMod(selected - 1, recipes.size());
            return true;
        }
        if (buttonId == BUTTON_NEXT) {
            selected = Math.floorMod(selected + 1, recipes.size());
            return true;
        }
        if (buttonId == BUTTON_CRAFT && player instanceof ServerPlayer serverPlayer && serverPlayer.level() instanceof ServerLevel level) {
            RecipeSpec recipe = recipes.get(Math.floorMod(selected, recipes.size()));
            boolean crafted = StationCrafting.craft(level, serverPlayer, recipe);
            electricityLevel = ElectricProgress.level(serverPlayer);
            return crafted;
        }
        return false;
    }

    public void selectRecipe(int index) {
        selected = index;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        Slot slot = slots.get(slotIndex);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (slotIndex < 27) {
            if (!moveItemStackTo(stack, 27, 36, false)) {
                return ItemStack.EMPTY;
            }
        } else if (!moveItemStackTo(stack, 0, 27, false)) {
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
        var block = ModContent.BLOCKS.get(blockId);
        return block != null && stillValid(access, player, block);
    }
}
