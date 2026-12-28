package com.example.pulsevisuals.render;

import com.example.pulsevisuals.config.PulseVisualsConfig;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Всплывающие числа урона. Мировая позиция проецируется на экран каждый кадр,
 * число "всплывает" и гаснет. Данные берутся из health-diff (см. HitTracker) —
 * это визуализация серверных данных, а не перехват логики.
 */
public final class DamageNumbersRenderer {

    private record FloatingNumber(Vec3 worldPos, float amount, boolean crit, long spawnMillis) {}

    private static final List<FloatingNumber> NUMBERS = new ArrayList<>();

    /** Вызывается HitTracker'ом. */
    public static void onDamage(LivingEntity target, float amount, boolean crit, boolean lethal) {
        PulseVisualsConfig cfg = PulseVisualsConfig.get();
        if (!cfg.enabled || !cfg.damageNumbers) return;
        Vec3 pos = target.position().add(
                (Math.random() - 0.5) * 0.4,
                target.getBbHeight() + 0.3,
                (Math.random() - 0.5) * 0.4);
        NUMBERS.add(new FloatingNumber(pos, amount, crit && cfg.critEffects, Util.getMillis()));
    }

    public static void render(GuiGraphics g, DeltaTracker delta) {
        PulseVisualsConfig cfg = PulseVisualsConfig.get();
        if (!cfg.enabled || NUMBERS.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.options.hideGui) { NUMBERS.clear(); return; }

        long now = Util.getMillis();
        long lifeMillis = cfg.damageNumberLifetime * 50L;

        Iterator<FloatingNumber> it = NUMBERS.iterator();
        while (it.hasNext()) {
            FloatingNumber n = it.next();
            long age = now - n.spawnMillis();
            if (age > lifeMillis) { it.remove(); continue; }

            float progress = age / (float) lifeMillis;           // 0..1
            Vec3 world = n.worldPos().add(0, progress * 0.9, 0); // всплытие
            Projection.ScreenPos sp = Projection.project(mc, world, g.guiWidth(), g.guiHeight());
            if (sp == null) continue;

            int alpha = (int) (255 * (1.0f - progress * progress));
            if (alpha < 8) continue;
            int base = n.crit() ? cfg.critNumberColor : cfg.damageNumberColor;
            int color = (alpha << 24) | (base & 0x00FFFFFF);

            String text = (n.crit() ? "\u2605 " : "") + trim(n.amount());
            int tw = mc.font.width(text);
            g.drawString(mc.font, text, (int) sp.x() - tw / 2, (int) sp.y(), color, true);
        }
    }

    private static String trim(float v) {
        return v == Math.floor(v) ? String.valueOf((int) v) : String.format("%.1f", v);
    }

    private DamageNumbersRenderer() {}
}
