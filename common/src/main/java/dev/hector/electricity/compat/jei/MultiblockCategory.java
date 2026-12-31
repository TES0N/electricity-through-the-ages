package dev.hector.electricity.compat.jei;

import dev.hector.electricity.craft.StationCrafting;
import dev.hector.electricity.engine.Structures;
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

import java.util.LinkedHashMap;
import java.util.Map;

/** A multiblock machine: the blocks it needs, with counts, and the controller it forms. */
final class MultiblockCategory implements IRecipeCategory<Structures.Guide> {
    private final IDrawable icon;

    MultiblockCategory(IGuiHelper gui) {
        this.icon = gui.createDrawableItemStack(StationCrafting.stackOf("steel_machine_casing", 1));
    }

    @Override
    public IRecipeType<Structures.Guide> getRecipeType() {
        return ElectricityJeiPlugin.MULTIBLOCK;
    }

    @Override
    public Component getTitle() {
        return Component.literal("Multiblock machines");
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

    static Map<String, Integer> counts(Structures.Guide guide) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (Structures.Part part : guide.layout()) {
            counts.merge(part.blockId(), 1, Integer::sum);
        }
        return counts;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, Structures.Guide guide, IFocusGroup focuses) {
        int i = 0;
        for (var entry : counts(guide).entrySet()) {
            if (i >= 9) {
                break;
            }
            builder.addInputSlot(1 + (i % 3) * 18, 1 + (i / 3) * 18)
                    .setStandardSlotBackground()
                    .addItemStack(StationCrafting.stackOf(entry.getKey(), entry.getValue()));
            i++;
        }
        var controllers = builder.addOutputSlot(110, 19).setOutputSlotBackground();
        for (String controller : guide.controllers()) {
            controllers.addItemStack(StationCrafting.stackOf(controller, 1));
        }
    }

    @Override
    public void draw(Structures.Guide guide, IRecipeSlotsView slots, GuiGraphicsExtractor graphics, double mouseX, double mouseY) {
        var font = Minecraft.getInstance().font;
        graphics.text(font, "->", 80, 23, 0xFF808080);
        graphics.text(font, font.plainSubstrByWidth(guide.title(), 150), 1, 57, 0xFF606060);
    }

    @Override
    public Identifier getRegistryName(Structures.Guide guide) {
        return dev.hector.electricity.registry.ModContent.id("multiblock/" + guide.id());
    }
}
