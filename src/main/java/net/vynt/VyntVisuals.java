package net.vynt;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Properties;

public class VyntVisuals implements ClientModInitializer {
    static final String[] NAMES = {"Watermark", "FPS", "Координаты", "Время", "Клавиши", "Броня", "Прицел"};
    static final int[] COLORS = {0xFF8B5CF6, 0xFF4FD8EB, 0xFF4ADE80, 0xFFF472B6};
    static final Properties config = new Properties();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("vyntvisuals.properties");

    static boolean on(int i) {
        return Boolean.parseBoolean(config.getProperty("m" + i, "true"));
    }

    static int color() {
        try {
            return COLORS[Math.floorMod(Integer.parseInt(config.getProperty("color", "0")), COLORS.length)];
        } catch (NumberFormatException e) {
            return COLORS[0];
        }
    }

    static void set(String key, String value) {
        config.setProperty(key, value);
        try (var out = Files.newOutputStream(FILE)) {
            config.store(out, "VYNT Visuals");
        } catch (IOException e) {
            System.err.println("VYNT: настройки не сохранены: " + e.getMessage());
        }
    }

    @Override
    public void onInitializeClient() {
        if (Files.exists(FILE)) {
            try (var in = Files.newInputStream(FILE)) {
                config.load(in);
            } catch (IOException e) {
                System.err.println("VYNT: настройки не прочитаны: " + e.getMessage());
            }
        }
        KeyMapping menu = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "Открыть VYNT Visuals", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "VYNT Visuals"));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (menu.consumeClick()) {
                if (mc.screen == null) mc.setScreen(new VyntScreen());
            }
        });
        HudRenderCallback.EVENT.register((g, delta) -> render(g));
    }

    private static void panel(GuiGraphics g, String text, int x, int y) {
        var font = Minecraft.getInstance().font;
        g.fill(x, y, x + font.width(text) + 10, y + 14, 0xA0120E20);
        g.fill(x, y, x + 2, y + 14, color());
        g.drawString(font, text, x + 6, y + 3, 0xFFFFFFFF, true);
    }

    private static void key(GuiGraphics g, String label, KeyMapping k, int x, int y, int w) {
        g.fill(x, y, x + w, y + 20, k.isDown() ? color() : 0xA0120E20);
        g.drawCenteredString(Minecraft.getInstance().font, label, x + w / 2, y + 6, 0xFFFFFFFF);
    }

    private static void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        var p = mc.player;
        if (p == null || mc.options.hideGui) return;
        int y = 6;
        if (on(0)) { panel(g, "VYNT VISUALS", 6, y); y += 18; }
        if (on(1)) { panel(g, mc.getFps() + " FPS", 6, y); y += 18; }
        if (on(2)) {
            panel(g, String.format("XYZ %d %d %d  %s", p.getBlockX(), p.getBlockY(), p.getBlockZ(),
                    p.getDirection().getName()), 6, y);
            y += 18;
        }
        if (on(3)) panel(g, LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")), 6, y);
        if (on(4)) {
            int x = 6, ky = g.guiHeight() - 72;
            key(g, "W", mc.options.keyUp, x + 22, ky, 20);
            key(g, "A", mc.options.keyLeft, x, ky + 22, 20);
            key(g, "S", mc.options.keyDown, x + 22, ky + 22, 20);
            key(g, "D", mc.options.keyRight, x + 44, ky + 22, 20);
            key(g, "SPACE", mc.options.keyJump, x, ky + 44, 64);
        }
        if (on(5)) {
            int ay = g.guiHeight() / 2 - 36;
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                    EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                ItemStack item = p.getItemBySlot(slot);
                if (!item.isEmpty()) {
                    g.renderItem(item, g.guiWidth() - 22, ay);
                    g.renderItemDecorations(mc.font, item, g.guiWidth() - 22, ay);
                }
                ay += 18;
            }
        }
        if (on(6) && mc.options.getCameraType().isFirstPerson()) {
            int cx = g.guiWidth() / 2, cy = g.guiHeight() / 2;
            g.fill(cx - 7, cy - 1, cx - 3, cy, color());
            g.fill(cx + 3, cy - 1, cx + 7, cy, color());
            g.fill(cx - 1, cy - 7, cx, cy - 3, color());
            g.fill(cx - 1, cy + 3, cx, cy + 7, color());
        }
    }
}
