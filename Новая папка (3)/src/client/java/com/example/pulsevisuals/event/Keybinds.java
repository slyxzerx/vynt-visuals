package com.example.pulsevisuals.event;

import com.example.pulsevisuals.PulseVisualsClient;
import com.example.pulsevisuals.config.PulseVisualsConfig;
import com.example.pulsevisuals.config.PulseVisualsConfigScreen;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * Горячие клавиши:
 *  H — мастер-выключатель всех эффектов (мгновенно, с сохранением в конфиг);
 *  O — открыть экран настроек без ModMenu.
 * Клавиши переназначаются в ванильном меню Options -> Controls.
 */
public final class Keybinds {
    private static KeyMapping toggleKey;
    private static KeyMapping configKey;

    public static void register() {
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath(PulseVisualsClient.MOD_ID, "main"));
        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.pulsevisuals.toggle", InputConstants.Type.KEYSYM,
                InputConstants.KEY_H, category));
        configKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.pulsevisuals.config", InputConstants.Type.KEYSYM,
                InputConstants.KEY_O, category));
    }

    public static void tick(Minecraft mc) {
        while (toggleKey.consumeClick()) {
            PulseVisualsConfig cfg = PulseVisualsConfig.get();
            cfg.enabled = !cfg.enabled;
            PulseVisualsConfig.save();
            if (mc.player != null) {
                mc.player.displayClientMessage(Component.literal(
                        cfg.enabled ? "Pulse Visuals: ON" : "Pulse Visuals: OFF"), true);
            }
        }
        while (configKey.consumeClick()) {
            if (mc.screen == null) {
                mc.setScreen(PulseVisualsConfigScreen.create(null));
            }
        }
    }

    private Keybinds() {}
}
