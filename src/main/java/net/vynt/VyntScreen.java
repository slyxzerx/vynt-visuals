package net.vynt;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

public class VyntScreen extends Screen {
    private static final int W = 390, H = 248, SIDE = 92;
    private static final String[] TABS = {"Интерфейс", "Игрок", "Бой", "Темы", "Профили", "Мир", "Небо", "Pulse FX"};
    private static final int[][] MODULES = {{0, 1, 2, 3, 11}, {4, 5, 8, 9, 12, 22, 23, 24}, {6, 7, 10, 13, 14, 15, 16}, {}, {}, {}, {}, {17, 18, 19, 20, 21}};
    private static final String[] HINTS = {"Капсула HIKARY", "Аватар, FPS, пинг", "Позиция и скорость", "Часы в капсуле",
            "WASD и пробел", "Надетые вещи", "Свой крестик",
            "Здоровье врага", "Эффекты и время", "Клики в секунду", "Частицы удара", "Скрыть ник и XYZ", "27 слотов", "ПКМ: сменить вид", "Круг от прыжка", "След за вами", "Цифры урона",
            "Метка подтверждения попадания", "Пульс при низком HP", "Эффект устранения цели", "Броня и дистанция цели", "Раздвижной прицел", "Сытость и насыщение", "Перезарядка предметов", "Износ брони"};
    private static final String[] SLOTS = {"Профиль 1", "Профиль 2", "Профиль 3"};
    private static final String[] WORLD = {"Выключено", "Кубики", "Сердечки", "Звёзды", "Точки", "Кометы", "Метеориты", "Космос"};
    private static final String[] COLOR_NAMES = {"Фиолетовый", "Голубой", "Зелёный", "Розовый", "Красный", "Оранжевый"};
    private static int tab;
    private final float[] knob = new float[HINTS.length];
    private final long opened = System.currentTimeMillis();
    private long last = opened;

    VyntScreen() {
        super(Component.literal("HIKARY"));
        for (int i = 0; i < knob.length; i++) knob[i] = VyntVisuals.on(i) ? 1 : 0;
    }

    static void round(GuiGraphics g, int x, int y, int w, int h, int r, int color) {
        Ui.box(g, x, y, w, h, r, color);
    }

