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

    private static final int BG = 0xF00C0B11;

    private static void icon(GuiGraphics g, String type, int x, int y) {
        int c = VyntVisuals.color();
        switch (type) {
            case "logo" -> {
                Ui.box(g, x, y, 3, 10, 1.5f, c);
                Ui.box(g, x + 7, y, 3, 10, 1.5f, c);
                Ui.box(g, x + 1, y + 3.5f, 8, 3, 1.5f, c);
            }
            case "fps" -> {
                Ui.box(g, x, y + 1, 10, 6.5f, 1.5f, c);
                Ui.box(g, x + 4, y + 7, 2, 2, 0, c);
                Ui.box(g, x + 2.5f, y + 8.5f, 5, 1.5f, 0.5f, c);
            }
            case "ping" -> {
                Ui.box(g, x, y + 4, 11, 5, 2.5f, c);
                Ui.box(g, x + 2.5f, y + 1, 6, 6, 3, c);
            }
            case "xyz" -> {
                Ui.box(g, x + 1, y, 8, 8, 4, c);
                Ui.box(g, x + 3.5f, y + 6, 3, 4, 1.5f, c);
                Ui.box(g, x + 3.5f, y + 2.5f, 3, 3, 1.5f, BG);
            }
            default -> {
                Ui.box(g, x, y, 10, 10, 5, c);
                Ui.box(g, x + 4.5f, y + 2, 1, 3.5f, 0, BG);
                Ui.box(g, x + 4.5f, y + 4.5f, 3, 1, 0, BG);
            }
        }
    }

    private static void pill(GuiGraphics g, int i, String type, String value, float fx, float fy) {
        int[] b = place(g, i, Ui.width(value) + 32, 20, fx, fy);
        Ui.box(g, b[0], b[1], b[2], b[3], 8, BG);
        icon(g, type, b[0] + 8, b[1] + 5);
        Ui.text(g, value, b[0] + 23, b[1] + 6, 0xFFEEEBF8);
    }

    private static void profile(GuiGraphics g, net.minecraft.client.player.LocalPlayer p) {
        Minecraft mc = Minecraft.getInstance();
        var entry = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(p.getUUID());
        String name = p.getName().getString(), tag = "Player";
        String fps = mc.getFps() + "fps", ping = (entry == null ? 0 : entry.getLatency()) + "ms";
        int w = 30 + Ui.width(name) + 6 + Ui.width(tag) + 8 + 22 + Ui.width(fps) + 22 + Ui.width(ping) + 8;
        int[] b = place(g, 1, w, 20, 0.62f, 0.02f);
        Ui.box(g, b[0], b[1], w, 20, 8, BG);
        int x = b[0] + 6, y = b[1] + 6;
        net.minecraft.client.gui.components.PlayerFaceRenderer.draw(g, p.getSkin(), x, b[1] + 3, 14);
        Ui.circleMask(g, x, b[1] + 3, 14, BG);
        x += 20;
        Ui.text(g, name, x, y, 0xFFEEEBF8);
        x += Ui.width(name) + 6;
        Ui.box(g, x, b[1] + 4, Ui.width(tag) + 8, 12, 4, 0x40000000 | (VyntVisuals.color() & 0xFFFFFF));
        Ui.text(g, tag, x + 4, y, VyntVisuals.color());
        x += Ui.width(tag) + 16;
        icon(g, "fps", x, b[1] + 5);
        Ui.text(g, fps, x + 14, y, 0xFFEEEBF8);
        x += Ui.width(fps) + 22;
        icon(g, "ping", x, b[1] + 5);
        Ui.text(g, ping, x + 14, y, 0xFFEEEBF8);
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

        if (VyntVisuals.on(0)) pill(g, 0, "logo", "HIKARY", 0.28f, 0.02f);
        if (VyntVisuals.on(1)) profile(g, p);
        if (VyntVisuals.on(2)) pill(g, 2, "xyz", p.getBlockX() + "  " + p.getBlockY() + "  " + p.getBlockZ(), 0.5f, 0.11f);
        if (VyntVisuals.on(3)) pill(g, 3, "time", LocalTime.now().format(CLOCK), 0.8f, 0.02f);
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
