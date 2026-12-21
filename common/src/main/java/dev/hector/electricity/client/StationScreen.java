package dev.hector.electricity.client;

import dev.hector.electricity.engine.RecipeSpec;
import dev.hector.electricity.menu.StationMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class StationScreen extends AbstractContainerScreen<StationMenu> {
    public StationScreen(StationMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 248, 228);
        this.inventoryLabelX = 43;
        this.inventoryLabelY = 134;
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(Button.builder(Component.literal("Previous"), button -> click(StationMenu.BUTTON_PREVIOUS))
                .bounds(leftPos + 10, topPos + 114, 70, 20)
                .build());
        addRenderableWidget(Button.builder(Component.literal("Craft"), button -> click(StationMenu.BUTTON_CRAFT))
                .bounds(leftPos + 89, topPos + 114, 70, 20)
                .build());
        addRenderableWidget(Button.builder(Component.literal("Next"), button -> click(StationMenu.BUTTON_NEXT))
                .bounds(leftPos + 168, topPos + 114, 70, 20)
                .build());
    }

    private void click(int button) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
        }
    }

    @Override
    public void extractContents(GuiGraphicsExtractor graphics) {
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFF2B2118);
        graphics.fill(leftPos + 6, topPos + 18, leftPos + imageWidth - 6, topPos + 110, 0xFF1A140F);
        for (var slot : menu.slots) {
            int x = leftPos + slot.x;
            int y = topPos + slot.y;
            graphics.fill(x - 1, y - 1, x + 17, y + 17, 0xFF1A140F);
            graphics.fill(x, y, x + 16, y + 16, 0xFF8A8175);
        }
        super.extractContents(graphics);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        graphics.text(font, title, 10, 6, 0xFFF4E4C4);
        graphics.text(font, "Level " + menu.electricityLevel() + " / needs " + menu.tier().requiredLevel(), 10, 20, 0xFFD0D0D0);
        RecipeSpec recipe = menu.selectedRecipe();
        if (recipe == null) {
            graphics.text(font, "No recipes at this station.", 10, 38, 0xFFE0E0E0);
        } else {
            int index = Math.floorMod(menu.selected(), Math.max(1, menu.recipes().size()));
            String result = recipe.resultCount() + " " + pretty(recipe.resultId());
            graphics.text(font, (index + 1) + " / " + menu.recipes().size() + "   " + result, 10, 36, 0xFFFFFFFF);
            int y = 50;
            for (var line : font.split(Component.literal("Needs " + recipe.materialsLine()), 226)) {
                graphics.text(font, line, 10, y, 0xFFE6D3A3);
                y += 10;
            }
            if (!recipe.note().isBlank() && y < 106) {
                for (var line : font.split(Component.literal(recipe.note()), 226)) {
                    graphics.text(font, line, 10, y, 0xFFB8C7B0);
                    y += 10;
                    if (y > 106) {
                        break;
                    }
                }
            }
        }
        graphics.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xFFD0D0D0);
    }

    private static String pretty(String id) {
        String[] parts = id.split("_");
        StringBuilder text = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) {
                continue;
            }
            if (!text.isEmpty()) {
                text.append(' ');
            }
            text.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return text.toString();
    }
}
