package net.vynt;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/** Элементы HUD. Позиция хранится долей экрана, поэтому переживает смену разрешения. */
final class Hud {
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");
    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final int[][] BOUNDS = new int[16][4];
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
        float k = number("s" + i, 100) / 100;
        x = Math.round(number("x" + i, fx) * (g.guiWidth() - w * k));
        y = Math.round(number("y" + i, fy) * (g.guiHeight() - h * k));
        BOUNDS[i] = new int[]{x, y, Math.round(w * k), Math.round(h * k)};
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(k, k, 1);
        g.pose().translate(-x, -y, 0);
        Ui.zoom = k;
        if (Minecraft.getInstance().screen instanceof VyntScreen || Minecraft.getInstance().screen instanceof ChatScreen) {
            Ui.box(g, x - 2, y - 2, w + 4, h + 4, 8, 0x60000000 | (VyntVisuals.color() & 0xFFFFFF));
        }
        return new int[]{x, y, w, h};
    }

    private static final int BG = 0xF00C0B11;
    private static final int[] BACKS = {0x0C0B11, 0x1B1430, 0x0B1B2B, 0x102318, 0x2A0F18, 0xF2F0F8};
    private static int popup = -1, popupX, popupY;

    private static int pick(String key, int fallback, int size) {
        return Math.floorMod((int) number(key, fallback), size);
    }

    private static int bg(int i) {
        int alpha = Math.round((100 - number("t" + i, 5)) * 2.55f);
        return alpha << 24 | BACKS[pick("c" + i, 0, BACKS.length)];
    }

    private static int sliding = -1;

    private static void slider(GuiGraphics g, String label, float value, float min, float max, int y) {
        Ui.text(g, label + ": " + Math.round(value) + "%", popupX + 8, popupY + y, 0xFFA49DBD);
        float part = Math.max(0, Math.min(1, (value - min) / (max - min)));
        Ui.box(g, popupX + 8, popupY + y + 15, 124, 4, 2, 0xFF2A2638);
        Ui.box(g, popupX + 8, popupY + y + 15, 4 + 120 * part, 4, 2, VyntVisuals.color());
        Ui.box(g, popupX + 8 + 116 * part, popupY + y + 13, 8, 8, 4, 0xFFFFFFFF);
    }

    private static void slide(double mx) {
        float part = (float) Math.max(0, Math.min(1, (mx - popupX - 8) / 124));
        if (sliding == 0) VyntVisuals.config.setProperty("t" + popup, String.valueOf(Math.round(part * 100)));
        else VyntVisuals.config.setProperty("s" + popup, String.valueOf(Math.round(50 + part * 150)));
    }

    private static int ink(int i) {
        return pick("c" + i, 0, BACKS.length) == 5 ? 0xFF15131D : 0xFFEEEBF8;
    }

    private static void done(GuiGraphics g) {
        g.pose().popPose();
        Ui.zoom = 1;
    }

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
        Ui.box(g, b[0], b[1], b[2], b[3], 8, bg(i));
        icon(g, type, b[0] + 8, b[1] + 5);
        Ui.text(g, value, b[0] + 23, b[1] + 6, ink(i));
        done(g);
    }

    private static void profile(GuiGraphics g, net.minecraft.client.player.LocalPlayer p) {
        Minecraft mc = Minecraft.getInstance();
        var entry = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(p.getUUID());
        String name = VyntVisuals.on(11) ? "Скрыт" : p.getName().getString(), tag = !VyntVisuals.on(11) && "slyxzerx".equalsIgnoreCase(p.getName().getString()) ? "Admin" : "Player";
        String fps = mc.getFps() + "fps", ping = (entry == null ? 0 : entry.getLatency()) + "ms";
        int w = 30 + Ui.width(name) + 6 + Ui.width(tag) + 8 + 22 + Ui.width(fps) + 22 + Ui.width(ping) + 8;
        int[] b = place(g, 1, w, 20, 0.62f, 0.02f);
        Ui.box(g, b[0], b[1], w, 20, 8, bg(1));
        int x = b[0] + 6, y = b[1] + 6;
        if (!VyntVisuals.on(11)) Ui.face(g, p.getSkin().texture(), x, b[1] + 3, 14);
        x += 20;
        Ui.text(g, name, x, y, ink(1));
        x += Ui.width(name) + 6;
        Ui.box(g, x, b[1] + 4, Ui.width(tag) + 8, 12, 4, 0x40000000 | (VyntVisuals.color() & 0xFFFFFF));
        Ui.text(g, tag, x + 4, y, VyntVisuals.color());
        x += Ui.width(tag) + 16;
        icon(g, "fps", x, b[1] + 5);
        Ui.text(g, fps, x + 14, y, ink(1));
        x += Ui.width(fps) + 22;
        icon(g, "ping", x, b[1] + 5);
        Ui.text(g, ping, x + 14, y, ink(1));
        done(g);
    }

    private static void key(GuiGraphics g, String label, KeyMapping k, int x, int y, int w) {
        Ui.box(g, x, y, w, 20, 6, k.isDown() ? VyntVisuals.color() : bg(4));
        Ui.text(g, label, x + (w - Ui.width(label)) / 2, y + 6, k.isDown() ? 0xFFFFFFFF : ink(4));
    }

    private static net.minecraft.world.entity.LivingEntity target;
    private static long seen;

    private static void target(GuiGraphics g, boolean editing) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.crosshairPickEntity instanceof net.minecraft.world.entity.LivingEntity living) {
            target = living;
            seen = System.currentTimeMillis();
        }
        boolean live = target != null && target.isAlive() && target.level() == mc.level && System.currentTimeMillis() - seen < 2000;
        if (!live && !editing) return;
        String name = !live ? "Цель" : VyntVisuals.on(11) && target instanceof net.minecraft.world.entity.player.Player
                ? "Игрок" : target.getName().getString();
        float health = live ? target.getHealth() : 20, max = live ? target.getMaxHealth() : 20;
        String hp = String.format("%.1f / %.1f HP", health, max);
        String details = live && VyntVisuals.on(20)
                ? "Броня " + target.getArmorValue() + "  •  " + String.format("%.1fm", mc.player.distanceTo(target)) : "";
        int w = Math.max(150, Math.max(Ui.width(name) + Ui.width(hp) + 30, Ui.width(details) + 20));
        int h = details.isEmpty() ? 36 : 48;
        int[] b = place(g, 7, w, h, 0.6f, 0.62f);
        Ui.box(g, b[0], b[1], w, h, 9, bg(7));
        Ui.text(g, name, b[0] + 10, b[1] + 6, ink(7));
        Ui.text(g, hp, b[0] + w - 10 - Ui.width(hp), b[1] + 6, VyntVisuals.color());
        Ui.box(g, b[0] + 10, b[1] + 20, w - 20, 5, 2.5f, 0x60808080);
        float part = Math.max(0, Math.min(1, health / Math.max(1, max)));
        if (part > 0) Ui.box(g, b[0] + 10, b[1] + 20, (w - 20) * part, 5, 2.5f, VyntVisuals.color());
        if (!details.isEmpty()) Ui.text(g, details, b[0] + 10, b[1] + 32, 0xFFA49DBD);
        done(g);
    }

    private static void effects(GuiGraphics g, net.minecraft.client.player.LocalPlayer p, boolean editing) {
        var lines = new java.util.ArrayList<String>();
        for (var e : p.getActiveEffects()) {
            int sec = e.getDuration() / 20;
            lines.add(e.getEffect().value().getDisplayName().getString() + " " + (e.getAmplifier() + 1) + "   "
                    + (e.isInfiniteDuration() ? "∞" : String.format("%d:%02d", sec / 60, sec % 60)));
        }
        if (lines.isEmpty() && editing) lines.add("Эффекты");
        if (lines.isEmpty()) return;
        int w = 40;
        for (String line : lines) w = Math.max(w, Ui.width(line) + 20);
        int h = lines.size() * 13 + 8;
        int[] b = place(g, 8, w, h, 0.01f, 0.35f);
        Ui.box(g, b[0], b[1], w, h, 8, bg(8));
        for (int n = 0; n < lines.size(); n++) Ui.text(g, lines.get(n), b[0] + 10, b[1] + 6 + n * 13, ink(8));
        done(g);
    }

    private static void saturation(GuiGraphics g, net.minecraft.client.player.LocalPlayer p, boolean editing) {
        int food = p.getFoodData().getFoodLevel();
        float sat = p.getFoodData().getSaturationLevel();
        if (!editing && food >= 20 && sat >= 20) return;
        String value = "Еда " + food + "/20  •  Насыщение " + String.format(java.util.Locale.ROOT, "%.1f", sat);
        int w = Ui.width(value) + 20;
        int[] b = place(g, 13, w, 22, 0.02f, 0.82f);
        Ui.box(g, b[0], b[1], w, 22, 7, bg(13));
        Ui.text(g, value, b[0] + 10, b[1] + 7, food <= 6 ? 0xFFFF626F : ink(13));
        done(g);
    }

    private static void cooldowns(GuiGraphics g, net.minecraft.client.player.LocalPlayer p, boolean editing) {
        ItemStack main = p.getMainHandItem();
        float cooldown = p.getCooldowns().getCooldownPercent(main, 0);
        if (main.isEmpty() || (!editing && cooldown <= 0.001f)) return;
        String label = main.getHoverName().getString() + "  " + Math.round(cooldown * 100) + "%";
        int w = Ui.width(label) + 20;
        int[] b = place(g, 14, w, 25, 0.5f, 0.88f);
        Ui.box(g, b[0], b[1], w, 25, 7, bg(14));
        Ui.text(g, label, b[0] + 10, b[1] + 5, ink(14));
        Ui.box(g, b[0] + 10, b[1] + 17, w - 20, 3, 1.5f, 0x60444444);
        if (cooldown > 0) Ui.box(g, b[0] + 10, b[1] + 17, (w - 20) * cooldown, 3, 1.5f, VyntVisuals.color());
        done(g);
    }

    private static void armorNotifier(GuiGraphics g, net.minecraft.client.player.LocalPlayer p, boolean editing) {
        String[] names = {"Шлем", "Нагрудник", "Поножи", "Ботинки"};
        EquipmentSlot[] slots = ARMOR;
        java.util.ArrayList<String> low = new java.util.ArrayList<>();
        for (int i = 0; i < slots.length; i++) {
            ItemStack stack = p.getItemBySlot(slots[i]);
            if (stack.isEmpty() || !stack.isDamageableItem()) continue;
            int remaining = stack.getMaxDamage() - stack.getDamageValue();
            int percent = Math.round(100f * remaining / stack.getMaxDamage());
            if (percent <= 20) low.add(names[i] + " " + percent + "%");
        }
        if (low.isEmpty() && !editing) return;
        if (low.isEmpty()) low.add("Броня: состояние");
        int w = 110;
        for (String line : low) w = Math.max(w, Ui.width(line) + 18);
        int h = low.size() * 13 + 10;
        int[] b = place(g, 15, w, h, 0.98f, 0.38f);
        Ui.box(g, b[0], b[1], w, h, 7, bg(15));
        for (int i = 0; i < low.size(); i++) Ui.text(g, low.get(i), b[0] + 9, b[1] + 6 + i * 13, 0xFFFF747D);
        done(g);
    }

    static void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        var p = mc.player;
        for (int[] b : BOUNDS) b[2] = 0;
        if (p == null || mc.options.hideGui) return;
        boolean editing = mc.screen instanceof VyntScreen || mc.screen instanceof ChatScreen;
        if (dragging >= 0) {
            var window = mc.getWindow();
            drag(mc.mouseHandler.xpos() * window.getGuiScaledWidth() / window.getScreenWidth(),
                    mc.mouseHandler.ypos() * window.getGuiScaledHeight() / window.getScreenHeight(), g.guiWidth(), g.guiHeight());
        }

        if (VyntVisuals.on(0)) pill(g, 0, "logo", "HIKARY", 0.28f, 0.02f);
        if (VyntVisuals.on(1)) profile(g, p);
        if (VyntVisuals.on(2)) pill(g, 2, "xyz", VyntVisuals.on(11) ? "скрыты" : p.getBlockX() + "  " + p.getBlockY() + "  " + p.getBlockZ(), 0.5f, 0.11f);
        if (VyntVisuals.on(3)) pill(g, 3, "time", LocalTime.now().format(CLOCK), 0.8f, 0.02f);
        if (Sky.index("visuals", 1) == 1) {
            World.render(g);
            Effects.render(g);
            if (VyntVisuals.on(13)) World.esp(g);
        }
        int cps = Extra.cps();
        if (VyntVisuals.on(9)) pill(g, 9, "time", cps + " CPS", 0.02f, 0.72f);
        if (VyntVisuals.on(7)) target(g, editing);
        if (VyntVisuals.on(8)) effects(g, p, editing);
        if (VyntVisuals.on(22)) saturation(g, p, editing);
        if (VyntVisuals.on(23)) cooldowns(g, p, editing);
        if (VyntVisuals.on(24)) armorNotifier(g, p, editing);
        PulseFeatures.render(g);
        if (VyntVisuals.on(12)) {
            int[] b = place(g, 12, 170, 62, 0.99f, 0.97f);
            Ui.box(g, b[0], b[1], b[2], b[3], 8, bg(12));
            for (int n = 0; n < 27; n++) {
                ItemStack item = p.getInventory().getItem(9 + n);
                int ix = b[0] + 5 + (n % 9) * 18, iy = b[1] + 5 + (n / 9) * 18;
                g.renderItem(item, ix, iy);
                g.renderItemDecorations(mc.font, item, ix, iy);
            }
            done(g);
        }
        if (VyntVisuals.on(4)) {
            int[] b = place(g, 4, 70, 64, 0.02f, 0.97f);
            key(g, "W", mc.options.keyUp, b[0] + 24, b[1], 22);
            key(g, "A", mc.options.keyLeft, b[0], b[1] + 22, 22);
            key(g, "S", mc.options.keyDown, b[0] + 24, b[1] + 22, 22);
            key(g, "D", mc.options.keyRight, b[0] + 48, b[1] + 22, 22);
            key(g, "SPACE", mc.options.keyJump, b[0], b[1] + 44, 70);
            done(g);
        }
        if (VyntVisuals.on(5)) {
            boolean any = false;
            for (EquipmentSlot slot : ARMOR) any |= !p.getItemBySlot(slot).isEmpty();
            if (any || editing) {
                int[] b = place(g, 5, 26, 84, 0.99f, 0.5f);
                Ui.box(g, b[0], b[1], b[2], b[3], 8, bg(5));
                for (int n = 0; n < ARMOR.length; n++) {
                    ItemStack item = p.getItemBySlot(ARMOR[n]);
                    g.renderItem(item, b[0] + 5, b[1] + 4 + n * 20);
                    g.renderItemDecorations(mc.font, item, b[0] + 5, b[1] + 4 + n * 20);
                }
                done(g);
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

    static boolean press(double mx, double my, int button) {
        if (popup >= 0 && mx >= popupX && mx < popupX + 140 && my >= popupY && my < popupY + 106) {
            if (my < popupY + 56) {
                sliding = my < popupY + 30 ? 0 : 1;
                slide(mx);
            }
            for (int n = 0; n < BACKS.length; n++) {
                if (mx >= popupX + 8 + n * 21 && mx < popupX + 24 + n * 21 && my >= popupY + 80)
                    VyntVisuals.set("c" + popup, String.valueOf(n));
            }
            return true;
        }
        popup = -1;
        for (int i = 0; i < BOUNDS.length; i++) {
            int[] b = BOUNDS[i];
            if (b[2] > 0 && mx >= b[0] && mx < b[0] + b[2] && my >= b[1] && my < b[1] + b[3]) {
                if (button == 1) {
                    var window = Minecraft.getInstance().getWindow();
                    popup = i;
                    popupX = Math.max(0, Math.min((int) mx, window.getGuiScaledWidth() - 140));
                    popupY = Math.max(0, Math.min((int) my, window.getGuiScaledHeight() - 106));
                } else if (button == 0) {
                    dragging = i;
                    grabX = (int) mx - b[0];
                    grabY = (int) my - b[1];
                }
                return true;
            }
        }
        return false;
    }

    static void popup(GuiGraphics g, int mx) {
        if (popup < 0) return;
        if (sliding >= 0) slide(mx);
        g.pose().pushPose();
        g.pose().translate(0, 0, 500);
        Ui.box(g, popupX, popupY, 140, 106, 9, 0xFA15131D);
        slider(g, "Прозрачность", number("t" + popup, 5), 0, 100, 5);
        slider(g, "Размер", number("s" + popup, 100), 50, 200, 31);
        Ui.text(g, "Цвет фона", popupX + 8, popupY + 62, 0xFFA49DBD);
        for (int n = 0; n < BACKS.length; n++) {
            if (pick("c" + popup, 0, BACKS.length) == n) Ui.box(g, popupX + 6 + n * 21, popupY + 80, 20, 20, 10, VyntVisuals.color());
            Ui.box(g, popupX + 8 + n * 21, popupY + 82, 16, 16, 8, 0xFF000000 | BACKS[n]);
        }
        g.pose().popPose();
    }

    static void close() {
        release();
        popup = -1;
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
        if (sliding >= 0 && popup >= 0) VyntVisuals.set("world", VyntVisuals.config.getProperty("world", "0"));
        sliding = -1;
        if (dragging >= 0) VyntVisuals.set("x" + dragging, VyntVisuals.config.getProperty("x" + dragging, "0.5"));
        dragging = -1;
    }
}
