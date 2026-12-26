package net.vynt;

import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Random;

/** Свои частицы: точки в мире, спроецированные на экран. Рисуются поверх блоков. */
final class World {
    private static final double[][] P = new double[36][];
    private static final Random R = new Random();
    private static long last = System.currentTimeMillis();

    private static net.minecraft.world.entity.LivingEntity marked;
    private static long markedAt;

    /** Target ESP: кольцо вокруг цели. Только пока цель видна, сквозь стены не показывается. */
    static void esp(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        long now = System.currentTimeMillis();
        if (mc.crosshairPickEntity instanceof net.minecraft.world.entity.LivingEntity living) {
            marked = living;
            markedAt = now;
        }
        if (marked == null || mc.player == null || !marked.isAlive() || marked.level() != mc.level
                || now - markedAt > 2000 || marked.isInvisible() || !mc.player.hasLineOfSight(marked)) return;
        var camera = mc.gameRenderer.getMainCamera();
        var cam = camera.getPosition();
        var inverse = new Quaternionf(camera.rotation()).conjugate();
        double focal = g.guiHeight() / 2.0 / Math.tan(Math.toRadians(mc.options.fov().get()) / 2);
        var pos = marked.getPosition(mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
        double time = now / 1000.0, radius = marked.getBbWidth() * 0.9;
        double height = pos.y + marked.getBbHeight() * (0.5 + 0.45 * Math.sin(time * 2.5));
        int style = Math.floorMod(Sky.index("esp", 0), STYLES.length), rgb = VyntVisuals.color() & 0xFFFFFF;
        double h = marked.getBbHeight();
        if (style == 2) {
            float[] c = project(pos.x, pos.y + h / 2, pos.z, cam, inverse, focal, g);
            if (c == null) return;
            float r = Math.min(60, c[2] * 0.55f);
            for (int n = 0; n < 4; n++) {
                double a = time * 2 + n * Math.PI / 2;
                float x = c[0] + (float) Math.cos(a) * r, y = c[1] + (float) Math.sin(a) * r;
                for (double side : new double[]{2.5, -2.5}) {
                    line(g, x, y, x + (float) Math.cos(a + side) * r / 2, y + (float) Math.sin(a + side) * r / 2, 0xFF000000 | rgb);
                }
            }
            return;
        }
        int trails = style == 0 ? 1 : style == 4 ? 2 : style == 1 ? 3 : 6;
        for (int t = 0; t < trails; t++) {
            float[] previous = null;
            int steps = style == 0 ? 36 : style == 3 ? 1 : 16;
            for (int n = 0; n <= steps; n++) {
                double a = time * 3 + t * Math.PI * 2 / trails + n * Math.PI / 18;
                double y = pos.y + h * switch (style) {
                    case 0 -> 0.5 + 0.45 * Math.sin(time * 2.5);
                    case 1 -> 0.5 + 0.35 * Math.sin(a + t * 2);
                    case 3 -> 0.5 + 0.3 * Math.sin(time * 2 + t);
                    default -> (time * 0.5 + n / 40.0) % 1;
                };
                float[] point = project(pos.x + Math.cos(a) * radius, y, pos.z + Math.sin(a) * radius, cam, inverse, focal, g);
                if (point != null) {
                    int alpha = 40 + n * 215 / Math.max(1, steps);
                    if (style == 3) {
                        float d = Math.min(8, point[2] * 0.1f);
                        Ui.box(g, point[0] - d / 2, point[1] - d / 2, d, d, d / 2, 0xFF000000 | rgb);
                        break;
                    }
                    if (previous != null) line(g, previous[0], previous[1], point[0], point[1], alpha << 24 | rgb);
                    if (style == 1 && n == steps) {
                        float d = Math.min(10, point[2] * 0.14f);
                        Ui.box(g, point[0] - d, point[1] - d, d * 2, d * 2, d, 0x40000000 | rgb);
                        Ui.box(g, point[0] - d / 2, point[1] - d / 2, d, d, d / 2, 0xFFFFFFFF);
                    }
                }
                previous = point;
            }
        }
    }

    static final String[] STYLES = {"Кольцо", "Призраки", "Маркер", "Орбита", "Спираль"};

    static void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        int mode = Sky.index("world", 0);
        long now = System.currentTimeMillis();
        double dt = Math.min(0.1, (now - last) / 1000.0);
        last = now;
        if (mode <= 0 || mode > 6 || mc.player == null) return;

        var camera = mc.gameRenderer.getMainCamera();
        var cam = camera.getPosition();
        var inverse = new Quaternionf(camera.rotation()).conjugate();
        double focal = g.guiHeight() / 2.0 / Math.tan(Math.toRadians(mc.options.fov().get()) / 2);
        boolean falling = mode >= 5;

        for (int i = 0; i < P.length; i++) {
            double[] p = P[i];
            if (p == null || p[3] <= 0 || Math.abs(p[0] - cam.x) > 20 || Math.abs(p[2] - cam.z) > 20) {
                p = P[i] = new double[]{cam.x + R.nextDouble() * 32 - 16, cam.y + (falling ? 6 + R.nextDouble() * 8 : R.nextDouble() * 10 - 3),
                        cam.z + R.nextDouble() * 32 - 16, 3 + R.nextDouble() * 5};
            }
            p[3] -= dt;
            double vx = falling ? 4 : 0, vy = falling ? -4 : 0.25;
            p[0] += vx * dt;
            p[1] += vy * dt;

            float[] s = project(p[0], p[1], p[2], cam, inverse, focal, g);
            if (s == null) continue;
            float size = Math.min(14, s[2] * 0.18f);
            int color = VyntVisuals.color();
            switch (mode) {
                case 1 -> cube(g, p, now / 1000.0 + i, cam, inverse, focal, color);
                case 2 -> {
                    float px = 0, py = 0;
                    for (int n = 0; n <= 20; n++) {
                        double t = n * Math.PI / 10;
                        float x = s[0] + (float) (16 * Math.pow(Math.sin(t), 3)) * size / 16;
                        float y = s[1] - (float) (13 * Math.cos(t) - 5 * Math.cos(2 * t) - 2 * Math.cos(3 * t) - Math.cos(4 * t)) * size / 16;
                        if (n > 0) line(g, px, py, x, y, color);
                        px = x;
                        py = y;
                    }
                }
                case 3 -> {
                    line(g, s[0] - size, s[1], s[0] + size, s[1], color);
                    line(g, s[0], s[1] - size, s[0], s[1] + size, color);
                    Ui.box(g, s[0] - size / 4, s[1] - size / 4, size / 2, size / 2, size / 4, 0xFFFFFFFF);
                }
                case 4 -> Ui.box(g, s[0] - size / 3, s[1] - size / 3, size / 1.5f, size / 1.5f, size / 3, color);
                default -> {
                    double length = mode == 5 ? 0.25 : 0.12;
                    float[] tail = project(p[0] - vx * length, p[1] - vy * length, p[2], cam, inverse, focal, g);
                    if (tail != null) line(g, s[0], s[1], tail[0], tail[1], 0xA0000000 | (color & 0xFFFFFF));
                    float head = mode == 5 ? size / 2 : size;
                    Ui.box(g, s[0] - head / 2, s[1] - head / 2, head, head, head / 2, mode == 5 ? 0xFFFFFFFF : 0xFFFF8A3D);
                }
            }
        }
    }

