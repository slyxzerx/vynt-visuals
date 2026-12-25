package net.vynt;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

public class VyntScreen extends Screen {
    VyntScreen() {
        super(Component.literal("VYNT VISUALS"));
    }

    @Override
    protected void init() {
        int x = width / 2 - 80, y = height / 2 - 90;
        for (int i = 0; i < VyntVisuals.NAMES.length; i++) {
            int n = i;
            addRenderableWidget(Button.builder(label(n), b -> {
                VyntVisuals.set("m" + n, String.valueOf(!VyntVisuals.on(n)));
                b.setMessage(label(n));
            }).bounds(x, y + i * 22, 160, 20).build());
        }
        addRenderableWidget(Button.builder(Component.literal("Сменить цвет"), b -> {
            int next = 0;
            for (int i = 0; i < VyntVisuals.COLORS.length; i++) {
                if (VyntVisuals.COLORS[i] == VyntVisuals.color()) next = (i + 1) % VyntVisuals.COLORS.length;
            }
            VyntVisuals.set("color", String.valueOf(next));
        }).bounds(x, y + VyntVisuals.NAMES.length * 22 + 4, 160, 20).build());
    }

    private Component label(int i) {
        return Component.literal(VyntVisuals.NAMES[i] + (VyntVisuals.on(i) ? ": вкл" : ": выкл"));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, title, width / 2, height / 2 - 106, VyntVisuals.color());
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