    boolean covers(double mx, double my) { return inside(mx, my, left(), top(), W, H) || inside(mx, my, left(), barY(), 395, 18); }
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
        Ui.text(g, s, 0, 0, color);
        g.pose().popPose();
    }

    private String[] bar() {
        return new String[]{Sky.index("visuals", 1) == 1 ? "Визуалы: вкл" : "Визуалы: выкл",
                World.THEMES[Math.floorMod(Sky.index("theme", 0), World.THEMES.length)],
                "Кол-во " + Sky.index("count", 40), "Скорость " + Sky.index("speed", 100) + "%", "Случайно"};
    }

    private int barY() { return Math.max(2, top() - 23); }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        long now = System.currentTimeMillis();
        float step = Math.min(1f, (now - last) / 70f);
        last = now;
        float open = Math.min(1f, (now - opened) / 160f);
        int accent = VyntVisuals.color(), x = left(), y = top();

        renderBlurredBackground();
        g.fill(0, 0, width, height, 0x40000000);
        g.pose().pushPose();
        g.pose().translate(0, (1 - open) * (1 - open) * 14, 300);
        for (int glow = 6; glow > 0; glow -= 2) round(g, x - glow, y - glow, W + glow * 2, H + glow * 2, 10 + glow, 0x14000000 | (accent & 0xFFFFFF));
        round(g, x - 1, y - 1, W + 2, H + 2, 11, 0x30FFFFFF);
        round(g, x, y, W, H, 10, 0xF60B0A10);
        g.fill(x + SIDE, y + 1, x + SIDE + 1, y + H - 1, 0x18FFFFFF);
        g.fill(x + SIDE, y + 30, x + W - 1, y + 31, 0x18FFFFFF);

        String[] chips = bar();
        for (int n = 0; n < chips.length; n++) {
            int bx = x + n * 79;
            boolean hover = inside(mx, my, bx, barY(), 74, 18);
            round(g, bx, barY(), 74, 18, 7, hover ? 0xE62A2440 : 0xD012101C);
            if (hover) round(g, bx + 18, barY() + 16, 38, 2, 1, accent);
            text(g, chips[n], bx + 6, barY() + 6, 0.8f, 0xFFEEEBF8);
        }
        text(g, "Частиц: " + World.active(), x + SIDE + 100, y + 13, 0.75f, 0xFF8A849E);
        text(g, "HIKARY", x + 16, y + 12, 1.6f, accent);
        text(g, "Разделы", x + 10, y + 40, 0.75f, 0xFF6E6885);
        for (int i = 0; i < TABS.length; i++) {
            boolean active = tab == i;
            if (active || inside(mx, my, x + 6, tabY(i), SIDE - 12, 19))
                round(g, x + 6, tabY(i), SIDE - 12, 19, 5, active ? 0xFF1D1A28 : 0xFF15131D);
            if (active) round(g, x + 10, tabY(i) + 6, 3, 7, 1, accent);
            Ui.text(g, TABS[i], x + 18, tabY(i) + 6, active ? 0xFFFFFFFF : 0xFF8A849E);
        }
        Ui.text(g, TABS[tab], x + SIDE + 10, y + 12, 0xFFEEEBF8);
        String name = VyntVisuals.on(11) ? "Скрыт" : minecraft.getUser().getName();
        Ui.text(g, name, x + W - 10 - Ui.width(name), y + 12, 0xFFA49DBD);
        text(g, "ПКМ по HUD", x + 8, y + H - 14, 0.75f, 0xFF55506A);

        for (int n = 0; n < MODULES[tab].length; n++) {
            int i = MODULES[tab][n], cx = cardX(n), cy = cardY(n);
            boolean on = VyntVisuals.on(i);
            knob[i] += ((on ? 1 : 0) - knob[i]) * step;
            round(g, cx, cy, 140, 40, 7, inside(mx, my, cx, cy, 140, 40) ? 0xFF1E1B29 : 0xFF15131D);
            Ui.text(g, i == 13 ? "ESP: " + World.STYLES[Math.floorMod(Sky.index("esp", 0), World.STYLES.length)] : VyntVisuals.NAMES[i], cx + 8, cy + 9, on ? 0xFFFFFFFF : 0xFF9A94AE);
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
                Ui.text(g, COLOR_NAMES[n], cx + 33, cy + 16, 0xFFEEEBF8);
            }
        }
        if (tab >= 4 && tab <= 6) {
            String[] labels = tab == 4 ? SLOTS : tab == 5 ? WORLD : new String[]{
                    "Небо: " + Sky.NAMES[Math.floorMod(Sky.index("sky", 0), Sky.NAMES.length)],
                    "Туман: " + Sky.NAMES[Math.floorMod(Sky.index("fog", 0), Sky.NAMES.length)],
                    "Дальность: " + Math.round(Sky.distance() * 100) + "%"};
            for (int n = 0; n < labels.length; n++) {
                int cx = cardX(n), cy = cardY(n);
                boolean active = tab == 5 && VyntVisuals.config.getProperty("world", "0").equals(String.valueOf(n));
                round(g, cx, cy, 140, 40, 7, inside(mx, my, cx, cy, 140, 40) ? 0xFF1E1B29 : 0xFF15131D);
                Ui.text(g, labels[n], cx + 10, cy + 9, active ? accent : 0xFFEEEBF8);
                if (tab == 4) text(g, "ЛКМ загрузить, ПКМ сохранить", cx + 10, cy + 25, 0.7f, 0xFF6E6885);
            }
        }
        g.pose().popPose();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (tab == 4) {
            for (int n = 0; n < SLOTS.length; n++) {
                if (inside(mx, my, cardX(n), cardY(n), 140, 40)) {
                    VyntVisuals.profile(n, button == 1);
                    return true;
                }
            }
        }
        if (button == 1 && tab == 2) {
            for (int n = 0; n < MODULES[tab].length; n++) {
                if (MODULES[tab][n] == 13 && inside(mx, my, cardX(n), cardY(n), 140, 40)) {
                    VyntVisuals.set("esp", String.valueOf((Sky.index("esp", 0) + 1) % World.STYLES.length));
                    return true;
                }
            }
        }
        if (button != 0) return false;
        for (int n = 0; n < 5; n++) {
            if (!inside(mx, my, left() + n * 79, barY(), 74, 18)) continue;
            var random = new java.util.Random();
            if (n == 0) VyntVisuals.set("visuals", String.valueOf(1 - Sky.index("visuals", 1)));
            if (n == 1) VyntVisuals.set("theme", String.valueOf((Sky.index("theme", 0) + 1) % World.THEMES.length));
            if (n == 2) VyntVisuals.set("count", String.valueOf(Sky.index("count", 40) >= 80 ? 20 : Sky.index("count", 40) + 20));
            if (n == 3) VyntVisuals.set("speed", String.valueOf(Sky.index("speed", 100) >= 200 ? 50 : Sky.index("speed", 100) + 50));
            if (n == 4) {
                VyntVisuals.set("theme", String.valueOf(random.nextInt(World.THEMES.length)));
                VyntVisuals.set("world", String.valueOf(1 + random.nextInt(7)));
                VyntVisuals.set("esp", String.valueOf(random.nextInt(World.STYLES.length)));
            }
            return true;
        }
        if (tab == 6) {
            for (int n = 0; n < 3; n++) {
                if (!inside(mx, my, cardX(n), cardY(n), 140, 40)) continue;
                if (n == 2) {
                    int next = Math.round(Sky.distance() * 100) - 20;
                    VyntVisuals.set("dist", String.valueOf(next < 20 ? 100 : next));
                } else {
                    String key = n == 0 ? "sky" : "fog";
                    VyntVisuals.set(key, String.valueOf((Sky.index(key, 0) + 1) % Sky.NAMES.length));
                }
                return true;
            }
        }
        if (tab == 5) {
            for (int n = 0; n < WORLD.length; n++) {
                if (inside(mx, my, cardX(n), cardY(n), 140, 40)) {
                    VyntVisuals.set("world", String.valueOf(n));
                    return true;
                }
            }
        }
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
