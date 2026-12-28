package com.example.pulsevisuals.config;

import com.example.pulsevisuals.PulseVisualsClient;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * JSON-конфиг (Gson поставляется с игрой). YACL-экран лишь читает/пишет эти поля,
 * так что мод остаётся работоспособным и при проблемах с GUI-библиотекой.
 */
public class PulseVisualsConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance()
            .getConfigDir().resolve("pulsevisuals.json");

    private static PulseVisualsConfig instance = new PulseVisualsConfig();

    // ===== Мастер-выключатель (хоткей H) =====
    public boolean enabled = true;

    // ===== Тумблеры модулей =====
    public boolean hitParticles = true;
    public boolean targetHud = true;
    public boolean damageNumbers = true;
    public boolean critEffects = true;
    public boolean trajectoryPrediction = true;
    public boolean killEffects = true;
    public boolean comboCounter = false;

    // ===== Параметры (ARGB-цвета) =====
    public int damageNumberColor = 0xFFFFFFFF;
    public int critNumberColor   = 0xFFFF8800;
    public int trajectoryColor   = 0xB0FF4444;

    public float particleScale = 1.0f;
    /** Длительность всплытия числа урона, тики (20 = 1 c). */
    public int damageNumberLifetime = 25;
    /** Сколько тиков Target HUD висит после потери прицела. */
    public int targetHudHoldTicks = 60;
    /** Размер точек траектории, px. */
    public float trajectoryLineWidth = 2.0f;
    /** Максимум тиков симуляции дуги. */
    public int trajectoryMaxTicks = 120;
    /** Тиков без попаданий до сброса комбо. */
    public int comboTimeoutTicks = 60;

    public static PulseVisualsConfig get() {
        return instance;
    }

    public static void load() {
        try {
            if (Files.exists(FILE)) {
                instance = GSON.fromJson(Files.readString(FILE), PulseVisualsConfig.class);
                if (instance == null) instance = new PulseVisualsConfig();
            } else {
                save();
            }
        } catch (Exception e) {
            PulseVisualsClient.LOGGER.error("Failed to load config, using defaults", e);
            instance = new PulseVisualsConfig();
        }
    }

    public static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, GSON.toJson(instance));
        } catch (IOException e) {
            PulseVisualsClient.LOGGER.error("Failed to save config", e);
        }
    }
}
