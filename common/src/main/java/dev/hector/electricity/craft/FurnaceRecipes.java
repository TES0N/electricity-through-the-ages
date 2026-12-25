package dev.hector.electricity.craft;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;

/** Looks up the game's smelting recipes, so datapacks and other mods work in the electric furnace too. */
public final class FurnaceRecipes {
    private FurnaceRecipes() {
    }

    /** What one of this item smelts into, or an empty stack when it cannot be smelted. */
    public static ItemStack result(ServerLevel level, ItemStack input) {
        if (input.isEmpty()) {
            return ItemStack.EMPTY;
        }
        SingleRecipeInput single = new SingleRecipeInput(input.copyWithCount(1));
        return level.getServer().getRecipeManager()
                .getRecipeFor(RecipeType.SMELTING, single, level)
                .map(recipe -> recipe.value().assemble(single))
                .orElse(ItemStack.EMPTY);
    }
}