    static float[] project(double x, double y, double z, net.minecraft.world.phys.Vec3 cam,
                                   Quaternionf inverse, double focal, GuiGraphics g) {
        Vector3f v = new Vector3f((float) (x - cam.x), (float) (y - cam.y), (float) (z - cam.z)).rotate(inverse);
        float depth = -v.z;
        if (depth < 1) return null;
        float scale = (float) (focal / depth);
        return new float[]{g.guiWidth() / 2f + v.x * scale, g.guiHeight() / 2f - v.y * scale, scale};
    }

    private static void cube(GuiGraphics g, double[] p, double angle, net.minecraft.world.phys.Vec3 cam,
                             Quaternionf inverse, double focal, int color) {
        float[][] c = new float[8][];
        for (int n = 0; n < 8; n++) {
            double x = (n & 1) == 0 ? -0.18 : 0.18, y = (n & 2) == 0 ? -0.18 : 0.18, z = (n & 4) == 0 ? -0.18 : 0.18;
            c[n] = project(p[0] + x * Math.cos(angle) - z * Math.sin(angle), p[1] + y,
                    p[2] + x * Math.sin(angle) + z * Math.cos(angle), cam, inverse, focal, g);
            if (c[n] == null) return;
        }
        for (int n = 0; n < 8; n++) {
            for (int bit = 1; bit <= 4; bit *= 2) {
                if ((n & bit) == 0) line(g, c[n][0], c[n][1], c[n | bit][0], c[n | bit][1], color);
            }
        }
    }

    static void line(GuiGraphics g, float x1, float y1, float x2, float y2, int color) {
        float length = (float) Math.hypot(x2 - x1, y2 - y1);
        g.pose().pushPose();
        g.pose().translate(x1, y1, 0);
        g.pose().mulPose(Axis.ZP.rotation((float) Math.atan2(y2 - y1, x2 - x1)));
        g.pose().scale(0.25f, 0.25f, 1);
        g.fill(0, -2, Math.round(length * 4), 2, color);
        g.pose().popPose();
    }
}
