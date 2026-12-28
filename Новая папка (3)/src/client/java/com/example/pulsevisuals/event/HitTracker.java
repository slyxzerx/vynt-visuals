package com.example.pulsevisuals.event;

import com.example.pulsevisuals.config.PulseVisualsConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Центральный read-only трекер. НИЧЕГО не меняет в игре:
 *  - читает Minecraft.hitResult (кого ваниль считает целью прицела);
 *  - раз в тик сравнивает HP живых сущностей в зоне рендера с прошлым тиком
 *    (сервер и так синхронизирует HP клиенту) и рассылает событие "урон";
 *  - крит определяется эвристикой по состоянию НАШЕГО игрока в момент удара
 *    (в воздухе + падает), т.е. тоже только чтение.
 */
public final class HitTracker {
    public static final HitTracker INSTANCE = new HitTracker();

    /** Подписчики на событие урона (рендер-модули). */
    public interface DamageListener {
        void onDamage(LivingEntity target, float amount, boolean crit, boolean lethal);
    }

    private final List<DamageListener> listeners = new ArrayList<>();

    private LivingEntity crosshairEntity;
    private LivingEntity lastTarget;
    private long lastTargetTime;

    /** entityId -> HP на прошлом тике. */
    private final Map<Integer, Float> lastHealth = new HashMap<>();
    /** entityId -> тик последнего обновления (для чистки). */
    private final Map<Integer, Long> lastSeen = new HashMap<>();

    /** Комбо. */
    private int comboCount;
    private long lastComboHitTick;

    private HitTracker() {}

    public void addListener(DamageListener l) {
        listeners.add(l);
    }

    public void onEndTick(Minecraft mc) {
        if (mc.level == null || mc.player == null || !PulseVisualsConfig.get().enabled) {
            reset();
            return;
        }
        long now = mc.level.getGameTime();

        // --- 1. Цель под прицелом (ваниль уже посчитала) ---
        crosshairEntity = null;
        HitResult hit = mc.hitResult;
        if (hit != null && hit.getType() == HitResult.Type.ENTITY) {
            Entity e = ((EntityHitResult) hit).getEntity();
            if (e instanceof LivingEntity living && living.isAlive() && e != mc.player) {
                crosshairEntity = living;
            }
        }
        if (crosshairEntity != null) {
            lastTarget = crosshairEntity;
            lastTargetTime = now;
        }

        // --- 2. Health-diff по всем живым сущностям в зоне рендера ---
        boolean playerAirborne = !mc.player.onGround()
                && mc.player.fallDistance > 0.0
                && !mc.player.isInWater()
                && !mc.player.onClimbable()
                && !mc.player.isPassenger();

        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof LivingEntity living) || e == mc.player) continue;
            int id = living.getId();
            float hp = living.getHealth();
            Float prev = lastHealth.get(id);
            lastSeen.put(id, now);
            if (prev != null && hp < prev - 0.01f) {
                float dmg = prev - hp;
                boolean lethal = hp <= 0.0f || living.isDeadOrDying();
                boolean crit = playerAirborne; // эвристика: только чтение состояния игрока
                fireDamage(living, dmg, crit, lethal);
                // Комбо считаем по цели, с которой игрок взаимодействует прицелом
                if (living == crosshairEntity || living == lastTarget) {
                    registerComboHit(now);
                }
            }
            lastHealth.put(id, hp);
        }

        // Чистка исчезнувших сущностей
        Iterator<Map.Entry<Integer, Long>> it = lastSeen.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, Long> en = it.next();
            if (now - en.getValue() > 100) {
                lastHealth.remove(en.getKey());
                it.remove();
            }
        }

        // Сброс комбо по таймауту
        if (comboCount > 0 && now - lastComboHitTick > PulseVisualsConfig.get().comboTimeoutTicks) {
            comboCount = 0;
        }
    }

    /** Цель для Target HUD: под прицелом сейчас или недавно. */
    public LivingEntity currentHudTarget(Minecraft mc) {
        if (crosshairEntity != null) return crosshairEntity;
        if (lastTarget != null && lastTarget.isAlive() && mc.level != null) {
            if (mc.level.getGameTime() - lastTargetTime <= PulseVisualsConfig.get().targetHudHoldTicks) {
                return lastTarget;
            }
        }
        return null;
    }

    public int getComboCount() {
        return comboCount;
    }

    private void registerComboHit(long tick) {
        comboCount++;
        lastComboHitTick = tick;
    }

    private void fireDamage(LivingEntity target, float amount, boolean crit, boolean lethal) {
        for (DamageListener l : listeners) {
            l.onDamage(target, amount, crit, lethal);
        }
    }

    private void reset() {
        crosshairEntity = null;
        lastTarget = null;
        lastHealth.clear();
        lastSeen.clear();
        comboCount = 0;
    }
}
