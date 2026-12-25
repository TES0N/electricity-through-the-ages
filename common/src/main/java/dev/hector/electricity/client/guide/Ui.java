package dev.hector.electricity.client.guide;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;

/** Flat, modern controls drawn by hand, shared by the handbook and the build guide. */
public final class Ui {
    public static final int TEXT = 0xFFE8F1F5;
    public static final int MUTED = 0xFF93A1AE;
    public static final int FAINT = 0xFF5F6C79;
    public static final int ACCENT = 0xFF4FD8E4;
    public static final int ACCENT_DARK = 0xFF17535B;
    public static final int AMBER = 0xFFF0B04A;
    public static final int GREEN = 0xFF6FDB8F;
    public static final int PANEL = 0xF2141A22;
    public static final int PANEL_LIGHT = 0xFF1C242F;
    public static final int LINE = 0xFF2B3744;

    /** A clickable area registered while drawing, checked on the next click. */
    public record Hot(int x, int y, int w, int h, Runnable action, String tooltip) {
        public boolean contains(double px, double py) {
            return px >= x && px < x + w && py >= y && py < y + h;
        }
    }

    private final List<Hot> hots = new ArrayList<>();

    public void begin() {
        hots.clear();
    }

    public List<Hot> hots() {
        return hots;
    }

    public boolean click(double x, double y) {
        for (int i = hots.size() - 1; i >= 0; i--) {
            Hot hot = hots.get(i);
            if (hot.contains(x, y)) {
                hot.action().run();
                return true;
            }
        }
        return false;
    }

    public String tooltipAt(double x, double y) {
        for (int i = hots.size() - 1; i >= 0; i--) {
            Hot hot = hots.get(i);
            if (hot.contains(x, y) && hot.tooltip() != null && !hot.tooltip().isEmpty()) {
                return hot.tooltip();
            }
        }
        return null;
    }

    public void area(int x, int y, int w, int h, Runnable action, String tooltip) {
        hots.add(new Hot(x, y, w, h, action, tooltip));
    }

    /** A flat button. Returns its width. */
    public int button(GuiGraphicsExtractor graphics, Font font, String label, int x, int y, int w, int h,
                      boolean active, boolean enabled, Runnable action, String tooltip) {
        boolean hover = enabled && graphics.mouseX() >= x && graphics.mouseX() < x + w && graphics.mouseY() >= y && graphics.mouseY() < y + h;
        int background = !enabled ? 0xFF161C24 : active ? ACCENT_DARK : hover ? 0xFF2A3644 : PANEL_LIGHT;
        graphics.fill(x, y, x + w, y + h, background);
        graphics.fill(x, y + h - 1, x + w, y + h, active ? ACCENT : hover ? 0xFF3F5060 : LINE);
        int color = !enabled ? FAINT : active ? 0xFFE9FDFF : hover ? 0xFFFFFFFF : 0xFFC9D4DD;
        graphics.text(font, label, x + (w - font.width(label)) / 2, y + (h - 8) / 2, color, false);
        if (enabled) {
            area(x, y, w, h, action, tooltip);
        }
        return w;
    }

    public static void panel(GuiGraphicsExtractor graphics, int x0, int y0, int x1, int y1) {
        graphics.fill(x0, y0, x1, y1, PANEL);
        graphics.outline(x0, y0, x1 - x0, y1 - y0, LINE);
    }

    /** Small spaced capitals, used for section labels. */
    public static void caption(GuiGraphicsExtractor graphics, Font font, String text, int x, int y, int color) {
        graphics.text(font, text.toUpperCase(java.util.Locale.ROOT), x, y, color, false);
    }

    public static void progress(GuiGraphicsExtractor graphics, int x, int y, int w, int h, float amount, int color) {
        graphics.fill(x, y, x + w, y + h, 0xFF222C37);
        int filled = Math.round(w * Math.max(0, Math.min(1, amount)));
        if (filled > 0) {
            graphics.fill(x, y, x + filled, y + h, color);
        }
    }

    public static float ease(float t) {
        t = Math.max(0, Math.min(1, t));
        return 1 - (1 - t) * (1 - t) * (1 - t);
    }

    /** Ease out with a small overshoot, for blocks landing. */
    public static float land(float t) {
        t = Math.max(0, Math.min(1, t));
        float c1 = 1.4f;
        float c3 = c1 + 1;
        float s = t - 1;
        return 1 + c3 * s * s * s + c1 * s * s;
    }
}
