package net.vynt;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;

/** Гладкие фигуры в пикселях экрана и свой шрифт. */
final class Ui {
    static float zoom = 1;

    /** Сглаживание по каждому пикселю экрана: одинаково чётко на любом разрешении. */
    static void box(GuiGraphics g, float x, float y, float w, float h, float r, int color) {
        float s = (float) Minecraft.getInstance().getWindow().getGuiScale() * zoom;
        int pw = Math.round(w * s), ph = Math.round(h * s);
        int pr = Math.min(Math.round(r * s), Math.min(pw, ph) / 2);
        int alpha = color >>> 24, rgb = color & 0xFFFFFF;
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(1 / s, 1 / s, 1);
        for (int row = 0; row < pr; row++) {
            int solid = pr;
            for (int col = 0; col < pr; col++) {
                double cover = pr + 0.5 - Math.hypot(pr - col - 0.5, pr - row - 0.5);
                if (cover >= 1) {
                    solid = col;
                    break;
                }
                if (cover <= 0) continue;
                int c = (int) (alpha * cover) << 24 | rgb;
                for (int yy : new int[]{row, ph - row - 1}) {
                    g.fill(col, yy, col + 1, yy + 1, c);
                    g.fill(pw - col - 1, yy, pw - col, yy + 1, c);
                }
            }
            g.fill(solid, row, pw - solid, row + 1, color);
            g.fill(solid, ph - row - 1, pw - solid, ph - row, color);
        }
        g.fill(0, pr, pw, ph - pr, color);
        g.pose().popPose();
    }

    /** Круглое лицо из скина, вместе со слоем шляпы. */
    static void face(GuiGraphics g, ResourceLocation skin, int x, int y, int size) {
        float s = (float) Minecraft.getInstance().getWindow().getGuiScale() * zoom;
        int d = Math.round(size * s);
        double r = d / 2.0;
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(1 / s, 1 / s, 1);
        for (int row = 0; row < d; row++) {
            double dy = r - row - 0.5;
            int in = (int) Math.round(r - Math.sqrt(Math.max(0, r * r - dy * dy)));
            for (int u : new int[]{d, 5 * d}) {
                g.blit(RenderType::guiTextured, skin, in, row, u + in, d + row, d - 2 * in, 1, d - 2 * in, 1, 8 * d, 8 * d);
            }
        }
        g.pose().popPose();
    }

    private static Component styled(String text) {
        int scale = (int) Math.max(1, Math.min(6, Math.round(Minecraft.getInstance().getWindow().getGuiScale())));
        return Component.literal(text).withStyle(Style.EMPTY.withFont(
                ResourceLocation.fromNamespaceAndPath("vyntvisuals", "ui" + scale)));
    }

    static int width(String text) {
        return Minecraft.getInstance().font.width(styled(text));
    }

    static void text(GuiGraphics g, String text, int x, int y, int color) {
        g.drawString(Minecraft.getInstance().font, styled(text), x, y, color, false);
    }
}
