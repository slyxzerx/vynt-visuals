package com.example.pulsevisuals.render;

import com.example.pulsevisuals.config.PulseVisualsConfig;
import com.example.pulsevisuals.event.HitTracker;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Счётчик серии попаданий рядом с прицелом. */
public final class ComboCounterElement {

    public static void render(GuiGraphics g, DeltaTracker delta) {
        PulseVisualsConfig cfg = PulseVisualsConfig.get();
        if (!cfg.enabled) return;
        if (!cfg.comboCounter) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;

        int combo = HitTracker.INSTANCE.getComboCount();
        if (combo < 2) return;

        String text = combo + "x";
        int color = combo >= 8 ? 0xFFFF5050 : combo >= 4 ? 0xFFFFB040 : 0xFFFFFFFF;
        int x = g.guiWidth() / 2 + 10;
        int y = g.guiHeight() / 2 - 12;
        g.drawString(mc.font, text, x, y, color, true);
    }

    private ComboCounterElement() {}
}
