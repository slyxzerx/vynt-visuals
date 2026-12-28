package vynt;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;
import java.util.ArrayDeque;

public class Hud {
    private static final ArrayDeque<Long> clicks = new ArrayDeque<>();
    private static boolean wasDown;

    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui) return;
        countClicks(mc);

        int y = 5;
        if (Module.WATERMARK.enabled) y = line(g, mc, "VYNT VISUALS", y, 0xFFB794F6);
        if (Module.FPS.enabled) y = line(g, mc, "FPS: " + mc.getFps(), y, -1);
        if (Module.PING.enabled && mc.getConnection() != null) {
            var info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
            if (info != null) y = line(g, mc, "Ping: " + info.getLatency() + " ms", y, -1);
        }
        if (Module.CPS.enabled) y = line(g, mc, "CPS: " + clicks.size(), y, -1);
        if (Module.XYZ.enabled) {
            var p = mc.player.blockPosition();
            y = line(g, mc, "XYZ: " + p.getX() + " " + p.getY() + " " + p.getZ(), y, -1);
        }
        if (Module.BIOME.enabled) {
            String biome = mc.level.getBiome(mc.player.blockPosition()).unwrapKey()
                    .map(k -> k.identifier().getPath()).orElse("?");
            y = line(g, mc, "Biome: " + biome, y, -1);
        }
        if (Module.POTIONS.enabled) {
            for (MobEffectInstance e : mc.player.getActiveEffects()) {
                int s = e.getDuration() / 20;
                String time = e.isInfiniteDuration() ? "∞" : String.format("%d:%02d", s / 60, s % 60);
                String name = e.getEffect().value().getDisplayName().getString();
                y = line(g, mc, name + " " + (e.getAmplifier() + 1) + "  " + time, y, 0xFF93C5FD);
            }
        }
        if (Module.KEYS.enabled) {
            int by = g.guiHeight() - 70;
            key(g, mc, mc.options.keyUp, "W", 27, by, 20);
            key(g, mc, mc.options.keyLeft, "A", 5, by + 22, 20);
            key(g, mc, mc.options.keyDown, "S", 27, by + 22, 20);
            key(g, mc, mc.options.keyRight, "D", 49, by + 22, 20);
            key(g, mc, mc.options.keyJump, "SPACE", 5, by + 44, 64);
        }
        if (Module.ARMOR.enabled) {
            int x = g.guiWidth() - 22, ay = g.guiHeight() - 90;
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                    EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                ItemStack stack = mc.player.getItemBySlot(slot);
                if (!stack.isEmpty()) {
                    g.renderItem(stack, x, ay);
                    g.renderItemDecorations(mc.font, stack, x, ay);
                }
                ay += 18;
            }
        }
        if (Module.TARGET.enabled && mc.crosshairPickEntity instanceof Player t && !t.isInvisible()) {
            int x = g.guiWidth() / 2 + 15, ty = g.guiHeight() / 2 + 10;
            float part = Math.min(1f, t.getHealth() / t.getMaxHealth());
            g.fill(x, ty, x + 110, ty + 34, 0xC0141420);
            g.drawString(mc.font, t.getName().getString(), x + 5, ty + 5, -1);
            g.drawString(mc.font, String.format("HP %.1f / %.0f", t.getHealth(), t.getMaxHealth()), x + 5, ty + 17, 0xFFAAAAAA);
            g.fill(x + 5, ty + 29, x + 5 + (int) (100 * part), ty + 31, 0xFF8B5CF6);
        }
    }

    private static void countClicks(Minecraft mc) {
        boolean down = GLFW.glfwGetMouseButton(mc.getWindow().handle(), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        long now = System.currentTimeMillis();
        if (down && !wasDown && mc.screen == null) clicks.add(now);
        wasDown = down;
        while (!clicks.isEmpty() && now - clicks.peek() > 1000) clicks.poll();
    }

    private static int line(GuiGraphics g, Minecraft mc, String text, int y, int color) {
        g.fill(3, y - 2, 9 + mc.font.width(text), y + 10, 0x90000000);
        g.drawString(mc.font, text, 6, y, color);
        return y + 13;
    }

    private static void key(GuiGraphics g, Minecraft mc, KeyMapping k, String label, int x, int y, int w) {
        g.fill(x, y, x + w, y + 20, k.isDown() ? 0xE08B5CF6 : 0x90000000);
        g.drawCenteredString(mc.font, label, x + w / 2, y + 6, -1);
    }
}
