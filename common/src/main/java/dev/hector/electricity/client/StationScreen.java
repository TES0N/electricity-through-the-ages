package dev.hector.electricity.client;

import dev.hector.electricity.engine.RecipeSpec;
import dev.hector.electricity.menu.StationMenu;
import dev.hector.electricity.registry.ModContent;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class StationScreen extends AbstractContainerScreen<StationMenu> {
    public StationScreen(StationMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 248, 228);
        this.inventoryLabelX = 43;
        this.inventoryLabelY = 134;
    }

    @Override
    protected void init() {
        super.init();
        this.leftPos = 8;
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
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xF01B1F27);
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + 2, 0xFFC4843A);
        graphics.fill(leftPos + 6, topPos + 18, leftPos + imageWidth - 6, topPos + 110, 0xFF12161C);
        for (var slot : menu.slots) {
            int x = leftPos + slot.x;
            int y = topPos + slot.y;
            graphics.fill(x - 1, y - 1, x + 17, y + 17, 0xFF0C1014);
            graphics.fill(x, y, x + 16, y + 16, 0xFF2A333E);
        }
        super.extractContents(graphics);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        graphics.text(font, title, 10, 6, 0xFFE8F7FA);
        graphics.text(font, "Level " + menu.electricityLevel() + " / needs " + menu.tier().requiredLevel(), 10, 20, 0xFF9AD7DE);
        RecipeSpec recipe = menu.selectedRecipe();
        if (recipe == null) {
            graphics.text(font, "No recipes at this station.", 10, 38, 0xFFE0E0E0);
        } else {
            int index = Math.floorMod(menu.selected(), Math.max(1, menu.recipes().size()));
            String result = recipe.resultCount() + " " + pretty(recipe.resultId());
            Item icon = ModContent.ITEMS.get(recipe.resultId());
            if (icon != null) {
                graphics.item(new ItemStack(icon), 10, 34);
            }
            graphics.text(font, (index + 1) + " / " + menu.recipes().size() + "   " + result, 30, 38, 0xFFFFFFFF);
            int y = 52;
            for (var line : font.split(Component.literal("Needs " + recipe.materialsLine()), 200)) {
                graphics.text(font, line, 10, y, 0xFFFFD089);
                y += 10;
            }
            if (!recipe.note().isBlank() && y < 106) {
                for (var line : font.split(Component.literal(recipe.note()), 226)) {
                    graphics.text(font, line, 10, y, 0xFFB7C7C4);
                    y += 10;
                    if (y > 106) {
                        break;
                    }
                }
            }
        }
        graphics.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xFFD0D7DE);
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
