package dev.hector.electricity.client.guide;

import com.mojang.blaze3d.platform.InputConstants;
import dev.hector.electricity.engine.Structures;
import dev.hector.electricity.registry.ModContent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * "Show me how to build": a 3D scene that builds a multiblock one layer at a time, in the spirit of Create's Ponder.
 * Everything it shows comes from {@link Structures}, the same layouts the structure checker uses.
 */
public class BuildGuideScreen extends Screen {
    private static final long STAGGER = 170L;
    private static final long DROP = 420L;
    private static final long HOLD = 1500L;
    private static final long FINISH_HOLD = 3600L;
    private static final float DEFAULT_YAW = 148f;

    private final Screen parent;
    private final Structures.Guide guide;
    private final StructureView view = new StructureView();
    private final Ui ui = new Ui();
    private String controller;
    /** 0 to steps-1 while building; steps means assembled. */
    private int step;
    private long stepStart;
    private boolean playing = true;
    private boolean labels = true;
    private boolean exploded;
    private float explode;
    private boolean userTurned;
    private float targetYaw = DEFAULT_YAW;
    private float targetZoom = 1f;
    private boolean dragging;
    private long lastFrame;
    private int vpLeft;
    private int vpTop;
    private int vpRight;
    private int vpBottom;
    private int hoveredKey = -1;
    private int forcedHover = -1;

    public BuildGuideScreen(Screen parent, Structures.Guide guide, String controller) {
        super(Component.literal("Build guide: " + guide.title()));
        this.parent = parent;
        this.guide = guide;
        this.controller = guide.controllers().contains(controller) ? controller : guide.controllers().getFirst();
        restart();
    }

    public static BuildGuideScreen forBlock(Screen parent, String blockId) {
        Structures.Guide guide = Structures.guideFor(blockId);
        return guide == null ? null : new BuildGuideScreen(parent, guide, blockId);
    }

    public Structures.Guide guide() {
        return guide;
    }

    public int step() {
        return step;
    }

    public String controller() {
        return controller;
    }

    private void restart() {
        step = 0;
        stepStart = now() + 350L;
    }

    /** Jumps to a step: 0 to steps-1, or steps for the finished machine. Used by the buttons and by the screenshot check. */
    public void showStep(int index, boolean play) {
        step = Math.max(0, Math.min(guide.steps().size(), index));
        stepStart = now();
        playing = play;
    }

    /** Puts every block of this step in place at once, as if the drop animation had finished. */
    public void settle() {
        stepStart = now() - 60_000L;
    }

    public void setCamera(float yaw, float pitch, float zoom, boolean explodeView) {
        userTurned = true;
        view.yaw = yaw;
        targetYaw = yaw;
        view.pitch = pitch;
        view.zoom = zoom;
        targetZoom = zoom;
        exploded = explodeView;
        explode = explodeView ? 1f : 0f;
    }

    /** Highlights one block as if the mouse were on it. Used by the screenshot check. */
    public void forceHover(int key) {
        forcedHover = key;
    }

    public void setLabels(boolean show) {
        labels = show;
    }

    public void setController(String id) {
        if (guide.controllers().contains(id)) {
            controller = id;
        }
    }

    private static long now() {
        return System.currentTimeMillis();
    }

    private long stepEnd() {
        if (step >= guide.steps().size()) {
            return stepStart + FINISH_HOLD;
        }
        return stepStart + (guide.steps().get(step).parts().size() - 1) * STAGGER + DROP + HOLD;
    }

    private String blockAt(Structures.Part part) {
        return part.dx() == 0 && part.dy() == 0 && part.dz() == 0 ? controller : part.blockId();
    }

    @Override
    public void tick() {
        if (playing && now() > stepEnd()) {
            if (step >= guide.steps().size()) {
                restart();
            } else {
                step++;
                stepStart = now();
            }
        }
    }

