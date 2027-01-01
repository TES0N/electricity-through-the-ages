package dev.hector.electricity.client;

import dev.hector.electricity.craft.StationCrafting;
import dev.hector.electricity.engine.Ingredient;
import dev.hector.electricity.engine.RecipeSpec;
import dev.hector.electricity.menu.StationMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The station screen: a grid of recipe cards with search and a "can make" filter on the left, and the selected
 * recipe on the right with every ingredient, how many you have, and what is missing.
 */
public class StationScreen extends AbstractContainerScreen<StationMenu> {
    static final int GRID_X = 8;
    static final int GRID_Y = 36;
    static final int COLUMNS = 6;
    static final int ROWS = 4;
    static final int CELL = 18;
    static final int PANEL_X = 122;
    static final int PER_PAGE = COLUMNS * ROWS;

    private static final int GREEN = 0xFF7FE08A;
    private static final int RED = 0xFFFF7A6B;
    private static final int GOLD = 0xFFFFC04A;

    private EditBox search;
    private Button filterButton;
    private Button craftButton;
    private boolean onlyCraftable;
    private int page;
    /** Recipe indexes (into menu.recipes()) shown after search and filter. */
    private List<Integer> shown = List.of();

    public StationScreen(StationMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 248, 228);
        this.inventoryLabelX = 43;
        this.inventoryLabelY = 136;
    }

    @Override
    protected void init() {
        super.init();
        this.leftPos = 8;
        // Slot widgets are placed during super.init() with the centered leftPos. Move them to the left edge,
        // which leaves room for JEI, so the drawn slot backgrounds and the item stacks share one position.
        this.updateScreenPositions();
        String previous = search == null ? "" : search.getValue();
        search = new EditBox(font, leftPos + GRID_X, topPos + 18, 70, 14, Component.literal("Search recipes"));
        search.setHint(Component.literal("Search..."));
        search.setMaxLength(40);
        search.setValue(previous);
        search.setResponder(text -> {
            page = 0;
            refresh();
        });
        addRenderableWidget(search);
        filterButton = addRenderableWidget(Button.builder(Component.literal(filterLabel()), button -> {
                    onlyCraftable = !onlyCraftable;
                    button.setMessage(Component.literal(filterLabel()));
                    page = 0;
                    refresh();
                })
                .bounds(leftPos + GRID_X + 72, topPos + 17, 36, 16)
                .build());
        addRenderableWidget(Button.builder(Component.literal("<"), button -> turn(-1))
                .bounds(leftPos + GRID_X, topPos + GRID_Y + ROWS * CELL + 2, 16, 14)
                .build());
        addRenderableWidget(Button.builder(Component.literal(">"), button -> turn(1))
                .bounds(leftPos + GRID_X + COLUMNS * CELL - 16, topPos + GRID_Y + ROWS * CELL + 2, 16, 14)
                .build());
        craftButton = addRenderableWidget(Button.builder(Component.literal("Craft"), button -> click(StationMenu.BUTTON_CRAFT))
                .bounds(leftPos + PANEL_X + 2, topPos + 114, 116, 18)
                .build());
        refresh();
    }

    private String filterLabel() {
        return onlyCraftable ? "Have" : "All";
    }

    private void turn(int step) {
        int pages = Math.max(1, (shown.size() + PER_PAGE - 1) / PER_PAGE);
        page = Math.floorMod(page + step, pages);
    }

    /** Recomputes the visible cards from the search text and the filter. */
    void refresh() {
        List<RecipeSpec> recipes = menu.recipes();
        String query = search == null ? "" : search.getValue().trim().toLowerCase(Locale.ROOT);
        List<Integer> result = new ArrayList<>();
        for (int i = 0; i < recipes.size(); i++) {
            RecipeSpec recipe = recipes.get(i);
            if (!query.isEmpty() && !searchText(recipe).contains(query)) {
                continue;
            }
            if (onlyCraftable && !canCraft(recipe)) {
                continue;
            }
            result.add(i);
        }
        shown = result;
        int pages = Math.max(1, (shown.size() + PER_PAGE - 1) / PER_PAGE);
        page = Math.min(page, pages - 1);
    }

    private static String searchText(RecipeSpec recipe) {
        StringBuilder text = new StringBuilder(pretty(recipe.resultId())).append(' ').append(recipe.resultId());
        for (Ingredient ingredient : recipe.ingredients()) {
            text.append(' ').append(pretty(ingredient.id()));
        }
        return text.toString().toLowerCase(Locale.ROOT);
    }

    private void click(int button) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        int index = cardAt(event.x(), event.y());
        if (index >= 0) {
            menu.selectRecipe(index);
            click(StationMenu.BUTTON_SELECT + index);
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        if (x >= leftPos + GRID_X && x < leftPos + GRID_X + COLUMNS * CELL && y >= topPos + GRID_Y && y < topPos + GRID_Y + ROWS * CELL) {
            turn(scrollY > 0 ? -1 : 1);
            return true;
        }
        return super.mouseScrolled(x, y, scrollX, scrollY);
    }

    /** The recipe index under the mouse, or -1. */
    private int cardAt(double x, double y) {
        int column = (int) Math.floor((x - leftPos - GRID_X) / CELL);
        int row = (int) Math.floor((y - topPos - GRID_Y) / CELL);
        if (column < 0 || column >= COLUMNS || row < 0 || row >= ROWS) {
            return -1;
        }
        int slot = page * PER_PAGE + row * COLUMNS + column;
        return slot < shown.size() ? shown.get(slot) : -1;
    }

    @Override
    public void extractContents(GuiGraphicsExtractor graphics) {
        refresh();
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xF01B1F27);
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + 2, 0xFFC4843A);
        // Card grid.
        int gx = leftPos + GRID_X;
        int gy = topPos + GRID_Y;
        graphics.fill(gx - 2, gy - 2, gx + COLUMNS * CELL + 2, gy + ROWS * CELL + 2, 0xFF12161C);
        List<RecipeSpec> recipes = menu.recipes();
        int selected = recipes.isEmpty() ? -1 : Math.floorMod(menu.selected(), recipes.size());
        int hovered = cardAt(graphics.mouseX(), graphics.mouseY());
        for (int slot = 0; slot < PER_PAGE; slot++) {
            int x = gx + (slot % COLUMNS) * CELL;
            int y = gy + (slot / COLUMNS) * CELL;
            int at = page * PER_PAGE + slot;
            if (at >= shown.size()) {
                graphics.fill(x, y, x + 17, y + 17, 0xFF1E242C);
                continue;
            }
            int index = shown.get(at);
            RecipeSpec recipe = recipes.get(index);
            boolean can = canCraft(recipe);
            int border = index == selected ? GOLD : can ? 0xFF3E8F4A : 0xFF6B3A36;
            graphics.fill(x, y, x + 17, y + 17, border);
            graphics.fill(x + 1, y + 1, x + 16, y + 16, index == hovered ? 0xFF3A4654 : 0xFF2A333E);
            graphics.item(StationCrafting.stackOf(recipe.resultId(), 1), x, y);
            if (recipe.resultCount() > 1) {
                graphics.text(font, String.valueOf(recipe.resultCount()), x + 17 - font.width(String.valueOf(recipe.resultCount())), y + 9, 0xFFFFFFFF);
            }
        }
        // Detail panel.
        int px = leftPos + PANEL_X;
        graphics.fill(px, topPos + 16, leftPos + imageWidth - 6, topPos + 134, 0xFF12161C);
        for (var slot : menu.slots) {
            int x = leftPos + slot.x;
            int y = topPos + slot.y;
            graphics.fill(x - 1, y - 1, x + 17, y + 17, 0xFF0C1014);
            graphics.fill(x, y, x + 16, y + 16, 0xFF2A333E);
        }
        RecipeSpec recipe = menu.selectedRecipe();
        if (craftButton != null) {
            craftButton.active = recipe != null && canCraft(recipe);
        }
        if (filterButton != null) {
            filterButton.setMessage(Component.literal(filterLabel()));
        }
        super.extractContents(graphics);
        if (recipe != null) {
            int ix = px + 4;
            int iy = topPos + 20;
            graphics.item(StationCrafting.stackOf(recipe.resultId(), recipe.resultCount()), ix, iy);
            if (graphics.mouseX() >= ix && graphics.mouseX() < ix + 16 && graphics.mouseY() >= iy && graphics.mouseY() < iy + 16) {
                List<Component> tip = new ArrayList<>();
                tip.add(Component.literal(pretty(recipe.resultId())));
                if (!recipe.note().isBlank()) {
                    StringBuilder line = new StringBuilder();
                    for (String word : recipe.note().split(" ")) {
                        if (line.length() + word.length() > 40) {
                            tip.add(Component.literal(line.toString().trim()).withStyle(net.minecraft.ChatFormatting.GRAY));
                            line.setLength(0);
                        }
                        line.append(word).append(' ');
                    }
                    if (!line.isEmpty()) {
                        tip.add(Component.literal(line.toString().trim()).withStyle(net.minecraft.ChatFormatting.GRAY));
                    }
                }
                graphics.setTooltipForNextFrame(font, tip, java.util.Optional.empty(), graphics.mouseX(), graphics.mouseY());
            }
            int row = 0;
            for (Ingredient ingredient : recipe.ingredients()) {
                if (row >= 4) {
                    break;
                }
                int y = topPos + 44 + row * 17;
                graphics.item(iconOf(ingredient), ix, y);
                row++;
            }
            if (hovered >= 0) {
                RecipeSpec over = recipes.get(hovered);
                graphics.setTooltipForNextFrame(font, List.of(
                        Component.literal(over.resultCount() + " " + pretty(over.resultId())),
                        Component.literal(canCraft(over) ? "You have everything" : "Missing " + missingText(over))
                                .withStyle(canCraft(over) ? net.minecraft.ChatFormatting.GREEN : net.minecraft.ChatFormatting.RED)
                ), java.util.Optional.empty(), graphics.mouseX(), graphics.mouseY());
            }
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        graphics.text(font, title, 10, 6, 0xFFE8F7FA);
        String levelText = "Level " + menu.electricityLevel() + " / needs " + menu.tier().requiredLevel();
        boolean levelOk = menu.electricityLevel() >= menu.tier().requiredLevel();
        graphics.text(font, levelText, imageWidth - 8 - font.width(levelText), 6, levelOk ? 0xFF9AD7DE : RED);
        int pages = Math.max(1, (shown.size() + PER_PAGE - 1) / PER_PAGE);
        String pageText = (page + 1) + "/" + pages + "  " + shown.size() + " shown";
        graphics.text(font, pageText, GRID_X + (COLUMNS * CELL - font.width(pageText)) / 2, GRID_Y + ROWS * CELL + 5, 0xFFB7C7C4);
        RecipeSpec recipe = menu.selectedRecipe();
        int px = PANEL_X + 4;
        if (recipe == null) {
            graphics.text(font, "No recipes here.", px, 24, 0xFFE0E0E0);
        } else {
            int y = 20;
            for (var line : font.split(Component.literal(recipe.resultCount() + " " + pretty(recipe.resultId())), 96)) {
                graphics.text(font, line, px + 20, y, 0xFFFFFFFF);
                y += 9;
                if (y > 34) {
                    break;
                }
            }
            int row = 0;
            for (Ingredient ingredient : recipe.ingredients()) {
                if (row >= 4) {
                    graphics.text(font, "+" + (recipe.ingredients().size() - 4) + " more", px + 20, 44 + row * 17 + 4, 0xFFB7C7C4);
                    break;
                }
                int have = have(ingredient);
                int need = ingredient.count();
                int y2 = 44 + row * 17;
                String counts = Math.min(have, 999) + "/" + need;
                graphics.text(font, counts, px + 20, y2 + 4, have >= need ? GREEN : RED);
                String name = font.plainSubstrByWidth(pretty(ingredient.id()), 112 - 22 - font.width(counts) - 4);
                graphics.text(font, name, px + 22 + font.width(counts), y2 + 4, 0xFFE8E8E8);
                row++;
            }
            if (!levelOk) {
                graphics.text(font, "Locked until level " + menu.tier().requiredLevel(), px, 104, RED);
            } else if (!canCraft(recipe)) {
                String missing = "Missing " + missingText(recipe);
                int room = imageWidth - PANEL_X - 10;
                if (font.width(missing) <= room) {
                    graphics.text(font, missing, px, 104, RED);
                } else {
                    var lines = font.split(Component.literal(missing), room);
                    int ly = 98;
                    for (var line : lines) {
                        graphics.text(font, line, px, ly, RED);
                        ly += 9;
                        if (ly > 114) break;
                    }
                }
            } else {
                graphics.text(font, "Ready to craft", px, 104, GREEN);
            }
        }
        graphics.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xFFD0D7DE);
    }

    /** How many of an ingredient the player carries. */
    int have(Ingredient ingredient) {
        if (minecraft == null || minecraft.player == null) {
            return 0;
        }
        Inventory inventory = minecraft.player.getInventory();
        int total = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (StationCrafting.matches(stack, ingredient)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    boolean canCraft(RecipeSpec recipe) {
        if (menu.electricityLevel() < recipe.tier().requiredLevel()) {
            return false;
        }
        for (Ingredient ingredient : recipe.ingredients()) {
            if (have(ingredient) < ingredient.count()) {
                return false;
            }
        }
        return true;
    }

    private String missingText(RecipeSpec recipe) {
        List<String> missing = new ArrayList<>();
        if (menu.electricityLevel() < recipe.tier().requiredLevel()) {
            missing.add("level " + recipe.tier().requiredLevel());
        }
        for (Ingredient ingredient : recipe.ingredients()) {
            int short_ = ingredient.count() - have(ingredient);
            if (short_ > 0) {
                missing.add(short_ + " " + pretty(ingredient.id()));
            }
        }
        return String.join(", ", missing);
    }

    private static ItemStack iconOf(Ingredient ingredient) {
        if (!ingredient.tag()) {
            return StationCrafting.stackOf(ingredient.id(), ingredient.count());
        }
        TagKey<Item> tag = TagKey.create(Registries.ITEM, Identifier.parse(ingredient.id()));
        List<Item> items = new ArrayList<>();
        for (Holder<Item> holder : BuiltInRegistries.ITEM.getTagOrEmpty(tag)) {
            items.add(holder.value());
        }
        if (items.isEmpty()) {
            return new ItemStack(net.minecraft.world.item.Items.BARRIER);
        }
        return new ItemStack(items.get((int) ((System.currentTimeMillis() / 1000) % items.size())), ingredient.count());
    }

    static String pretty(String id) {
        String path = id.contains(":") ? id.substring(id.indexOf(':') + 1) : id;
        String[] parts = path.split("[_/]");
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
