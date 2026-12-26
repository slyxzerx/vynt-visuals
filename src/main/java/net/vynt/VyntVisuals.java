package net.vynt;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.gui.screens.ChatScreen;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public class VyntVisuals implements ClientModInitializer {
    static final String[] NAMES = {"Логотип", "Профиль", "Координаты", "Время", "Клавиши", "Броня", "Прицел", "Цель", "Зелья", "CPS", "Удары", "Стример", "Инвентарь", "Target ESP", "Jump Circle", "Trails", "Урон", "Hitmarker", "Low HP Warning", "Kill Effects", "Target Details", "Dynamic Crosshair", "Saturation HUD", "Cooldowns HUD", "Armor Notifier"};
    static final int[] COLORS = {0xFF8B5CF6, 0xFF4FD8EB, 0xFF4ADE80, 0xFFF472B6, 0xFFFF5C74, 0xFFFFB347};
    static final Properties config = new Properties();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("vyntvisuals.properties");

    static boolean on(int i) {
        return Boolean.parseBoolean(config.getProperty("m" + i, String.valueOf(i != 11 && i < 17)));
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
            config.store(out, "HIKARY Visuals");
        } catch (IOException e) {
            System.err.println("VYNT: настройки не сохранены: " + e.getMessage());
        }
    }

    static void profile(int slot, boolean save) {
        Path path = FILE.resolveSibling("hikary-profile-" + slot + ".properties");
        try {
            if (save) {
                try (var out = Files.newOutputStream(path)) {
                    config.store(out, "HIKARY");
                }
            } else if (Files.exists(path)) {
                var next = new Properties();
                try (var in = Files.newInputStream(path)) {
                    next.load(in);
                }
                config.clear();
                config.putAll(next);
                set("color", config.getProperty("color", "0"));
            }
        } catch (IOException e) {
            System.err.println("HIKARY: профиль не обработан: " + e.getMessage());
        }
    }

    @Override
    public void onInitializeClient() {
        Extra.init();
        if (Files.exists(FILE)) {
            try (var in = Files.newInputStream(FILE)) {
                config.load(in);
            } catch (IOException e) {
                System.err.println("VYNT: настройки не прочитаны: " + e.getMessage());
            }
        }
        KeyMapping menu = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "Открыть HIKARY", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "HIKARY Visuals"));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (menu.consumeClick()) {
                if (mc.screen == null) mc.setScreen(new VyntScreen());
            }
        });
        HudRenderCallback.EVENT.register((g, delta) -> Hud.render(g));
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!(screen instanceof ChatScreen || screen instanceof VyntScreen)) return;
            ScreenMouseEvents.allowMouseClick(screen).register((s, mx, my, button) ->
                    (s instanceof VyntScreen v && v.covers(mx, my)) || !Hud.press(mx, my, button));
            ScreenMouseEvents.allowMouseRelease(screen).register((s, mx, my, button) -> {
                Hud.release();
                return true;
            });
            ScreenEvents.afterRender(screen).register((s, g, mx, my, delta) -> Hud.popup(g, mx));
            ScreenEvents.remove(screen).register(s -> Hud.close());
        });
    }
}
