package com.example.pulsevisuals.config;

import dev.isxander.yacl3.api.ConfigCategory;
import dev.isxander.yacl3.api.Option;
import dev.isxander.yacl3.api.OptionDescription;
import dev.isxander.yacl3.api.YetAnotherConfigLib;
import dev.isxander.yacl3.api.controller.ColorControllerBuilder;
import dev.isxander.yacl3.api.controller.FloatSliderControllerBuilder;
import dev.isxander.yacl3.api.controller.IntegerSliderControllerBuilder;
import dev.isxander.yacl3.api.controller.TickBoxControllerBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.awt.Color;
import java.util.function.Consumer;
import java.util.function.Supplier;

public final class PulseVisualsConfigScreen {

    public static Screen create(Screen parent) {
        PulseVisualsConfig cfg = PulseVisualsConfig.get();

        return YetAnotherConfigLib.createBuilder()
                .title(Component.literal("Pulse Visuals"))
                .category(ConfigCategory.createBuilder()
                        .name(Component.literal("Модули"))
                        .option(toggle("Включить Pulse Visuals", "Мастер-выключатель всех эффектов (хоткей H).",
                                true, () -> cfg.enabled, v -> cfg.enabled = v))
                        .option(toggle("Hit Particles", "Частицы при попадании по цели (только на вашем экране).",
                                true, () -> cfg.hitParticles, v -> cfg.hitParticles = v))
                        .option(toggle("Target HUD", "Панель с именем и здоровьем цели под прицелом.",
                                true, () -> cfg.targetHud, v -> cfg.targetHud = v))
                        .option(toggle("Damage Numbers", "Всплывающие числа урона (по изменению HP цели).",
                                true, () -> cfg.damageNumbers, v -> cfg.damageNumbers = v))
                        .option(toggle("Critical Hit Effects", "Отдельный цвет и частицы для критов.",
                                true, () -> cfg.critEffects, v -> cfg.critEffects = v))
                        .option(toggle("Trajectory Prediction", "Дуга полёта снаряда по ванильной физике (индикатор).",
                                true, () -> cfg.trajectoryPrediction, v -> cfg.trajectoryPrediction = v))
                        .option(toggle("Kill Effects", "Эффект при добивании цели.",
                                true, () -> cfg.killEffects, v -> cfg.killEffects = v))
                        .option(toggle("Combo Counter", "Счётчик серии попаданий у прицела.",
                                false, () -> cfg.comboCounter, v -> cfg.comboCounter = v))
                        .build())
                .category(ConfigCategory.createBuilder()
                        .name(Component.literal("Внешний вид"))
                        .option(color("Цвет чисел урона", 0xFFFFFFFF,
                                () -> cfg.damageNumberColor, v -> cfg.damageNumberColor = v))
                        .option(color("Цвет критов", 0xFFFF8800,
                                () -> cfg.critNumberColor, v -> cfg.critNumberColor = v))
                        .option(color("Цвет траектории", 0xB0FF4444,
                                () -> cfg.trajectoryColor, v -> cfg.trajectoryColor = v))
                        .option(floatSlider("Масштаб частиц", 1.0f, 0.2f, 3.0f, 0.1f,
                                () -> cfg.particleScale, v -> cfg.particleScale = v))
                        .option(intSlider("Время жизни чисел (тики)", 25, 10, 80, 5,
                                () -> cfg.damageNumberLifetime, v -> cfg.damageNumberLifetime = v))
                        .option(intSlider("Удержание Target HUD (тики)", 60, 0, 200, 10,
                                () -> cfg.targetHudHoldTicks, v -> cfg.targetHudHoldTicks = v))
                        .option(floatSlider("Размер точек траектории", 2.0f, 1.0f, 6.0f, 0.5f,
                                () -> cfg.trajectoryLineWidth, v -> cfg.trajectoryLineWidth = v))
                        .option(intSlider("Дальность симуляции дуги (тики)", 120, 20, 300, 10,
                                () -> cfg.trajectoryMaxTicks, v -> cfg.trajectoryMaxTicks = v))
                        .option(intSlider("Сброс комбо (тики)", 60, 20, 200, 10,
                                () -> cfg.comboTimeoutTicks, v -> cfg.comboTimeoutTicks = v))
                        .build())
                .save(PulseVisualsConfig::save)
                .build()
                .generateScreen(parent);
    }

    private static Option<Boolean> toggle(String name, String desc, boolean def,
                                          Supplier<Boolean> get, Consumer<Boolean> set) {
        return Option.<Boolean>createBuilder()
                .name(Component.literal(name))
                .description(OptionDescription.of(Component.literal(desc)))
                .binding(def, get, set)
                .controller(TickBoxControllerBuilder::create)
                .build();
    }

    private static Option<Integer> intSlider(String name, int def, int min, int max, int step,
                                             Supplier<Integer> get, Consumer<Integer> set) {
        return Option.<Integer>createBuilder()
                .name(Component.literal(name))
                .binding(def, get, set)
                .controller(opt -> IntegerSliderControllerBuilder.create(opt).range(min, max).step(step))
                .build();
    }

    private static Option<Float> floatSlider(String name, float def, float min, float max, float step,
                                             Supplier<Float> get, Consumer<Float> set) {
        return Option.<Float>createBuilder()
                .name(Component.literal(name))
                .binding(def, get, set)
                .controller(opt -> FloatSliderControllerBuilder.create(opt).range(min, max).step(step))
                .build();
    }

    /** Храним ARGB-int, YACL работает с java.awt.Color. */
    private static Option<Color> color(String name, int defArgb,
                                       Supplier<Integer> get, Consumer<Integer> set) {
        return Option.<Color>createBuilder()
                .name(Component.literal(name))
                .binding(new Color(defArgb, true),
                        () -> new Color(get.get(), true),
                        c -> set.accept(c.getRGB()))
                .controller(opt -> ColorControllerBuilder.create(opt).allowAlpha(true))
                .build();
    }

    private PulseVisualsConfigScreen() {}
}
