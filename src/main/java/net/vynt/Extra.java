package net.vynt;

import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;

/** Эффекты при ударе и счётчик кликов. Только картинка, за игрока ничего не делает. */
final class Extra {
    private static final java.util.ArrayDeque<Long> CLICKS = new java.util.ArrayDeque<>();
    private static boolean wasDown;

    static void init() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            Minecraft mc = Minecraft.getInstance();
            if (world.isClientSide && player == mc.player && entity instanceof LivingEntity && VyntVisuals.on(10)) {
                mc.particleEngine.createTrackingEmitter(entity, ParticleTypes.CRIT);
                mc.particleEngine.createTrackingEmitter(entity, ParticleTypes.ENCHANTED_HIT);
            }
            return InteractionResult.PASS;
        });
    }

    static int cps() {
        Minecraft mc = Minecraft.getInstance();
        boolean down = mc.screen == null && mc.options.keyAttack.isDown();
        long now = System.currentTimeMillis();
        if (down && !wasDown) CLICKS.add(now);
        wasDown = down;
        while (!CLICKS.isEmpty() && now - CLICKS.peek() > 1000) CLICKS.remove();
        return CLICKS.size();
    }
}
