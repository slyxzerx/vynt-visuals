package net.vynt;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;

/** Круги от прыжка, след за игроком и цифры урона. */
final class Effects {
    private record Mark(Vec3 pos, long time, String text) {}

    private static final List<Mark> JUMPS = new ArrayList<>(), TRAIL = new ArrayList<>(), DAMAGE = new ArrayList<>();
    private static boolean wasOnGround;
    private static LivingEntity watched;
    private static float health;

    static void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        var p = mc.player;
        if (p == null) return;
        long now = System.currentTimeMillis();
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
        var camera = mc.gameRenderer.getMainCamera();
        Vec3 cam = camera.getPosition();
        var inverse = new Quaternionf(camera.rotation()).conjugate();
        double focal = g.guiHeight() / 2.0 / Math.tan(Math.toRadians(mc.options.fov().get()) / 2);
        int rgb = VyntVisuals.color() & 0xFFFFFF;

        if (wasOnGround && !p.onGround() && p.getDeltaMovement().y > 0) JUMPS.add(new Mark(p.position(), now, ""));
        wasOnGround = p.onGround();
        JUMPS.removeIf(m -> now - m.time > 900);
        if (VyntVisuals.on(14)) {
            for (Mark m : JUMPS) {
                float age = (now - m.time) / 900f;
                double r = 0.3 + age * 1.4;
                float[] previous = null;
                for (int n = 0; n <= 32; n++) {
                    double a = n * Math.PI / 16;
                    float[] point = World.project(m.pos.x + Math.cos(a) * r, m.pos.y + 0.05, m.pos.z + Math.sin(a) * r, cam, inverse, focal, g);
                    if (point != null && previous != null)
                        World.line(g, previous[0], previous[1], point[0], point[1], (int) (255 * (1 - age)) << 24 | rgb);
                    previous = point;
                }
            }
        }

        if (TRAIL.isEmpty() || now - TRAIL.get(TRAIL.size() - 1).time > 50)
            TRAIL.add(new Mark(p.getPosition(partial), now, ""));
        TRAIL.removeIf(m -> now - m.time > 1000);
        if (VyntVisuals.on(15)) {
            float[] previous = null;
            for (Mark m : TRAIL) {
                float[] point = World.project(m.pos.x, m.pos.y + 0.1, m.pos.z, cam, inverse, focal, g);
                if (point != null && previous != null)
                    World.line(g, previous[0], previous[1], point[0], point[1], (int) (255 - (now - m.time) * 0.25) << 24 | rgb);
                previous = point;
            }
        }

        if (mc.crosshairPickEntity instanceof LivingEntity living && living != watched) {
            watched = living;
            health = living.getHealth();
        }
        if (watched != null && watched.level() == mc.level) {
            float current = watched.getHealth();
            if (current < health && p.hasLineOfSight(watched))
                DAMAGE.add(new Mark(watched.position().add(0, watched.getBbHeight(), 0), now, String.format("-%.1f", health - current)));
            health = current;
        }
        DAMAGE.removeIf(m -> now - m.time > 1000);
        if (VyntVisuals.on(16)) {
            for (Mark m : DAMAGE) {
                float[] point = World.project(m.pos.x, m.pos.y + (now - m.time) / 1500.0, m.pos.z, cam, inverse, focal, g);
                if (point != null) Ui.text(g, m.text, (int) point[0], (int) point[1], 0xFF000000 | rgb);
            }
        }
    }
}