    @Override
    public void onClose() {
        Minecraft minecraft = Minecraft.getInstance();
        if (parent != null) {
            minecraft.setScreenAndShow(parent);
        } else {
            super.onClose();
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        ui.begin();
        long time = now();
        float frameSeconds = lastFrame == 0 ? 0f : Math.min(0.1f, (time - lastFrame) / 1000f);
        lastFrame = time;
        animateCamera(frameSeconds, time);

        graphics.fillGradient(0, 0, width, height, 0xE60B0F14, 0xF2080B10);
        int panelWidth = Math.max(128, Math.min(176, width * 32 / 100));
        vpLeft = 8;
        vpTop = 30;
        vpRight = width - panelWidth - 14;
        vpBottom = height - 34;
        drawHeader(graphics);
        drawViewport(graphics, time);
        drawPanel(graphics, vpRight + 6, vpTop, width - 8, vpBottom);
        drawToolbar(graphics);
        String tip = ui.tooltipAt(graphics.mouseX(), graphics.mouseY());
        if (tip != null) {
            graphics.setTooltipForNextFrame(font, Component.literal(tip), graphics.mouseX(), graphics.mouseY());
        }
    }

    private void animateCamera(float seconds, long time) {
        if (!userTurned && !dragging) {
            targetYaw = DEFAULT_YAW + (float) Math.sin(time / 2600.0) * 24f;
        }
        float k = 1f - (float) Math.exp(-seconds * 9f);
        view.yaw += (targetYaw - view.yaw) * k;
        view.zoom += (targetZoom - view.zoom) * k;
        explode += ((exploded ? 1f : 0f) - explode) * k;
    }

    private void drawHeader(GuiGraphicsExtractor graphics) {
        Item icon = ModContent.ITEMS.get(controller);
        if (icon != null) {
            graphics.item(new ItemStack(icon), 8, 7);
        }
        graphics.text(font, guide.title(), 28, 7, Ui.TEXT, true);
        String size = guide.width() + " \u00d7 " + guide.height() + " \u00d7 " + guide.depth() + "  \u00b7  " + guide.parts().size() + " blocks";
        graphics.text(font, size, 28, 17, Ui.MUTED, false);
        String heading = "BUILD GUIDE";
        graphics.text(font, heading, width / 2 - font.width(heading) / 2, 11, Ui.ACCENT, false);
        ui.button(graphics, font, "\u2715", width - 24, 6, 16, 16, false, true, this::onClose, "Close (Esc)");
        ui.button(graphics, font, "Handbook", width - 80, 6, 52, 16, false, parent != null, this::onClose, "Back to the handbook");
    }

    private List<StructureView.Block> sceneBlocks(long time) {
        List<StructureView.Block> blocks = new ArrayList<>();
        int minY = guide.parts().stream().mapToInt(Structures.Part::dy).min().orElse(0);
        boolean finished = step >= guide.steps().size();
        int key = 0;
        for (int s = 0; s < guide.steps().size(); s++) {
            List<Structures.Part> parts = guide.steps().get(s).parts();
            for (int j = 0; j < parts.size(); j++, key++) {
                Structures.Part part = parts.get(j);
                float y = part.dy() + (part.dy() - minY) * explode * 0.9f;
                String block = blockAt(part);
                if (s < step || finished) {
                    blocks.add(new StructureView.Block(block, finished, part.dx(), y, part.dz(), 0xFFFFFFFF, key));
                } else if (s == step) {
                    long start = stepStart + j * STAGGER;
                    float t = (time - start) / (float) DROP;
                    if (t <= 0) {
                        blocks.add(new StructureView.Block(block, false, part.dx(), y, part.dz(), 0x5A9CF6FF, key));
                    } else {
                        float lift = (1f - Ui.land(t)) * 1.8f;
                        blocks.add(new StructureView.Block(block, false, part.dx(), y + lift, part.dz(), 0xFFFFFFFF, key));
                    }
                }
            }
        }
        return blocks;
    }

    private void drawViewport(GuiGraphicsExtractor graphics, long time) {
        graphics.fillGradient(vpLeft, vpTop, vpRight, vpBottom, 0xFF1A2330, 0xFF0D1117);
        graphics.outline(vpLeft, vpTop, vpRight - vpLeft, vpBottom - vpTop, Ui.LINE);
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (Structures.Part part : guide.parts()) {
            minX = Math.min(minX, part.dx());
            minY = Math.min(minY, part.dy());
            minZ = Math.min(minZ, part.dz());
            maxX = Math.max(maxX, part.dx());
            maxY = Math.max(maxY, part.dy());
            maxZ = Math.max(maxZ, part.dz());
        }
        float extra = (maxY - minY) * explode * 0.9f;
        int barSpace = 12;
        view.frame(vpLeft, vpTop, vpRight - vpLeft, vpBottom - vpTop - barSpace,
                minX - 0.4f, minY, minZ - 0.4f, maxX + 1.4f, maxY + 1 + extra, maxZ + 1.4f);
        graphics.enableScissor(vpLeft + 1, vpTop + 1, vpRight - 1, vpBottom - 1);
        view.floor(graphics, minX - 1, minZ - 1, maxX + 2, maxZ + 2, minY, 0xFF243140, 0xFF1D2834);
        drawCompass(graphics, minX, minY, minZ, maxX);
        List<StructureView.Block> blocks = sceneBlocks(time);
        view.setHovered(hoveredKey);
        view.draw(graphics, blocks, time);
        graphics.disableScissor();
        graphics.nextStratum();

        hoveredKey = forcedHover >= 0 ? forcedHover
                : inViewport(graphics.mouseX(), graphics.mouseY()) && !dragging ? view.pick(graphics.mouseX(), graphics.mouseY()) : -1;
        boolean finished = step >= guide.steps().size();
        if (finished) {
            drawSparks(graphics, time);
            String done = "\u2714 Assembled";
            int w = font.width(done) + 14;
            int x = (vpLeft + vpRight) / 2 - w / 2;
            int y = vpTop + 8;
            graphics.fill(x, y, x + w, y + 14, 0xCC12351F);
            graphics.outline(x, y, w, 14, 0xFF3FAF68);
            graphics.text(font, done, x + 7, y + 3, Ui.GREEN, false);
        } else if (labels) {
            drawLabels(graphics, blocks);
        }
        drawStepBar(graphics, time);
        if (hoveredKey >= 0) {
            drawHoverTooltip(graphics, hoveredKey);
        }
        drawViewButtons(graphics);
    }

    private void drawCompass(GuiGraphicsExtractor graphics, int minX, int minY, int minZ, int maxX) {
        float cx = (minX + maxX + 1) / 2f;
        float[] tip = view.project(cx, minY, minZ - 1.6f);
        float[] base = view.project(cx, minY, minZ - 1.05f);
        StructureView.line(graphics, base[0], base[1], tip[0], tip[1], 0xFFF0B04A);
        int x = Math.round(tip[0]);
        int y = Math.round(tip[1]);
        graphics.fill(x - 5, y - 6, x + 6, y + 5, 0xE0302418);
        graphics.outline(x - 5, y - 6, 11, 11, 0xFFF0B04A);
        graphics.text(font, "N", x - 2, y - 4, Ui.AMBER, false);
    }

    private void drawLabels(GuiGraphicsExtractor graphics, List<StructureView.Block> blocks) {
        if (step >= guide.steps().size()) {
            return;
        }
        Map<String, List<StructureView.Block>> byType = new LinkedHashMap<>();
        List<Structures.Part> parts = guide.steps().get(step).parts();
        int first = 0;
        for (int s = 0; s < step; s++) {
            first += guide.steps().get(s).parts().size();
        }
        for (StructureView.Block block : blocks) {
            if (block.key() >= first && block.key() < first + parts.size()) {
                byType.computeIfAbsent(block.blockId(), id -> new ArrayList<>()).add(block);
            }
        }
        int leftY = vpTop + 8;
        int rightY = vpTop + 8;
        float mid = (vpLeft + vpRight) / 2f;
        for (var entry : byType.entrySet()) {
            StructureView.Block anchorBlock = entry.getValue().getFirst();
            float[] anchor = view.project(anchorBlock.x() + 0.5f, anchorBlock.y() + 0.5f, anchorBlock.z() + 0.5f);
            String text = ModContent.ITEMS.containsKey(entry.getKey())
                    ? new ItemStack(ModContent.ITEMS.get(entry.getKey())).getHoverName().getString()
                    : Structures.pretty(entry.getKey());
            if (entry.getValue().size() > 1) {
                text += "  \u00d7" + entry.getValue().size();
            }
            int w = font.width(text) + 10;
            boolean left = anchor[0] < mid;
            int x = left ? vpLeft + 6 : vpRight - 6 - w;
            int y = left ? leftY : rightY;
            if (left) {
                leftY += 16;
            } else {
                rightY += 16;
            }
            float lx = left ? x + w : x;
            float ly = y + 6;
            StructureView.line(graphics, lx, ly, anchor[0], anchor[1], 0xB04FD8E4);
            graphics.fill(Math.round(anchor[0]) - 1, Math.round(anchor[1]) - 1, Math.round(anchor[0]) + 2, Math.round(anchor[1]) + 2, Ui.ACCENT);
            boolean isController = entry.getKey().equals(controller);
            graphics.fill(x, y, x + w, y + 13, 0xE6101820);
            graphics.outline(x, y, w, 13, isController ? Ui.AMBER : 0xFF2E6D75);
            graphics.text(font, text, x + 5, y + 3, isController ? Ui.AMBER : Ui.TEXT, false);
        }
    }

    private void drawSparks(GuiGraphicsExtractor graphics, long time) {
        float[] center = view.project(0.5f, 1.05f, 0.5f);
        float s = view.scale();
        for (int i = 0; i < 18; i++) {
            float phase = ((time / 900f) + i * 0.137f) % 1f;
            double angle = i * 2.39996;
            float r = phase * s * 1.1f;
            int x = Math.round(center[0] + (float) Math.cos(angle) * r);
            int y = Math.round(center[1] + (float) Math.sin(angle) * r * 0.55f - phase * s * 0.5f);
            int alpha = (int) ((1f - phase) * 230);
            graphics.fill(x, y, x + 2, y + 2, (alpha << 24) | (i % 3 == 0 ? 0xFFF3B0 : 0x8FF4FF));
        }
    }

    private void drawStepBar(GuiGraphicsExtractor graphics, long time) {
        int n = guide.steps().size() + 1;
        int x0 = vpLeft + 8;
        int x1 = vpRight - 8;
        int y = vpBottom - 8;
        int gap = 3;
        int w = (x1 - x0 - gap * (n - 1)) / n;
        for (int i = 0; i < n; i++) {
            int x = x0 + i * (w + gap);
            float amount = i < step ? 1f : i > step ? 0f : Math.min(1f, (time - stepStart) / (float) Math.max(1, stepEnd() - stepStart));
            Ui.progress(graphics, x, y, w, 3, amount, i == n - 1 ? Ui.GREEN : Ui.ACCENT);
            final int target = i;
            ui.area(x, y - 3, w, 9, () -> showStep(target, false), i == n - 1 ? "Finished machine" : "Step " + (i + 1) + ": " + guide.steps().get(i).title());
        }
    }

    private void drawHoverTooltip(GuiGraphicsExtractor graphics, int key) {
        int index = 0;
        for (Structures.Step s : guide.steps()) {
            for (Structures.Part part : s.parts()) {
                if (index++ == key) {
                    String id = blockAt(part);
                    List<Component> lines = new ArrayList<>();
                    Item item = ModContent.ITEMS.get(id);
                    lines.add(item == null ? Component.literal(Structures.pretty(id)) : new ItemStack(item).getHoverName());
                    String role = Structures.role(id);
                    if (!role.isEmpty()) {
                        lines.add(Component.literal(role).withStyle(net.minecraft.ChatFormatting.GRAY));
                    }
                    lines.add(Component.literal(place(part)).withStyle(net.minecraft.ChatFormatting.DARK_AQUA));
                    graphics.setComponentTooltipForNextFrame(font, lines, graphics.mouseX(), graphics.mouseY());
                    return;
                }
            }
        }
    }

    /** Where a part sits, in words a player can follow. */
    static String place(Structures.Part part) {
        if (part.dx() == 0 && part.dy() == 0 && part.dz() == 0) {
            return "The controller. Everything is placed around it.";
        }
        List<String> bits = new ArrayList<>();
        if (part.dy() != 0) {
            bits.add(Math.abs(part.dy()) + (Math.abs(part.dy()) == 1 ? " block " : " blocks ") + (part.dy() > 0 ? "above" : "below"));
        }
        if (part.dz() != 0) {
            bits.add(Math.abs(part.dz()) + " " + (part.dz() > 0 ? "south (behind)" : "north (in front)"));
        }
        if (part.dx() != 0) {
            bits.add(Math.abs(part.dx()) + " " + (part.dx() > 0 ? "east" : "west"));
        }
        return String.join(", ", bits) + " of the controller";
    }

    private void drawViewButtons(GuiGraphicsExtractor graphics) {
        int x = vpRight - 20;
        int y = vpBottom - 98;
        ui.button(graphics, font, "+", x, y, 14, 14, false, true, () -> targetZoom = Math.min(2.4f, targetZoom * 1.2f), "Zoom in (scroll)");
        ui.button(graphics, font, "-", x, y + 16, 14, 14, false, true, () -> targetZoom = Math.max(0.5f, targetZoom / 1.2f), "Zoom out (scroll)");
        ui.button(graphics, font, "\u00ab", x, y + 34, 14, 14, false, true, () -> turn(-90), "Turn left");
        ui.button(graphics, font, "\u00bb", x, y + 50, 14, 14, false, true, () -> turn(90), "Turn right");
        ui.button(graphics, font, "\u2302", x, y + 68, 14, 14, false, true, this::resetView, "Reset the view (R)");
    }

    private void turn(float degrees) {
        userTurned = true;
        targetYaw += degrees;
    }

    private void resetView() {
        userTurned = false;
        targetYaw = DEFAULT_YAW;
        view.pitch = 28f;
        targetZoom = 1f;
    }

    private void drawPanel(GuiGraphicsExtractor graphics, int x0, int y0, int x1, int y1) {
        Ui.panel(graphics, x0, y0, x1, y1);
        int x = x0 + 7;
        int y = y0 + 7;
        int innerWidth = x1 - x0 - 14;
        if (guide.controllers().size() > 1) {
            Ui.caption(graphics, font, "Controller", x, y, Ui.MUTED);
            y += 11;
            for (int i = 0; i < guide.controllers().size(); i++) {
                String id = guide.controllers().get(i);
                int bx = x + i * 21;
                boolean active = id.equals(controller);
                graphics.fill(bx, y, bx + 19, y + 19, active ? Ui.ACCENT_DARK : Ui.PANEL_LIGHT);
                graphics.outline(bx, y, 19, 19, active ? Ui.ACCENT : Ui.LINE);
                Item item = ModContent.ITEMS.get(id);
                if (item != null) {
                    graphics.item(new ItemStack(item), bx + 2, y + 2);
                }
                ui.area(bx, y, 19, 19, () -> controller = id, item == null ? id : new ItemStack(item).getHoverName().getString());
            }
            y += 24;
        }
        boolean finished = step >= guide.steps().size();
        Ui.caption(graphics, font, finished ? "Done" : "Step " + (step + 1) + " of " + guide.steps().size(), x, y, Ui.ACCENT);
        y += 11;
        String title = finished ? "Assembled" : guide.steps().get(step).title();
        graphics.text(font, title, x, y, Ui.TEXT, false);
        y += 12;
        String body = finished
                ? "Sparks fly and the controller says it is assembled. Right-click it to check the frame."
                : guide.steps().get(step).text().replace(Structures.pretty(guide.controllers().getFirst()), Structures.pretty(controller));
        for (FormattedCharSequence line : font.split(Component.literal(body), innerWidth)) {
            graphics.text(font, line, x, y, Ui.MUTED, false);
            y += 9;
        }
        y += 6;
        graphics.fill(x, y, x1 - 7, y + 1, Ui.LINE);
        y += 5;
        Ui.caption(graphics, font, "You need", x, y, Ui.MUTED);
        y += 11;
        Map<String, Integer> placed = new LinkedHashMap<>();
        Map<String, Integer> now = new LinkedHashMap<>();
        for (int s = 0; s < guide.steps().size(); s++) {
            for (Structures.Part part : guide.steps().get(s).parts()) {
                String id = blockAt(part);
                if (s < step) {
                    placed.merge(id, 1, Integer::sum);
                } else if (s == step) {
                    now.merge(id, 1, Integer::sum);
                }
            }
        }
        Map<String, Integer> bill = new LinkedHashMap<>();
        for (var entry : guide.billOfMaterials().entrySet()) {
            String id = entry.getKey().equals(guide.controllers().getFirst()) ? controller : entry.getKey();
            bill.merge(id, entry.getValue(), Integer::sum);
        }
        boolean compact = y + bill.size() * 18 > y1 - 4 - (guide.requirement().isEmpty() ? 0 : 20);
        if (compact) {
            // Not enough room for a row per block: show a grid of icons with counts instead.
            int cell = 22;
            int perRow = Math.max(1, (innerWidth + 2) / cell);
            int i = 0;
            for (var entry : bill.entrySet()) {
                String id = entry.getKey();
                int total = entry.getValue();
                int have = finished ? total : placed.getOrDefault(id, 0);
                boolean current = now.containsKey(id) && !finished;
                int cx = x + (i % perRow) * cell;
                int cy = y + (i / perRow) * cell;
                if (cy + 20 > y1 - 2) {
                    break;
                }
                graphics.fill(cx, cy, cx + 20, cy + 20, have >= total ? 0xFF163222 : current ? 0xFF17535B : Ui.PANEL_LIGHT);
                graphics.outline(cx, cy, 20, 20, have >= total ? 0xFF3FAF68 : current ? Ui.ACCENT : Ui.LINE);
                Item item = ModContent.ITEMS.get(id);
                if (item != null) {
                    ItemStack stack = new ItemStack(item);
                    graphics.item(stack, cx + 2, cy + 2);
                    graphics.itemDecorations(font, stack, cx + 2, cy + 2, String.valueOf(total));
                    ui.area(cx, cy, 20, 20, () -> { }, stack.getHoverName().getString() + " \u00d7" + total
                            + (have > 0 && have < total ? " (" + have + " placed)" : "") + ". " + Structures.role(id));
                }
                i++;
            }
            y += ((bill.size() + perRow - 1) / perRow) * cell + 4;
        } else {
            int rowHeight = 18;
            for (var entry : bill.entrySet()) {
                String id = entry.getKey();
                int total = entry.getValue();
                int have = finished ? total : placed.getOrDefault(id, 0);
                boolean done = have >= total;
                boolean current = now.containsKey(id) && !finished;
                if (current) {
                    graphics.fill(x - 3, y - 1, x1 - 4, y + 17, 0x5517535B);
                    graphics.fill(x - 3, y - 1, x - 2, y + 17, Ui.ACCENT);
                }
                Item item = ModContent.ITEMS.get(id);
                if (item != null) {
                    graphics.item(new ItemStack(item), x, y);
                }
                String name = item == null ? Structures.pretty(id) : new ItemStack(item).getHoverName().getString();
                int nameWidth = innerWidth - 20 - 26;
                if (font.width(name) > nameWidth) {
                    name = font.plainSubstrByWidth(name, nameWidth - 6) + "\u2026";
                }
                graphics.text(font, name, x + 20, y + 4, done ? Ui.MUTED : Ui.TEXT, false);
                String count = done ? "\u2714" : have > 0 ? have + "/" + total : "\u00d7" + total;
                graphics.text(font, count, x1 - 8 - font.width(count), y + 4, done ? Ui.GREEN : current ? Ui.ACCENT : Ui.TEXT, false);
                String role = Structures.role(id);
                ui.area(x, y, innerWidth, 16, () -> { }, role.isEmpty() ? null : role);
                y += rowHeight;
            }
        }
        if (!guide.requirement().isEmpty() && y + 20 < y1) {
            y += 2;
            for (FormattedCharSequence line : font.split(Component.literal("\u26a0 " + guide.requirement()), innerWidth)) {
                graphics.text(font, line, x, y, Ui.AMBER, false);
                y += 9;
            }
        }
    }

    private void drawToolbar(GuiGraphicsExtractor graphics) {
        int y = height - 26;
        int x = vpLeft;
        int last = guide.steps().size();
        x += ui.button(graphics, font, "\u23ee", x, y, 20, 18, false, true, () -> showStep(0, true), "Start over") + 3;
        x += ui.button(graphics, font, "\u25c0", x, y, 20, 18, false, step > 0, () -> showStep(step - 1, false), "Previous step (Left arrow)") + 3;
        x += ui.button(graphics, font, playing ? "\u23f8 Pause" : "\u25b6 Play", x, y, 52, 18, playing, true, () -> {
            playing = !playing;
            if (playing && now() > stepEnd()) {
                stepStart = now();
            }
        }, "Play or pause (Space)") + 3;
        x += ui.button(graphics, font, "\u25b6", x, y, 20, 18, false, step < last, () -> showStep(step + 1, false), "Next step (Right arrow)") + 3;
        x += ui.button(graphics, font, "\u23ed", x, y, 20, 18, false, step < last, () -> showStep(last, false), "Show the finished machine") + 3;
        int right = width - 8;
        right -= ui.button(graphics, font, "Explode", right - 50, y, 50, 18, exploded, true, () -> exploded = !exploded, "Pull the layers apart") + 3;
        ui.button(graphics, font, "Labels", right - 44, y, 44, 18, labels, true, () -> labels = !labels, "Show block names");
        String hint = "Drag to turn \u00b7 Scroll to zoom \u00b7 Hover a block";
        int hintX = x + 6;
        if (hintX + font.width(hint) < right - 50) {
            graphics.text(font, hint, hintX, y + 5, Ui.FAINT, false);
        }
    }

    private boolean inViewport(double x, double y) {
        return x >= vpLeft && x < vpRight && y >= vpTop && y < vpBottom;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (event.isLeftMouse()) {
            if (ui.click(event.x(), event.y())) {
                return true;
            }
            if (inViewport(event.x(), event.y())) {
                dragging = true;
                return true;
            }
        }
        return super.mouseClicked(event, doubled);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragging) {
            userTurned = true;
            targetYaw -= (float) dx * 1.1f;
            view.yaw = targetYaw;
            view.pitch = Math.max(5f, Math.min(85f, view.pitch + (float) dy * 0.8f));
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragging = false;
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        if (scrollY != 0) {
            targetZoom = Math.max(0.5f, Math.min(2.4f, targetZoom * (scrollY > 0 ? 1.12f : 1f / 1.12f)));
            return true;
        }
        return super.mouseScrolled(x, y, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.isLeft()) {
            showStep(step - 1, false);
            return true;
        }
        if (event.isRight()) {
            showStep(step + 1, false);
            return true;
        }
        if (event.key() == InputConstants.KEY_SPACE) {
            playing = !playing;
            return true;
        }
        if (event.key() == InputConstants.KEY_R) {
            resetView();
            return true;
        }
        return super.keyPressed(event);
    }
}
