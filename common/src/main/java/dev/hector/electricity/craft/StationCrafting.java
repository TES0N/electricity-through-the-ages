package dev.hector.electricity.craft;

import dev.hector.electricity.engine.Ingredient;
import dev.hector.electricity.engine.RecipeCatalog;
import dev.hector.electricity.engine.RecipeSpec;
import dev.hector.electricity.nuclear.NuclearState;
import dev.hector.electricity.progress.ElectricProgress;
import dev.hector.electricity.registry.ModContent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

public final class StationCrafting {
    private StationCrafting() {
    }

    public static List<RecipeSpec> visible(Level level, String station) {
        boolean nuclear = NuclearState.enabled();
        List<RecipeSpec> recipes = new ArrayList<>();
        for (RecipeSpec recipe : RecipeCatalog.forStation(station)) {
            if (!nuclear && (recipe.resultId().equals("nuclear_reactor") || recipe.resultId().equals("nuclear_control_rod"))) {
                continue;
            }
            recipes.add(recipe);
        }
        return recipes;
    }

    public static boolean craft(ServerLevel level, ServerPlayer player, RecipeSpec recipe) {
        if (!ElectricProgress.canUse(player, recipe.tier())) {
            tell(player, "Requires Electricity level " + recipe.tier().requiredLevel());
            return false;
        }
        if (!hasIngredients(player, recipe)) {
            tell(player, "Missing materials for " + recipe.resultId() + ": " + recipe.materialsLine());
            return false;
        }
        consume(player, recipe);
        ItemStack result = stackOf(recipe.resultId(), recipe.resultCount());
        if (!player.getInventory().add(result)) {
            player.drop(result, false, net.minecraft.util.Prediction.SERVER_ONLY);
        }
        ElectricProgress.add(level, player, 3, "craft:" + recipe.id());
        tell(player, "Crafted " + recipe.resultCount() + " " + recipe.resultId());
        return true;
    }

    public static boolean hasIngredients(ServerPlayer player, RecipeSpec recipe) {
        for (Ingredient ingredient : recipe.ingredients()) {
            if (count(player, ingredient) < ingredient.count()) {
                if (ingredient.id().equals("c:ingots/nickel") && countItem(player, Items.IRON_INGOT) >= ingredient.count() + 2) {
                    continue;
                }
                return false;
            }
        }
        return true;
    }

    private static void consume(ServerPlayer player, RecipeSpec recipe) {
        for (Ingredient ingredient : recipe.ingredients()) {
            int needed = ingredient.count();
            if (count(player, ingredient) < needed && ingredient.id().equals("c:ingots/nickel")) {
                removeItem(player, Items.IRON_INGOT, needed + 2);
                continue;
            }
            remove(player, ingredient, needed);
            if (ingredient.id().equals("minecraft:water_bucket")) {
                ItemStack bucket = new ItemStack(Items.BUCKET, needed);
                if (!player.getInventory().add(bucket)) {
                    player.drop(bucket, false, net.minecraft.util.Prediction.SERVER_ONLY);
                }
            }
        }
    }

    private static int count(ServerPlayer player, Ingredient ingredient) {
        int total = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (matches(stack, ingredient)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    private static int countItem(ServerPlayer player, Item item) {
        int total = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(holder -> holder.value() == item)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    private static void remove(ServerPlayer player, Ingredient ingredient, int needed) {
        for (int slot = 0; slot < player.getInventory().getContainerSize() && needed > 0; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (!matches(stack, ingredient)) {
                continue;
            }
            int take = Math.min(needed, stack.getCount());
            stack.shrink(take);
            needed -= take;
        }
    }

    private static void removeItem(ServerPlayer player, Item item, int needed) {
        for (int slot = 0; slot < player.getInventory().getContainerSize() && needed > 0; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (!stack.is(holder -> holder.value() == item)) {
                continue;
            }
            int take = Math.min(needed, stack.getCount());
            stack.shrink(take);
            needed -= take;
        }
    }

    private static boolean matches(ItemStack stack, Ingredient ingredient) {
        if (stack.isEmpty()) {
            return false;
        }
        if (ingredient.tag()) {
            TagKey<Item> tag = TagKey.create(net.minecraft.core.registries.Registries.ITEM, Identifier.parse(ingredient.id()));
            return stack.is(holder -> holder.is(tag));
        }
        Identifier id = ingredient.id().contains(":") ? Identifier.parse(ingredient.id()) : ModContent.id(ingredient.id());
        return stack.is(holder -> holder.is(id));
    }

    private static ItemStack stackOf(String id, int count) {
        Identifier identifier = id.contains(":") ? Identifier.parse(id) : ModContent.id(id);
        Item item = BuiltInRegistries.ITEM.getValue(identifier);
        return new ItemStack(item, count);
    }

    private static void tell(ServerPlayer player, String message) {
        if (player.connection != null) {
            player.sendSystemMessage(Component.literal(message));
        }
    }
}
