package net.vynt;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;

/** Гладкие фигуры в пикселях экрана и свой шрифт. */
final class Ui {
    private static final Style FONT = Style.EMPTY.withFont(ResourceLocation.fromNamespaceAndPath("vyntvisuals", "ui"));

    static void box(GuiGraphics g, float x, float y, float w, float h, float r, int color) {
        float s = (float) Minecraft.getInstance().getWindow().getGuiScale();
        int pw = Math.round(w * s), ph = Math.round(h * s);
        int pr = Math.min(Math.round(r * s), Math.min(pw, ph) / 2);
        int alpha = color >>> 24, rgb = color & 0xFFFFFF;
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(1 / s, 1 / s, 1);
        for (int i = 0; i < pr; i++) {
            double d = pr - i - 0.5;
            double inset = pr - Math.sqrt(pr * pr - d * d);
            int in = (int) Math.ceil(inset);
            int edge = (int) (alpha * (in - inset)) << 24 | rgb;
            for (int row : new int[]{i, ph - i - 1}) {
                g.fill(in, row, pw - in, row + 1, color);
                if (in > 0) {
                    g.fill(in - 1, row, in, row + 1, edge);
                    g.fill(pw - in, row, pw - in + 1, row + 1, edge);
                }
            }
        }
        g.fill(0, pr, pw, ph - pr, color);
        g.pose().popPose();
    }

    /** Закрывает углы квадрата цветом фона, чтобы картинка стала круглой. */
    static void circleMask(GuiGraphics g, int x, int y, int size, int color) {
        float s = (float) Minecraft.getInstance().getWindow().getGuiScale();
        int d = Math.round(size * s);
        double r = d / 2.0;
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(1 / s, 1 / s, 1);
        for (int row = 0; row < d; row++) {
            double dy = r - row - 0.5;
            int in = (int) Math.round(r - Math.sqrt(Math.max(0, r * r - dy * dy)));
            g.fill(0, row, in, row + 1, color);
            g.fill(d - in, row, d, row + 1, color);
        }
        g.pose().popPose();
    }

    private static Component styled(String text) {
        return Component.literal(text).withStyle(FONT);
    }

    static int width(String text) {
        return Minecraft.getInstance().font.width(styled(text));
    }

    static void text(GuiGraphics g, String text, int x, int y, int color) {
        g.drawString(Minecraft.getInstance().font, styled(text), x, y, color, false);
    }
}
