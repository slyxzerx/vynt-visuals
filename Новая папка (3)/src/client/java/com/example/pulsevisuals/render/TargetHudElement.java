package com.example.pulsevisuals.render;

import com.example.pulsevisuals.config.PulseVisualsConfig;
import com.example.pulsevisuals.event.HitTracker;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/**
 * Панель цели (имя + полоса HP) вверху экрана.
 * Показывает ТОЛЬКО данные, которые ваниль и так знает:
 * имя и здоровье, синхронизированные сервером (видны и по нажатию F3+B/таб и т.п.).
 */
public final class TargetHudElement {
    private static final int W = 122;
    private static final int H = 32;

    public static void render(GuiGraphics g, DeltaTracker delta) {
        PulseVisualsConfig cfg = PulseVisualsConfig.get();
        if (!cfg.enabled) return;
        if (!cfg.targetHud) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        LivingEntity target = HitTracker.INSTANCE.currentHudTarget(mc);
        if (target == null) return;

        int x = (g.guiWidth() - W) / 2;
        int y = 8;

        // Фон и рамка
        g.fill(x, y, x + W, y + H, 0xA0101014);
        g.fill(x, y, x + W, y + 1, 0x80FFFFFF);
        g.fill(x, y + H - 1, x + W, y + H, 0x80FFFFFF);

        // Имя
        String name = target.getDisplayName().getString();
        g.drawString(mc.font, name, x + 5, y + 5, 0xFFFFFFFF, true);

        // Полоса HP
        float hp = Math.max(0f, target.getHealth());
        float max = Math.max(1f, target.getMaxHealth());
        float frac = Mth.clamp(hp / max, 0f, 1f);
        int barX = x + 5, barY = y + 18, barW = W - 10, barH = 6;
        g.fill(barX, barY, barX + barW, barY + barH, 0xFF303030);
        int color = frac > 0.5f ? 0xFF4CCB4C : (frac > 0.25f ? 0xFFE0C040 : 0xFFE05040);
        g.fill(barX, barY, barX + (int) (barW * frac), barY + barH, color);

        // Числовое HP справа от имени
        String hpText = String.format("%.1f / %.0f", hp, max);
        int tw = mc.font.width(hpText);
        g.drawString(mc.font, hpText, x + W - 5 - tw, y + 5, 0xFFC8C8C8, true);
    }

    private TargetHudElement() {}
}
