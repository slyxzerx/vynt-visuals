package net.vynt;

import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import net.minecraft.world.phys.Vec3;

/** Свои частицы: точки в мире, спроецированные на экран. Рисуются поверх блоков. */
final class World {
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

    static final String[] THEMES = {"Свой цвет", "Cosmic", "Neon", "Magic", "Galaxy"};
    private static final int[][] PALETTES = {{}, {0x8AB4FF, 0xC7A6FF, 0xFFFFFF}, {0x00F5D4, 0xFF2BD6, 0xF8FF3D},
            {0xFFB3F0, 0xB388FF, 0xFFE38A}, {0x6C63FF, 0x2EC5FF, 0xFF6FB5}};
    private static final List<double[]> P = new ArrayList<>(), BURST = new ArrayList<>();
    private static long lastBurst;
    private static int lastMode;
    private static boolean wasUse;

    static int active() {
        return P.size() + BURST.size();
    }

    private static int color(double seed) {
        int theme = Math.floorMod(Sky.index("theme", 0), PALETTES.length);
        if (theme == 0) return VyntVisuals.color() & 0xFFFFFF;
        return PALETTES[theme][(int) (seed * 997) % PALETTES[theme].length];
    }

    /** kind: 0 куб, 1 сердце, 2 звезда, 3 точка, 4 комета, 5 метеорит. */
    private static double[] spawn(Vec3 at, int mode) {
        int kind = mode == 7 ? new int[]{2, 2, 3, 3, 3, 4, 5}[R.nextInt(7)] : mode - 1;
        double life = 3 + R.nextDouble() * 4;
        return new double[]{at.x + R.nextDouble() * 28 - 14, at.y + (kind >= 4 ? 6 + R.nextDouble() * 8 : R.nextDouble() * 9 - 2),
                at.z + R.nextDouble() * 28 - 14, life, life, 0.6 + R.nextDouble() * 0.8, R.nextDouble(), kind,
                kind >= 4 ? 4 : R.nextDouble() * 0.4 - 0.2, kind >= 4 ? -4 : 0.15 + R.nextDouble() * 0.3, R.nextDouble() * 0.4 - 0.2};
    }

    static void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        long now = System.currentTimeMillis();
        double dt = Math.min(0.05, (now - last) / 1000.0) * Sky.index("speed", 100) / 100.0;
        last = now;
        if (mc.player == null) return;
        var camera = mc.gameRenderer.getMainCamera();
        Vec3 cam = camera.getPosition();
        var inverse = new Quaternionf(camera.rotation()).conjugate();
        double focal = g.guiHeight() / 2.0 / Math.tan(Math.toRadians(mc.options.fov().get()) / 2);

        boolean use = mc.screen == null && mc.options.keyUse.isDown();
        if (use && !wasUse && now - lastBurst > 300 && mc.hitResult != null) {
            lastBurst = now;
            Vec3 at = mc.player.getEyePosition().add(mc.player.getLookAngle().scale(
                    Math.min(4, mc.player.getEyePosition().distanceTo(mc.hitResult.getLocation()))));
            BURST.add(new double[]{at.x, at.y, at.z, 0.6, 0.6, 1, 0, 6, 0, 0, 0});
            for (int i = 0; i < 24 && BURST.size() < 120; i++) {
                double a = R.nextDouble() * Math.PI * 2, up = R.nextDouble() * 2 - 0.5, force = 0.8 + R.nextDouble() * 1.6;
                double life = 0.6 + R.nextDouble() * 0.6;
                BURST.add(new double[]{at.x, at.y, at.z, life, life, 0.3 + R.nextDouble() * 0.4, R.nextDouble(), 1 + R.nextInt(3),
                        Math.cos(a) * force, up * force, Math.sin(a) * force});
            }
        }
        wasUse = use;

        int mode = Sky.index("world", 0);
        if (mode != lastMode) P.clear();
        lastMode = mode;
        int target = mode > 0 && mode <= 7 ? Math.max(10, Math.min(80, Sky.index("count", 40))) : 0;
        P.removeIf(p -> p[3] <= 0 || Math.abs(p[0] - cam.x) > 20 || Math.abs(p[2] - cam.z) > 20);
        while (P.size() > target) P.remove(P.size() - 1);
        while (P.size() < target) P.add(spawn(cam, mode));
        BURST.removeIf(p -> p[3] <= 0);

