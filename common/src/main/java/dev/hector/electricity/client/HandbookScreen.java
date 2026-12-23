package dev.hector.electricity.client;

import dev.hector.electricity.engine.Handbook;
import dev.hector.electricity.registry.ModContent;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class HandbookScreen extends Screen {
    private List<Handbook.Page> pages;
    private int electricityLevel;
    private int index;

    public HandbookScreen(int electricityLevel) {
        super(Component.literal("Electrician's Handbook"));
        this.electricityLevel = electricityLevel;
        this.pages = Handbook.pages(electricityLevel);
    }

    public int electricityLevel() {
        return electricityLevel;
    }

    public void showTitledPage(String title) {
        for (int i = 0; i < pages.size(); i++) {
            if (pages.get(i).title().equals(title)) {
                index = i;
                return;
            }
        }
    }

    public void showLevel(int electricityLevel) {
        if (this.electricityLevel == electricityLevel) {
            return;
        }
        this.electricityLevel = electricityLevel;
        this.pages = Handbook.pages(electricityLevel);
        if (index >= pages.size()) {
            index = Math.max(0, pages.size() - 1);
        }
    }

    private int panelWidth() {
        return Math.min(248, Math.max(220, width - 168));
    }

    private int panelHeight() {
        return Math.min(208, Math.max(160, height - 28));
    }

    private int panelLeft() {
        return 6;
    }

    private int panelTop() {
        return 6;
    }

    @Override
    protected void init() {
        int left = panelLeft();
        int top = panelTop() + panelHeight() + 4;
        addRenderableWidget(Button.builder(Component.literal("Previous"), button -> {
                    index = Math.max(0, index - 1);
                    rebuildWidgets();
                })
                .bounds(left, top, 90, 18)
                .build());
        addRenderableWidget(Button.builder(Component.literal("Next"), button -> {
                    index = Math.min(pages.size() - 1, index + 1);
                    rebuildWidgets();
                })
                .bounds(left + panelWidth() - 90, top, 90, 18)
                .build());
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (event.isLeftMouse()) {
            int left = panelLeft();
            int top = panelTop();
            int tabWidth = panelWidth() / 2;
            if (event.y() >= top + 4 && event.y() <= top + 32) {
                int column = event.x() < left + tabWidth ? 0 : 1;
                int row = event.y() < top + 18 ? 0 : 1;
                int tab = row * 2 + column;
                if (tab >= 0 && tab < Handbook.SECTIONS.size() && event.x() >= left) {
                    jumpTo(Handbook.SECTIONS.get(tab));
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubled);
    }

    private void jumpTo(String section) {
        for (int i = 0; i < pages.size(); i++) {
            if (pages.get(i).section().equals(section)) {
                index = i;
                return;
            }
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        int left = panelLeft();
        int top = panelTop();
        int right = left + panelWidth();
        int bottom = top + panelHeight();
        graphics.fill(left, top, right, bottom, 0xF01B1F27);
        graphics.fill(left, top, right, top + 2, 0xFFC4843A);
        graphics.fill(left, bottom - 2, right, bottom, 0xFF3A4654);

        Handbook.Page page = pages.get(index);
        int tabWidth = panelWidth() / 2;
        for (int i = 0; i < Handbook.SECTIONS.size(); i++) {
            int column = i % 2;
            int row = i / 2;
            int tabLeft = left + column * tabWidth + 2;
            int tabTop = top + 4 + row * 14;
            boolean active = Handbook.SECTIONS.get(i).equals(page.section());
            graphics.fill(tabLeft, tabTop, tabLeft + tabWidth - 4, tabTop + 12, active ? 0xFF1E6E78 : 0xFF2A313C);
            graphics.text(font, Handbook.SECTIONS.get(i), tabLeft + 3, tabTop + 2, active ? 0xFFE8FBFC : 0xFFC5CED6);
        }

        Item icon = ModContent.ITEMS.get(page.icon());
        if (icon != null) {
            graphics.item(new ItemStack(icon), left + 8, top + 34);
        }
        graphics.text(font, page.title(), left + 28, top + 38, 0xFFE8F7FA);
        graphics.text(font, (index + 1) + "/" + pages.size(), left + panelWidth() - 36, top + 38, 0xFF9AA6B2);

        int textWidth = panelWidth() - 36;
        int diagramSpace = page.diagram().isEmpty() ? 0 : page.diagram().size() * 11 + 16;
        int textBottom = bottom - 6 - diagramSpace;
        int y = top + 54;
        for (String line : page.lines()) {
            if (y + 9 > textBottom) {
                break;
            }
            for (var wrapped : font.split(Component.literal(line), textWidth)) {
                if (y + 9 <= textBottom) {
                    graphics.text(font, wrapped, left + 10, y, 0xFFE6EEF2);
                }
                y += 9;
            }
            y += 2;
        }
        if (!page.diagram().isEmpty()) {
            drawDiagram(graphics, page.diagram(), left + 10, bottom - diagramSpace + 12);
        }
    }

    private void drawDiagram(GuiGraphicsExtractor graphics, List<String> diagram, int left, int top) {
        graphics.text(font, "Layers", left, top - 10, 0xFF8BE0C8);
        for (int row = 0; row < diagram.size(); row++) {
            String line = diagram.get(row);
            for (int col = 0; col < line.length(); col++) {
                int x = left + col * 12;
                int y = top + row * 11;
                graphics.fill(x, y, x + 10, y + 10, colorOf(line.charAt(col)));
                graphics.text(font, String.valueOf(line.charAt(col)), x + 2, y + 1, 0xFF10141A);
            }
        }
    }

    private static int colorOf(char code) {
        return switch (code) {
            case 'F', 'R' -> 0xFFE0A03A;
            case 'C', 'D', 'H' -> 0xFF5EE0EA;
            case 'K', 'E' -> 0xFFD08A4A;
            case 'S', 'P' -> 0xFF8A96A4;
            default -> 0xFFC5CED6;
        };
    }
}
