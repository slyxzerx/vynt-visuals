package net.vynt;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.LivingEntity;

/** Extra visual-only PvP feedback. Does not change attacks, movement or packets. */
final class PulseFeatures {
    private static LivingEntity observed;
    private static float previousHealth;
    private static long hitUntil;
    private static boolean killEffectPlayed;

    private PulseFeatures() {}

    static void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui) return;
        long now = System.currentTimeMillis();
        LivingEntity aimed = mc.crosshairPickEntity instanceof LivingEntity living ? living : null;

        if (aimed != null) {
            if (aimed != observed) {
                observed = aimed;
                previousHealth = aimed.getHealth();
                killEffectPlayed = false;
            } else {
                float current = aimed.getHealth();
                if (current < previousHealth - 0.01f && VyntVisuals.on(17)) hitUntil = now + 260;
                if (current <= 0 && !killEffectPlayed && VyntVisuals.on(19)) {
                    mc.particleEngine.createTrackingEmitter(aimed, ParticleTypes.TOTEM_OF_UNDYING);
                    mc.particleEngine.createTrackingEmitter(aimed, ParticleTypes.CRIT);
                    killEffectPlayed = true;
                }
                previousHealth = current;
            }
        } else if (observed != null && (observed.level() != mc.level || !observed.isAlive())) {
            observed = null;
            previousHealth = 0;
        }

        // Hit confirmation marker: short, crisp four-corner cross.
        if (VyntVisuals.on(17) && now < hitUntil) {
            float progress = (hitUntil - now) / 260f;
            int alpha = Math.max(0, Math.min(255, Math.round(255 * progress)));
            int color = alpha << 24 | 0xFFFFFF;
            int cx = g.guiWidth() / 2, cy = g.guiHeight() / 2;
            g.fill(cx - 8, cy - 8, cx - 3, cy - 6, color);
            g.fill(cx + 3, cy - 8, cx + 8, cy - 6, color);
            g.fill(cx - 8, cy + 6, cx - 3, cy + 8, color);
            g.fill(cx + 3, cy + 6, cx + 8, cy + 8, color);
        }

        if (VyntVisuals.on(22)) renderDynamicCrosshair(g, mc);

        // Low-health edge pulse. The overlay is deliberately subtle and fades with health.
        if (VyntVisuals.on(18)) {
            float ratio = mc.player.getHealth() / Math.max(1f, mc.player.getMaxHealth());
            if (ratio < 0.35f) {
                float pulse = 0.5f + 0.5f * (float) Math.sin(now / 180.0);
                int a = Math.round((1f - ratio / 0.35f) * (22 + pulse * 24));
                int red = a << 24 | 0x00D92F42;
                int w = g.guiWidth(), h = g.guiHeight();
                int edge = Math.max(2, Math.min(14, Math.min(w, h) / 18));
                g.fill(0, 0, w, edge, red);
                g.fill(0, h - edge, w, h, red);
                g.fill(0, edge, edge, h - edge, red);
                g.fill(w - edge, edge, w, h - edge, red);
            }
        }
    }

    private static void renderDynamicCrosshair(GuiGraphics g, Minecraft mc) {
        if (!mc.options.getCameraType().isFirstPerson()) return;
        double horizontalSpeed = Math.sqrt(mc.player.getDeltaMovement().x * mc.player.getDeltaMovement().x
                + mc.player.getDeltaMovement().z * mc.player.getDeltaMovement().z);
        int spread = 3 + (int) Math.min(7, horizontalSpeed * 18) + (mc.player.isSprinting() ? 2 : 0);
        int cx = g.guiWidth() / 2, cy = g.guiHeight() / 2;
        int color = VyntVisuals.color();
        g.fill(cx - spread - 3, cy, cx - spread, cy + 1, color);
        g.fill(cx + spread, cy, cx + spread + 3, cy + 1, color);
        g.fill(cx, cy - spread - 3, cx + 1, cy - spread, color);
        g.fill(cx, cy + spread, cx + 1, cy + spread + 3, color);
    }

}
