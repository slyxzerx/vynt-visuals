package com.example.pulsevisuals.config;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/**
 * Интеграция с ModMenu: кнопка "Configure" открывает YACL-экран.
 * Класс загружается только если ModMenu установлен (entrypoint "modmenu"),
 * поэтому жёсткой зависимости нет.
 */
public class PulseVisualsModMenu implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModMenuConfigScreenFactory() {
        return PulseVisualsConfigScreen::create;
    }
}
