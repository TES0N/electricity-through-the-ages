package dev.hector.electricity.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.hector.electricity.client.guide.BuildGuideScreen;
import dev.hector.electricity.client.guide.StructureView;
import dev.hector.electricity.client.guide.Ui;
import dev.hector.electricity.engine.Catalogs;
import dev.hector.electricity.engine.Handbook;
import dev.hector.electricity.engine.Ingredient;
import dev.hector.electricity.engine.Mineral;
import dev.hector.electricity.engine.RecipeCatalog;
import dev.hector.electricity.engine.RecipeSpec;
import dev.hector.electricity.engine.Structures;
import dev.hector.electricity.engine.Tier;
import dev.hector.electricity.registry.ModContent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The Electrician's Handbook: chapters on the left, a scrolling page on the right, a search box, and live
 * widgets for the tier ladder, ore depths, recipe cards, and 3D multiblock previews.
 */
public class HandbookScreen extends Screen {
    private List<Handbook.Page> pages;
    private int electricityLevel;
    private int index;
    private final Ui ui = new Ui();
    private final StructureView preview = new StructureView();
    private EditBox search;
    private String query = "";
    private double contentScroll;
    private double sidebarScroll;
    private int contentHeight;
    private int left;
    private int top;
    private int right;
    private int bottom;
    private int sidebarRight;

    public HandbookScreen(int electricityLevel) {
        super(Component.literal("Electrician's Handbook"));
        this.electricityLevel = electricityLevel;
        this.pages = ordered(Handbook.pages(electricityLevel));
    }

    public int electricityLevel() {
        return electricityLevel;
    }

    public Handbook.Page page() {
        return pages.get(index);
    }

    public void showTitledPage(String title) {
        for (int i = 0; i < pages.size(); i++) {
            if (pages.get(i).title().equals(title)) {
                go(i);
                return;
            }
        }
    }

    public void showLevel(int electricityLevel) {
        if (this.electricityLevel == electricityLevel) {
            return;
        }
        this.electricityLevel = electricityLevel;
        this.pages = ordered(Handbook.pages(electricityLevel));
        if (index >= pages.size()) {
            index = Math.max(0, pages.size() - 1);
        }
    }

    /** Opens the 3D build guide for the current page, when it has one. Returns the new screen or null. */
    public BuildGuideScreen openGuide() {
        Structures.Guide guide = Structures.guide(page().structure());
        if (guide == null) {
            return null;
        }
        BuildGuideScreen screen = new BuildGuideScreen(this, guide, guide.controllers().getFirst());
        Minecraft.getInstance().setScreenAndShow(screen);
        return screen;
    }

    /** Pages grouped by chapter, in chapter order, keeping the book's order inside each chapter. */
    private static List<Handbook.Page> ordered(List<Handbook.Page> book) {
        List<Handbook.Page> sorted = new ArrayList<>(book);
        sorted.sort(java.util.Comparator.comparingInt(page -> {
            int at = Handbook.SECTIONS.indexOf(page.section());
            return at < 0 ? Handbook.SECTIONS.size() : at;
        }));
        return sorted;
    }

    private void go(int target) {
        index = Math.max(0, Math.min(pages.size() - 1, target));
        contentScroll = 0;
    }

