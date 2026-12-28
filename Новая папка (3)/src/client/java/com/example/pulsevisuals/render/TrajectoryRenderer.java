package com.example.pulsevisuals.render;

import com.example.pulsevisuals.config.PulseVisualsConfig;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Индикатор дуги полёта снаряда: симулируем ВАНИЛЬНУЮ баллистику
 * (drag 0.99/тик; гравитация 0.05 для стрел/трезубца, 0.03 для метательных)
 * от глаз игрока по направлению взгляда и рисуем точки на экране.
 *
 * Это чистая визуализация физики, которую игра считает и без нас.
 * Никакого автонаведения: направление = взгляд игрока, точка.
 */
public final class TrajectoryRenderer {

    public static void render(GuiGraphics g, DeltaTracker delta) {
        PulseVisualsConfig cfg = PulseVisualsConfig.get();
        if (!cfg.enabled) return;
        if (!cfg.trajectoryPrediction) return;

        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || mc.options.hideGui) return;

        Sim sim = resolveProjectile(player);
        if (sim == null) return;

        Vec3 pos = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 vel = look.scale(sim.speed);

        int dot = Math.max(1, Math.round(cfg.trajectoryLineWidth));
        int maxTicks = cfg.trajectoryMaxTicks;

        for (int t = 0; t < maxTicks; t++) {
            Vec3 next = pos.add(vel);

            // Стоп на блоке (ванильный raycast, read-only)
            HitResult hit = mc.level.clip(new ClipContext(
                    pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            boolean blocked = hit.getType() != HitResult.Type.MISS;
            Vec3 point = blocked ? hit.getLocation() : next;

            Projection.ScreenPos sp = Projection.project(mc, point, g.guiWidth(), g.guiHeight());
            if (sp != null) {
                // Точка чуть крупнее у места падения
                int s = blocked ? dot + 2 : dot;
                int x = (int) sp.x(), y = (int) sp.y();
                g.fill(x - s / 2, y - s / 2, x - s / 2 + s, y - s / 2 + s, cfg.trajectoryColor);
            }
            if (blocked) break;

            pos = next;
            vel = vel.scale(0.99).subtract(0, sim.gravity, 0);
        }
    }

    private record Sim(double speed, double gravity) {}

    /** Что игрок готовится метнуть/выстрелить. null — ничего не показываем. */
    private static Sim resolveProjectile(LocalPlayer player) {
        // Натягиваемый лук: скорость зависит от заряда (ванильная формула)
        if (player.isUsingItem() && player.getUseItem().is(Items.BOW)) {
            int ticks = player.getTicksUsingItem();
            float power = ticks / 20.0f;
            power = (power * power + power * 2.0f) / 3.0f;
            power = Mth.clamp(power, 0.0f, 1.0f);
            if (power < 0.1f) return null;
            return new Sim(power * 3.0f, 0.05);
        }
        // Трезубец в замахе
        if (player.isUsingItem() && player.getUseItem().is(Items.TRIDENT)) {
            if (player.getTicksUsingItem() < 10) return null;
            return new Sim(2.5, 0.05);
        }
        // Метательные в руке
        ItemStack main = player.getMainHandItem();
        if (main.is(Items.SNOWBALL) || main.is(Items.EGG) || main.is(Items.ENDER_PEARL)) {
            return new Sim(1.5, 0.03);
        }
        return null;
    }

    private TrajectoryRenderer() {}
}
