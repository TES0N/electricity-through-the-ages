package dev.hector.electricity.client;

import dev.hector.electricity.engine.Handbook;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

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
        if (width < 500) {
            return Math.max(220, width - 28);
        }
        return Math.min(360, Math.max(240, width - 80));
    }

    private int panelHeight() {
        int max = Math.max(96, height - panelTopBase() - 30);
        if (font == null || pages.isEmpty()) {
            return max;
        }
        int used = 30;
        for (String line : pages.get(index).lines()) {
            used += Math.max(1, font.split(Component.literal(line), panelWidth() - 20).size()) * 9;
            used += 2;
        }
        return Math.min(max, Math.max(96, used + 10));
    }

    private int panelLeft() {
        if (width < 500) {
            return 14;
        }
        return (width - panelWidth()) / 2;
    }

    private int panelTopBase() {
        return width < 500 ? 84 : 16;
    }

    private int panelTop() {
        if (width < 500) {
            return panelTopBase();
        }
        return Math.max(16, (height - panelHeight() - 28) / 2);
    }

    @Override
    protected void init() {
        int left = panelLeft();
        int top = panelTop() + panelHeight() + 6;
        addRenderableWidget(Button.builder(Component.literal("Previous"), button -> {
                    index = Math.max(0, index - 1);
                    rebuildWidgets();
                })
                .bounds(left, top, 100, 20)
                .build());
        addRenderableWidget(Button.builder(Component.literal("Next"), button -> {
                    index = Math.min(pages.size() - 1, index + 1);
                    rebuildWidgets();
                })
                .bounds(left + panelWidth() - 100, top, 100, 20)
                .build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        int left = panelLeft();
        int top = panelTop();
        int right = left + panelWidth();
        int bottom = top + panelHeight();
        graphics.fill(left, top, right, bottom, 0xF016120E);
        graphics.fill(left + 2, top + 2, right - 2, top + 22, 0xF02B2118);
        Handbook.Page page = pages.get(index);
        graphics.text(font, page.title(), left + 10, top + 8, 0xFFF4E4C4);
        if (width >= 500) {
            graphics.text(font, (index + 1) + " / " + pages.size(), right - 48, top + 8, 0xFFD0D0D0);
        }
        int y = top + 30;
        for (String line : page.lines()) {
            for (var wrapped : font.split(Component.literal(line), panelWidth() - 20)) {
                if (y + 9 <= bottom - 4) {
                    graphics.text(font, wrapped, left + 10, y, 0xFFE8E0D0);
                }
                y += 9;
            }
            y += 2;
        }
    }
}
