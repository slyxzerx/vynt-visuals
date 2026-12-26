package net.vynt;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;

/** Эффекты при ударе и счётчик кликов. Только картинка, за игрока ничего не делает. */
final class Extra {
    private static final java.util.ArrayDeque<Long> CLICKS = new java.util.ArrayDeque<>();
    private static boolean wasDown;

    private static void world(Minecraft mc) {
        int mode;
        try {
            mode = Integer.parseInt(VyntVisuals.config.getProperty("world", "0"));
        } catch (NumberFormatException e) {
            return;
        }
        if (mode == 0 || mc.level == null || mc.player == null || mc.isPaused()) return;
        var r = mc.level.random;
        for (int n = 0; n < (mode >= 4 ? 1 : 3); n++) {
            double x = mc.player.getX() + r.nextDouble() * 24 - 12, z = mc.player.getZ() + r.nextDouble() * 24 - 12;
            double y = mc.player.getY() + (mode >= 4 ? 10 : r.nextDouble() * 8);
            var type = switch (mode) {
                case 2 -> ParticleTypes.HEART;
                case 3 -> ParticleTypes.GLOW;
                case 5 -> ParticleTypes.FLAME;
                default -> ParticleTypes.END_ROD;
            };
            mc.level.addParticle(type, x, y, z, mode >= 4 ? 0.5 : 0, mode >= 4 ? -0.4 : 0.01, 0);
        }
    }

    static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(Extra::world);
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