    @Override
    protected void init() {
        int panelWidth = Math.min(width - 12, 540);
        left = (width - panelWidth) / 2;
        right = left + panelWidth;
        top = 6;
        bottom = height - 6;
        sidebarRight = left + Math.max(130, Math.min(215, panelWidth * 40 / 100));
        int searchWidth = Math.min(120, Math.max(70, panelWidth / 4));
        search = new EditBox(font, right - searchWidth - 8, top + 6, searchWidth, 14, Component.literal("Search"));
        search.setHint(Component.literal("Search\u2026").withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
        search.setValue(query);
        search.setResponder(value -> {
            query = value.trim().toLowerCase(Locale.ROOT);
            sidebarScroll = 0;
            List<Integer> matches = visible();
            if (!query.isEmpty() && !matches.isEmpty() && !matches.contains(index)) {
                go(matches.getFirst());
            }
        });
        addRenderableWidget(search);
    }

    private List<Integer> visible() {
        List<Integer> shown = new ArrayList<>();
        for (int i = 0; i < pages.size(); i++) {
            Handbook.Page page = pages.get(i);
            if (query.isEmpty() || page.title().toLowerCase(Locale.ROOT).contains(query)
                    || page.lines().stream().anyMatch(line -> line.toLowerCase(Locale.ROOT).contains(query))) {
                shown.add(i);
            }
        }
        return shown;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        ui.begin();
        graphics.fillGradient(0, 0, width, height, 0xC00A0D12, 0xE0080B10);
        Ui.panel(graphics, left, top, right, bottom);
        drawHeader(graphics);
        drawSidebar(graphics);
        drawPage(graphics);
        drawFooter(graphics);
        super.extractRenderState(graphics);
        String tip = ui.tooltipAt(graphics.mouseX(), graphics.mouseY());
        if (tip != null) {
            graphics.setTooltipForNextFrame(font, Component.literal(tip), graphics.mouseX(), graphics.mouseY());
        }
    }

    private void drawHeader(GuiGraphicsExtractor graphics) {
        graphics.fill(left, top, right, top + 26, 0xFF18202A);
        graphics.fill(left, top + 26, right, top + 27, Ui.LINE);
        graphics.fill(left, top, right, top + 1, 0xFFC4843A);
        Item book = ModContent.ITEMS.get("electrician_handbook");
        if (book != null) {
            graphics.item(new ItemStack(book), left + 6, top + 5);
        }
        graphics.text(font, "Electrician's Handbook", left + 26, top + 6, Ui.TEXT, true);
        Tier current = null;
        for (Tier tier : Tier.values()) {
            if (electricityLevel >= tier.requiredLevel()) {
                current = tier;
            }
        }
        String chip = "Level " + electricityLevel + (current == null ? "" : "  \u00b7  Tier " + current.number());
        graphics.text(font, chip, left + 26, top + 16, Ui.ACCENT, false);
    }

    private void drawSidebar(GuiGraphicsExtractor graphics) {
        int x0 = left + 1;
        int y0 = top + 28;
        int y1 = bottom - 1;
        graphics.fill(x0, y0, sidebarRight, y1, 0xFF11171E);
        graphics.fill(sidebarRight, y0, sidebarRight + 1, y1, Ui.LINE);
        List<Integer> shown = visible();
        List<Object[]> rows = new ArrayList<>();
        String section = null;
        for (int i : shown) {
            Handbook.Page page = pages.get(i);
            if (!page.section().equals(section)) {
                section = page.section();
                rows.add(new Object[]{section, -1});
            }
            rows.add(new Object[]{page.title(), i});
        }
        int rowHeight = 11;
        int total = rows.size() * rowHeight + 8;
        int viewHeight = y1 - y0 - 4;
        sidebarScroll = Math.max(0, Math.min(sidebarScroll, Math.max(0, total - viewHeight)));
        graphics.enableScissor(x0, y0 + 2, sidebarRight, y1 - 2);
        int y = y0 + 5 - (int) sidebarScroll;
        for (Object[] row : rows) {
            int target = (Integer) row[1];
            String text = (String) row[0];
            if (target < 0) {
                y += 2;
                Ui.caption(graphics, font, text, x0 + 6, y, Ui.AMBER);
                y += rowHeight;
                continue;
            }
            boolean active = target == index;
            boolean hover = graphics.mouseX() >= x0 && graphics.mouseX() < sidebarRight && graphics.mouseY() >= y - 1 && graphics.mouseY() < y + 10
                    && graphics.mouseY() >= y0 && graphics.mouseY() < y1;
            if (active) {
                graphics.fill(x0, y - 2, sidebarRight, y + 9, 0xFF1B3B42);
                graphics.fill(x0, y - 2, x0 + 2, y + 9, Ui.ACCENT);
            } else if (hover) {
                graphics.fill(x0, y - 2, sidebarRight, y + 9, 0xFF1A222C);
            }
            int maxWidth = sidebarRight - x0 - 16;
            String shownText = font.width(text) > maxWidth ? font.plainSubstrByWidth(text, maxWidth - 6) + "\u2026" : text;
            graphics.text(font, shownText, x0 + 10, y, active ? 0xFFFFFFFF : hover ? Ui.TEXT : 0xFFAEBBC6, false);
            if (y + 9 > y0 && y < y1) {
                ui.area(x0, Math.max(y0, y - 2), sidebarRight - x0, 11, () -> go(target), font.width(text) > maxWidth ? text : null);
            }
            y += rowHeight;
        }
        if (rows.isEmpty()) {
            graphics.text(font, "No pages match.", x0 + 8, y0 + 8, Ui.MUTED, false);
        }
        graphics.disableScissor();
        if (total > viewHeight) {
            int barHeight = Math.max(12, viewHeight * viewHeight / total);
            int barY = y0 + 2 + (int) ((viewHeight - barHeight) * (sidebarScroll / Math.max(1, total - viewHeight)));
            graphics.fill(sidebarRight - 3, barY, sidebarRight - 1, barY + barHeight, 0xFF3A4856);
        }
    }

    private int contentLeft() {
        return sidebarRight + 10;
    }

    private int contentRight() {
        return right - 10;
    }

    private void drawPage(GuiGraphicsExtractor graphics) {
        Handbook.Page page = page();
        int x0 = contentLeft();
        int x1 = contentRight();
        int y = top + 33;
        Ui.caption(graphics, font, page.section(), x0 + 20, y, Ui.MUTED);
        Item icon = itemOf(page.icon());
        if (icon != null) {
            graphics.item(new ItemStack(icon), x0, y + 1);
        }
        graphics.text(font, page.title(), x0 + 20, y + 10, Ui.TEXT, true);
        y += 24;
        graphics.fill(x0, y, x1, y + 1, Ui.LINE);
        int bodyTop = y + 4;
        int bodyBottom = bottom - 26;
        int viewHeight = bodyBottom - bodyTop;
        contentScroll = Math.max(0, Math.min(contentScroll, Math.max(0, contentHeight - viewHeight)));
        graphics.enableScissor(x0 - 2, bodyTop, x1 + 4, bodyBottom);
        int start = bodyTop + 4 - (int) contentScroll;
        int cursor = start;
        String widget = page.widget();
        List<String> lines = page.lines();
        if (widget.equals("progress")) {
            cursor = drawProgress(graphics, x0, cursor, x1);
        } else if (widget.equals("depths")) {
            cursor = drawDepths(graphics, x0, cursor, x1);
        } else if (widget.startsWith("structure:")) {
            cursor = drawStructurePreview(graphics, page, x0, cursor, x1, bodyTop, bodyBottom);
        } else if (widget.startsWith("recipes:")) {
            cursor = drawRecipes(graphics, Integer.parseInt(widget.substring(8)), x0, cursor, x1, bodyTop, bodyBottom);
            lines = List.of();
        } else if (widget.equals("wires")) {
            cursor = drawWireDiagram(graphics, x0, cursor, x1);
        } else if (widget.equals("generators")) {
            cursor = drawGeneratorDiagram(graphics, x0, cursor, x1);
        }
        for (String line : lines) {
            List<FormattedCharSequence> wrapped = font.split(Component.literal(line), x1 - x0 - 10);
            graphics.fill(x0 + 1, cursor + 3, x0 + 4, cursor + 6, Ui.ACCENT);
            for (FormattedCharSequence part : wrapped) {
                graphics.text(font, part, x0 + 9, cursor, 0xFFD9E3EA, false);
                cursor += 10;
            }
            cursor += 4;
        }
        graphics.disableScissor();
        contentHeight = cursor - start + 6;
        if (contentHeight > viewHeight) {
            int barHeight = Math.max(12, viewHeight * viewHeight / contentHeight);
            int barY = bodyTop + (int) ((viewHeight - barHeight) * (contentScroll / Math.max(1, contentHeight - viewHeight)));
            graphics.fill(x1 + 5, bodyTop, x1 + 7, bodyBottom, 0xFF1A222C);
            graphics.fill(x1 + 5, barY, x1 + 7, barY + barHeight, 0xFF4A5A6A);
        }
    }

    private int drawProgress(GuiGraphicsExtractor graphics, int x0, int y, int x1) {
        Tier[] tiers = Tier.values();
        int width = x1 - x0 - 8;
        int maxLevel = tiers[tiers.length - 1].requiredLevel();
        graphics.fill(x0, y, x1, y + 74, 0xFF151C25);
        graphics.outline(x0, y, x1 - x0, 74, Ui.LINE);
        Ui.caption(graphics, font, "Your progress", x0 + 6, y + 5, Ui.MUTED);
        String next = "Next: " + Handbook.nextTierLine(electricityLevel);
        if (font.width(next) > x1 - x0 - 12) {
            next = font.plainSubstrByWidth(next, x1 - x0 - 18) + "\u2026";
        }
        graphics.text(font, next, x0 + 6, y + 16, Ui.ACCENT, false);
        int barY = y + 36;
        int bx0 = x0 + 10;
        int bx1 = x1 - 10;
        Ui.progress(graphics, bx0, barY, bx1 - bx0, 3, Math.min(1f, electricityLevel / (float) maxLevel), Ui.ACCENT);
        for (Tier tier : tiers) {
            int x = bx0 + Math.round((bx1 - bx0) * tier.requiredLevel() / (float) maxLevel);
            boolean open = electricityLevel >= tier.requiredLevel();
            graphics.fill(x - 4, barY - 3, x + 5, barY + 6, open ? Ui.ACCENT : 0xFF2A3440);
            graphics.outline(x - 4, barY - 3, 9, 9, open ? 0xFFBFF8FC : 0xFF46525E);
            String label = String.valueOf(tier.number());
            graphics.text(font, label, x - font.width(label) / 2 + 1, barY - 2, open ? 0xFF0B1A1D : Ui.MUTED, false);
            String year = String.valueOf(tier.year());
            int lx = Math.max(x0 + 4, Math.min(x1 - 4 - font.width(year), x - font.width(year) / 2));
            graphics.text(font, year, lx, barY + 10, open ? Ui.TEXT : Ui.FAINT, false);
            String level = "Lv " + tier.requiredLevel();
            int lvx = Math.max(x0 + 4, Math.min(x1 - 4 - font.width(level), x - font.width(level) / 2));
            graphics.text(font, level, lvx, barY + 20, open ? Ui.MUTED : Ui.FAINT, false);
            ui.area(x - 6, barY - 4, 12, 34, () -> { }, "Tier " + tier.number() + ": " + tier.title() + " (" + tier.stationName() + ")");
        }
        return y + 82;
    }

    private int drawDepths(GuiGraphicsExtractor graphics, int x0, int y, int x1) {
        int chartHeight = 118;
        int top = y;
        int axisX = x0 + 34;
        int chartRight = x1 - 4;
        graphics.fill(x0, top, x1, top + chartHeight + 8, 0xFF151C25);
        graphics.outline(x0, top, x1 - x0, chartHeight + 8, Ui.LINE);
        int maxY = 80;
        int minY = -64;
        int py0 = top + 4;
        int py1 = top + 4 + chartHeight;
        java.util.function.IntUnaryOperator toScreen = level -> py0 + Math.round((maxY - level) * (py1 - py0) / (float) (maxY - minY));
        graphics.fill(axisX, toScreen.applyAsInt(0), chartRight, py1, 0xFF1B1F26);
        graphics.fill(axisX, py0, chartRight, toScreen.applyAsInt(0), 0xFF1F2630);
        for (int level : new int[]{64, 32, 0, -32, -64}) {
            int sy = toScreen.applyAsInt(level);
            graphics.fill(axisX, sy, chartRight, sy + 1, level == 0 ? 0xFF4A5663 : 0xFF2A3440);
            String label = "Y " + level;
            graphics.text(font, label, axisX - 4 - font.width(label), sy - 4, level == 0 ? Ui.TEXT : Ui.MUTED, false);
        }
        graphics.text(font, "Deepslate", chartRight - font.width("Deepslate") - 3, toScreen.applyAsInt(0) + 3, Ui.FAINT, false);
        graphics.text(font, "Stone", chartRight - font.width("Stone") - 3, toScreen.applyAsInt(0) - 11, Ui.FAINT, false);
        int columns = Catalogs.MINERALS.size();
        int columnWidth = Math.min(44, (chartRight - axisX - 60) / Math.max(1, columns));
        for (int i = 0; i < columns; i++) {
            Mineral mineral = Catalogs.MINERALS.get(i);
            int cx = axisX + 12 + i * (columnWidth + 14);
            int sy0 = toScreen.applyAsInt(mineral.maxY());
            int sy1 = toScreen.applyAsInt(mineral.minY());
            int base = i == 0 ? 0xFF2F8C96 : 0xFF4A5DA8;
            int peak = i == 0 ? 0xFF6CF0F8 : 0xFF8FA4FF;
            graphics.fill(cx, sy0, cx + columnWidth, sy1, (base & 0x00FFFFFF) | 0x99000000);
            graphics.fill(cx, toScreen.applyAsInt(mineral.peakMaxY()), cx + columnWidth, toScreen.applyAsInt(mineral.peakMinY()), peak);
            Item ore = itemOf(mineral.id());
            if (ore != null) {
                graphics.item(new ItemStack(ore), cx + columnWidth / 2 - 8, Math.max(py0, sy0 - 18));
            }
            ui.area(cx, sy0, columnWidth, sy1 - sy0, () -> { }, mineral.name() + ": Y " + mineral.minY() + " to " + mineral.maxY()
                    + ", best Y " + mineral.peakMinY() + " to " + mineral.peakMaxY());
        }
        int bestY = toScreen.applyAsInt(8);
        int legendX = axisX + 12 + columns * (columnWidth + 14);
        graphics.fill(axisX, bestY, legendX - 4, bestY + 1, Ui.AMBER);
        graphics.text(font, "Mine here: Y 8", legendX, bestY - 4, Ui.AMBER, false);
        graphics.fill(legendX, py1 - 22, legendX + 8, py1 - 17, 0xFF6CF0F8);
        graphics.text(font, "most common", legendX + 11, py1 - 23, Ui.MUTED, false);
        graphics.fill(legendX, py1 - 11, legendX + 8, py1 - 6, 0x992F8C96);
        graphics.text(font, "generates", legendX + 11, py1 - 12, Ui.MUTED, false);
        return top + chartHeight + 16;
    }

    private int drawStructurePreview(GuiGraphicsExtractor graphics, Handbook.Page page, int x0, int y, int x1, int clipTop, int clipBottom) {
        Structures.Guide guide = Structures.guide(page.structure());
        if (guide == null) {
            return y;
        }
        int boxHeight = 112;
        int boxRight = x1;
        graphics.fillGradient(x0, y, boxRight, y + boxHeight, 0xFF1A2330, 0xFF0D1117);
        graphics.outline(x0, y, boxRight - x0, boxHeight, Ui.LINE);
        int minX = 99, minY = 99, minZ = 99, maxX = -99, maxY = -99, maxZ = -99;
        for (Structures.Part part : guide.parts()) {
            minX = Math.min(minX, part.dx());
            minY = Math.min(minY, part.dy());
            minZ = Math.min(minZ, part.dz());
            maxX = Math.max(maxX, part.dx());
            maxY = Math.max(maxY, part.dy());
            maxZ = Math.max(maxZ, part.dz());
        }
        long time = System.currentTimeMillis();
        preview.yaw = 148f + (time % 24000L) / 24000f * 360f;
        preview.pitch = 26f;
        preview.zoom = 0.95f;
        preview.frame(x0, y + 2, boxRight - x0, boxHeight - 22, minX, minY, minZ, maxX + 1, maxY + 1, maxZ + 1);
        List<StructureView.Block> blocks = new ArrayList<>();
        for (Structures.Part part : guide.parts()) {
            blocks.add(new StructureView.Block(part.blockId(), true, part.dx(), part.dy(), part.dz(), 0xFFFFFFFF, -1));
        }
        graphics.enableScissor(x0 + 1, Math.max(clipTop, y + 1), boxRight - 1, Math.min(clipBottom, y + boxHeight - 1));
        preview.floor(graphics, minX - 1, minZ - 1, maxX + 2, maxZ + 2, minY, 0xFF243140, 0xFF1D2834);
        preview.draw(graphics, blocks, time);
        graphics.disableScissor();
        graphics.enableScissor(x0 - 2, clipTop, x1 + 4, clipBottom);
        String label = "\u25b6  Show me how to build";
        int bw = font.width(label) + 16;
        int bx = x0 + (boxRight - x0 - bw) / 2;
        int by = y + boxHeight - 20;
        if (by + 16 > clipTop && by < clipBottom) {
            ui.button(graphics, font, label, bx, by, bw, 16, true, true, this::openGuide, "Open the 3D build guide");
        }
        String size = guide.width() + "\u00d7" + guide.height() + "\u00d7" + guide.depth();
        graphics.text(font, size, boxRight - 6 - font.width(size), y + 5, Ui.MUTED, false);
        if (y + 2 > clipTop && y + boxHeight - 22 < clipBottom) {
            ui.area(x0, Math.max(y, clipTop), boxRight - x0, boxHeight - 22, this::openGuide, "Click to open the 3D build guide");
        }
        return y + boxHeight + 8;
    }

    private int drawRecipes(GuiGraphicsExtractor graphics, int tierNumber, int x0, int y, int x1, int clipTop, int clipBottom) {
        Tier tier = Tier.values()[tierNumber - 1];
        boolean open = electricityLevel >= tier.requiredLevel();
        String station = tier.stationName() + "  \u00b7  " + tier.year() + "  \u00b7  " + tier.current();
        graphics.text(font, station, x0, y, Ui.AMBER, false);
        String lock = open ? "Unlocked" : "Needs level " + tier.requiredLevel();
        graphics.text(font, lock, x1 - font.width(lock), y, open ? Ui.GREEN : Ui.MUTED, false);
        y += 14;
        int cardHeight = 38;
        for (RecipeSpec recipe : RecipeCatalog.RECIPES) {
            if (recipe.tier() != tier) {
                continue;
            }
            if (y + cardHeight > clipTop && y < clipBottom) {
                graphics.fill(x0, y, x1, y + cardHeight - 4, 0xFF151C25);
                graphics.fill(x0, y, x0 + 2, y + cardHeight - 4, recipe.alternate() ? 0xFF6A5A3A : Ui.ACCENT_DARK);
                Item result = itemOf(recipe.resultId());
                if (result != null) {
                    ItemStack stack = new ItemStack(result, Math.max(1, recipe.resultCount()));
                    graphics.item(stack, x0 + 6, y + 4);
                    graphics.itemDecorations(font, stack, x0 + 6, y + 4);
                }
                String name = result == null ? Structures.pretty(recipe.resultId()) : new ItemStack(result).getHoverName().getString();
                if (recipe.alternate()) {
                    name += " (alternate)";
                }
                int nameRoom = x1 - 8 - recipe.ingredients().size() * 18 - (x0 + 26);
                if (font.width(name) > nameRoom) {
                    name = font.plainSubstrByWidth(name, Math.max(10, nameRoom - 6)) + "\u2026";
                }
                graphics.text(font, name, x0 + 26, y + 4, Ui.TEXT, false);
                graphics.text(font, pretty(recipe.station()), x0 + 26, y + 14, Ui.FAINT, false);
                int slots = 0;
                for (Ingredient ingredient : recipe.ingredients()) {
                    Item item = ingredient.tag() ? tagItem(ingredient.id()) : itemOf(ingredient.id());
                    int sx = x1 - 4 - (recipe.ingredients().size() - slots) * 18;
                    int sy = y + 8;
                    graphics.fill(sx, sy, sx + 17, sy + 17, 0xFF1F2833);
                    if (item != null) {
                        ItemStack stack = new ItemStack(item, Math.max(1, ingredient.count()));
                        graphics.item(stack, sx, sy);
                        graphics.itemDecorations(font, stack, sx, sy);
                        String tip = (ingredient.tag() ? "Any " : "") + stack.getHoverName().getString() + " \u00d7" + ingredient.count();
                        ui.area(sx, sy, 17, 17, () -> { }, tip);
                    }
                    slots++;
                }
            }
            y += cardHeight;
        }
        return y;
    }

    private static String pretty(String id) {
        return Structures.pretty(id.contains(":") ? id.substring(id.indexOf(':') + 1) : id);
    }

    static Item itemOf(String id) {
        if (id == null || id.isEmpty()) {
            return null;
        }
        if (!id.contains(":")) {
            return ModContent.ITEMS.get(id);
        }
        Identifier parsed = Identifier.tryParse(id);
        if (parsed == null || !BuiltInRegistries.ITEM.containsKey(parsed)) {
            return null;
        }
        return BuiltInRegistries.ITEM.getValue(parsed);
    }

    /** A sample item for a common tag such as c:ingots/silver, or a gray placeholder. */
    private static Item tagItem(String tag) {
        String name = tag.substring(tag.lastIndexOf('/') + 1);
        for (String guess : new String[]{"minecraft:" + name + "_ingot", "minecraft:" + name}) {
            Item item = itemOf(guess);
            if (item != null && item != Items.AIR) {
                return item;
            }
        }
        return Items.IRON_INGOT;
    }

    private void drawFooter(GuiGraphicsExtractor graphics) {
        int y = bottom - 22;
        int x0 = contentLeft();
        int x1 = contentRight();
        graphics.fill(sidebarRight + 1, y - 3, right - 1, y - 2, Ui.LINE);
        ui.button(graphics, font, "\u25c0 Previous", x0, y, 70, 16, false, index > 0, () -> go(index - 1), "Left arrow");
        ui.button(graphics, font, "Next \u25b6", x1 - 70, y, 70, 16, false, index < pages.size() - 1, () -> go(index + 1), "Right arrow");
        String counter = (index + 1) + " / " + pages.size();
        graphics.text(font, counter, (x0 + x1) / 2 - font.width(counter) / 2, y + 4, Ui.MUTED, false);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (event.isLeftMouse() && ui.click(event.x(), event.y())) {
            return true;
        }
        return super.mouseClicked(event, doubled);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        if (x < sidebarRight) {
            sidebarScroll -= scrollY * 22;
        } else {
            contentScroll -= scrollY * 22;
        }
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        boolean typing = search != null && search.isFocused();
        if (!typing && event.isLeft()) {
            go(index - 1);
            return true;
        }
        if (!typing && event.isRight()) {
            go(index + 1);
            return true;
        }
        if (!typing && event.isDown()) {
            contentScroll += 20;
            return true;
        }
        if (!typing && event.isUp()) {
            contentScroll -= 20;
            return true;
        }
        if (!typing && event.key() == InputConstants.KEY_G && !page().structure().isEmpty()) {
            openGuide();
            return true;
        }
        return super.keyPressed(event);
    }

    private int drawWireDiagram(GuiGraphicsExtractor graphics, int x0, int y, int x1) {
        graphics.fill(x0, y, x1, y + 78, 0xFF151C25);
        graphics.outline(x0, y, x1 - x0, 78, Ui.LINE);
        int[] colors = {0xFFC62F2B, 0xFF1B1B1F, 0xFF7B4A22, 0xFF232326, 0xFFC5C9CE, 0xFF2C67C9};
        String[] labels = {"DC +", "DC -", "L1", "L2", "L3", "N"};
        for (int i = 0; i < colors.length; i++) {
            int x = x0 + 8 + i * 28;
            swatch(graphics, x, y + 8, x + 22, y + 14, colors[i]);
            if (i == 3) {
                // L2 is black with a white tracer.
                graphics.fill(x + 1, y + 10, x + 21, y + 11, 0xFFE8E8E8);
            }
            graphics.text(font, labels[i], x, y + 17, Ui.TEXT, false);
        }
        graphics.text(font, "4 thin", x0 + 8, y + 34, Ui.MUTED, false);
        graphics.text(font, "2 medium", x0 + 62, y + 34, Ui.MUTED, false);
        graphics.text(font, "1 thick", x0 + 128, y + 34, Ui.MUTED, false);
        int[] thin = {0xFF7B4A22, 0xFF232326, 0xFFC5C9CE, 0xFF2C67C9};
        for (int i = 0; i < 4; i++) {
            swatch(graphics, x0 + 8 + i * 9, y + 48, x0 + 13 + i * 9, y + 68, thin[i]);
        }
        swatch(graphics, x0 + 62, y + 46, x0 + 70, y + 70, 0xFF7B4A22);
        swatch(graphics, x0 + 76, y + 46, x0 + 84, y + 70, 0xFF2C67C9);
        swatch(graphics, x0 + 128, y + 44, x0 + 142, y + 72, 0xFFC5C9CE);
        return y + 84;
    }

    /** A wire color chip with a light rim, so black wires still show on the dark page. */
    private static void swatch(GuiGraphicsExtractor graphics, int xa, int ya, int xb, int yb, int color) {
        graphics.fill(xa - 1, ya - 1, xb + 1, yb + 1, 0xFF6A7582);
        graphics.fill(xa, ya, xb, yb, color);
        graphics.fill(xa, ya, xb, ya + 1, 0x55FFFFFF);
    }

    private int drawGeneratorDiagram(GuiGraphicsExtractor graphics, int x0, int y, int x1) {
        graphics.fill(x0, y, x1, y + 52, 0xFF151C25);
        graphics.outline(x0, y, x1 - x0, 52, Ui.LINE);
        graphics.fill(x0 + 8, y + 14, x0 + 48, y + 40, 0xFF6E4A2A);
        graphics.text(font, "Gen", x0 + 16, y + 22, Ui.TEXT, false);
        graphics.fill(x0 + 48, y + 25, x0 + 78, y + 29, 0xFF7B4A22);
        graphics.fill(x0 + 78, y + 10, x0 + 112, y + 42, 0xFF3E4A58);
        graphics.text(font, "Step", x0 + 84, y + 16, Ui.TEXT, false);
        graphics.text(font, "up", x0 + 88, y + 26, Ui.TEXT, false);
        graphics.fill(x0 + 112, y + 25, x0 + 146, y + 29, 0xFFC5C9CE);
        graphics.fill(x0 + 146, y + 10, x0 + 180, y + 42, 0xFF3E4A58);
        graphics.text(font, "Step", x0 + 152, y + 16, Ui.TEXT, false);
        graphics.text(font, "down", x0 + 150, y + 26, Ui.TEXT, false);
        graphics.fill(x0 + 180, y + 25, x0 + 206, y + 29, 0xFF2C67C9);
        graphics.text(font, "Load", x0 + 208, y + 22, Ui.TEXT, false);
        return y + 58;
    }
}
