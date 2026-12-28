package com.example.pulsevisuals.render;

import com.example.pulsevisuals.config.PulseVisualsConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * Клиентские частицы. ClientLevel.addParticle создаёт частицу ТОЛЬКО локально —
 * сервер о ней не знает, другие игроки её не видят, никакие пакеты не шлются.
 */
public final class HitParticles {

    /** Вспышка при замахе-попадании по цели (из AttackEntityCallback). */
    public static void onAttack(Entity target) {
        PulseVisualsConfig cfg = PulseVisualsConfig.get();
        if (!cfg.enabled || !cfg.hitParticles) return;
        spawnBurst(target, ParticleTypes.CRIT, (int) (6 * cfg.particleScale), 0.25);
    }

    /** Вызывается HitTracker'ом при подтверждённом уроне. */
    public static void onDamage(LivingEntity target, float amount, boolean crit, boolean lethal) {
        PulseVisualsConfig cfg = PulseVisualsConfig.get();
        if (!cfg.enabled) return;
        if (crit && cfg.critEffects) {
            spawnBurst(target, ParticleTypes.ENCHANTED_HIT, (int) (10 * cfg.particleScale), 0.35);
        } else if (cfg.hitParticles) {
            spawnBurst(target, ParticleTypes.DAMAGE_INDICATOR, (int) (4 * cfg.particleScale), 0.2);
        }
        if (lethal && cfg.killEffects) {
            spawnBurst(target, ParticleTypes.TOTEM_OF_UNDYING, (int) (24 * cfg.particleScale), 0.5);
            spawnBurst(target, ParticleTypes.POOF, (int) (10 * cfg.particleScale), 0.3);
        }
    }

    private static void spawnBurst(Entity target, net.minecraft.core.particles.SimpleParticleType type,
                                   int count, double spread) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        double cx = target.getX();
        double cy = target.getY() + target.getBbHeight() * 0.6;
        double cz = target.getZ();
        for (int i = 0; i < count; i++) {
            double vx = (Math.random() - 0.5) * spread;
            double vy = Math.random() * spread;
            double vz = (Math.random() - 0.5) * spread;
            mc.level.addParticle(type, cx, cy, cz, vx, vy, vz);
        }
    }

    private HitParticles() {}
}