        for (List<double[]> list : List.of(P, BURST)) {
            for (double[] p : list) {
                p[3] -= dt;
                if (list == BURST) p[9] -= 2.5 * dt;
                p[0] += (p[8] + Math.sin(now / 900.0 + p[6] * 9) * 0.15) * dt;
                p[1] += p[9] * dt;
                p[2] += p[10] * dt;
                draw(g, p, now / 1000.0, cam, inverse, focal);
            }
        }
    }

    private static void draw(GuiGraphics g, double[] p, double time, Vec3 cam, Quaternionf inverse, double focal) {
        float[] s = project(p[0], p[1], p[2], cam, inverse, focal, g);
        if (s == null || p[3] <= 0 || s[0] < -40 || s[0] > g.guiWidth() + 40 || s[1] < -40 || s[1] > g.guiHeight() + 40) return;
        float fade = (float) Math.max(0, Math.min(1, Math.min((p[4] - p[3]) * 2.5, p[3])));
        float size = (float) Math.min(11, s[2] * 0.17f * p[5]);
        int kind = (int) p[7], rgb = color(p[6]), solid = (int) (235 * fade) << 24 | rgb;
        double phase = p[6] * 6.28;

        if (kind == 6) {
            double age = 1 - p[3] / p[4];
            float radius = (float) (6 + age * 40);
            for (int n = 0; n < 32; n++) {
                double a = n * Math.PI / 16, b = a + Math.PI / 16;
                line(g, s[0] + (float) Math.cos(a) * radius, s[1] + (float) Math.sin(a) * radius,
                        s[0] + (float) Math.cos(b) * radius, s[1] + (float) Math.sin(b) * radius, (int) (220 * (1 - age)) << 24 | rgb);
            }
            glow(g, s[0], s[1], radius * 0.6f, rgb, (float) (1 - age));
            return;
        }
        glow(g, s[0], s[1], size * (kind == 3 ? 1.6f : 2), kind == 5 ? 0xFF7A30 : rgb, fade);
        switch (kind) {
            case 0 -> cube(g, p, time + phase, cam, inverse, focal, rgb, fade);
            case 1 -> {
                float beat = size * (float) (1 + 0.12 * Math.sin(time * 5 + phase)) / 16;
                float[] xs = new float[24], ys = new float[24];
                for (int n = 0; n < 24; n++) {
                    double t = n * Math.PI / 12;
                    xs[n] = s[0] + (float) (16 * Math.pow(Math.sin(t), 3)) * beat;
                    ys[n] = s[1] - (float) (13 * Math.cos(t) - 5 * Math.cos(2 * t) - 2 * Math.cos(3 * t) - Math.cos(4 * t)) * beat;
                }
                poly(g, xs, ys, solid);
                Ui.box(g, s[0] - beat * 9, s[1] - beat * 7, beat * 5, beat * 5, beat * 2.5f, (int) (150 * fade) << 24 | 0xFFFFFF);
            }
            case 2 -> {
                float twinkle = size * (float) (0.85 + 0.25 * Math.sin(time * 4 + phase));
                star(g, s[0], s[1], twinkle * 1.3f, twinkle * 0.3f, 4, time * 0.6 + phase, solid);
                star(g, s[0], s[1], twinkle * 0.7f, twinkle * 0.2f, 4, time * 0.6 + phase + Math.PI / 4, (int) (255 * fade) << 24 | 0xFFFFFF);
            }
            case 3 -> star(g, s[0], s[1], size * 0.3f, size * 0.3f, 6, 0, solid);
            default -> {
                float[] tail = project(p[0] - p[8] * 0.45, p[1] - p[9] * 0.45, p[2] - p[10] * 0.45, cam, inverse, focal, g);
                if (tail != null) {
                    float dx = tail[0] - s[0], dy = tail[1] - s[1], len = Math.max(1, (float) Math.hypot(dx, dy));
                    int hot = kind == 5 ? 0xFF7A30 : rgb;
                    for (int layer = 1; layer <= 3; layer++) {
                        float w = size * layer * 0.2f, nx = -dy / len * w, ny = dx / len * w, reach = 1.2f - layer * 0.2f;
                        poly(g, new float[]{s[0] + nx, s[0] + dx * reach, s[0] - nx}, new float[]{s[1] + ny, s[1] + dy * reach, s[1] - ny},
                                (int) (90 * fade) << 24 | hot);
                    }
                }
                if (kind == 5) {
                    star(g, s[0], s[1], size * 0.75f, size * 0.55f, 7, time * 2 + phase, (int) (255 * fade) << 24 | 0x6B4A3F);
                    star(g, s[0] - size * 0.15f, s[1] + size * 0.15f, size * 0.4f, size * 0.3f, 5, -time, (int) (220 * fade) << 24 | 0xFFB15C);
                } else {
                    star(g, s[0], s[1], size * 0.45f, size * 0.45f, 8, 0, (int) (255 * fade) << 24 | 0xFFFFFF);
                }
            }
        }
    }

    private static void glow(GuiGraphics g, float x, float y, float radius, int rgb, float fade) {
        if (Sky.index("count", 40) > 60) return;
        for (int layer = 3; layer >= 1; layer--) {
            float r = radius * layer / 3;
            star(g, x, y, r, r, 8, 0, (int) (22 * fade) << 24 | rgb);
        }
    }

    private static void star(GuiGraphics g, float x, float y, float outer, float inner, int points, double turn, int color) {
        float[] xs = new float[points * 2], ys = new float[points * 2];
        for (int n = 0; n < points * 2; n++) {
            double a = turn + n * Math.PI / points;
            float r = n % 2 == 0 ? outer : inner;
            xs[n] = x + (float) Math.cos(a) * r;
            ys[n] = y + (float) Math.sin(a) * r;
        }
        poly(g, xs, ys, color);
    }

    /** Закраска многоугольника по пикселям экрана со сглаженными краями. */
    private static void poly(GuiGraphics g, float[] xs, float[] ys, int color) {
        float s = (float) Minecraft.getInstance().getWindow().getGuiScale();
        float min = Float.MAX_VALUE, max = -Float.MAX_VALUE;
        for (float y : ys) {
            min = Math.min(min, y * s);
            max = Math.max(max, y * s);
        }
        max = Math.min(max, min + 200);
        float[] hit = new float[xs.length];
        int alpha = color >>> 24, rgb = color & 0xFFFFFF;
        g.pose().pushPose();
        g.pose().scale(1 / s, 1 / s, 1);
        for (int row = (int) Math.floor(min); row < max; row++) {
            float cy = row + 0.5f;
            int count = 0;
            for (int i = 0, j = xs.length - 1; i < xs.length; j = i++) {
                float y1 = ys[i] * s, y2 = ys[j] * s;
                if (y1 <= cy != y2 <= cy) hit[count++] = xs[i] * s + (cy - y1) / (y2 - y1) * (xs[j] - xs[i]) * s;
            }
            Arrays.sort(hit, 0, count);
            for (int i = 0; i + 1 < count; i += 2) {
                int from = (int) Math.ceil(hit[i]), to = (int) Math.floor(hit[i + 1]);
                if (to < from) continue;
                g.fill(from, row, to, row + 1, color);
                g.fill(from - 1, row, from, row + 1, (int) (alpha * (from - hit[i])) << 24 | rgb);
                g.fill(to, row, to + 1, row + 1, (int) (alpha * (hit[i + 1] - to)) << 24 | rgb);
            }
        }
        g.pose().popPose();
    }

    static float[] project(double x, double y, double z, net.minecraft.world.phys.Vec3 cam,
                                   Quaternionf inverse, double focal, GuiGraphics g) {
        Vector3f v = new Vector3f((float) (x - cam.x), (float) (y - cam.y), (float) (z - cam.z)).rotate(inverse);
        float depth = -v.z;
        if (depth < 1) return null;
        float scale = (float) (focal / depth);
        return new float[]{g.guiWidth() / 2f + v.x * scale, g.guiHeight() / 2f - v.y * scale, scale};
    }

    private static void cube(GuiGraphics g, double[] p, double angle, Vec3 cam, Quaternionf inverse, double focal, int rgb, float fade) {
        double cos = Math.cos(angle), sin = Math.sin(angle), half = 0.17 * p[5];
        float[][] c = new float[8][];
        for (int n = 0; n < 8; n++) {
            double x = (n & 1) == 0 ? -half : half, y = (n & 2) == 0 ? -half : half, z = (n & 4) == 0 ? -half : half;
            c[n] = project(p[0] + x * cos - z * sin, p[1] + y, p[2] + x * sin + z * cos, cam, inverse, focal, g);
            if (c[n] == null) return;
        }
        for (int bit = 1; bit <= 4; bit *= 2) {
            for (int side = 0; side < 2; side++) {
                double sign = side == 0 ? -1 : 1;
                double nx = bit == 1 ? cos * sign : bit == 4 ? -sin * sign : 0, ny = bit == 2 ? sign : 0,
                        nz = bit == 1 ? sin * sign : bit == 4 ? cos * sign : 0;
                if (nx * (cam.x - p[0] - nx * half) + ny * (cam.y - p[1] - ny * half) + nz * (cam.z - p[2] - nz * half) <= 0) continue;
                int u = bit == 1 ? 2 : 1, v = bit == 4 ? 2 : 4, base = side * bit;
                int[] face = {base, base | u, base | u | v, base | v};
                float[] xs = new float[4], ys = new float[4];
                for (int i = 0; i < 4; i++) {
                    xs[i] = c[face[i]][0];
                    ys[i] = c[face[i]][1];
                }
                float light = bit == 2 ? (side == 1 ? 1f : 0.45f) : bit == 1 ? 0.75f : 0.6f;
                int shade = (int) ((rgb >> 16 & 255) * light) << 16 | (int) ((rgb >> 8 & 255) * light) << 8 | (int) ((rgb & 255) * light);
                poly(g, xs, ys, (int) (190 * fade) << 24 | shade);
                for (int i = 0; i < 4; i++) line(g, xs[i], ys[i], xs[(i + 1) % 4], ys[(i + 1) % 4], (int) (170 * fade) << 24 | 0xFFFFFF);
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
