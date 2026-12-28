package vynt;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.PlayerSkin;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

public class MenuScreen extends Screen {
    private static final int W = 360, H = 225;
    private static boolean loggedIn = false;

    private final Profile profile = Profile.load();
    private boolean profileTab = false;
    private String message = "";
    private EditBox nickField, passField;
    private Supplier<PlayerSkin> skin;
    private int left, top;
    private String query = "", category = "Все";
    private final List<Button> toggles = new ArrayList<>();
    private final List<Module> shown = new ArrayList<>();

    public MenuScreen() {
        super(Component.literal("Vynt"));
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        skin = minecraft.getSkinManager().createLookup(minecraft.getGameProfile(), false);

        addRenderableWidget(Button.builder(Component.literal(profileTab ? "Назад" : "Профиль"), b -> {
            profileTab = !profileTab;
            message = "";
            rebuildWidgets();
        }).bounds(left + W - 68, top + 6, 62, 18).build());

        if (!profileTab) {
            initLibrary();
            return;
        }

        if (loggedIn) {
            addRenderableWidget(Button.builder(Component.literal("Выйти"), b -> {
                loggedIn = false;
                rebuildWidgets();
            }).bounds(left + 100, top + 135, 100, 20).build());
            return;
        }

        nickField = new EditBox(font, left + 100, top + 55, 170, 20, Component.literal("Ник"));
        nickField.setMaxLength(16);
        nickField.setValue(profile.nick);
        nickField.setEditable(!profile.exists());

        passField = new EditBox(font, left + 100, top + 95, 170, 20, Component.literal("Пароль"));
        passField.setMaxLength(32);
        passField.addFormatter((s, i) ->
                FormattedCharSequence.forward("*".repeat(s.length()), Style.EMPTY));

        addRenderableWidget(nickField);
        addRenderableWidget(passField);
        addRenderableWidget(Button.builder(Component.literal(profile.exists() ? "Войти" : "Создать"), b -> submit())
                .bounds(left + 100, top + 135, 170, 20).build());
    }

    private void initLibrary() {
        EditBox search = new EditBox(font, left + 8, top + 37, 170, 18, Component.literal("Поиск"));
        search.setHint(Component.literal("Поиск по названию..."));
        search.setValue(query);
        search.setResponder(text -> {
            query = text;
            refresh();
        });
        addRenderableWidget(search);

        int x = left + 186;
        for (String c : new String[]{"Все", "HUD", "PvP"}) {
            addRenderableWidget(Button.builder(Component.literal(c), b -> {
                category = c;
                refresh();
            }).bounds(x, top + 37, 52, 18).build());
            x += 56;
        }

        toggles.clear();
        for (Module m : Module.values()) {
            toggles.add(addRenderableWidget(Button.builder(label(m), b -> {
                m.enabled = !m.enabled;
                b.setMessage(label(m));
                Module.save();
            }).bounds(0, 0, 32, 20).build()));
        }
        refresh();
    }

    private static Component label(Module m) {
        return Component.literal(m.enabled ? "§aON" : "§7OFF");
    }

    private void refresh() {
        shown.clear();
        for (Module m : Module.values()) {
            Button button = toggles.get(m.ordinal());
            button.visible = (category.equals("Все") || m.category.equals(category))
                    && m.title.toLowerCase(Locale.ROOT).contains(query.trim().toLowerCase(Locale.ROOT));
            if (!button.visible) continue;
            int i = shown.size();
            button.setPosition(left + 8 + (i % 2) * 174 + 133, top + 62 + (i / 2) * 32 + 4);
            shown.add(m);
        }
    }

    private void submit() {
        String nick = nickField.getValue().trim();
        String pass = passField.getValue();
        if (!profile.exists()) {
            if (nick.isEmpty() || pass.length() < 4) {
                message = "Нужен ник и пароль от 4 символов";
                return;
            }
            if (!profile.create(nick, pass)) {
                message = "Не получилось сохранить";
                return;
            }
        } else if (!profile.check(pass)) {
            message = "Неверный пароль";
            return;
        }
        loggedIn = true;
        message = "";
        rebuildWidgets();
    }

    @Override
    public void renderBackground(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0x80000000);
        ctx.fill(left, top, left + W, top + H, 0xF0141420);
        ctx.fill(left, top + 30, left + W, top + 31, 0xFF8B5CF6);
        ctx.drawString(font, "VYNT VISUALS", left + 10, top + 11, 0xFFB794F6);

        if (!profileTab) {
            for (int i = 0; i < shown.size(); i++) {
                int x = left + 8 + (i % 2) * 174, y = top + 62 + (i / 2) * 32;
                ctx.fill(x, y, x + 170, y + 28, 0xFF202032);
                ctx.drawString(font, shown.get(i).title, x + 6, y + 5, 0xFFFFFFFF);
                ctx.drawString(font, shown.get(i).desc, x + 6, y + 17, 0xFF9999AA);
            }
            if (shown.isEmpty()) ctx.drawCenteredString(font, "Ничего не найдено", left + W / 2, top + 110, 0xFFAAAAAA);
            return;
        }

        // Иконка: голова твоего скина
        PlayerFaceRenderer.draw(ctx, skin.get(),
                left + 24, top + 55, 56);

        if (loggedIn) {
            ctx.drawString(font, "Ник: " + profile.nick, left + 100, top + 65, 0xFFFFFFFF);
            ctx.drawString(font, "Статус: в сети", left + 100, top + 85, 0xFF4ADE80);
        } else {
            ctx.drawString(font, "Ник", left + 100, top + 44, 0xFFAAAAAA);
            ctx.drawString(font, "Пароль", left + 100, top + 84, 0xFFAAAAAA);
            ctx.drawString(font, message, left + 100, top + 164, 0xFFF87171);
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        // Правый Shift закрывает меню, но не мешает печатать в полях
        if (event.key() == GLFW.GLFW_KEY_RIGHT_SHIFT && !(getFocused() instanceof EditBox)) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
