package net.vynt;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

public class VyntScreen extends Screen {
    private static final int W = 390, H = 224, SIDE = 92;
    private static final String[] TABS = {"Интерфейс", "Игрок", "Прицел", "Темы"};
    private static final int[][] MODULES = {{0, 1, 2, 3}, {4, 5}, {6}, {}};
    private static final String[] HINTS = {"Логотип сверху", "Счётчик кадров", "Позиция и скорость", "Часы в капсуле",
            "WASD и пробел", "Надетые вещи", "Свой крестик"};
    private static final String[] COLOR_NAMES = {"Фиолетовый", "Голубой", "Зелёный", "Розовый"};
    private static int tab;
    private final float[] knob = new float[HINTS.length];
    private final long opened = System.currentTimeMillis();
    private long last = opened;

    VyntScreen() {
        super(Component.literal("VYNT VISUALS"));
        for (int i = 0; i < knob.length; i++) knob[i] = VyntVisuals.on(i) ? 1 : 0;
    }

    static void round(GuiGraphics g, int x, int y, int w, int h, int r, int color) {
        for (int i = 0; i < r; i++) {
            double d = r - i - 0.5;
            int in = r - (int) Math.round(Math.sqrt(r * r - d * d));
            g.fill(x + in, y + i, x + w - in, y + i + 1, color);
            g.fill(x + in, y + h - i - 1, x + w - in, y + h - i, color);
        }
        g.fill(x, y + r, x + w, y + h - r, color);
    }

    private int left() { return (width - W) / 2; }
    private int top() { return (height - H) / 2; }
    private int cardX(int n) { return left() + SIDE + 8 + (n % 2) * 146; }
    private int cardY(int n) { return top() + 38 + (n / 2) * 46; }
    private int tabY(int i) { return top() + 52 + i * 22; }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private void text(GuiGraphics g, String s, int x, int y, float scale, int color) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, s, 0, 0, color, false);
        g.pose().popPose();
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        long now = System.currentTimeMillis();
        float step = Math.min(1f, (now - last) / 70f);
        last = now;
        float open = Math.min(1f, (now - opened) / 160f);
        int accent = VyntVisuals.color(), x = left(), y = top();

        g.fill(0, 0, width, height, 0x50000000);
        g.pose().pushPose();
        g.pose().translate(0, (1 - open) * (1 - open) * 14, 0);
        round(g, x - 1, y - 1, W + 2, H + 2, 11, 0x30FFFFFF);
        round(g, x, y, W, H, 10, 0xF60B0A10);
        g.fill(x + SIDE, y + 1, x + SIDE + 1, y + H - 1, 0x18FFFFFF);
        g.fill(x + SIDE, y + 30, x + W - 1, y + 31, 0x18FFFFFF);

        text(g, "VYNT", x + 22, y + 12, 2f, accent);
        text(g, "Разделы", x + 10, y + 40, 0.75f, 0xFF6E6885);
        for (int i = 0; i < TABS.length; i++) {
            boolean active = tab == i;
            if (active || inside(mx, my, x + 6, tabY(i), SIDE - 12, 19))
                round(g, x + 6, tabY(i), SIDE - 12, 19, 5, active ? 0xFF1D1A28 : 0xFF15131D);
            if (active) round(g, x + 10, tabY(i) + 6, 3, 7, 1, accent);
            g.drawString(font, TABS[i], x + 18, tabY(i) + 6, active ? 0xFFFFFFFF : 0xFF8A849E, false);
        }
        g.drawString(font, TABS[tab], x + SIDE + 10, y + 12, 0xFFEEEBF8, false);
        String name = minecraft.getUser().getName();
        g.drawString(font, name, x + W - 10 - font.width(name), y + 12, 0xFFA49DBD, false);
        text(g, "RShift — закрыть", x + 10, y + H - 14, 0.75f, 0xFF55506A);

        for (int n = 0; n < MODULES[tab].length; n++) {
            int i = MODULES[tab][n], cx = cardX(n), cy = cardY(n);
            boolean on = VyntVisuals.on(i);
            knob[i] += ((on ? 1 : 0) - knob[i]) * step;
            round(g, cx, cy, 140, 40, 7, inside(mx, my, cx, cy, 140, 40) ? 0xFF1E1B29 : 0xFF15131D);
            g.drawString(font, VyntVisuals.NAMES[i], cx + 8, cy + 9, on ? 0xFFFFFFFF : 0xFF9A94AE, false);
            text(g, HINTS[i], cx + 8, cy + 25, 0.75f, 0xFF6E6885);
            round(g, cx + 114, cy + 8, 19, 10, 5, on ? accent : 0xFF3A3648);
            round(g, cx + 115 + Math.round(knob[i] * 9), cy + 9, 8, 8, 4, 0xFFFFFFFF);
        }
        if (tab == 3) {
            for (int n = 0; n < COLOR_NAMES.length; n++) {
                int cx = cardX(n), cy = cardY(n);
                if (VyntVisuals.COLORS[n] == accent) round(g, cx - 1, cy - 1, 142, 42, 8, accent);
                round(g, cx, cy, 140, 40, 7, 0xFF15131D);
                round(g, cx + 9, cy + 12, 16, 16, 8, VyntVisuals.COLORS[n]);
                g.drawString(font, COLOR_NAMES[n], cx + 33, cy + 16, 0xFFEEEBF8, false);
            }
        }
        g.pose().popPose();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return false;
        for (int i = 0; i < TABS.length; i++) {
            if (inside(mx, my, left() + 6, tabY(i), SIDE - 12, 19)) {
                tab = i;
                return true;
            }
        }
        int count = tab == 3 ? COLOR_NAMES.length : MODULES[tab].length;
        for (int n = 0; n < count; n++) {
            if (inside(mx, my, cardX(n), cardY(n), 140, 40)) {
                if (tab == 3) VyntVisuals.set("color", String.valueOf(n));
                else VyntVisuals.set("m" + MODULES[tab][n], String.valueOf(!VyntVisuals.on(MODULES[tab][n])));
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
