package dev.hector.electricity.compat.jei;

import dev.hector.electricity.craft.StationCrafting;
import dev.hector.electricity.engine.Ingredient;
import dev.hector.electricity.engine.RecipeSpec;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** Recipes of one crafting station: up to nine inputs in a grid and the result. */
final class StationRecipeCategory implements IRecipeCategory<RecipeSpec> {
    private final String station;
    private final IRecipeType<RecipeSpec> type;
    private final IDrawable icon;

    StationRecipeCategory(IGuiHelper gui, String station, IRecipeType<RecipeSpec> type) {
        this.station = station;
        this.type = type;
        this.icon = gui.createDrawableItemStack(StationCrafting.stackOf(station, 1));
    }

    @Override
    public IRecipeType<RecipeSpec> getRecipeType() {
        return type;
    }

    @Override
    public Component getTitle() {
        return StationCrafting.stackOf(station, 1).getHoverName();
    }

    @Override
    public int getWidth() {
        return 150;
    }

    @Override
    public int getHeight() {
        return 66;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeSpec recipe, IFocusGroup focuses) {
        int i = 0;
        for (Ingredient ingredient : recipe.ingredients()) {
            if (i >= 9) {
                break;
            }
            builder.addInputSlot(1 + (i % 3) * 18, 1 + (i / 3) * 18)
                    .setStandardSlotBackground()
                    .addItemStacks(ElectricityJeiPlugin.stacksFor(ingredient));
            i++;
        }
        builder.addOutputSlot(110, 19)
                .setOutputSlotBackground()
                .addItemStack(StationCrafting.stackOf(recipe.resultId(), recipe.resultCount()));
    }

    @Override
    public void draw(RecipeSpec recipe, IRecipeSlotsView slots, GuiGraphicsExtractor graphics, double mouseX, double mouseY) {
        var font = Minecraft.getInstance().font;
        graphics.text(font, "->", 80, 23, 0xFF808080);
        graphics.text(font, "Level " + recipe.tier().requiredLevel(), 1, 57, 0xFF606060);
        if (recipe.ingredients().size() > 9) {
            graphics.text(font, "+" + (recipe.ingredients().size() - 9), 58, 46, 0xFF606060);
        }
    }

    @Override
    public void getTooltip(mezz.jei.api.gui.builder.ITooltipBuilder tooltip, RecipeSpec recipe, IRecipeSlotsView slots, double mouseX, double mouseY) {
        if (mouseY >= 55 && !recipe.note().isBlank()) {
            tooltip.add(Component.literal(recipe.note()));
        }
    }

    @Override
    public Identifier getRegistryName(RecipeSpec recipe) {
        return dev.hector.electricity.registry.ModContent.id("station/" + recipe.id());
    }
}
