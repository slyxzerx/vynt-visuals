package com.example.pulsevisuals.render;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Простая пинхол-проекция мировой точки в координаты scaled-GUI.
 * Используем базис камеры (look/up/left) — read-only.
 *
 * Примечание: FOV берётся из настроек; при спринте/зелье скорости ваниль
 * слегка расширяет FOV, поэтому в эти моменты возможна погрешность в пару
 * пикселей — для индикаторных элементов это приемлемо.
 */
public final class Projection {

    /** null, если точка позади камеры. depth — дистанция вдоль взгляда. */
    public record ScreenPos(float x, float y, float depth) {}

    public static ScreenPos project(Minecraft mc, Vec3 world, int guiW, int guiH) {
        Camera cam = mc.gameRenderer.getMainCamera();
        Vec3 c = cam.getPosition();
        Vector3f look = cam.getLookVector();
        Vector3f up = cam.getUpVector();
        Vector3f left = cam.getLeftVector();

        double dx = world.x - c.x;
        double dy = world.y - c.y;
        double dz = world.z - c.z;

        double zv = dx * look.x + dy * look.y + dz * look.z;
        if (zv < 0.05) return null; // позади камеры

        double xv = -(dx * left.x + dy * left.y + dz * left.z); // right = -left
        double yv = dx * up.x + dy * up.y + dz * up.z;

        double fovRad = Math.toRadians(mc.options.fov().get());
        double halfH = Math.tan(fovRad / 2.0);
        double halfW = halfH * ((double) guiW / (double) guiH);

        float sx = (float) (guiW / 2.0 * (1.0 + (xv / zv) / halfW));
        float sy = (float) (guiH / 2.0 * (1.0 - (yv / zv) / halfH));
        return new ScreenPos(sx, sy, (float) zv);
    }

    private Projection() {}
}
