package dev.hector.electricity.compat.jei;

import dev.hector.electricity.craft.StationCrafting;
import dev.hector.electricity.engine.Conductor;
import dev.hector.electricity.engine.RecipeCatalog;
import dev.hector.electricity.engine.RecipeSpec;
import dev.hector.electricity.engine.Structures;
import dev.hector.electricity.engine.WireGauge;
import dev.hector.electricity.registry.ModContent;
import dev.hector.electricity.registry.ModMenus;
import dev.hector.electricity.wire.WireIds;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Optional JEI support: one recipe category per crafting station, a category for multiblock machines, and
 * info pages for the wires. Loaded by JEI only when it is installed (Fabric entrypoint "jei_mod_plugin",
 * NeoForge @JeiPlugin).
 */
@JeiPlugin
public final class ElectricityJeiPlugin implements IModPlugin {
    static final Map<String, IRecipeType<RecipeSpec>> STATION_TYPES = new LinkedHashMap<>();
    static final IRecipeType<Structures.Guide> MULTIBLOCK = IRecipeType.create(ModContent.id("multiblock"), Structures.Guide.class);

    static {
        for (String station : ModMenus.stations()) {
            STATION_TYPES.put(station, IRecipeType.create(ModContent.id("station/" + station), RecipeSpec.class));
        }
    }

    @Override
    public Identifier getPluginUid() {
        return ModContent.id("jei_plugin");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        var gui = registration.getJeiHelpers().getGuiHelper();
        for (var entry : STATION_TYPES.entrySet()) {
            registration.addRecipeCategories(new StationRecipeCategory(gui, entry.getKey(), entry.getValue()));
        }
        registration.addRecipeCategories(new MultiblockCategory(gui));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        for (var entry : STATION_TYPES.entrySet()) {
            registration.addRecipes(entry.getValue(), RecipeCatalog.forStation(dev.hector.electricity.registry.ModContent.stationName(entry.getKey())));
        }
        registration.addRecipes(MULTIBLOCK, Structures.GUIDES);
        for (WireGauge gauge : WireGauge.values()) {
            for (Conductor conductor : Conductor.values()) {
                ItemStack stack = StationCrafting.stackOf(WireIds.id(conductor, gauge), 1);
                registration.addItemStackInfo(stack,
                        Component.literal(conductor.title() + " wire, " + gauge.title().toLowerCase() + " (" + gauge.ratingText() + ")."),
                        Component.literal(gauge.perBlock() + " of these fit in one block. Each wire joins only the same wire in the same lane of the next block."),
                        Component.literal(conductor.dc()
                                ? "DC needs both the red + and the black - wire."
                                : "Single-phase needs a line and the blue neutral, or two lines. Three-phase needs L1, L2, and L3."));
            }
        }
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        for (var entry : STATION_TYPES.entrySet()) {
            registration.addCraftingStation(entry.getValue(), StationCrafting.stackOf(entry.getKey(), 1));
        }
        registration.addCraftingStation(MULTIBLOCK, StationCrafting.stackOf("engineers_hammer", 1));
    }

    @Override
    public void onRuntimeAvailable(mezz.jei.api.runtime.IJeiRuntime runtime) {
        dev.hector.electricity.compat.JeiBridge.showStationRecipes =
                () -> runtime.getRecipesGui().showTypes(List.of(STATION_TYPES.get("voltaic_bench")));
    }

    @Override
    public void onRuntimeUnavailable() {
        dev.hector.electricity.compat.JeiBridge.showStationRecipes = null;
    }

    static List<ItemStack> stacksFor(dev.hector.electricity.engine.Ingredient ingredient) {
        if (!ingredient.tag()) {
            return List.of(StationCrafting.stackOf(ingredient.id(), ingredient.count()));
        }
        var tag = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, Identifier.parse(ingredient.id()));
        List<ItemStack> stacks = new java.util.ArrayList<>();
        for (var holder : net.minecraft.core.registries.BuiltInRegistries.ITEM.getTagOrEmpty(tag)) {
            stacks.add(new ItemStack(holder.value(), ingredient.count()));
        }
        return stacks;
    }
}
