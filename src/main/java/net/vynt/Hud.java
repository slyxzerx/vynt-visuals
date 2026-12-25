package net.vynt;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/** Элементы HUD. Позиция хранится долей экрана, поэтому переживает смену разрешения. */
final class Hud {
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");
    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final int[][] BOUNDS = new int[6][4];
    private static int dragging = -1, grabX, grabY;

    private static float number(String key, float fallback) {
        try {
            return Float.parseFloat(VyntVisuals.config.getProperty(key, ""));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static int[] place(GuiGraphics g, int i, int w, int h, float fx, float fy) {
        int x = Math.round(number("x" + i, fx) * (g.guiWidth() - w));
        int y = Math.round(number("y" + i, fy) * (g.guiHeight() - h));
        BOUNDS[i] = new int[]{x, y, w, h};
        if (Minecraft.getInstance().screen instanceof VyntScreen) {
            Ui.box(g, x - 2, y - 2, w + 4, h + 4, 8, 0x60000000 | (VyntVisuals.color() & 0xFFFFFF));
        }
        return BOUNDS[i];
    }

    private static void pill(GuiGraphics g, int i, String icon, String value, float fx, float fy) {
        int gap = Ui.width(icon + " ");
        int[] b = place(g, i, gap + Ui.width(value) + 18, 18, fx, fy);
        Ui.box(g, b[0], b[1], b[2], b[3], 7, 0xE00C0B11);
        Ui.text(g, icon, b[0] + 8, b[1] + 5, VyntVisuals.color());
        Ui.text(g, value, b[0] + 9 + gap, b[1] + 5, 0xFFEEEBF8);
    }

    private static void key(GuiGraphics g, String label, KeyMapping k, int x, int y, int w) {
        Ui.box(g, x, y, w, 20, 6, k.isDown() ? VyntVisuals.color() : 0xD00C0B11);
        Ui.text(g, label, x + (w - Ui.width(label)) / 2, y + 6, 0xFFFFFFFF);
    }

    static void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        var p = mc.player;
        for (int[] b : BOUNDS) b[2] = 0;
        if (p == null || mc.options.hideGui) return;
        boolean editing = mc.screen instanceof VyntScreen;

        if (VyntVisuals.on(0)) pill(g, 0, "HIKARY", p.getName().getString(), 0.34f, 0.02f);
        if (VyntVisuals.on(1)) pill(g, 1, "FPS", String.valueOf(mc.getFps()), 0.57f, 0.02f);
        if (VyntVisuals.on(2)) pill(g, 2, "XYZ", p.getBlockX() + "  " + p.getBlockY() + "  " + p.getBlockZ(), 0.5f, 0.1f);
        if (VyntVisuals.on(3)) pill(g, 3, "TIME", LocalTime.now().format(CLOCK), 0.68f, 0.02f);
        if (VyntVisuals.on(4)) {
            int[] b = place(g, 4, 70, 64, 0.02f, 0.97f);
            key(g, "W", mc.options.keyUp, b[0] + 24, b[1], 22);
            key(g, "A", mc.options.keyLeft, b[0], b[1] + 22, 22);
            key(g, "S", mc.options.keyDown, b[0] + 24, b[1] + 22, 22);
            key(g, "D", mc.options.keyRight, b[0] + 48, b[1] + 22, 22);
            key(g, "SPACE", mc.options.keyJump, b[0], b[1] + 44, 70);
        }
        if (VyntVisuals.on(5)) {
            boolean any = false;
            for (EquipmentSlot slot : ARMOR) any |= !p.getItemBySlot(slot).isEmpty();
            if (any || editing) {
                int[] b = place(g, 5, 26, 84, 0.99f, 0.5f);
                Ui.box(g, b[0], b[1], b[2], b[3], 8, 0xD00C0B11);
                for (int n = 0; n < ARMOR.length; n++) {
                    ItemStack item = p.getItemBySlot(ARMOR[n]);
                    g.renderItem(item, b[0] + 5, b[1] + 4 + n * 20);
                    g.renderItemDecorations(mc.font, item, b[0] + 5, b[1] + 4 + n * 20);
                }
            }
        }
        if (VyntVisuals.on(6) && mc.options.getCameraType().isFirstPerson() && !editing) {
            int cx = g.guiWidth() / 2, cy = g.guiHeight() / 2, c = VyntVisuals.color();
            g.fill(cx - 7, cy - 1, cx - 3, cy, c);
            g.fill(cx + 3, cy - 1, cx + 7, cy, c);
            g.fill(cx - 1, cy - 7, cx, cy - 3, c);
            g.fill(cx - 1, cy + 3, cx, cy + 7, c);
        }
    }

    static boolean press(double mx, double my) {
        for (int i = 0; i < BOUNDS.length; i++) {
            int[] b = BOUNDS[i];
            if (b[2] > 0 && mx >= b[0] && mx < b[0] + b[2] && my >= b[1] && my < b[1] + b[3]) {
                dragging = i;
                grabX = (int) mx - b[0];
                grabY = (int) my - b[1];
                return true;
            }
        }
        return false;
    }

    static void drag(double mx, double my, int width, int height) {
        if (dragging < 0) return;
        int[] b = BOUNDS[dragging];
        float fx = (float) ((mx - grabX) / Math.max(1, width - b[2]));
        float fy = (float) ((my - grabY) / Math.max(1, height - b[3]));
        VyntVisuals.config.setProperty("x" + dragging, String.valueOf(Math.max(0, Math.min(1, fx))));
        VyntVisuals.config.setProperty("y" + dragging, String.valueOf(Math.max(0, Math.min(1, fy))));
    }

    static void release() {
        if (dragging >= 0) VyntVisuals.set("x" + dragging, VyntVisuals.config.getProperty("x" + dragging, "0.5"));
        dragging = -1;
    }
}
