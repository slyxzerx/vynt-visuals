package net.vynt;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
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
    static final String[] NAMES = {"Логотип", "Профиль", "Координаты", "Время", "Клавиши", "Броня", "Прицел"};
    static final int[] COLORS = {0xFF8B5CF6, 0xFF4FD8EB, 0xFF4ADE80, 0xFFF472B6, 0xFFFF5C74, 0xFFFFB347};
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
            config.store(out, "HIKARY Visuals");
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
                "Открыть HIKARY", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "HIKARY Visuals"));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (menu.consumeClick()) {
                if (mc.screen == null) mc.setScreen(new VyntScreen());
            }
        });
        HudRenderCallback.EVENT.register((g, delta) -> Hud.render(g));
    }
}
