package com.example.pulsevisuals;

import com.example.pulsevisuals.config.PulseVisualsConfig;
import com.example.pulsevisuals.event.HitTracker;
import com.example.pulsevisuals.event.Keybinds;
import com.example.pulsevisuals.render.ComboCounterElement;
import com.example.pulsevisuals.render.DamageNumbersRenderer;
import com.example.pulsevisuals.render.HitParticles;
import com.example.pulsevisuals.render.TargetHudElement;
import com.example.pulsevisuals.render.TrajectoryRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Pulse Visuals Clone — чисто клиентский мод визуальных эффектов для PvP.
 *
 * FAIRNESS DISCLAIMER:
 * Мод НЕ изменяет хитбоксы, урон, дальность атаки, скорость и любые игровые
 * механики; не отправляет и не модифицирует пакеты. Все эффекты строятся
 * на информации, которую ванильный клиент и так получает от сервера
 * (HP цели, наведение прицела, ванильная баллистика). Environment = CLIENT.
 * Миксинов нет — только публичные события Fabric API.
 */
public class PulseVisualsClient implements ClientModInitializer {
    public static final String MOD_ID = "pulsevisuals";
    public static final Logger LOGGER = LoggerFactory.getLogger("PulseVisuals");

    @Override
    public void onInitializeClient() {
        PulseVisualsConfig.load();

        // Горячие клавиши (H — вкл/выкл, O — настройки)
        Keybinds.register();

        // Трекер целей/урона (read-only) + обработка хоткеев
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            Keybinds.tick(mc);
            HitTracker.INSTANCE.onEndTick(mc);
        });

        // Подписки рендер-модулей на события урона
        HitTracker.INSTANCE.addListener(DamageNumbersRenderer::onDamage);
        HitTracker.INSTANCE.addListener(HitParticles::onDamage);

        // Частицы в момент клика по цели (событие наблюдения, PASS = логика не тронута)
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hitResult) -> {
            if (level.isClientSide()) {
                HitParticles.onAttack(entity);
            }
            return InteractionResult.PASS;
        });

        // HUD-слои (современный Hud API; HudRenderCallback deprecated с Fabric API 0.116)
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
                id("target_hud"), TargetHudElement::render);
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
                id("damage_numbers"), DamageNumbersRenderer::render);
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
                id("trajectory"), TrajectoryRenderer::render);
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
                id("combo_counter"), ComboCounterElement::render);

        LOGGER.info("[PulseVisuals] loaded (client-side, visual-only; no gameplay advantage).");
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}
